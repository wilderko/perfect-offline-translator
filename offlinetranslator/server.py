"""Flask REST API, SSE streaming endpoints, and offline SPA static server."""

from __future__ import annotations

import io
import json
import re
import threading
import uuid
import wave
from dataclasses import dataclass
from typing import Any

from flask import Flask, Response, jsonify, request, send_from_directory, stream_with_context
from flask_cors import CORS

from . import __app_name__, __version__
from .config import (
    DATA_DIR,
    DEFAULT_OLLAMA_HOST,
    DEFAULT_SERVER_HOST,
    DEFAULT_SERVER_PORT,
    IS_PORTABLE,
    LANGUAGES,
    PROJECT_INFO,
    RECOMMENDED_OFFLINE_MODELS,
    STATIC_DIR,
    TONES,
    VULGAR_GGUF_FILENAME,
    VULGAR_GGUF_URL,
    VULGAR_LANGUAGES,
    VULGAR_OLLAMA_MODEL_NAME,
    create_engine_client,
    get_language,
    load_ollama_config,
    save_ollama_config,
)
from .documents import (
    SUPPORTED_EXTENSIONS,
    DocumentTranslationResult,
    extract_document_text,
    split_text_for_reading,
    translate_document,
)
from .engine import TranslationEngine, TranslationRequest
from .lang_detect import detect_language
from .ocr import ocr_and_detect_image, ocr_status
from .ollama_client import OfflineViolationError, OllamaClient, OllamaConnectionError, is_loopback_ollama_url
from .openai_client import OpenAIClient
from .storage import LocalStorage
from .stt import OfflineSttManager, TinyLidUnavailableError
from .tts import OfflineTtsManager
from . import update_check


@dataclass
class _DocumentJob:
    job_id: str
    filename: str
    status: str = "running"  # running | done | error
    current: int = 0
    total: int = 1
    message: str = "Pripravujem dokument..."
    result: DocumentTranslationResult | None = None
    error: str = ""


def _build_engine_client(
    backend: str,
    host: str,
    allow_remote: bool,
    api_key: str,
    openai_base_url: str,
    openai_api_key: str,
    openai_model: str,
    data_dir: Path | str | None = None,
):
    """Build the requested inference client from candidate config (pre-persist validation).

    Raises ValueError / OfflineViolationError for a bad host or non-loopback Ollama host so
    the caller can reject the change without corrupting the stored config.
    """
    if backend == "openai":
        return OpenAIClient(
            base_url=openai_base_url,
            api_key=openai_api_key,
            model=openai_model,
            data_dir=data_dir,
        )
    return OllamaClient(
        base_url=host,
        allow_non_loopback=allow_remote,
        api_key=api_key,
        data_dir=data_dir,
    )


