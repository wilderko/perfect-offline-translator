"""Regression tests for macOS app bundle packaging, installer hardening, and Darwin launcher."""

from __future__ import annotations

import plistlib
import shutil
import subprocess
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path
from unittest import mock

from offlinetranslator import __version__ as APP_VERSION
from offlinetranslator import desktop_launcher
from scripts import build_desktop_packages

ROOT = Path(__file__).resolve().parent.parent
MACOS_DIR = ROOT / "macos"
APP_BUNDLE = MACOS_DIR / "Perfect Offline Translator.app"
LAUNCHER_SCRIPT = APP_BUNDLE / "Contents" / "MacOS" / "PerfectOfflineTranslator"
INSTALL_SCRIPT = MACOS_DIR / "install-macos.sh"
INFO_PLIST = APP_BUNDLE / "Contents" / "Info.plist"
ICNS_ASSET = ROOT / "assets" / "icon.icns"


class MacOSPackagingTests(unittest.TestCase):
    def test_macos_scripts_valid_bash_and_lf_only(self) -> None:
        bash_bin = shutil.which("bash") if sys.platform != "win32" else None
        for script in (INSTALL_SCRIPT, LAUNCHER_SCRIPT, MACOS_DIR / "quick-translate-macos.sh"):
            raw = script.read_bytes()
            self.assertNotIn(b"\r", raw, f"CRLF detected in {script}")
            if bash_bin:
                res = subprocess.run([bash_bin, "-n", str(script)], capture_output=True, text=True)
                self.assertEqual(res.returncode, 0, f"bash -n failed for {script}: {res.stderr}")

    def test_macos_launcher_bash32_and_resilience_guards(self) -> None:
        text = LAUNCHER_SCRIPT.read_text(encoding="utf-8")
        # macOS /bin/bash is 3.2: bare "${PASS_ARGS[@]}" under set -u crashes when empty
        self.assertNotIn('"${PASS_ARGS[@]}"', text.replace('${PASS_ARGS[@]+"${PASS_ARGS[@]}"}', ""))
        self.assertIn(".deps_ready", text)
        self.assertIn("launch.log", text)
        self.assertIn("osascript", text)
        self.assertIn("xcode-select -p", text)
        self.assertIn("sys.version_info >= (3, 10)", text)

    def test_macos_installer_hardening(self) -> None:
        text = INSTALL_SCRIPT.read_text(encoding="utf-8")
        self.assertIn("xattr -cr", text)
        self.assertIn("codesign --force --deep --sign -", text)
        self.assertIn("_NSGetExecutablePath", text)
        self.assertIn("--smoke-test", text)
        self.assertIn("python@3.12", text)

    def test_info_plist_and_icns_icon(self) -> None:
        with INFO_PLIST.open("rb") as fh:
            plist = plistlib.load(fh)
        self.assertEqual(plist["CFBundleExecutable"], "PerfectOfflineTranslator")
        self.assertEqual(plist["CFBundleIconFile"], "AppIcon")
        self.assertEqual(plist["CFBundleIdentifier"], "app.offlinetranslator.desktop")
        self.assertEqual(
            plist["CFBundleShortVersionString"],
            APP_VERSION,
            "Info.plist CFBundleShortVersionString must stay synced with offlinetranslator.__version__",
        )
        self.assertEqual(
            plist["CFBundleVersion"],
            build_desktop_packages.get_build_number(),
            "Info.plist CFBundleVersion must stay synced with android versionCode",
        )
        self.assertTrue(ICNS_ASSET.is_file())
        self.assertTrue(ICNS_ASSET.read_bytes().startswith(b"icns"))

    def test_patch_info_plist_syncs_pyinstaller_bundle_version(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            dummy = Path(td) / "Info.plist"
            dummy.write_bytes(
                plistlib.dumps(
                    {
                        "CFBundleExecutable": "Perfect Offline Translator",
                        "CFBundleIdentifier": "app.offlinetranslator.desktop",
                        "CFBundleShortVersionString": "0.0.0",
                    },
                    fmt=plistlib.FMT_XML,
                )
            )
            patched = build_desktop_packages.patch_info_plist(dummy)
            self.assertEqual(patched["CFBundleShortVersionString"], APP_VERSION)
            self.assertEqual(patched["CFBundleVersion"], build_desktop_packages.get_build_number())
            self.assertEqual(patched["LSMinimumSystemVersion"], "12.0")
            self.assertTrue(patched["NSHighResolutionCapable"])

    def test_release_workflow_builds_macos_arm64_and_intel_x64_and_patches_plist(self) -> None:
        wf = (ROOT / ".github" / "workflows" / "release-desktop.yml").read_text(encoding="utf-8")
        self.assertIn("macos-latest", wf)
        self.assertIn("perfect-offline-translator-macos-arm64", wf)
        self.assertIn("macos-15-intel", wf)
        self.assertIn("perfect-offline-translator-macos-x64", wf)
        self.assertIn("Perfect-Offline-Translator-macos-${{ matrix.macos_arch }}.dmg", wf)
        self.assertIn("perfect-offline-translator-macos-${{ matrix.macos_arch }}-app.zip", wf)
        self.assertIn("--patch-plist", wf)
        self.assertLess(wf.index("--patch-plist"), wf.index("codesign --force --deep --sign -"))

    def test_macos_zip_archive_contains_bundle_icon_and_exec_bits(self) -> None:
        archive = build_desktop_packages.build_macos()
        self.assertTrue(archive.is_file())
        with zipfile.ZipFile(archive) as zf:
            names = set(zf.namelist())
            prefix = f"perfect-offline-translator-v{build_desktop_packages.VERSION}-macos"
            launcher_entry = f"{prefix}/Perfect Offline Translator.app/Contents/MacOS/PerfectOfflineTranslator"
            installer_entry = f"{prefix}/macos/install-macos.sh"
            icns_entry = f"{prefix}/Perfect Offline Translator.app/Contents/Resources/AppIcon.icns"
            plist_entry = f"{prefix}/Perfect Offline Translator.app/Contents/Info.plist"
            self.assertIn(launcher_entry, names)
            self.assertIn(installer_entry, names)
            self.assertIn(icns_entry, names)
            self.assertIn(plist_entry, names)
            packaged_plist = plistlib.loads(zf.read(plist_entry))
            self.assertEqual(packaged_plist["CFBundleShortVersionString"], APP_VERSION)
            self.assertEqual(packaged_plist["CFBundleVersion"], build_desktop_packages.get_build_number())
            # Check Unix executable mode (0o755)
            self.assertEqual((zf.getinfo(launcher_entry).external_attr >> 16) & 0o777, 0o755)
            self.assertEqual((zf.getinfo(installer_entry).external_attr >> 16) & 0o777, 0o755)

    def test_darwin_ollama_lookup_finds_homebrew_binary(self) -> None:
        with (
            mock.patch.object(desktop_launcher.shutil, "which", return_value=None),
            mock.patch.object(desktop_launcher.platform, "system", return_value="Darwin"),
            mock.patch.object(Path, "is_file", autospec=True) as mock_is_file,
            mock.patch.object(desktop_launcher.os, "access", return_value=True),
        ):
            mock_is_file.side_effect = lambda self: self.as_posix() == "/opt/homebrew/bin/ollama"
            found = desktop_launcher._find_system_ollama_binary()
            self.assertIsNotNone(found)
            assert found is not None
            self.assertEqual(Path(found).as_posix(), "/opt/homebrew/bin/ollama")

    def test_darwin_open_app_window_uses_native_open_without_chromium(self) -> None:
        with (
            mock.patch.object(desktop_launcher.platform, "system", return_value="Darwin"),
            mock.patch.object(desktop_launcher.os.path, "isfile", return_value=False),
            mock.patch.object(desktop_launcher.subprocess, "Popen") as mock_popen,
            mock.patch.object(desktop_launcher.webbrowser, "open") as mock_wb,
        ):
            desktop_launcher._open_app_window("http://127.0.0.1:8765")
            mock_popen.assert_called_once()
            self.assertEqual(mock_popen.call_args[0][0], ["/usr/bin/open", "http://127.0.0.1:8765"])
            mock_wb.assert_not_called()


if __name__ == "__main__":
    unittest.main()
