"""Validation tests for the Firefox & Chrome MV3 highlight-to-translate browser extension."""

from __future__ import annotations

import json
import re
import shutil
import subprocess
import unittest
import zipfile
from pathlib import Path

from offlinetranslator import __version__
from offlinetranslator.config import LANGUAGES
from scripts import build_desktop_packages

ROOT = Path(__file__).resolve().parent.parent
EXT_DIR = ROOT / "browser-extension"


class BrowserExtensionTests(unittest.TestCase):
    def test_manifest_mv3_security_and_cross_browser_fields(self) -> None:
        manifest = json.loads((EXT_DIR / "manifest.json").read_text(encoding="utf-8"))
        self.assertEqual(manifest["manifest_version"], 3)
        self.assertEqual(manifest["version"], __version__)
        # Chrome Web Store hard limits: name <= 75 chars, description <= 132 chars
        self.assertLessEqual(len(manifest["name"]), 75)
        self.assertLessEqual(len(manifest["description"]), 132)
        # Strict loopback-only host permissions — zero external cloud hosts
        self.assertEqual(
            set(manifest["host_permissions"]),
            {"http://127.0.0.1/*", "http://localhost/*"},
        )
        # Supports both Chrome service_worker and Firefox event-page scripts
        self.assertEqual(manifest["background"]["service_worker"], "background.js")
        self.assertEqual(manifest["background"]["scripts"], ["background.js"])
        # Firefox gecko settings & zero data collection declaration (AMO strict_min_version >= 140)
        gecko = manifest["browser_specific_settings"]["gecko"]
        self.assertEqual(gecko["id"], "offline-translator@offlinetranslator.app")
        self.assertEqual(gecko["strict_min_version"], "140.0")
        self.assertEqual(gecko["data_collection_permissions"]["required"], ["none"])
        self.assertEqual(manifest["browser_specific_settings"]["gecko_android"]["strict_min_version"], "142.0")
        # All icon files referenced exist on disk
        for icon_path in manifest["icons"].values():
            self.assertTrue((EXT_DIR / icon_path).is_file(), f"Missing icon: {icon_path}")
        # Content scripts exclude our own local translator UI and avoid unnecessary file:// access
        cs = manifest["content_scripts"][0]
        self.assertIn("languages.js", cs["js"])
        self.assertIn("content.js", cs["js"])
        self.assertEqual(cs["matches"], ["http://*/*", "https://*/*"])
        self.assertIn("http://127.0.0.1:8765/*", cs["exclude_matches"])

    def test_cors_and_private_network_access_headers(self) -> None:
        import tempfile
        from offlinetranslator.server import create_app
        from offlinetranslator.storage import LocalStorage

        with tempfile.TemporaryDirectory() as tmp:
            app = create_app(storage=LocalStorage(Path(tmp) / "pna.db"))
            client = app.test_client()
            for origin in ("chrome-extension://abcdefghijklmnop", "moz-extension://1234-5678"):
                resp = client.options(
                    "/api/translate",
                    headers={
                        "Origin": origin,
                        "Access-Control-Request-Method": "POST",
                        "Access-Control-Request-Private-Network": "true",
                    },
                )
                self.assertEqual(resp.headers.get("Access-Control-Allow-Origin"), origin)
                self.assertEqual(resp.headers.get("Access-Control-Allow-Private-Network"), "true")

            evil = client.options(
                "/api/translate",
                headers={
                    "Origin": "https://evil.example.com",
                    "Access-Control-Request-Method": "POST",
                    "Access-Control-Request-Private-Network": "true",
                },
            )
            self.assertIsNone(evil.headers.get("Access-Control-Allow-Origin"))
            self.assertIsNone(evil.headers.get("Access-Control-Allow-Private-Network"))

    def test_all_55_languages_present_in_extension_catalog(self) -> None:
        src = (EXT_DIR / "languages.js").read_text(encoding="utf-8")
        codes = set(re.findall(r'\["([a-z]{2,3}(?:-[A-Za-z]{2})?)",\s*"', src))
        expected = {lang.code for lang in LANGUAGES}
        self.assertEqual(codes, expected)

    def test_js_syntax_and_no_firefox_callback_bugs(self) -> None:
        js_files = ["languages.js", "background.js", "content.js", "popup.js"]
        node = shutil.which("node")
        for name in js_files:
            path = EXT_DIR / name
            self.assertTrue(path.is_file(), f"Missing {name}")
            if node:
                res = subprocess.run([node, "--check", str(path)], capture_output=True, text=True)
                self.assertEqual(res.returncode, 0, f"JS syntax error in {name}: {res.stderr}")
            text = path.read_text(encoding="utf-8")
            # Ensure we never pass callbacks to `browser.*` APIs (breaks Firefox Promise API)
            self.assertNotIn("api.storage.local.get(", text)
            self.assertNotIn("api.runtime.sendMessage(", text)

    def test_chrome_zip_and_firefox_xpi_packaging(self) -> None:
        chrome_zip = build_desktop_packages.build_chrome_extension()
        firefox_xpi = build_desktop_packages.build_firefox_extension()
        self.assertTrue(chrome_zip.is_file())
        self.assertTrue(firefox_xpi.is_file())

        with zipfile.ZipFile(chrome_zip) as zf:
            cm = json.loads(zf.read("manifest.json").decode("utf-8"))
            self.assertEqual(cm["version"], __version__)
            self.assertNotIn("browser_specific_settings", cm)
            self.assertNotIn("content_scripts", cm)
            self.assertNotIn("scripts", cm["background"])
            self.assertEqual(cm["background"]["service_worker"], "background.js")
            self.assertEqual(
                set(cm["permissions"]),
                {"activeTab", "scripting", "contextMenus", "storage"},
            )
            self.assertEqual(
                set(cm["host_permissions"]),
                {"http://127.0.0.1/*", "http://localhost/*"},
            )
            self.assertIn("translate-selection", cm["commands"])
            # Zero broad host wildcards anywhere in Chrome Web Store manifest
            cm_str = json.dumps(cm)
            self.assertNotIn("http://*/*", cm_str)
            self.assertNotIn("https://*/*", cm_str)
            self.assertNotIn("<all_urls>", cm_str)
            self.assertIn("icons/icon-128.png", zf.namelist())

        with zipfile.ZipFile(firefox_xpi) as zf:
            fm = json.loads(zf.read("manifest.json").decode("utf-8"))
            self.assertEqual(fm["version"], __version__)
            self.assertIn("browser_specific_settings", fm)
            self.assertNotIn("service_worker", fm["background"])
            self.assertEqual(fm["background"]["scripts"], ["background.js"])
            self.assertIn("icons/icon-128.png", zf.namelist())

    def test_firefox_mv3_event_page_keepalive_during_delayed_translation(self) -> None:
        """Regression test for Issue #9: background event page must stay alive across
        delayed local SSE / one-shot translations when toolbar popup is closed, and
        stop keepalive timers cleanly once work completes (zero idle drain)."""
        node = shutil.which("node")
        if not node:
            self.skipTest("node is required for JS lifecycle simulation")

        harness = r"""
const fs = require("fs");
const vm = require("vm");
const assert = require("assert");

const bgSrc = fs.readFileSync(process.argv[1], "utf8");
const csSrc = fs.readFileSync(process.argv[2], "utf8");

// Ensure content.js sends client-side keepalive messages and cleans them up
assert(csSrc.includes('type: "keepalive"'), "content.js must send incoming keepalive heartbeats on stream port");
assert(csSrc.includes("startPortStream"), "content.js must support transparent reconnect on transient wake-up disconnect");

// Compress KEEPALIVE_INTERVAL_MS from 5000ms to 30ms for fast deterministic simulation
const fastBgSrc = bgSrc.replace("const KEEPALIVE_INTERVAL_MS = 5000;", "const KEEPALIVE_INTERVAL_MS = 30;");

let onConnectCb = null;
let onMessageCb = null;
let platformInfoCalls = 0;
let idleTimer = null;
let bgUnloaded = false;
const IDLE_TIMEOUT_MS = 90; // 3x keepalive interval; delayed response is 220ms (> 2x idle timeout)
const activeIntervals = new Set();
let abortedFetches = 0;

function resetIdle() {
  if (bgUnloaded) throw new Error("Background event page already unloaded!");
  if (idleTimer) clearTimeout(idleTimer);
  idleTimer = setTimeout(() => {
    bgUnloaded = true;
  }, IDLE_TIMEOUT_MS);
}

const sandbox = {
  console,
  URL,
  URLSearchParams,
  TextDecoder,
  TextEncoder,
  AbortController,
  Uint8Array,
  btoa: (s) => Buffer.from(s, "binary").toString("base64"),
  setTimeout,
  clearTimeout,
  setInterval: (fn, ms) => {
    const id = setInterval(fn, ms);
    activeIntervals.add(id);
    return id;
  },
  clearInterval: (id) => {
    activeIntervals.delete(id);
    clearInterval(id);
  },
  browser: {
    runtime: {
      id: "offline-translator@offlinetranslator.app",
      onInstalled: { addListener: () => {} },
      onStartup: { addListener: () => {} },
      onMessage: { addListener: (cb) => { onMessageCb = cb; } },
      onConnect: { addListener: (cb) => { onConnectCb = cb; } },
      getPlatformInfo: () => {
        platformInfoCalls += 1;
        resetIdle();
        return Promise.resolve({ os: "linux", arch: "x86-64" });
      },
    },
    storage: {
      local: {
        get: (defaults) => Promise.resolve({ ...defaults }),
        set: () => Promise.resolve(),
      },
    },
    contextMenus: {
      removeAll: () => Promise.resolve(),
      create: () => {},
      onClicked: { addListener: () => {} },
    },
    commands: { onCommand: { addListener: () => {} } },
    tabs: {
      sendMessage: () => Promise.resolve(),
      create: () => Promise.resolve(),
      query: () => Promise.resolve([]),
    },
  },
  fetch: async (url, opts) => {
    const u = String(url);
    if (opts && opts.signal) {
      opts.signal.addEventListener("abort", () => { abortedFetches += 1; });
    }
    if (u.endsWith("/api/bootstrap")) {
      return {
        ok: true,
        status: 200,
        json: async () => ({ app: "Perfect Offline Translator", version: "1.5.7", default_model: "translategemma:4b" }),
      };
    }
    if (u.endsWith("/api/detect")) {
      return { ok: true, status: 200, json: async () => ({ code: "en", confidence: 0.99 }) };
    }
    if (u.endsWith("/api/translate/stream")) {
      // Deliberately delay longer than IDLE_TIMEOUT_MS before sending tokens
      await new Promise((r) => setTimeout(r, 220));
      if (opts && opts.signal && opts.signal.aborted) {
        const e = new Error("Aborted");
        e.name = "AbortError";
        throw e;
      }
      const enc = new TextEncoder();
      const chunks = [
        enc.encode('data: {"type":"meta","source_lang":"en","model":"translategemma:4b"}\n\n'),
        enc.encode('data: {"type":"token","text":"Ahoj "}\n\n'),
        enc.encode('data: {"type":"token","text":"svet!"}\n\n'),
        enc.encode('data: {"type":"done","result":{"translated_text":"Ahoj svet!","source_lang":"en","target_lang":"sk"}}\n\n'),
      ];
      let idx = 0;
      return {
        ok: true,
        status: 200,
        body: {
          getReader: () => ({
            read: async () => {
              if (idx < chunks.length) {
                await new Promise((r) => setTimeout(r, 25));
                return { value: chunks[idx++], done: false };
              }
              return { value: undefined, done: true };
            },
          }),
        },
      };
    }
    if (u.endsWith("/api/translate")) {
      await new Promise((r) => setTimeout(r, 220));
      return {
        ok: true,
        status: 200,
        json: async () => ({ translated_text: "One-shot ok", source_lang: "en", target_lang: "sk" }),
      };
    }
    throw new Error("Unexpected URL: " + u);
  },
};

vm.runInNewContext(fastBgSrc, sandbox);
assert(typeof onConnectCb === "function", "runtime.onConnect must be registered synchronously at top level");
assert(typeof onMessageCb === "function", "runtime.onMessage must be registered synchronously at top level");

(async () => {
  // 1) Delayed streaming translation over runtime.Port with popup closed
  resetIdle();
  const posted = [];
  let portMsgCb = null;
  let portDiscCb = null;
  const fakePort = {
    name: "pot-translate-stream",
    sender: { id: "offline-translator@offlinetranslator.app" },
    onMessage: { addListener: (cb) => { portMsgCb = cb; } },
    onDisconnect: { addListener: (cb) => { portDiscCb = cb; } },
    postMessage: (p) => { posted.push(p); }, // Outgoing postMessage intentionally does NOT resetIdle (matches Firefox!)
    disconnect: () => {},
  };
  onConnectCb(fakePort);
  const streamDone = portMsgCb({ text: "Hello world", targetLang: "sk", explicitTarget: false, model: "" });
  // Simulate content script sending an incoming keepalive mid-flight (must NOT abort fetch!)
  await new Promise((r) => setTimeout(r, 50));
  await portMsgCb({ type: "keepalive" });
  await streamDone;

  assert.strictEqual(bgUnloaded, false, "Background event page unloaded during delayed stream!");
  assert.strictEqual(abortedFetches, 0, "Keepalive message must NOT abort active translation fetch!");
  assert(platformInfoCalls >= 4, "Expected periodic runtime.getPlatformInfo keepalive calls, got " + platformInfoCalls);
  const doneEv = posted.find((e) => e && e.type === "done");
  assert(doneEv && doneEv.result.translated_text === "Ahoj svet!", "Missing final translation event");
  assert.strictEqual(activeIntervals.size, 0, "Keepalive intervals leaked after stream finished!");

  // 2) Delayed one-shot POT_TRANSLATE message also keeps event page alive
  const beforeCalls = platformInfoCalls;
  const oneShot = await onMessageCb(
    { type: "POT_TRANSLATE", text: "Hello world", targetLang: "sk", explicitTarget: false },
    { id: "offline-translator@offlinetranslator.app" }
  );
  assert.strictEqual(bgUnloaded, false, "Background event page unloaded during delayed POT_TRANSLATE!");
  assert(oneShot && oneShot.ok && oneShot.data.translated_text === "One-shot ok", "One-shot POT_TRANSLATE failed");
  assert(platformInfoCalls > beforeCalls + 2, "POT_TRANSLATE must refresh background lifecycle during delay");
  assert.strictEqual(activeIntervals.size, 0, "Keepalive intervals leaked after POT_TRANSLATE finished!");

  // 3) Once idle with no active work, event page IS allowed to unload cleanly
  await new Promise((r) => setTimeout(r, IDLE_TIMEOUT_MS + 40));
  assert.strictEqual(bgUnloaded, true, "Event page must unload cleanly when idle (zero battery/RAM drain)");
  if (idleTimer) clearTimeout(idleTimer);
  console.log("LIFECYCLE_OK", { platformInfoCalls, postedCount: posted.length });
})().catch((err) => {
  if (idleTimer) clearTimeout(idleTimer);
  console.error(err);
  process.exit(1);
});
"""
        res = subprocess.run(
            [node, "-e", harness, str(EXT_DIR / "background.js"), str(EXT_DIR / "content.js")],
            capture_output=True,
            text=True,
            timeout=15,
        )
        self.assertEqual(res.returncode, 0, f"Lifecycle test failed:\nSTDOUT: {res.stdout}\nSTDERR: {res.stderr}")
        self.assertIn("LIFECYCLE_OK", res.stdout)

    def test_default_desktop_model_prefers_4b_and_keeps_12b_available(self) -> None:
        from offlinetranslator.config import RECOMMENDED_OFFLINE_MODELS
        from offlinetranslator.ollama_client import ModelInfo, OllamaClient

        rec_names = [m.name for m in RECOMMENDED_OFFLINE_MODELS]
        self.assertEqual(rec_names[0], "translategemma:4b")
        self.assertIn("translategemma:12b", rec_names)

        client = OllamaClient()
        m12 = ModelInfo("translategemma:12b", 8_100_000_000, "12B", "Q4_K_M", "gemma3", ("completion",), False, False, True, False)
        m4 = ModelInfo("translategemma:4b", 3_300_000_000, "4B", "Q4_K_M", "gemma3", ("completion",), False, False, True, False)
        client.list_models = lambda: [m12, m4]  # type: ignore[method-assign]
        self.assertEqual(client.pick_default_model(), "translategemma:4b")
        client.list_models = lambda: [m12]  # type: ignore[method-assign]
        self.assertEqual(client.pick_default_model(), "translategemma:12b")

    def test_shared_port_pool_avoids_random_port_when_primary_occupied(self) -> None:
        import socket
        from offlinetranslator.desktop_launcher import SHARED_PORT_POOL, _find_free_port

        self.assertEqual(SHARED_PORT_POOL[:5], (8765, 8766, 8767, 8768, 8769))
        # Occupy a temporary high port and verify _find_free_port picks from SHARED_PORT_POOL next
        with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as blocker:
            blocker.bind(("127.0.0.1", 0))
            blocker.listen(1)
            busy_port = blocker.getsockname()[1]
            chosen = _find_free_port(busy_port)
            self.assertNotEqual(chosen, busy_port)
            self.assertIn(chosen, SHARED_PORT_POOL)


if __name__ == "__main__":
    unittest.main()
