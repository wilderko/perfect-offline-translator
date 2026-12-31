"""Hy-MT 1.8B models from Hugging Face arrive with an Ollama template that drops the user's text."""

from __future__ import annotations

import json
import threading
import unittest
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

from offlinetranslator.ollama_client import OllamaClient, OllamaConnectionError

HYMT = "hf.co/tencent/Hy-MT3-1.8B-GGUF:Q4_K_M"
# Exactly what Hugging Face serves for tencent/Hy-MT3-1.8B-GGUF and tencent/Hy-MT2-1.8B-GGUF.
BROKEN = (
    "{{ if .System }}<｜hy_begin▁of▁sentence｜>{{ .System }}<｜hy_place▁holder▁no▁3｜>"
    "<｜hy_place▁holder▁no▁8｜>{{ end }}{{ if .Prompt }}<｜hy_place▁holder▁no▁8｜>{{ end }}"
    "onse }}<｜hy_place▁holder▁no▁2｜><｜hy_place▁holder▁no▁8｜>"
)
# Hy-MT3 7B uses other tokens and its converted template keeps the prompt.
WORKING_7B = "{{ if .Prompt }}<|startoftext|>{{ .Prompt }}<|extra_0|>{{ end }}{{ .Response }}<|eos|>"
WORKING_MESSAGES = "{{ range .Messages }}<｜hy_User｜>{{ .Content }}{{ end }}<｜hy_Assistant｜>"


class _FakeOllama(ThreadingHTTPServer):
    """Loopback stand-in for Ollama that remembers each model's template."""

    daemon_threads = True

    def __init__(self, templates: dict[str, str], pulled_template: str = BROKEN, create_status: int = 200):
        super().__init__(("127.0.0.1", 0), _Handler)
        self.templates = templates
        self.pulled_template = pulled_template
        self.create_status = create_status
        self.calls: list[tuple[str, dict]] = []

    def paths(self) -> list[str]:
        return [path for path, _ in self.calls]


class _Handler(BaseHTTPRequestHandler):
    server: _FakeOllama

    def log_message(self, *args) -> None:
        pass

    def _reply(self, obj: dict, status: int = 200) -> None:
        data = (json.dumps(obj) + "\n").encode()
        self.send_response(status)
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_GET(self) -> None:
        self._reply({"models": [{"name": name, "size": 2_000_000_000} for name in self.server.templates]})

    def do_POST(self) -> None:
        body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        self.server.calls.append((self.path, body))
        if self.path == "/api/show":
            template = self.server.templates.get(body["model"])
            self._reply({"template": template} if template is not None else {"error": "not found"}, 200 if template is not None else 404)
        elif self.path == "/api/create":
            if self.server.create_status == 200:
                self.server.templates[body["model"]] = body["template"]
            self._reply({"status": "success"}, self.server.create_status)
        elif self.path == "/api/pull":
            self.server.templates[body["name"]] = self.server.pulled_template
            self._reply({"status": "success"})
        elif self.path == "/api/chat":
            self._reply({"message": {"content": "ok"}, "done": True})


class TestHyMtTemplateRepair(unittest.TestCase):
    def _start(self, *args, **kwargs) -> tuple[_FakeOllama, OllamaClient]:
        server = _FakeOllama(*args, **kwargs)
        threading.Thread(target=server.serve_forever, daemon=True).start()
        self.addCleanup(server.server_close)
        self.addCleanup(server.shutdown)
        return server, OllamaClient(base_url=f"http://127.0.0.1:{server.server_address[1]}")

    def _chat(self, client: OllamaClient, model: str) -> str:
        return client.chat(model, [{"role": "user", "content": "Ahoj"}])[0]

    def test_download_is_repaired(self):
        server, client = self._start({})
        list(client.pull_model_stream(HYMT))
        self.assertIn("{{ .Prompt }}", server.templates[HYMT])

    def test_existing_model_is_repaired_once_before_translating(self):
        server, client = self._start({HYMT: BROKEN})
        self.assertEqual(self._chat(client, HYMT), "ok")
        self.assertEqual(self._chat(client, HYMT), "ok")
        self.assertEqual(server.paths(), ["/api/show", "/api/create", "/api/chat", "/api/show", "/api/chat"])
        create = dict(server.calls)["/api/create"]
        self.assertEqual((create["model"], create["from"]), (HYMT, HYMT))
        self.assertIn("<｜hy_place▁holder▁no▁2｜>", create["parameters"]["stop"])

    def test_working_templates_are_left_alone(self):
        for template in (WORKING_7B, WORKING_MESSAGES, "{{- range $i, $m := .Messages }}<｜hy_User｜>{{- $m.Content }}{{ end }}"):
            with self.subTest(template=template):
                server, client = self._start({HYMT: template})
                self._chat(client, HYMT)
                self.assertNotIn("/api/create", server.paths())

    def test_other_models_are_not_inspected(self):
        server, client = self._start({"translategemma:4b": BROKEN})
        self._chat(client, "translategemma:4b")
        self.assertEqual(server.paths(), ["/api/chat"])

    def test_failed_repair_is_reported_instead_of_nonsense(self):
        server, client = self._start({HYMT: BROKEN}, create_status=500)
        with self.assertRaises(OllamaConnectionError):
            self._chat(client, HYMT)
        self.assertNotIn("/api/chat", server.paths())


if __name__ == "__main__":
    unittest.main()