def create_app(
    engine: TranslationEngine | None = None,
    storage: LocalStorage | None = None,
    ollama: OllamaClient | None = None,
    desktop_lifecycle: Any | None = None,
    hotkey_controller: Any | None = None,
) -> Flask:
    static_dir = STATIC_DIR
    app = Flask(__name__, static_folder=str(static_dir), static_url_path="/static")
    app.config["MAX_CONTENT_LENGTH"] = 150 * 1024 * 1024  # 150 MB upload cap (supports large PDFs)
    # Register _security_headers BEFORE CORS() because Flask invokes after_request hooks
    # in reverse registration order (LIFO), ensuring our PNA header runs AFTER flask-cors
    # (flask-cors >= 5 sets Access-Control-Allow-Private-Network: false by default).
    @app.after_request
    def _security_headers(resp: Response) -> Response:
        resp.headers.setdefault("X-Content-Type-Options", "nosniff")
        resp.headers.setdefault("X-Frame-Options", "DENY")
        resp.headers.setdefault("Referrer-Policy", "no-referrer")
        resp.headers.setdefault(
            "Content-Security-Policy",
            "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob:; media-src 'self' blob:; connect-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'",
        )
        # Support Chrome Private Network Access (PNA) preflights strictly for allowed local/extension origins
        origin = request.headers.get("Origin", "")
        if (
            request.headers.get("Access-Control-Request-Private-Network") == "true"
            and (
                origin.startswith(("http://127.0.0.1:", "http://localhost:", "chrome-extension://", "moz-extension://"))
            )
        ):
            resp.headers["Access-Control-Allow-Private-Network"] = "true"
        return resp

    CORS(
        app,
        resources={
            r"/api/*": {
                "origins": [
                    "http://127.0.0.1:*",
                    "http://localhost:*",
                    re.compile(r"^chrome-extension://.*$"),
                    re.compile(r"^moz-extension://.*$"),
                ]
            }
        },
    )

    store = storage or (engine.storage if engine else LocalStorage())
    client = ollama or (engine.ollama if engine else create_engine_client(store.db_path.parent))
    eng = engine or TranslationEngine(ollama=client, storage=store)
    tts_mgr = OfflineTtsManager()
    stt_mgr = OfflineSttManager()
    lockdown_file = (store.db_path.parent / ".network_lockdown")
    hotkey_file = (store.db_path.parent / ".double_copy_hotkey")
    update_check_file = (store.db_path.parent / ".update_check")
    vulgar_mode_file = (store.db_path.parent / ".vulgar_mode")
    update_result: dict[str, Any] = {}
    update_lock = threading.Lock()

    def _is_network_locked() -> bool:
        return lockdown_file.is_file()

    def _set_network_locked(enabled: bool) -> None:
        if enabled:
            lockdown_file.parent.mkdir(parents=True, exist_ok=True)
            lockdown_file.write_text("1\n", encoding="utf-8")
        else:
            lockdown_file.unlink(missing_ok=True)

    def _is_double_copy_enabled() -> bool:
        if hotkey_controller is not None:
            return bool(hotkey_controller.enabled)
        try:
            return hotkey_file.is_file() and hotkey_file.read_text(encoding="utf-8").strip() == "1"
        except OSError:
            return False

    def _set_double_copy_enabled(enabled: bool) -> bool:
        want = bool(enabled)
        if want:
            hotkey_file.parent.mkdir(parents=True, exist_ok=True)
            hotkey_file.write_text("1\n", encoding="utf-8")
        else:
            hotkey_file.unlink(missing_ok=True)
        if hotkey_controller is not None:
            return bool(hotkey_controller.set_enabled(want))
        return want

    def _is_update_check_enabled() -> bool:
        return update_check_file.is_file()

    def _set_update_check_enabled(enabled: bool) -> None:
        if enabled:
            update_check_file.parent.mkdir(parents=True, exist_ok=True)
            update_check_file.write_text("1\n", encoding="utf-8")
        else:
            update_check_file.unlink(missing_ok=True)

    def _is_vulgar_mode_enabled() -> bool:
        return vulgar_mode_file.is_file()

    def _set_vulgar_mode_enabled(enabled: bool) -> None:
        if enabled:
            vulgar_mode_file.parent.mkdir(parents=True, exist_ok=True)
            vulgar_mode_file.write_text("1\n", encoding="utf-8")
        else:
            vulgar_mode_file.unlink(missing_ok=True)

    def _is_vulgar_model_installed(models_list: list[dict[str, Any]] | None = None) -> bool:
        try:
            items = models_list if models_list is not None else [m.to_dict() for m in client.list_models()]
        except Exception:
            items = []
        return any(
            (m.get("name") or "").lower().startswith(VULGAR_OLLAMA_MODEL_NAME)
            or "vulgar" in (m.get("name") or "").lower()
            for m in items
        )

    doc_jobs: dict[str, _DocumentJob] = {}
    doc_jobs_lock = threading.Lock()

    @app.before_request
    def _touch_desktop_lifecycle() -> None:
        if (
            desktop_lifecycle is not None
            and request.path.startswith("/api/")
            and request.path != "/api/lifecycle/bye"
            and hasattr(desktop_lifecycle, "touch")
        ):
            desktop_lifecycle.touch()

    @app.route("/")
    def index() -> Response:
        return send_from_directory(static_dir, "index.html")

    @app.route("/favicon.ico")
    def favicon_ico() -> Response:
        return send_from_directory(static_dir, "favicon.png", mimetype="image/png")

    @app.route("/api/bootstrap", methods=["GET"])
    def bootstrap() -> Response:
        health = client.health()
        models_list: list[dict[str, Any]] = []
        default_model = ""
        if health.get("online"):
            try:
                models = client.list_models()
                models_list = [m.to_dict() for m in models]
                try:
                    default_model = client.pick_default_model()
                except OllamaConnectionError:
                    default_model = ""
            except (OllamaConnectionError, OfflineViolationError) as exc:
                health["online"] = False
                health["error"] = str(exc)

        return jsonify(
            {
                "app": __app_name__,
                "version": __version__,
                "project": PROJECT_INFO,
                "offline_enforced": True,
                "backend": load_ollama_config(store.db_path.parent)["backend"],
                "portable": IS_PORTABLE,
                "network_lockdown": _is_network_locked(),
                "double_copy_hotkey": _is_double_copy_enabled(),
                "update_check": _is_update_check_enabled(),
                "vulgar_mode": _is_vulgar_mode_enabled(),
                "vulgar_model_installed": _is_vulgar_model_installed(models_list),
                "vulgar_model_name": VULGAR_OLLAMA_MODEL_NAME,
                "vulgar_languages": [
                    {
                        "code": l.code,
                        "bcp47": l.bcp47,
                        "name_en": l.name_en,
                        "name_sk": l.name_sk,
                        "native": l.native,
                    }
                    for l in VULGAR_LANGUAGES
                ],
                "hotkey_supported": hotkey_controller is not None,
                "ocr": ocr_status(),
                "tts_installed_count": len(tts_mgr.list_installed_ids()),
                "stt_installed_count": len(stt_mgr.list_installed_ids()),
                "desktop_managed": desktop_lifecycle is not None,
                "ollama": health,
                "default_model": default_model,
                "models": models_list,
                "recommended_models": [
                    {
                        "name": m.name,
                        "family": m.family,
                        "size_label": m.size_label,
                        "speed_tier": m.speed_tier,
                        "quality_tier": m.quality_tier,
                        "note_sk": m.note_sk,
                        "note_en": m.note_en,
                    }
                    for m in RECOMMENDED_OFFLINE_MODELS
                ],
                "languages": [
                    {
                        "code": l.code,
                        "bcp47": l.bcp47,
                        "name_en": l.name_en,
                        "name_sk": l.name_sk,
                        "native": l.native,
                    }
                    for l in LANGUAGES
                ],
                "tones": [
                    {
                        "id": t.id,
                        "label_sk": t.label_sk,
                        "label_en": t.label_en,
                        "description_sk": t.description_sk,
                    }
                    for t in TONES
                ],
                "presets": store.list_presets(),
                "stats": store.stats(),
                "supported_doc_extensions": sorted(SUPPORTED_EXTENSIONS),
            }
        )

    @app.route("/api/models", methods=["GET"])
    def list_models() -> Response:
        try:
            models = client.list_models()
            default_model = ""
            try:
                default_model = client.pick_default_model()
            except OllamaConnectionError:
                pass
            return jsonify(
                {
                    "models": [m.to_dict() for m in models],
                    "default_model": default_model,
                }
            )
        except OllamaConnectionError as exc:
            return jsonify({"error": str(exc)}), 503

    @app.route("/api/models/pull", methods=["POST"])
    def pull_model() -> Response:
        if _is_network_locked():
            return jsonify({"error": "Offline Network Lockdown is ON in Settings — model downloads are blocked."}), 403
        body = request.get_json(silent=True) or {}
        model_name = (body.get("name") or "").strip()
        if not model_name:
            return jsonify({"error": "Model name is required."}), 400

        def generate():
            try:
                for progress in client.pull_model_stream(model_name):
                    yield f"data: {json.dumps(progress, ensure_ascii=False)}\n\n"
                yield f"data: {json.dumps({'status': 'completed', 'done': True})}\n\n"
            except (OfflineViolationError, OllamaConnectionError, Exception) as exc:
                yield f"data: {json.dumps({'error': str(exc), 'done': True}, ensure_ascii=False)}\n\n"

        return Response(
            stream_with_context(generate()),
            mimetype="text/event-stream",
            headers={"Cache-Control": "no-cache", "X-Accel-Buffering": "no"},
        )

    @app.route("/api/detect", methods=["POST"])
    def detect() -> Response:
        body = request.get_json(silent=True) or {}
        text = body.get("text") or ""
        res = detect_language(text)
        lang = get_language(res.code)
        return jsonify(
            {
                "code": lang.code,
                "name_sk": lang.name_sk,
                "name_en": lang.name_en,
                "native": lang.native,
                "confidence": res.confidence,
                "method": res.method,
            }
        )

    @app.route("/api/translate", methods=["POST"])
    def translate_sync() -> Response:
        body = request.get_json(silent=True) or {}
        try:
            req = _parse_translation_request(body)
            result = eng.translate(req)
            return jsonify(result.to_dict())
        except OfflineViolationError as exc:
            return jsonify({"error": str(exc)}), 403
        except OllamaConnectionError as exc:
            return jsonify({"error": str(exc)}), 503
        except ValueError as exc:
            return jsonify({"error": str(exc)}), 400
        except Exception as exc:
            return jsonify({"error": f"Translation failed: {exc}"}), 500

    @app.route("/api/translate/stream", methods=["POST"])
    def translate_stream() -> Response:
        body = request.get_json(silent=True) or {}
        try:
            req = _parse_translation_request(body)
        except ValueError as exc:
            return jsonify({"error": str(exc)}), 400

        def generate():
            try:
                for event in eng.translate_stream(req):
                    yield f"data: {json.dumps(event, ensure_ascii=False)}\n\n"
            except (OfflineViolationError, OllamaConnectionError, ValueError) as exc:
                yield f"data: {json.dumps({'type': 'error', 'error': str(exc)}, ensure_ascii=False)}\n\n"
            except Exception as exc:
                yield f"data: {json.dumps({'type': 'error', 'error': f'Unexpected error: {exc}'}, ensure_ascii=False)}\n\n"

        return Response(
            stream_with_context(generate()),
            mimetype="text/event-stream",
            headers={"Cache-Control": "no-cache", "X-Accel-Buffering": "no"},
        )

    @app.route("/api/alternatives", methods=["POST"])
    def alternatives() -> Response:
        body = request.get_json(silent=True) or {}
        source_text = (body.get("source_text") or "").strip()
        primary = (body.get("primary_translation") or "").strip()
        if not source_text or not primary:
            return jsonify({"error": "source_text and primary_translation are required."}), 400
        try:
            data = eng.analyze_alternatives(
                source_text=source_text,
                primary_translation=primary,
                source_lang=body.get("source_lang") or "auto",
                target_lang=body.get("target_lang") or "sk",
                model=body.get("model"),
                context_note=body.get("context_note") or "",
                ui_lang=body.get("ui_lang") or "sk",
            )
            return jsonify(data)
        except OfflineViolationError as exc:
            return jsonify({"error": str(exc)}), 403
        except OllamaConnectionError as exc:
            return jsonify({"error": str(exc)}), 503
        except Exception as exc:
            return jsonify({"error": str(exc)}), 500

    # ---- Documents ----

    @app.route("/api/documents/translate", methods=["POST"])
    def upload_document() -> Response:
        if "file" not in request.files:
            return jsonify({"error": "Missing file upload."}), 400
        f = request.files["file"]
        filename = f.filename or "document.txt"
        content = f.read()
        if not content:
            return jsonify({"error": "Uploaded file is empty."}), 400

        source_lang = request.form.get("source_lang", "auto")
        target_lang = request.form.get("target_lang", "sk")
        model = request.form.get("model") or None
        tone = request.form.get("tone", "neutral")
        context_note = request.form.get("context_note", "")
        preserve_code = request.form.get("preserve_code", "true").lower() != "false"

        job_id = uuid.uuid4().hex[:12]
        job = _DocumentJob(job_id=job_id, filename=filename)
        with doc_jobs_lock:
            if len(doc_jobs) >= 50:
                completed_keys = [k for k, v in doc_jobs.items() if v.status != "running"]
                for old_key in completed_keys[: max(1, len(doc_jobs) - 49)]:
                    doc_jobs.pop(old_key, None)
            doc_jobs[job_id] = job

        def _worker() -> None:
            def _progress(cur: int, total: int, msg: str) -> None:
                job.current = cur
                job.total = max(total, 1)
                job.message = msg

            try:
                res = translate_document(
                    eng,
                    filename=filename,
                    content=content,
                    source_lang=source_lang,
                    target_lang=target_lang,
                    model=model,
                    tone=tone,
                    context_note=context_note,
                    preserve_code=preserve_code,
                    progress_cb=_progress,
                )
                job.result = res
                job.status = "done"
                job.current = job.total
                job.message = "Document translation complete"
            except Exception as exc:
                job.status = "error"
                job.error = str(exc)

        threading.Thread(target=_worker, daemon=True).start()
        return jsonify({"job_id": job_id, "filename": filename}), 202

    @app.route("/api/documents/jobs/<job_id>", methods=["GET"])
    def document_job_status(job_id: str) -> Response:
        with doc_jobs_lock:
            job = doc_jobs.get(job_id)
        if not job:
            return jsonify({"error": "Job not found"}), 404
        payload: dict[str, Any] = {
            "job_id": job.job_id,
            "filename": job.filename,
            "status": job.status,
            "current": job.current,
            "total": job.total,
            "percent": round((job.current / max(job.total, 1)) * 100),
            "message": job.message,
            "error": job.error,
        }
        if job.result:
            payload["output_filename"] = job.result.output_filename
            payload["units_translated"] = job.result.units_translated
            payload["source_lang"] = job.result.source_lang
            payload["target_lang"] = job.result.target_lang
            payload["model"] = job.result.model
            payload["preview_text"] = job.result.preview_text
            payload["preview_truncated"] = job.result.preview_truncated
            payload["total_chars"] = job.result.total_chars
            payload["source_preview_text"] = job.result.source_preview_text
            payload["source_preview_truncated"] = job.result.source_preview_truncated
            payload["source_total_chars"] = job.result.source_total_chars
            payload["source_ocr_used"] = job.result.source_ocr_used
            payload["preview_pairs"] = [list(p) for p in job.result.preview_pairs]
            payload["preview_pairs_truncated"] = job.result.preview_pairs_truncated
        return jsonify(payload)

    @app.route("/api/documents/jobs/<job_id>/download", methods=["GET"])
    def download_document(job_id: str) -> Response:
        with doc_jobs_lock:
            job = doc_jobs.get(job_id)
        if not job or not job.result:
            return jsonify({"error": "Translated document not ready"}), 404
        safe_dl = re.sub(r'[^A-Za-z0-9._\-]', '_', job.result.output_filename) or "translated.txt"
        return Response(
            job.result.output_bytes,
            mimetype=job.result.mime_type,
            headers={
                "Content-Disposition": f'attachment; filename="{safe_dl}"'
            },
        )

    @app.route("/api/documents/extract", methods=["POST"])
    def extract_document_for_reader() -> Response:
        if "file" not in request.files:
            return jsonify({"error": "Missing file upload."}), 400
        f = request.files["file"]
        filename = f.filename or "document.pdf"
        content = f.read()
        if not content:
            return jsonify({"error": "Uploaded file is empty."}), 400
        lang_hint = (request.form.get("lang") or request.form.get("lang_hint") or "auto").strip()
        try:
            extracted = extract_document_text(filename=filename, content=content, lang_hint=lang_hint)
            return jsonify(
                {
                    "filename": extracted.filename,
                    "detected_lang": extracted.detected_lang,
                    "sections": extracted.sections,
                    "total_chars": extracted.total_chars,
                    "pages_count": extracted.pages_count,
                }
            )
        except ValueError as exc:
            return jsonify({"error": str(exc)}), 400
        except Exception as exc:
            return jsonify({"error": f"Document extraction failed: {exc}"}), 500

    @app.route("/api/documents/jobs/<job_id>/sections", methods=["GET"])
    def document_job_sections(job_id: str) -> Response:
        with doc_jobs_lock:
            job = doc_jobs.get(job_id)
        if not job or not job.result:
            return jsonify({"error": "Translated document not ready"}), 404
        res = job.result
        try:
            ext = re.sub(r"^.*(\.[^.]+)$", r"\1", res.output_filename).lower() if "." in res.output_filename else ".txt"
            if ext in {".docx", ".odt", ".epub"}:
                extracted = extract_document_text(
                    filename=res.output_filename,
                    content=res.output_bytes,
                    lang_hint=res.target_lang,
                )
                sections = extracted.sections
            else:
                text = res.output_bytes.decode("utf-8", errors="replace")
                sections = split_text_for_reading(text)
        except Exception:
            sections = split_text_for_reading(res.preview_text or "")
        return jsonify(
            {
                "filename": res.output_filename,
                "detected_lang": res.target_lang,
                "sections": sections,
                "total_chars": sum(len(s) for s in sections),
            }
        )

    # ---- Glossary ----

    @app.route("/api/glossary", methods=["GET"])
    def get_glossary() -> Response:
        src = request.args.get("source_lang") or None
        tgt = request.args.get("target_lang") or None
        return jsonify({"entries": store.list_glossary(source_lang=src, target_lang=tgt)})

    @app.route("/api/glossary", methods=["POST"])
    def add_glossary() -> Response:
        body = request.get_json(silent=True) or {}
        try:
            entry = store.upsert_glossary(
                source_lang=body.get("source_lang") or "*",
                target_lang=body.get("target_lang") or "*",
                source_term=body.get("source_term") or "",
                target_term=body.get("target_term") or "",
                note=body.get("note") or "",
                enabled=bool(body.get("enabled", True)),
            )
            return jsonify({"entry": entry}), 201
        except ValueError as exc:
            return jsonify({"error": str(exc)}), 400

    @app.route("/api/glossary/<int:entry_id>", methods=["PATCH"])
    def patch_glossary(entry_id: int) -> Response:
        body = request.get_json(silent=True) or {}
        if "enabled" in body:
            store.toggle_glossary(entry_id, bool(body["enabled"]))
        return jsonify({"ok": True})

    @app.route("/api/glossary/<int:entry_id>", methods=["DELETE"])
    def remove_glossary(entry_id: int) -> Response:
        store.delete_glossary(entry_id)
        return jsonify({"ok": True})

    @app.route("/api/glossary/import", methods=["POST"])
    def import_glossary() -> Response:
        body = request.get_json(silent=True) or {}
        csv_text = body.get("csv") or ""
        src = body.get("source_lang") or "*"
        tgt = body.get("target_lang") or "*"
        count = store.import_glossary_csv(csv_text, src, tgt)
        return jsonify({"imported": count})

    @app.route("/api/glossary/export", methods=["GET"])
    def export_glossary() -> Response:
        src = request.args.get("source_lang") or None
        tgt = request.args.get("target_lang") or None
        csv_data = store.export_glossary_csv(source_lang=src, target_lang=tgt)
        return Response(
            csv_data,
            mimetype="text/csv; charset=utf-8",
            headers={"Content-Disposition": 'attachment; filename="offlinetranslator_glossary.csv"'},
        )

    # ---- History & Cache ----

    @app.route("/api/history", methods=["GET"])
    def get_history() -> Response:
        q = request.args.get("q", "")
        fav = request.args.get("favorites", "0") in {"1", "true", "yes"}
        try:
            limit = max(1, min(int(request.args.get("limit", "60")), 200))
        except ValueError:
            limit = 60
        return jsonify({"entries": store.list_history(query=q, favorites_only=fav, limit=limit), "stats": store.stats()})

    @app.route("/api/history/<int:entry_id>/favorite", methods=["POST"])
    def fav_history(entry_id: int) -> Response:
        try:
            fav = store.toggle_favorite(entry_id)
            return jsonify({"id": entry_id, "favorite": fav})
        except KeyError as exc:
            return jsonify({"error": str(exc)}), 404

    @app.route("/api/history/<int:entry_id>", methods=["DELETE"])
    def del_history(entry_id: int) -> Response:
        store.delete_history(entry_id)
        return jsonify({"ok": True})

    @app.route("/api/history/clear", methods=["POST"])
    def clear_hist() -> Response:
        body = request.get_json(silent=True) or {}
        keep_fav = bool(body.get("keep_favorites", True))
        deleted = store.clear_history(keep_favorites=keep_fav)
        return jsonify({"deleted": deleted})

    @app.route("/api/cache/clear", methods=["POST"])
    def clear_cache() -> Response:
        deleted = store.tm_clear()
        return jsonify({"deleted": deleted})

    # ---- Offline Neural TTS (Sherpa-ONNX Kokoro + Piper + OS Offline Fallback) ----

    @app.route("/api/tts/voices", methods=["GET"])
    def tts_voices() -> Response:
        return jsonify(tts_mgr.list_voices_payload())

    @app.route("/api/tts/speak", methods=["POST"])
    def tts_speak() -> Response:
        body = request.get_json(silent=True) or {}
        text = (body.get("text") or "").strip()
        lang_code = (body.get("lang") or "en").strip()
        voice_id = (body.get("voice_id") or "").strip() or None
        try:
            speed = float(body.get("speed", 1.0))
        except (TypeError, ValueError):
            speed = 1.0
        if not text:
            return jsonify({"error": "Text is required."}), 400
        try:
            wav_bytes, engine_label = tts_mgr.synthesize_wav(text, lang_code, speed=speed, voice_id=voice_id)
            return Response(
                wav_bytes,
                mimetype="audio/wav",
                headers={
                    "X-TTS-Engine": engine_label,
                    "Cache-Control": "no-store",
                },
            )
        except RuntimeError as exc:
            if str(exc) == "NO_LOCAL_TTS":
                return jsonify({"fallback_browser": True, "error": "No backend offline TTS engine available."}), 503
            return jsonify({"error": str(exc)}), 500
        except ValueError as exc:
            return jsonify({"error": str(exc)}), 400
        except Exception as exc:
            return jsonify({"error": f"TTS error: {exc}"}), 500

    @app.route("/api/tts/export", methods=["POST"])
    def tts_export_wav() -> Response:
        body = request.get_json(silent=True) or {}
        raw_sections = body.get("sections")
        if isinstance(raw_sections, list):
            sections = [str(s).strip() for s in raw_sections if str(s).strip()]
        else:
            sections = split_text_for_reading(str(body.get("text") or ""))
        if not sections:
            return jsonify({"error": "No text sections to synthesize."}), 400
        lang_code = (body.get("lang") or "sk").strip()
        voice_id = (body.get("voice_id") or "").strip() or None
        try:
            speed = max(0.5, min(2.0, float(body.get("speed", 1.0))))
        except (TypeError, ValueError):
            speed = 1.0
        raw_name = str(body.get("filename") or "document").rsplit(".", 1)[0]
        safe_stem = re.sub(r"[^A-Za-z0-9._\-]", "_", raw_name).strip("._") or "document"

        # Safety cap (~30 minutes of speech per single WAV export)
        max_export_chars = 40_000
        bounded: list[str] = []
        acc_chars = 0
        for sec in sections:
            if acc_chars + len(sec) > max_export_chars and bounded:
                break
            bounded.append(sec[:4000])
            acc_chars += len(sec)

        try:
            pcm_parts: list[bytes] = []
            sample_rate = 22050
            sampwidth = 2
            nchannels = 1
            engine_label = ""
            pause_sec = max(0.08, min(0.22, 0.16 / speed))
            for sec in bounded:
                wav_chunk, engine_label = tts_mgr.synthesize_wav(sec, lang_code, speed=speed, voice_id=voice_id)
                with wave.open(io.BytesIO(wav_chunk), "rb") as w_in:
                    if not pcm_parts:
                        sample_rate = w_in.getframerate()
                        sampwidth = w_in.getsampwidth()
                        nchannels = w_in.getnchannels()
                    frames = w_in.readframes(w_in.getnframes())
                    if frames:
                        pcm_parts.append(frames)
                        # Natural speed-scaled pause between paragraphs
                        pause_frames = int(sample_rate * pause_sec)
                        pcm_parts.append(b"\x00" * (pause_frames * sampwidth * nchannels))
            if not pcm_parts:
                return jsonify({"error": "TTS produced empty audio."}), 500
            out_buf = io.BytesIO()
            with wave.open(out_buf, "wb") as w_out:
                w_out.setnchannels(nchannels)
                w_out.setsampwidth(sampwidth)
                w_out.setframerate(sample_rate)
                w_out.writeframes(b"".join(pcm_parts))
            return Response(
                out_buf.getvalue(),
                mimetype="audio/wav",
                headers={
                    "Content-Disposition": f'attachment; filename="{safe_stem}_{lang_code}.wav"',
                    "X-TTS-Engine": engine_label,
                    "Cache-Control": "no-store",
                },
            )
        except RuntimeError as exc:
            if str(exc) == "NO_LOCAL_TTS":
                return jsonify({"error": "No backend offline TTS engine installed. Download a neural voice in Settings → Voices."}), 503
            return jsonify({"error": str(exc)}), 500
        except Exception as exc:
            return jsonify({"error": f"Audio export error: {exc}"}), 500

    @app.route("/api/tts/voices/download", methods=["POST"])
    def tts_download_voice() -> Response:
        if _is_network_locked():
            return jsonify({"error": "Offline Network Lockdown is ON in Settings — voice downloads are blocked."}), 403
        body = request.get_json(silent=True) or {}
        voice_id = (body.get("voice_id") or "").strip()
        if not voice_id:
            return jsonify({"error": "voice_id is required."}), 400

        def generate():
            try:
                for ev in tts_mgr.download_voice_stream(voice_id):
                    yield f"data: {json.dumps(ev, ensure_ascii=False)}\n\n"
            except Exception as exc:
                yield f"data: {json.dumps({'error': str(exc), 'done': True}, ensure_ascii=False)}\n\n"

        return Response(
            stream_with_context(generate()),
            mimetype="text/event-stream",
            headers={"Cache-Control": "no-cache", "X-Accel-Buffering": "no"},
        )

    @app.route("/api/tts/voices/<voice_id>", methods=["DELETE"])
    def tts_delete_voice(voice_id: str) -> Response:
        try:
            deleted = tts_mgr.delete_voice(voice_id)
            return jsonify({"deleted": deleted})
        except ValueError as exc:
            return jsonify({"error": str(exc)}), 400

    # ---- Offline Neural Speech-to-Text (Sherpa-ONNX Parakeet-TDT-0.6B-v3 & Whisper) ----

    @app.route("/api/stt/models", methods=["GET"])
    def stt_models() -> Response:
        return jsonify(stt_mgr.list_models_payload())

    @app.route("/api/stt/models/download", methods=["POST"])
    def stt_download_model() -> Response:
        if _is_network_locked():
            return jsonify({"error": "Offline Network Lockdown is ON in Settings — ASR downloads are blocked."}), 403
        body = request.get_json(silent=True) or {}
        model_id = (body.get("model_id") or "").strip()
        if not model_id:
            return jsonify({"error": "model_id is required."}), 400

        def generate():
            try:
                for ev in stt_mgr.download_model_stream(model_id):
                    yield f"data: {json.dumps(ev, ensure_ascii=False)}\n\n"
            except Exception as exc:
                yield f"data: {json.dumps({'error': str(exc), 'done': True}, ensure_ascii=False)}\n\n"

        return Response(
            stream_with_context(generate()),
            mimetype="text/event-stream",
            headers={"Cache-Control": "no-cache", "X-Accel-Buffering": "no"},
        )

    @app.route("/api/stt/models/<model_id>", methods=["DELETE"])
    def stt_delete_model(model_id: str) -> Response:
        try:
            deleted = stt_mgr.delete_model(model_id)
            return jsonify({"deleted": deleted})
        except ValueError as exc:
            return jsonify({"error": str(exc)}), 400

    @app.route("/api/stt/spoken-languages", methods=["GET", "POST"])
    def stt_spoken_languages() -> Response:
        if request.method == "POST":
            body = request.get_json(silent=True) or {}
            langs = body.get("languages")
            if not isinstance(langs, list):
                return jsonify({"error": "languages must be a list of 2-8 language codes."}), 400
            try:
                updated = stt_mgr.set_spoken_languages([str(x) for x in langs])
                readiness = stt_mgr.evaluate_readiness()
                return jsonify({
                    "spoken_languages": updated,
                    "tinylid_installed": stt_mgr.is_tinylid_installed(),
                    "tinyasr_readiness": readiness.to_dict() if readiness else None,
                })
            except ValueError as exc:
                return jsonify({"error": str(exc)}), 400
        readiness = stt_mgr.evaluate_readiness()
        return jsonify({
            "spoken_languages": stt_mgr.get_spoken_languages(),
            "tinylid_installed": stt_mgr.is_tinylid_installed(),
            "tinyasr_readiness": readiness.to_dict() if readiness else None,
        })

    @app.route("/api/stt/tinylid/download", methods=["POST"])
    def stt_download_tinylid() -> Response:
        if _is_network_locked():
            return jsonify({"error": "Offline Network Lockdown is ON in Settings — TinyLID download is blocked."}), 403

        def generate():
            try:
                for ev in stt_mgr.download_tinylid_stream():
                    yield f"data: {json.dumps(ev, ensure_ascii=False)}\n\n"
            except Exception as exc:
                yield f"data: {json.dumps({'error': str(exc), 'done': True}, ensure_ascii=False)}\n\n"

        return Response(
            stream_with_context(generate()),
            mimetype="text/event-stream",
            headers={"Cache-Control": "no-cache", "X-Accel-Buffering": "no"},
        )

    @app.route("/api/stt/transcribe", methods=["POST"])
    def stt_transcribe() -> Response:
        wav_bytes = b""
        if "audio" in request.files:
            wav_bytes = request.files["audio"].read()
        elif "file" in request.files:
            wav_bytes = request.files["file"].read()
        else:
            wav_bytes = request.get_data(cache=False) or b""
        if not wav_bytes:
            return jsonify({"error": "Missing audio WAV payload."}), 400

        lang_hint = (request.form.get("lang") or request.args.get("lang") or "auto").strip()
        preferred_id = (request.form.get("model_id") or request.args.get("model_id") or "").strip() or None
        allowed_raw = (request.form.get("allowed") or request.args.get("allowed") or "").strip()
        allowed_list = [x.strip() for x in allowed_raw.split(",") if x.strip()] if allowed_raw else None
        vocabulary = (request.form.get("vocabulary") or request.args.get("vocabulary") or "").strip()
        try:
            result = stt_mgr.transcribe_wav_bytes(
                wav_bytes,
                lang_hint=lang_hint,
                preferred_model_id=preferred_id,
                allowed_languages=allowed_list,
                vocabulary=vocabulary,
            )
            return jsonify(result)
        except TinyLidUnavailableError as exc:
            return jsonify({
                "code": "TINYLID_REQUIRED",
                "missing_tinylid": exc.missing_file,
                "error": str(exc),
            }), 503
        except RuntimeError as exc:
            code = str(exc)
            if code in {"NO_LOCAL_STT", "NO_STT_MODEL_INSTALLED"}:
                return jsonify(
                    {
                        "fallback_browser": True,
                        "code": code,
                        "error": (
                            "No offline ASR model installed yet. Download Parakeet-TDT 0.6B or Whisper in Models tab."
                            if code == "NO_STT_MODEL_INSTALLED"
                            else "Install optional sherpa-onnx package for 100% offline speech recognition."
                        ),
                    }
                ), 503
            return jsonify({"error": code}), 500
        except ValueError as exc:
            return jsonify({"error": str(exc)}), 400
        except Exception as exc:
            return jsonify({"error": f"STT error: {exc}"}), 500

    # ---- Direct Photo / Image Offline OCR + Language Detection ----

    @app.route("/api/ocr/image", methods=["POST"])
    def ocr_image_input() -> Response:
        upload = request.files.get("file") or request.files.get("image")
        if upload is None:
            return jsonify({"error": "Missing image upload."}), 400
        content = upload.read()
        if not content:
            return jsonify({"error": "Uploaded image is empty."}), 400
        lang_hint = (
            request.form.get("source_lang")
            or request.form.get("lang_hint")
            or request.form.get("lang")
            or "auto"
        ).strip()
        target_lang = (request.form.get("target_lang") or "sk").strip()
        try:
            res = ocr_and_detect_image(
                content,
                lang_hint=lang_hint,
                target_lang=target_lang,
                allow_download=not _is_network_locked(),
            )
        except ValueError as exc:
            return jsonify({"error": str(exc)}), 400
        except RuntimeError as exc:
            msg = str(exc)
            status = 503 if "Tesseract" in msg else 500
            return jsonify({"error": msg}), status
        except Exception as exc:
            return jsonify({"error": f"Photo OCR failed: {exc}"}), 500

        if not res.text.strip():
            return jsonify({"error": "No readable text detected in the photo."}), 400

        det_lang = get_language(res.detected_lang)
        return jsonify(
            {
                "text": res.text,
                "detected_lang": det_lang.code,
                "detected_name_en": det_lang.name_en,
                "detected_name_sk": det_lang.name_sk,
                "confidence": round(res.confidence, 3),
                "tess_langs": res.tess_langs,
                "duration_ms": res.duration_ms,
            }
        )

    # ---- Context Presets ----

    @app.route("/api/presets", methods=["GET"])
    def get_presets() -> Response:
        return jsonify({"presets": store.list_presets()})

    @app.route("/api/presets", methods=["POST"])
    def add_preset() -> Response:
        body = request.get_json(silent=True) or {}
        name = (body.get("name") or "").strip()
        note = (body.get("context_note") or "").strip()
        if not name or not note:
            return jsonify({"error": "name and context_note are required."}), 400
        preset = store.save_preset(name, body.get("tone") or "neutral", note)
        return jsonify({"preset": preset}), 201

    @app.route("/api/presets/<int:preset_id>", methods=["DELETE"])
    def del_preset(preset_id: int) -> Response:
        store.delete_preset(preset_id)
        return jsonify({"ok": True})

    # ---- Settings & Offline Network Lockdown ----

    @app.route("/api/settings", methods=["GET", "POST"])
    def app_settings() -> Response:
        nonlocal client
        if request.method == "POST":
            body = request.get_json(silent=True) or {}
            if "network_lockdown" in body:
                _set_network_locked(bool(body["network_lockdown"]))
            if "double_copy_hotkey" in body:
                _set_double_copy_enabled(bool(body["double_copy_hotkey"]))
            if "update_check" in body:
                _set_update_check_enabled(bool(body["update_check"]))
            if "vulgar_mode" in body:
                _set_vulgar_mode_enabled(bool(body["vulgar_mode"]))
            # Self-hosted Ollama / OpenAI backend: validate BEFORE persisting so a bad
            # config can never corrupt the stored settings.
            if any(
                k in body
                for k in (
                    "backend",
                    "ollama_host",
                    "allow_remote_ollama",
                    "api_key",
                    "openai_base_url",
                    "openai_api_key",
                    "openai_model",
                )
            ):
                current_cfg = load_ollama_config(store.db_path.parent)
                cand_backend = (
                    body["backend"].strip().lower()
                    if isinstance(body.get("backend"), str) and body["backend"].strip().lower() in ("ollama", "openai")
                    else current_cfg["backend"]
                )
                cand_host = (
                    (body["ollama_host"].strip().rstrip("/") or DEFAULT_OLLAMA_HOST)
                    if isinstance(body.get("ollama_host"), str)
                    else current_cfg["host"]
                )
                cand_allow = (
                    bool(body["allow_remote_ollama"])
                    if "allow_remote_ollama" in body
                    else current_cfg["allow_remote"]
                )
                cand_key = str(body["api_key"] or "").strip() if "api_key" in body else current_cfg["api_key"]
                cand_openai_base = (
                    body["openai_base_url"].strip().rstrip("/")
                    if isinstance(body.get("openai_base_url"), str) and body.get("openai_base_url").strip()
                    else current_cfg["openai_base_url"]
                )
                cand_openai_key = (
                    str(body["openai_api_key"] or "").strip()
                    if "openai_api_key" in body
                    else current_cfg["openai_api_key"]
                )
                cand_openai_model = (
                    body["openai_model"].strip()
                    if isinstance(body.get("openai_model"), str)
                    else current_cfg["openai_model"]
                )

                # Validate candidate client FIRST so bad URLs return HTTP 400 (never persisted).
                try:
                    new_client = _build_engine_client(
                        cand_backend,
                        cand_host,
                        cand_allow,
                        cand_key,
                        cand_openai_base,
                        cand_openai_key,
                        cand_openai_model,
                        data_dir=store.db_path.parent,
                    )
                except (OfflineViolationError, ValueError) as exc:
                    return jsonify({"error": str(exc)}), 400

                # Offline Network Lockdown blocks any non-loopback target URL for the active backend,
                # while still permitting strictly local loopback endpoints (Ollama 127.0.0.1 or local llama-server).
                target_url = new_client.base_url
                if _is_network_locked() and not is_loopback_ollama_url(target_url):
                    return jsonify(
                        {"error": "Offline Network Lockdown is ON — non-loopback backends are blocked."}
                    ), 403

                save_ollama_config(
                    backend=cand_backend,
                    host=cand_host,
                    allow_remote=cand_allow,
                    api_key=cand_key if "api_key" in body else None,
                    openai_base_url=cand_openai_base,
                    openai_api_key=cand_openai_key if "openai_api_key" in body else None,
                    openai_model=cand_openai_model if "openai_model" in body else None,
                    data_dir=store.db_path.parent,
                )
                client = new_client
                eng.ollama = new_client
        cfg = load_ollama_config(store.db_path.parent)
        return jsonify(
            {
                "network_lockdown": _is_network_locked(),
                "double_copy_hotkey": _is_double_copy_enabled(),
                "update_check": _is_update_check_enabled(),
                "vulgar_mode": _is_vulgar_mode_enabled(),
                "vulgar_model_installed": _is_vulgar_model_installed(),
                "hotkey_supported": hotkey_controller is not None,
                "ocr": ocr_status(),
                "tts_installed_count": len(tts_mgr.list_installed_ids()),
                "stt_installed_count": len(stt_mgr.list_installed_ids()),
                "ollama_host": cfg["host"],
                "allow_remote_ollama": cfg["allow_remote"],
                "ollama_remote": not is_loopback_ollama_url(cfg["host"]) and cfg["allow_remote"],
                # Never echo the secret to the browser; expose presence only.
                "ollama_has_api_key": bool(cfg["api_key"]),
                "backend": cfg["backend"],
                "openai_base_url": cfg["openai_base_url"],
                "openai_model": cfg["openai_model"],
                "openai_has_api_key": bool(cfg["openai_api_key"]),
            }
        )

    @app.route("/api/vulgar/install", methods=["POST"])
    def install_vulgar_model() -> Response:
        """Download the optional 18+ Vulgar SK/Ostrava/Praha GGUF and import it into local Ollama."""
        if _is_network_locked():
            return jsonify({"error": "Offline Network Lockdown is ON in Settings — downloads are blocked."}), 403

        def generate():
            import shutil as _shutil
            import subprocess as _subprocess
            import httpx as _httpx

            models_dir = DATA_DIR / "models"
            models_dir.mkdir(parents=True, exist_ok=True)
            gguf_path = models_dir / VULGAR_GGUF_FILENAME
            part_path = models_dir / f"{VULGAR_GGUF_FILENAME}.part"
            try:
                if not (gguf_path.is_file() and gguf_path.stat().st_size > 100_000_000):
                    yield f"data: {json.dumps({'status': 'Downloading custom 9-Dialect Vulgar 4B GGUF (~1.96 GB)...', 'percent': 1})}\n\n"
                    existing = part_path.stat().st_size if part_path.is_file() else 0
                    headers = {"User-Agent": f"PerfectOfflineTranslator/{__version__}"}
                    if existing > 0:
                        headers["Range"] = f"bytes={existing}-"
                    with _httpx.Client(follow_redirects=True, timeout=60.0) as hc:
                        with hc.stream("GET", VULGAR_GGUF_URL, headers=headers) as resp:
                            if resp.status_code not in (200, 206):
                                raise RuntimeError(f"Download failed (HTTP {resp.status_code})")
                            resuming = resp.status_code == 206 and existing > 0
                            cl = int(resp.headers.get("content-length") or 0)
                            total = (existing + cl) if (resuming and cl > 0) else (cl or 2_098_468_480)
                            done = existing if resuming else 0
                            mode = "ab" if resuming else "wb"
                            last_pct = -1
                            with part_path.open(mode) as fh:
                                for chunk in resp.iter_bytes(chunk_size=256 * 1024):
                                    if not chunk:
                                        continue
                                    fh.write(chunk)
                                    done += len(chunk)
                                    pct = min(92, int((done / max(total, 1)) * 92))
                                    if pct != last_pct:
                                        last_pct = pct
                                        mb = done / (1024 * 1024)
                                        tot_mb = total / (1024 * 1024)
                                        yield f"data: {json.dumps({'status': f'Downloading Vulgar 4B GGUF: {mb:.0f} / {tot_mb:.0f} MB', 'percent': pct})}\n\n"
                    part_path.replace(gguf_path)

                ollama_bin = _shutil.which("ollama")
                if not ollama_bin:
                    raise RuntimeError("Local 'ollama' CLI not found on PATH. Install Ollama to import the Vulgar GGUF model.")

                yield f"data: {json.dumps({'status': f'Importing into local Ollama as {VULGAR_OLLAMA_MODEL_NAME}...', 'percent': 95})}\n\n"
                modelfile_path = models_dir / "Modelfile.vulgar"
                modelfile_path.write_text(
                    f'FROM "{gguf_path}"\n'
                    'TEMPLATE """{{- range $i, $_ := .Messages }}\n'
                    '{{- $last := eq (len (slice $.Messages $i)) 1 }}\n'
                    '{{- if or (eq .Role "user") (eq .Role "system") }}<start_of_turn>user\n'
                    '{{ .Content }}<end_of_turn>\n'
                    '{{ if $last }}<start_of_turn>model\n'
                    '{{ end }}\n'
                    '{{- else if eq .Role "assistant" }}<start_of_turn>model\n'
                    '{{ .Content }}{{ if not $last }}<end_of_turn>\n'
                    '{{ end }}\n'
                    '{{- end }}\n'
                    '{{- end }}"""\n'
                    'PARAMETER temperature 0.30\n'
                    'PARAMETER top_p 0.90\n'
                    'PARAMETER top_k 64\n'
                    'PARAMETER repeat_penalty 1.06\n'
                    'PARAMETER stop "<end_of_turn>"\n'
                    'PARAMETER stop "<eos>"\n',
                    encoding="utf-8",
                )
                proc = _subprocess.run(
                    [ollama_bin, "create", VULGAR_OLLAMA_MODEL_NAME, "-f", str(modelfile_path)],
                    capture_output=True,
                    text=True,
                    timeout=300,
                )
                if proc.returncode != 0:
                    raise RuntimeError(f"ollama create failed: {(proc.stderr or proc.stdout).strip()[:300]}")
                yield f"data: {json.dumps({'status': '9-Dialect Vulgar model installed (100% offline)!', 'percent': 100, 'done': True})}\n\n"
            except Exception as exc:
                yield f"data: {json.dumps({'error': str(exc), 'done': True}, ensure_ascii=False)}\n\n"

        return Response(
            stream_with_context(generate()),
            mimetype="text/event-stream",
            headers={"Cache-Control": "no-cache", "X-Accel-Buffering": "no"},
        )

    # ---- Opt-in update check (off by default, blocked by Network Lockdown) ----

    @app.route("/api/update/check", methods=["GET"])
    def check_update() -> Response:
        if _is_network_locked():
            return jsonify({"checked": False, "reason": "network_lockdown", "current": __version__})
        if not _is_update_check_enabled():
            return jsonify({"checked": False, "reason": "disabled", "current": __version__})
        with update_lock:
            # One successful request per app run is enough; retry only after a failure.
            if not update_result.get("checked"):
                update_result.clear()
                update_result.update(
                    update_check.check_for_update(__version__, fetch=update_check.fetch_latest_release)
                )
            return jsonify(dict(update_result))

    @app.route("/api/hotkey/suppress", methods=["POST"])
    def hotkey_suppress() -> Response:
        if hotkey_controller is not None:
            body = request.get_json(silent=True) or {}
            text = body.get("text")
            if isinstance(text, str) and text.strip():
                hotkey_controller.suppress_text(text)
        return jsonify({"ok": True})

    # ---- Desktop Lifecycle Heartbeat (auto-exit when desktop app window closes) ----

    @app.route("/api/lifecycle/ping", methods=["POST"])
    def lifecycle_ping() -> Response:
        if desktop_lifecycle is not None:
            body = request.get_json(silent=True) or {}
            client_id = str(body.get("client_id") or "default")[:64]
            desktop_lifecycle.ping(client_id)
        return jsonify({"ok": True, "managed": desktop_lifecycle is not None})

    @app.route("/api/lifecycle/bye", methods=["POST"])
    def lifecycle_bye() -> Response:
        if desktop_lifecycle is not None:
            body = request.get_json(silent=True)
            if not isinstance(body, dict):
                try:
                    body = json.loads(request.get_data(as_text=True) or "{}")
                except Exception:
                    body = {}
            client_id = str((body or {}).get("client_id") or "default")[:64]
            desktop_lifecycle.bye(client_id)
        return jsonify({"ok": True})

    return app


