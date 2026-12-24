"""Regression & feature tests for v1.5.8 community improvements (Issues #3, #4, #5, #9, #10)."""

from __future__ import annotations

import json
import os
import re
import stat
import subprocess
import tempfile
import unittest
from pathlib import Path
from unittest import mock

from offlinetranslator import desktop_launcher

ROOT = Path(__file__).resolve().parent.parent


class TestLinuxDesktopAndInstallerFixes(unittest.TestCase):
    def test_chromium_startup_wm_class_mapping(self) -> None:
        self.assertEqual(
            desktop_launcher._chromium_startup_wm_class("/usr/bin/google-chrome"),
            "chrome-127.0.0.1__-Default",
        )
        self.assertEqual(
            desktop_launcher._chromium_startup_wm_class("/usr/bin/brave-browser"),
            "brave-127.0.0.1__-Default",
        )
        self.assertEqual(
            desktop_launcher._chromium_startup_wm_class("/usr/bin/chromium"),
            "chromium-127.0.0.1__-Default",
        )
        self.assertEqual(
            desktop_launcher._chromium_startup_wm_class("/usr/bin/microsoft-edge"),
            "msedge-127.0.0.1__-Default",
        )
        self.assertEqual(
            desktop_launcher._chromium_startup_wm_class("/usr/bin/vivaldi"),
            "vivaldi-127.0.0.1__-Default",
        )
        self.assertIsNone(desktop_launcher._chromium_startup_wm_class("/usr/bin/firefox"))

    def test_sync_linux_desktop_wm_class_updates_and_is_idempotent(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            desktop = Path(td) / "app.offlinetranslator.desktop"
            desktop.write_text(
                "[Desktop Entry]\nName=Perfect Offline Translator\nStartupWMClass=app.offlinetranslator.Desktop\n",
                encoding="utf-8",
            )
            changed = desktop_launcher._sync_linux_desktop_wm_class("/usr/bin/brave-browser", desktop_file=desktop)
            self.assertTrue(changed)
            self.assertIn("StartupWMClass=brave-127.0.0.1__-Default", desktop.read_text(encoding="utf-8"))
            # Second call with same browser does not rewrite
            changed_again = desktop_launcher._sync_linux_desktop_wm_class("/usr/bin/brave-browser", desktop_file=desktop)
            self.assertFalse(changed_again)

    def test_find_system_ollama_binary_finds_rootless_local_bin_on_linux(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            fake_home = Path(td)
            local_ollama = fake_home / ".local" / "bin" / "ollama"
            local_ollama.parent.mkdir(parents=True)
            local_ollama.write_text("#!/bin/sh\nexit 0\n", encoding="utf-8")
            local_ollama.chmod(local_ollama.stat().st_mode | stat.S_IXUSR)

            with (
                mock.patch.object(desktop_launcher.shutil, "which", return_value=None),
                mock.patch.object(desktop_launcher.platform, "system", return_value="Linux"),
                mock.patch.object(desktop_launcher.Path, "home", return_value=fake_home),
            ):
                found = desktop_launcher._find_system_ollama_binary()
                self.assertEqual(found, str(local_ollama))

    def test_linux_open_app_window_falls_through_when_first_browser_exits_nonzero(self) -> None:
        calls: list[list[str]] = []

        class FakeProc:
            def __init__(self, rc: int | None) -> None:
                self._rc = rc

            def poll(self) -> int | None:
                return self._rc

        def fake_popen(cmd: list[str], **_kwargs):
            calls.append(cmd)
            if "chromium" in cmd[0]:
                return FakeProc(127)
            return FakeProc(None)

        def fake_which(name: str) -> str | None:
            return {"chromium": "/usr/bin/chromium", "google-chrome": "/usr/bin/google-chrome"}.get(name)

        with (
            mock.patch.object(desktop_launcher.platform, "system", return_value="Linux"),
            mock.patch.object(desktop_launcher.shutil, "which", side_effect=fake_which),
            mock.patch.object(desktop_launcher.subprocess, "Popen", side_effect=fake_popen),
            mock.patch.object(desktop_launcher.time, "sleep", return_value=None),
            mock.patch.object(desktop_launcher, "_sync_linux_desktop_wm_class", return_value=True) as sync_mock,
        ):
            desktop_launcher._open_app_window("http://127.0.0.1:8765")

        self.assertEqual(len(calls), 2)
        self.assertEqual(calls[0][0], "/usr/bin/chromium")
        self.assertEqual(calls[1][0], "/usr/bin/google-chrome")
        sync_mock.assert_called_once_with("/usr/bin/google-chrome")

    def test_install_scripts_synced_rootless_ollama_and_ubuntu2204_ci(self) -> None:
        linux_sh = (ROOT / "linux" / "install.sh").read_text(encoding="utf-8")
        web_sh = (ROOT / "website" / "install.sh").read_text(encoding="utf-8")
        self.assertEqual(linux_sh, web_sh)
        self.assertIn("ollama-linux-${oarch}.tar.zst", linux_sh)
        self.assertIn("detect_startup_wm_class", linux_sh)
        self.assertIn("translategemma:4b", linux_sh)
        self.assertNotIn("translategemma:12b", linux_sh)
        if os.name != "nt":
            res = subprocess.run(["bash", "-n", str(ROOT / "linux" / "install.sh")], capture_output=True, text=True)
            self.assertEqual(res.returncode, 0, res.stderr)

        wf = (ROOT / ".github" / "workflows" / "release-desktop.yml").read_text(encoding="utf-8")
        self.assertIn("os: ubuntu-22.04", wf)


class TestRealtimeDesktopGuiAndExtensionFeatures(unittest.TestCase):
    def test_realtime_toggle_off_by_default_and_wired_in_desktop_ui(self) -> None:
        html = (ROOT / "static" / "index.html").read_text(encoding="utf-8")
        js = (ROOT / "static" / "app.js").read_text(encoding="utf-8")
        self.assertIn('id="realtime-translate-cb"', html)
        # Ensure checkbox is NOT checked by default
        m = re.search(r'<input[^>]*id="realtime-translate-cb"[^>]*>', html)
        self.assertIsNotNone(m)
        self.assertNotIn("checked", m.group(0))
        self.assertIn("scheduleRealtimeTranslate", js)
        self.assertIn("ll_realtime_translate", js)
        self.assertIn("save_history: !fromRealtime", js)
        self.assertIn("reqSeq !== state.translateSeq", js)

    def test_extension_full_page_translation_and_draggable_card_present(self) -> None:
        bg = (ROOT / "browser-extension" / "background.js").read_text(encoding="utf-8")
        cs = (ROOT / "browser-extension" / "content.js").read_text(encoding="utf-8")
        popup_html = (ROOT / "browser-extension" / "popup.html").read_text(encoding="utf-8")
        popup_js = (ROOT / "browser-extension" / "popup.js").read_text(encoding="utf-8")

        self.assertIn("pot-offline-translate-page", bg)
        self.assertIn("POT_PAGE_TRANSLATE_START", bg)
        self.assertIn("POT_PAGE_TRANSLATE_RESTORE", bg)
        self.assertIn("pointerdown", cs)
        self.assertIn("pointermove", cs)
        self.assertIn("clampCardPosition", cs)
        self.assertIn("startPageTranslation", cs)
        self.assertIn("restoreOriginalPage", cs)
        self.assertIn("PAGE_SKIP_TAGS", cs)
        self.assertIn('id="translate-page-btn"', popup_html)
        self.assertIn('id="restore-page-btn"', popup_html)
        self.assertIn('id="page-scope"', popup_html)
        self.assertIn("POT_PAGE_TRANSLATE_START", popup_js)

    def test_android_bound_aidl_service_manifest_and_docs(self) -> None:
        self.assertTrue((ROOT / "android/app/src/main/aidl/app/offlinetranslator/aidl/ITranslationService.aidl").is_file())
        self.assertTrue((ROOT / "android/app/src/main/aidl/app/offlinetranslator/aidl/ITranslationCallback.aidl").is_file())
        manifest = (ROOT / "android/app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
        self.assertIn("app.offlinetranslator.action.TRANSLATE_SERVICE", manifest)
        self.assertIn(".service.OfflineTranslationService", manifest)
        gradle = (ROOT / "android/app/build.gradle.kts").read_text(encoding="utf-8")
        self.assertIn("aidl = true", gradle)
        app_kt = (ROOT / "android/app/src/main/java/app/offlinetranslator/ui/OfflineTranslatorApp.kt").read_text(encoding="utf-8")
        self.assertNotIn("Perfect Offline Translator v1.4.0", app_kt)
        self.assertIn("info.versionName", app_kt)


if __name__ == "__main__":
    unittest.main()
