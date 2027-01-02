"""Unit & integration tests for TranslationEngine, offline guardrails, documents, and Flask API."""

import io
import json
import tempfile
import unittest
from pathlib import Path
from typing import Any, Generator

from docx import Document

from offlinetranslator.documents import translate_document
from offlinetranslator.engine import (
    TranslationEngine,
    TranslationRequest,
    protect_inline_tokens,
    restore_inline_tokens,
)
from offlinetranslator import config
from offlinetranslator.ollama_client import (
    ModelInfo,
    OfflineViolationError,
    OllamaClient,
    OllamaConnectionError,
    _filter_think_stream,
    is_cloud_model_entry,
)
import offlinetranslator.openai_client as openai_client_mod
from offlinetranslator.openai_client import OpenAIClient, _normalize_openai_base_url
from offlinetranslator.server import create_app
from offlinetranslator.storage import LocalStorage


class FakeOfflineOllama(OllamaClient):
    """Deterministic local fake for fast offline unit/API tests."""

    def __init__(self) -> None:
        super().__init__(base_url="http://127.0.0.1:11434")
        self.calls: list[dict[str, Any]] = []

    def health(self) -> dict[str, Any]:
        return {"online": True, "version": "0.32.13-test", "host": self.base_url}

    def list_models(self) -> list[ModelInfo]:
        return [
            ModelInfo(
                name="kimi-k3:cloud",
                size_bytes=300,
                parameter_size="2.81T",
                quantization="MXFP4",
                family="",
                capabilities=("completion",),
                is_cloud=True,
                is_embedding_only=False,
                is_translation_specialized=False,
                supports_thinking=True,
                remote_host="https://ollama.com",
            ),
            ModelInfo(
                name="translategemma:4b",
                size_bytes=3_300_000_000,
                parameter_size="4B",
                quantization="Q4_K_M",
                family="gemma3",
                capabilities=("completion",),
                is_cloud=False,
                is_embedding_only=False,
                is_translation_specialized=True,
                supports_thinking=False,
            ),
            ModelInfo(
                name="huihui_ai/Qwen4-abliterated",
                size_bytes=23_000_000_000,
                parameter_size="35B-A3B",
                quantization="Q4_K_M",
                family="qwen4",
                capabilities=("completion", "thinking"),
                is_cloud=False,
                is_embedding_only=False,
                is_translation_specialized=False,
                supports_thinking=True,
            ),
        ]

    def chat_stream(
        self,
        model: str,
        messages: list[dict[str, str]],
        *,
        temperature: float = 0.2,
        disable_thinking: bool = True,
        num_predict: int | None = None,
    ) -> Generator[dict[str, Any], None, None]:
        self.assert_offline_model(model)
        self.calls.append({"model": model, "messages": messages, "disable_thinking": disable_thinking})
        user_msg = messages[-1]["content"]
        if "alternatives" in messages[0]["content"]:
            payload = json.dumps(
                {
                    "alternatives": [
                        {"style": "Prirodzený", "translation": "Zlom väz!"},
                        {"style": "Neutrálny", "translation": "Veľa šťastia!"},
                    ],
                    "nuances": [
                        {"source_phrase": "Break a leg", "explanation": "Anglický idióm znamenajúci veľa šťastia."}
                    ],
                },
                ensure_ascii=False,
            )
            yield {"type": "token", "text": payload}
            yield {"type": "done", "eval_count": 40, "tokens_per_sec": 25.0, "duration_ms": 150}
            return

        # Extract the text after the last double newline
        body = user_msg.split("\n\n")[-1].strip()
        out = f"[TR:{body}]"
        yield {"type": "token", "text": out[: len(out) // 2]}
        yield {"type": "token", "text": out[len(out) // 2 :]}
        yield {"type": "done", "eval_count": 12, "tokens_per_sec": 20.0, "duration_ms": 120}


class TestEngineAndApi(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.store = LocalStorage(Path(self.tmp.name) / "test.db")
        self.fake = FakeOfflineOllama()
        self.engine = TranslationEngine(ollama=self.fake, storage=self.store)
        self.app = create_app(engine=self.engine, storage=self.store, ollama=self.fake)
        self.client = self.app.test_client()

    def tearDown(self):
        self.tmp.cleanup()

    def test_offline_guardrails_block_remote_host_and_cloud_model(self):
        with self.assertRaises(OfflineViolationError):
            OllamaClient(base_url="https://example.com:11434")

        self.assertTrue(is_cloud_model_entry({"name": "kimi-k3:cloud", "remote_host": "https://ollama.com", "size": 300}))
        with self.assertRaises(OfflineViolationError):
            self.engine.translate(
                TranslationRequest(text="Hello", target_lang="sk", model="kimi-k3:cloud")
            )

    def test_think_tag_stream_filter(self):
        tokens = ["<thi", "nk>secret chain", " of thought</thi", "nk>Ahoj svet"]
        in_think = False
        pending = ""
        out = []
        for tok in tokens:
            clean, in_think, pending = _filter_think_stream(tok, in_think, pending)
            out.append(clean)
        if pending and not in_think:
            out.append(pending)
        self.assertEqual("".join(out), "Ahoj svet")

    def test_inline_placeholder_protection(self):
        src = "Visit https://example.com/docs and run `git status` for {user_name}."
        protected, mapping = protect_inline_tokens(src)
        self.assertNotIn("https://example.com/docs", protected)
        self.assertNotIn("`git status`", protected)
        self.assertIn("[[LL_TOKEN_0]]", protected)
        # Even if model inserts spaces inside brackets, restoration succeeds
        noisy = protected.replace("[[LL_TOKEN_0]]", "[[ LL_TOKEN_0 ]]")
        restored = restore_inline_tokens(noisy, mapping)
        self.assertEqual(restored, src)

    def test_engine_translation_cache_and_glossary(self):
        self.store.upsert_glossary("en", "sk", "deployment", "nasadenie")
        req = TranslationRequest(
            text="Check the deployment at https://local.test now.",
            source_lang="en",
            target_lang="sk",
            model="huihui_ai/Qwen4-abliterated",
            tone="technical",
            context_note="DevOps manual",
        )
        res1 = self.engine.translate(req)
        self.assertFalse(res1.from_cache)
        self.assertIn("https://local.test", res1.translated_text)
        self.assertEqual(res1.applied_glossary, {"deployment": "nasadenie"})
        self.assertEqual(len(self.fake.calls), 1)
        # Verify prompt contains glossary & context
        sys_prompt = self.fake.calls[0]["messages"][0]["content"]
        self.assertIn("deployment => nasadenie", sys_prompt)
        self.assertIn("DevOps manual", sys_prompt)

        # Second identical call hits instant local Translation Memory
        res2 = self.engine.translate(req)
        self.assertTrue(res2.from_cache)
        self.assertEqual(res2.translated_text, res1.translated_text)
        self.assertEqual(len(self.fake.calls), 1)

    def test_docx_and_srt_document_translation(self):
        # Create an in-memory .docx with paragraph + table
        doc = Document()
        doc.add_paragraph("Hello world from offline translator.")
        tbl = doc.add_table(rows=1, cols=1)
        tbl.cell(0, 0).text = "Table cell text."
        buf = io.BytesIO()
        doc.save(buf)

        res = translate_document(
            self.engine,
            filename="sample.docx",
            content=buf.getvalue(),
            source_lang="en",
            target_lang="sk",
            model="huihui_ai/Qwen4-abliterated",
        )
        self.assertEqual(res.output_filename, "sample_sk.docx")
        self.assertEqual(res.units_translated, 2)
        out_doc = Document(io.BytesIO(res.output_bytes))
        self.assertIn("[TR:Hello world from offline translator.]", out_doc.paragraphs[0].text)
        self.assertIn("[TR:Table cell text.]", out_doc.tables[0].cell(0, 0).text)

        # ODT (OpenDocument Text) preserves uncompressed mimetype and translates headings/paragraphs
        import zipfile
        odt_buf = io.BytesIO()
        odt_content = (
            '<?xml version="1.0" encoding="UTF-8"?>'
            '<office:document-content '
            'xmlns:office="urn:oasis:names:tc:opendocument:xmlns:office:1.0" '
            'xmlns:text="urn:oasis:names:tc:opendocument:xmlns:text:1.0">'
            '<office:body><office:text>'
            '<text:h text:outline-level="1">Contract Title</text:h>'
            '<text:p>This is an OpenDocument paragraph.</text:p>'
            '</office:text></office:body></office:document-content>'
        )
        with zipfile.ZipFile(odt_buf, "w") as zf:
            zf.writestr("mimetype", "application/vnd.oasis.opendocument.text", compress_type=zipfile.ZIP_STORED)
            zf.writestr("content.xml", odt_content.encode("utf-8"), compress_type=zipfile.ZIP_DEFLATED)

        odt_res = translate_document(
            self.engine,
            filename="zmluva.odt",
            content=odt_buf.getvalue(),
            source_lang="en",
            target_lang="sk",
            model="huihui_ai/Qwen4-abliterated",
        )
        self.assertEqual(odt_res.output_filename, "zmluva_sk.odt")
        self.assertEqual(odt_res.units_translated, 2)
        with zipfile.ZipFile(io.BytesIO(odt_res.output_bytes), "r") as zout:
            self.assertEqual(zout.infolist()[0].filename, "mimetype")
            self.assertEqual(zout.infolist()[0].compress_type, zipfile.ZIP_STORED)
            out_xml = zout.read("content.xml").decode("utf-8")
            self.assertIn("[TR:Contract Title]", out_xml)
            self.assertIn("[TR:This is an OpenDocument paragraph.]", out_xml)

        # SRT preserves timestamps verbatim
        srt = "1\n00:00:01,000 --> 00:00:03,000\nBreak a leg!\n\n2\n00:00:04,000 --> 00:00:06,500\nThank you!\n"
        srt_res = translate_document(
            self.engine,
            filename="movie.srt",
            content=srt.encode("utf-8"),
            source_lang="en",
            target_lang="sk",
            model="huihui_ai/Qwen4-abliterated",
        )
        srt_out = srt_res.output_bytes.decode("utf-8")
        self.assertIn("00:00:01,000 --> 00:00:03,000", srt_out)
        self.assertIn("00:00:04,000 --> 00:00:06,500", srt_out)
        self.assertIn("[TR:Break a leg!]", srt_out)

    def test_flask_api_endpoints(self):
        r = self.client.get("/api/bootstrap")
        self.assertEqual(r.status_code, 200)
        data = r.get_json()
        self.assertTrue(data["offline_enforced"])
        self.assertEqual(data["default_model"], "translategemma:4b")

        # Streaming SSE endpoint
        sr = self.client.post(
            "/api/translate/stream",
            json={"text": "Hello offline world", "source_lang": "auto", "target_lang": "sk"},
        )
        self.assertEqual(sr.status_code, 200)
        body = sr.get_data(as_text=True)
        self.assertIn('"type": "meta"', body)
        self.assertIn('"type": "done"', body)

        # Cloud model rejected with 403
        cr = self.client.post(
            "/api/translate",
            json={"text": "Secret", "target_lang": "sk", "model": "kimi-k3:cloud"},
        )
        self.assertEqual(cr.status_code, 403)

        # Alternatives endpoint
        ar = self.client.post(
            "/api/alternatives",
            json={
                "source_text": "Break a leg!",
                "primary_translation": "Veľa šťastia!",
                "source_lang": "en",
                "target_lang": "sk",
            },
        )
        self.assertEqual(ar.status_code, 200)
        adata = ar.get_json()
        self.assertEqual(len(adata["alternatives"]), 2)
        self.assertEqual(len(adata["nuances"]), 1)

    def test_document_preview_not_cropped_and_english_defaults(self):
        # 1. Default seeded context presets must be English (no hardcoded Slovak)
        presets = self.store.list_presets()
        names = [p["name"] for p in presets]
        self.assertIn("IT / Docs", names)
        self.assertIn("Business Email (Formal)", names)
        for p in presets:
            self.assertNotIn("vykanie", p["name"].lower())
            self.assertNotIn("dokumentácia", p["name"].lower())

        # 2. Translating a long .txt document (>6,000 chars) must keep the COMPLETE text in preview_text
        #    and emit English progress strings (zero Slovak leakage).
        long_line = " ".join(f"Sentence_{i}_offline_context" for i in range(1, 320))
        self.assertGreater(len(long_line), 6000)
        progress_msgs: list[str] = []
        res = translate_document(
            self.engine,
            filename="long_report.txt",
            content=long_line.encode("utf-8"),
            source_lang="en",
            target_lang="de",
            model="huihui_ai/Qwen4-abliterated",
            progress_cb=lambda _c, _t, m: progress_msgs.append(m),
        )
        full_out = res.output_bytes.decode("utf-8")
        self.assertFalse(res.preview_truncated)
        self.assertEqual(res.preview_text, full_out)
        self.assertEqual(res.total_chars, len(full_out))
        self.assertGreater(len(res.preview_text), 6000)
        self.assertIn("Translating text document...", progress_msgs)
        self.assertIn("Done", progress_msgs)
        self.assertFalse(any("Prekladám" in m or "Hotovo" in m for m in progress_msgs))

        # 3. Translating a multi-paragraph .docx (>6,000 chars) must also keep complete preview & English progress
        doc = Document()
        for i in range(1, 95):
            doc.add_paragraph(f"Paragraph {i}: The quick brown fox jumps over the lazy dog completely offline.")
        buf = io.BytesIO()
        doc.save(buf)
        docx_msgs: list[str] = []
        dres = translate_document(
            self.engine,
            filename="big.docx",
            content=buf.getvalue(),
            source_lang="en",
            target_lang="de",
            model="huihui_ai/Qwen4-abliterated",
            progress_cb=lambda _c, _t, m: docx_msgs.append(m),
        )
        self.assertFalse(dres.preview_truncated)
        self.assertGreater(len(dres.preview_text), 6000)
        self.assertIn("Paragraph 1/94", docx_msgs)
        self.assertIn("Done", docx_msgs)
        self.assertFalse(any("Odsek" in m or "Hotovo" in m for m in docx_msgs))

    def test_scanned_pdf_exposes_recognized_text_and_aligned_pairs(self):
        # Two image-only pages: the OCR output must be returned next to the translation.
        from unittest import mock

        from pypdf import PdfWriter

        writer = PdfWriter()
        writer.add_blank_page(width=200, height=200)
        writer.add_blank_page(width=200, height=200)
        buf = io.BytesIO()
        writer.write(buf)
        recognized = {1: "First scanned page with enough text.", 2: "Second scanned page with enough text."}

        with mock.patch(
            "offlinetranslator.documents.ocr_pdf_page",
            side_effect=lambda _content, page_no, _page, lang_hint="auto": recognized[page_no],
        ):
            res = translate_document(
                self.engine,
                filename="scan.pdf",
                content=buf.getvalue(),
                source_lang="en",
                target_lang="sk",
                model="huihui_ai/Qwen4-abliterated",
            )

        self.assertTrue(res.source_ocr_used)
        self.assertFalse(res.source_preview_truncated)
        self.assertIn(recognized[1], res.source_preview_text)
        self.assertIn(recognized[2], res.source_preview_text)
        self.assertNotIn("[TR:", res.source_preview_text)
        self.assertEqual(res.source_total_chars, len(res.source_preview_text))
        self.assertEqual(len(res.preview_pairs), 2)
        self.assertFalse(res.preview_pairs_truncated)
        for page_no, (src, tgt) in enumerate(res.preview_pairs, start=1):
            self.assertEqual(src, f"## Page {page_no}\n\n{recognized[page_no]}")
            self.assertIn(f"## Page {page_no}", tgt)
            self.assertIn(f"[TR:{recognized[page_no]}]", tgt)
        # The translation itself is unchanged by the new fields.
        self.assertEqual(res.preview_text, res.output_bytes.decode("utf-8"))

    def test_document_source_preview_for_text_formats_and_api(self):
        doc = Document()
        doc.add_paragraph("Hello world from offline translator.")
        doc.add_paragraph("Second paragraph.")
        buf = io.BytesIO()
        doc.save(buf)
        res = translate_document(
            self.engine,
            filename="sample.docx",
            content=buf.getvalue(),
            source_lang="en",
            target_lang="sk",
            model="huihui_ai/Qwen4-abliterated",
        )
        self.assertFalse(res.source_ocr_used)
        self.assertEqual(res.source_preview_text, "Hello world from offline translator.\n\nSecond paragraph.")
        self.assertEqual([src for src, _ in res.preview_pairs], ["Hello world from offline translator.", "Second paragraph."])
        self.assertIn("[TR:Second paragraph.]", res.preview_pairs[1][1])

        srt = "1\n00:00:01,000 --> 00:00:03,000\nBreak a leg!\n\n2\n00:00:04,000 --> 00:00:06,500\nThank you!\n"
        srt_res = translate_document(
            self.engine,
            filename="movie.srt",
            content=srt.encode("utf-8"),
            source_lang="en",
            target_lang="sk",
            model="huihui_ai/Qwen4-abliterated",
        )
        self.assertEqual(srt_res.source_preview_text, srt)
        self.assertEqual(len(srt_res.preview_pairs), 2)
        self.assertEqual(srt_res.preview_pairs[0][0], "1\n00:00:01,000 --> 00:00:03,000\nBreak a leg!")

        # The job status endpoint hands the same fields to the web UI.
        import time

        client = self.client
        up = client.post(
            "/api/documents/translate",
            data={
                "file": (io.BytesIO(b"Plain text to translate."), "note.txt"),
                "source_lang": "en",
                "target_lang": "sk",
                "model": "huihui_ai/Qwen4-abliterated",
            },
            content_type="multipart/form-data",
        )
        self.assertEqual(up.status_code, 202)
        job_id = up.get_json()["job_id"]
        job = {}
        for _ in range(100):
            job = client.get(f"/api/documents/jobs/{job_id}").get_json()
            if job["status"] != "running":
                break
            time.sleep(0.05)
        self.assertEqual(job["status"], "done", job)
        self.assertEqual(job["source_preview_text"], "Plain text to translate.")
        self.assertFalse(job["source_ocr_used"])
        self.assertFalse(job["preview_pairs_truncated"])
        self.assertEqual(job["preview_pairs"], [["Plain text to translate.", job["preview_text"]]])

    def test_preview_pairs_respect_the_preview_budget(self):
        from offlinetranslator import documents

        pairs = [("a" * 40, "b" * 40), ("c" * 40, "d" * 40), ("e" * 40, "f" * 40)]
        with mock_budget(documents, 100):
            fields = documents._source_preview("x" * 250, pairs)
        self.assertEqual(fields["preview_pairs"], pairs[:2])
        self.assertTrue(fields["preview_pairs_truncated"])
        self.assertTrue(fields["source_preview_truncated"])
        self.assertEqual(len(fields["source_preview_text"]), 100)
        self.assertEqual(fields["source_total_chars"], 250)
        with mock_budget(documents, 100):
            one = documents._source_preview("x", [("a" * 300, "b" * 10)])
        # A single oversized unit is cut, never dropped.
        self.assertEqual(one["preview_pairs"], [("a" * 100, "b" * 10)])
        self.assertTrue(one["preview_pairs_truncated"])

    def test_settings_post_persists_self_hosted_ollama(self):
        from offlinetranslator import config

        cfg_dir = self.store.db_path.parent
        # Point at a self-hosted Ollama on the LAN behind an auth proxy, with a key.
        r = self.client.post(
            "/api/settings",
            json={
                "ollama_host": "http://192.168.1.50:11434/",
                "allow_remote_ollama": True,
                "api_key": "sk-secret",
            },
        )
        self.assertEqual(r.status_code, 200)
        d = r.get_json()
        self.assertEqual(d["ollama_host"], "http://192.168.1.50:11434")
        self.assertTrue(d["allow_remote_ollama"])
        self.assertTrue(d["ollama_remote"])
        # Secret presence is exposed, but the secret itself never returns to the browser.
        self.assertTrue(d["ollama_has_api_key"])
        self.assertNotIn("api_key", d)

        # Persisted to the sibling JSON and honored by a fresh client.
        cfg = config.load_ollama_config(cfg_dir)
        self.assertEqual(cfg["host"], "http://192.168.1.50:11434")
        self.assertTrue(cfg["allow_remote"])
        self.assertEqual(cfg["api_key"], "sk-secret")
        self.assertEqual(
            OllamaClient(base_url=cfg["host"], allow_non_loopback=cfg["allow_remote"], api_key=cfg["api_key"]).base_url,
            cfg["host"],
        )

        # Non-loopback host without allow_remote_ollama is rejected (400) and NOT persisted.
        bad = self.client.post(
            "/api/settings",
            json={"ollama_host": "http://10.0.0.9:11434", "allow_remote_ollama": False},
        )
        self.assertEqual(bad.status_code, 400)
        cfg2 = config.load_ollama_config(cfg_dir)
        self.assertEqual(cfg2["host"], "http://192.168.1.50:11434")

        # Invalid URL scheme is rejected (400) and NOT persisted.
        bad_scheme = self.client.post(
            "/api/settings",
            json={"ollama_host": "file:///etc/passwd", "allow_remote_ollama": True},
        )
        self.assertEqual(bad_scheme.status_code, 400)

        # Offline Network Lockdown blocks configuring a remote Ollama host (403).
        self.client.post("/api/settings", json={"network_lockdown": True})
        blocked = self.client.post(
            "/api/settings",
            json={"ollama_host": "http://192.168.1.60:11434", "allow_remote_ollama": True},
        )
        self.assertEqual(blocked.status_code, 403)
        self.client.post("/api/settings", json={"network_lockdown": False})

    def test_ollama_api_key_is_preserved_when_absent_and_cleared_when_blank(self):
        from offlinetranslator import config

        cfg_dir = self.store.db_path.parent
        config.save_ollama_config(host="http://127.0.0.1:11434", api_key="sk-abc", data_dir=cfg_dir)
        # POST that omits api_key keeps the stored key untouched.
        r = self.client.post("/api/settings", json={"ollama_host": "http://127.0.0.1:11434", "allow_remote_ollama": True})
        self.assertEqual(r.status_code, 200)
        self.assertEqual(config.load_ollama_config(cfg_dir)["api_key"], "sk-abc")
        # An explicit empty api_key clears it.
        r2 = self.client.post("/api/settings", json={"api_key": ""})
        self.assertEqual(r2.status_code, 200)
        self.assertEqual(config.load_ollama_config(cfg_dir)["api_key"], "")


class TestOpenAIBackend(unittest.TestCase):
    """OpenAI-compatible backend: config selection, live swap, lockdown, scheme checks, SSE parsing."""

    def setUp(self) -> None:
        self.tmp = tempfile.TemporaryDirectory()
        self.cfg_dir = Path(self.tmp.name)
        self.store = LocalStorage(Path(self.tmp.name) / "test.db")
        self.app = create_app(storage=self.store)
        self.client = self.app.test_client()

    def tearDown(self) -> None:
        self.tmp.cleanup()

    def test_favicon_routes_serve_png(self) -> None:
        r_ico = self.client.get("/favicon.ico")
        self.assertEqual(r_ico.status_code, 200)
        self.assertTrue(r_ico.data.startswith(b"\x89PNG\r\n\x1a\n"))
        r_png = self.client.get("/static/favicon.png")
        self.assertEqual(r_png.status_code, 200)
        self.assertTrue(r_png.data.startswith(b"\x89PNG\r\n\x1a\n"))

    def test_factory_selects_backend(self) -> None:
        config.save_ollama_config(
            backend="openai",
            openai_base_url="https://api.openai.com/v1",
            openai_model="my-model",
            data_dir=self.cfg_dir,
        )
        self.assertIsInstance(config.create_engine_client(self.cfg_dir), OpenAIClient)
        config.save_ollama_config(backend="ollama", data_dir=self.cfg_dir)
        self.assertIsInstance(config.create_engine_client(self.cfg_dir), OllamaClient)

    def test_default_openai_base_url_is_loopback(self) -> None:
        cfg = config.load_ollama_config(self.cfg_dir)
        self.assertTrue(cfg["openai_base_url"].startswith("http://127.0.0.1:"))

    def test_settings_post_switches_to_openai_and_back(self) -> None:
        r = self.client.post(
            "/api/settings",
            json={
                "backend": "openai",
                "openai_base_url": "https://api.openai.com",
                "openai_model": "my-model",
                "openai_api_key": "sk-secret",
            },
        )
        self.assertEqual(r.status_code, 200)
        d = r.get_json()
        self.assertEqual(d["backend"], "openai")
        self.assertTrue(d["openai_has_api_key"])
        # The secret is never echoed to the browser.
        self.assertNotIn("openai_api_key", d)
        cfg = config.load_ollama_config(self.cfg_dir)
        self.assertEqual(cfg["backend"], "openai")
        self.assertEqual(cfg["openai_base_url"], "https://api.openai.com")
        self.assertEqual(cfg["openai_api_key"], "sk-secret")
        # Switch back to Ollama via the persisted-config POST.
        r2 = self.client.post("/api/settings", json={"backend": "ollama", "allow_remote_ollama": True})
        self.assertEqual(r2.status_code, 200)
        self.assertEqual(config.load_ollama_config(self.cfg_dir)["backend"], "ollama")
        self.assertIsInstance(config.create_engine_client(self.cfg_dir), OllamaClient)

    def test_openai_invalid_url_and_schemes_are_rejected(self) -> None:
        for bad_url in (
            "file:///etc/passwd",
            "file://localhost/etc/passwd",
            "ftp://example.com/v1",
            "gopher://127.0.0.1:6379/v1",
        ):
            r = self.client.post("/api/settings", json={"backend": "openai", "openai_base_url": bad_url})
            self.assertEqual(r.status_code, 400, f"Expected 400 for {bad_url!r}")

    def test_network_lockdown_blocks_remote_openai_but_allows_loopback(self) -> None:
        self.client.post("/api/settings", json={"network_lockdown": True})
        # Remote OpenAI endpoint is blocked under Lockdown (403)
        blocked = self.client.post(
            "/api/settings",
            json={"backend": "openai", "openai_base_url": "https://api.openai.com/v1"},
        )
        self.assertEqual(blocked.status_code, 403)
        # Local loopback llama-server / LM Studio is allowed under Lockdown (200)
        allowed = self.client.post(
            "/api/settings",
            json={"backend": "openai", "openai_base_url": "http://127.0.0.1:8080/v1", "openai_model": "tg4b"},
        )
        self.assertEqual(allowed.status_code, 200)

        # Runtime enforcement: if remote OpenAI was configured first, enabling Lockdown blocks calls immediately
        self.client.post("/api/settings", json={"network_lockdown": False})
        r_ok = self.client.post(
            "/api/settings",
            json={"backend": "openai", "openai_base_url": "https://api.openai.com/v1", "openai_model": "m"},
        )
        self.assertEqual(r_ok.status_code, 200)
        self.client.post("/api/settings", json={"network_lockdown": True})
        remote_c = config.create_engine_client(self.cfg_dir)
        self.assertIsInstance(remote_c, OpenAIClient)
        with self.assertRaises(OfflineViolationError):
            remote_c.list_models()
        with self.assertRaises(OfflineViolationError):
            list(remote_c.chat_stream("m", [{"role": "user", "content": "hi"}]))
        h = remote_c.health()
        self.assertFalse(h["online"])
        self.assertIn("Lockdown", h["error"])

    def test_openai_endpoint_cannot_pull(self) -> None:
        c = OpenAIClient(base_url="https://api.openai.com/v1", model="my-model", data_dir=self.cfg_dir)
        with self.assertRaises(OllamaConnectionError):
            list(c.pull_model_stream("translategemma:4b"))

    def test_normalize_openai_base_url(self) -> None:
        self.assertEqual(_normalize_openai_base_url("https://api.openai.com"), "https://api.openai.com/v1")
        self.assertEqual(_normalize_openai_base_url("https://api.openai.com/v1"), "https://api.openai.com/v1")
        self.assertEqual(_normalize_openai_base_url("https://api.openai.com/v1/"), "https://api.openai.com/v1")
        self.assertEqual(_normalize_openai_base_url("http://localhost:8080/v1"), "http://localhost:8080/v1")

    def test_openai_chat_stream_parses_sse_and_retries_without_stream_options(self) -> None:
        import httpx

        sse = (
            b'data: {"choices":[{"delta":{"content":"Hello"}}]}\n\n'
            + b'data: {"choices":[{"delta":{"content":" world"}}]}\n\n'
            + b'data: {"choices":[{"delta":{},"finish_reason":"stop"}],"usage":{"completion_tokens":2}}\n\n'
            + b"data: [DONE]\n\n"
        )
        seen_payloads: list[dict[str, Any]] = []

        def handler(req: httpx.Request):
            body = json.loads(req.content.decode("utf-8"))
            seen_payloads.append(body)
            if "stream_options" in body:
                return httpx.Response(400, content=b'{"error":"unknown field stream_options"}')
            return httpx.Response(200, content=sse)

        real_client = httpx.Client

        def factory(*a, **kw):
            kw.pop("transport", None)
            return real_client(transport=httpx.MockTransport(handler), *a, **kw)

        openai_client_mod.httpx.Client = factory
        try:
            c = OpenAIClient(base_url="https://api.example.com/v1", api_key="k", model="my-model", data_dir=self.cfg_dir)
            events = list(c.chat_stream("my-model", [{"role": "user", "content": "hi"}]))
        finally:
            openai_client_mod.httpx.Client = real_client
        self.assertEqual(len(seen_payloads), 2)
        self.assertNotIn("stream_options", seen_payloads[1])
        texts = "".join(e["text"] for e in events if e["type"] == "token")
        self.assertEqual(texts, "Hello world")
        done = [e for e in events if e["type"] == "done"]
        self.assertEqual(done[-1]["eval_count"], 2)

    def test_openai_uses_same_model_evaluation_as_ollama(self) -> None:
        import httpx

        from offlinetranslator.ollama_client import build_model_info

        models_json = b'{"data":[{"id":"translategemma:4b"},{"id":"deepseek-r1:7b"},{"id":"text-embedding-3-small"}]}'

        def handler(_req):
            return httpx.Response(200, content=models_json)

        real = httpx.Client
        openai_client_mod.httpx.Client = lambda *a, **kw: real(
            transport=httpx.MockTransport(handler), **{k: v for k, v in kw.items() if k != "transport"}
        )
        try:
            c = OpenAIClient(base_url="https://host.example/v1", model="", data_dir=self.cfg_dir)
            by = {m.name: m for m in c.list_models()}
            picked = c.pick_default_model()
        finally:
            openai_client_mod.httpx.Client = real
        self.assertTrue(by["translategemma:4b"].is_translation_specialized)
        self.assertTrue(by["deepseek-r1:7b"].supports_thinking)
        self.assertTrue(by["text-embedding-3-small"].is_embedding_only)
        self.assertFalse(by["translategemma:4b"].is_cloud)
        self.assertEqual(picked, "translategemma:4b")
        self.assertEqual(
            build_model_info("translategemma:4b", 0, "", "", "", ("completion",), is_cloud=False, remote_host="x").is_translation_specialized,
            by["translategemma:4b"].is_translation_specialized,
        )


def mock_budget(module, chars):
    from unittest import mock

    return mock.patch.object(module, "MAX_PREVIEW_CHARS", chars)


if __name__ == "__main__":
    unittest.main()