def _parse_translation_request(body: dict[str, Any]) -> TranslationRequest:
    text = body.get("text")
    if not isinstance(text, str):
        raise ValueError("Field 'text' must be a string.")
    target_lang = (body.get("target_lang") or "sk").strip()
    source_lang = (body.get("source_lang") or "auto").strip()
    return TranslationRequest(
        text=text,
        source_lang=source_lang,
        target_lang=target_lang,
        model=body.get("model") or None,
        tone=(body.get("tone") or "neutral").strip(),
        context_note=body.get("context_note") or "",
        glossary=body.get("glossary") if isinstance(body.get("glossary"), dict) else None,
        use_saved_glossary=bool(body.get("use_saved_glossary", True)),
        preserve_code=bool(body.get("preserve_code", True)),
        use_cache=bool(body.get("use_cache", True)),
        save_history=bool(body.get("save_history", True)),
    )


def run_server(
    host: str = DEFAULT_SERVER_HOST,
    port: int = DEFAULT_SERVER_PORT,
    debug: bool = False,
) -> None:
    app = create_app()
    print(f"\n  {__app_name__} v{__version__} — 100% Offline Context-Aware Translator")
    print(f"  Web UI & API: http://{host}:{port}")
    print("  Privacy: Localhost-only, zero cloud traffic.\n")
    app.run(host=host, port=port, debug=debug, threaded=True)
