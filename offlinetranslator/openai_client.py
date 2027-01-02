"""OpenAI-compatible chat-completions client.

Duck-types the exact interface the :class:`TranslationEngine` and the Flask server
already drive through :class:`~offlinetranslator.ollama_client.OllamaClient`, so it
can be swapped in as `TranslationEngine(ollama=OpenAIClient(...))` with zero engine
changes. It works against any OpenAI-compatible endpoint (local llama.cpp / vLLM /
LM Studio servers, or explicitly configured OpenAI / OpenRouter / Groq endpoints)
and supports an auth-proxy via a Bearer API key.

Unlike Ollama, this API cannot pull model weights into a local runtime. It can only
*recommend* which offline model to pull — hence :meth:`pull_model_stream` refuses and
points the user back at local Ollama.
"""

from __future__ import annotations

import json
import time
from pathlib import Path
from typing import Any, Generator

import httpx

from .config import DATA_DIR, DEFAULT_OPENAI_BASE_URL
from .ollama_client import (
    ModelInfo,
    OfflineViolationError,
    OllamaConnectionError,
    _THINK_TAG_RE,
    _filter_think_stream,
    build_model_info,
    is_loopback_ollama_url,
    select_default,
)


def _normalize_openai_base_url(base_url: str) -> str:
    """Return the OpenAI v1 API root.

    OpenAI and compatible local/remote servers (llama.cpp ``llama-server``, vLLM,
    LM Studio, OpenRouter, Groq) expose the chat-completions API under a ``/v1`` root,
    so the endpoint is normalised to ``<host>/v1``: a trailing ``/v1`` or ``/v1/`` is
    stripped and re-added, so both ``http://127.0.0.1:8080`` and
    ``http://127.0.0.1:8080/v1`` normalise to the same root.
    """
    base = (base_url or "").strip().rstrip("/")
    lowered = base.lower()
    for suffix in ("/v1/", "/v1"):
        if lowered.endswith(suffix):
            base = base[: -len(suffix)].rstrip("/")
            break
    if not base:
        return DEFAULT_OPENAI_BASE_URL
    return f"{base}/v1"


class OpenAIClient:
    """HTTP client talking to any OpenAI-compatible chat-completions endpoint."""

    def __init__(
        self,
        base_url: str | None = None,
        api_key: str | None = None,
        model: str | None = None,
        timeout: float = 300.0,
        data_dir: Path | str | None = None,
    ) -> None:
        self._data_dir = Path(data_dir) if data_dir is not None else DATA_DIR
        if base_url is None or api_key is None or model is None:
            from .config import load_ollama_config

            cfg = load_ollama_config(data_dir)
            if base_url is None:
                base_url = cfg["openai_base_url"]
            if api_key is None:
                api_key = cfg["openai_api_key"]
            if model is None:
                model = cfg["openai_model"]

        self.base_url = _normalize_openai_base_url(base_url)
        self.api_key = (api_key or "").strip()
        self.default_model = (model or "").strip()
        self.timeout = timeout

        parsed = httpx.URL(self.base_url)
        if parsed.scheme not in {"http", "https"} or not parsed.host:
            raise ValueError(
                f"Invalid OpenAI-compatible URL {base_url!r}: expected an http:// or https:// host."
            )

    def _is_network_locked(self) -> bool:
        return (self._data_dir / ".network_lockdown").is_file()

    def _assert_network_allowed(self) -> None:
        """Enforce Offline Network Lockdown dynamically before any outbound HTTP call."""
        if self._is_network_locked() and not is_loopback_ollama_url(self.base_url):
            raise OfflineViolationError(
                f"Offline Network Lockdown is ON — non-loopback OpenAI-compatible endpoint "
                f"{self.base_url!r} is blocked. Switch to a local loopback server or disable Lockdown."
            )

    def _client(self, timeout: float | None) -> httpx.Client:
        """Build an httpx client, attaching a Bearer token when an api_key is set."""
        headers = {"Authorization": f"Bearer {self.api_key}"} if self.api_key else {}
        return httpx.Client(
            timeout=timeout,
            trust_env=False,
            follow_redirects=False,
            headers=headers,
        )

    def health(self) -> dict[str, Any]:
        """Check the endpoint is reachable via GET /v1/models."""
        try:
            self._assert_network_allowed()
            with self._client(3.0) as client:
                r = client.get(f"{self.base_url}/models")
                r.raise_for_status()
                r.json()
            return {
                "online": True,
                "backend": "openai",
                "version": "openai-compatible",
                "host": self.base_url,
                "default_model": self.default_model,
            }
        except Exception as exc:
            return {
                "online": False,
                "backend": "openai",
                "error": str(exc),
                "host": self.base_url,
            }

    def list_models(self) -> list[ModelInfo]:
        """Return the models advertised by GET /v1/models."""
        self._assert_network_allowed()
        try:
            with self._client(10.0) as client:
                r = client.get(f"{self.base_url}/models")
                r.raise_for_status()
                payload = r.json()
        except OfflineViolationError:
            raise
        except httpx.ConnectError as exc:
            raise OllamaConnectionError(
                f"Cannot reach OpenAI-compatible endpoint at {self.base_url}. ({exc})"
            ) from exc
        except Exception as exc:
            raise OllamaConnectionError(
                f"Cannot list models from OpenAI-compatible endpoint at {self.base_url}. ({exc})"
            ) from exc

        models: list[ModelInfo] = []
        for entry in (payload.get("data") or []) if isinstance(payload, dict) else []:
            if not isinstance(entry, dict):
                continue
            name = (entry.get("id") or entry.get("name") or "").strip()
            if not name:
                continue
            # Same evaluation as Ollama: classify advertised model ids identically
            # (embedding-only / translation-specialized / thinking) so the UI and
            # default ranking behave consistently regardless of backend.
            models.append(
                build_model_info(
                    name=name,
                    size_bytes=0,
                    parameter_size=entry.get("parameter_size") or "",
                    quantization="",
                    family=entry.get("family") or "",
                    capabilities=tuple(entry.get("capabilities") or ()),
                    is_cloud=False,
                    remote_host=self.base_url,
                )
            )
        return models

    def pick_default_model(self) -> str:
        """Return the configured model, else the highest-ranked one the endpoint advertises.

        No OpenAI product name is assumed: with no model configured the app falls back to
        the same ranking Ollama uses over whatever ids the endpoint returns.
        """
        self._assert_network_allowed()
        if self.default_model:
            return self.default_model
        try:
            usable = [m for m in self.list_models() if m.is_usable_offline_translator]
        except OllamaConnectionError as exc:
            raise OllamaConnectionError(
                "No model configured and the endpoint is unreachable. "
                "Set a model in Settings (or OFFLINETRANSLATOR_OPENAI_MODEL)."
            ) from exc
        return select_default(
            usable,
            "No model is configured and the endpoint advertises no usable model. Set a model in Settings.",
        )

    def assert_offline_model(self, model_name: str) -> ModelInfo | None:
        """Enforce Offline Network Lockdown on remote endpoints; otherwise allow chosen model."""
        self._assert_network_allowed()
        return None

    def chat_stream(
        self,
        model: str,
        messages: list[dict[str, str]],
        *,
        temperature: float = 0.2,
        disable_thinking: bool = True,
        num_predict: int | None = None,
    ) -> Generator[dict[str, Any], None, None]:
        """Stream a chat completion from an OpenAI-compatible endpoint.

        Ollama-specific knobs (`disable_thinking`, `top_k`, `repeat_penalty`) have no
        OpenAI equivalent and are ignored; `num_predict` maps to `max_tokens`.
        """
        self._assert_network_allowed()
        model = model or self.pick_default_model()
        base_payload: dict[str, Any] = {
            "model": model,
            "messages": messages,
            "temperature": temperature,
            "top_p": 0.9,
            "stream": True,
            "stream_options": {"include_usage": True},
        }
        if num_predict is not None:
            base_payload["max_tokens"] = int(num_predict)

        started = time.perf_counter()
        in_think = False
        pending = ""
        eval_count = 0

        try:
            with self._client(self.timeout) as client:
                payload = dict(base_payload)
                for attempt in range(2):
                    with client.stream(
                        "POST",
                        f"{self.base_url}/chat/completions",
                        json=payload,
                        headers={"Accept": "text/event-stream"},
                    ) as resp:
                        if resp.status_code >= 400:
                            body = resp.read().decode("utf-8", errors="replace")
                            if (
                                attempt == 0
                                and resp.status_code in (400, 422)
                                and "stream_options" in payload
                                and "stream_options" in body.lower()
                            ):
                                payload.pop("stream_options", None)
                                continue
                            raise OllamaConnectionError(
                                f"OpenAI-compatible endpoint error ({resp.status_code}): {body[:500]}"
                            )
                        for line in resp.iter_lines():
                            if not line:
                                continue
                            line = line.strip()
                            if not line.startswith("data:"):
                                continue
                            data = line[len("data:"):].strip()
                            if data == "[DONE]":
                                break
                            try:
                                chunk = json.loads(data)
                            except json.JSONDecodeError:
                                continue
                            choices = chunk.get("choices") or []
                            if choices:
                                delta = choices[0].get("delta") or {}
                                raw_token = delta.get("content") or ""
                                if raw_token:
                                    clean, in_think, pending = _filter_think_stream(
                                        raw_token, in_think, pending
                                    )
                                    if clean:
                                        yield {"type": "token", "text": clean}
                            usage = chunk.get("usage")
                            if usage and usage.get("completion_tokens") is not None:
                                eval_count = int(usage.get("completion_tokens") or 0)
                        if pending and not in_think:
                            yield {"type": "token", "text": pending}
                        break
        except OfflineViolationError:
            raise
        except OllamaConnectionError:
            raise
        except httpx.HTTPError as exc:
            raise OllamaConnectionError(
                f"Cannot connect to OpenAI-compatible endpoint at {self.base_url}. ({exc})"
            ) from exc

        duration_ms = int((time.perf_counter() - started) * 1000)
        tps = round(eval_count / (duration_ms / 1000.0), 2) if duration_ms > 0 and eval_count else 0.0
        yield {
            "type": "done",
            "eval_count": eval_count,
            "tokens_per_sec": tps,
            "duration_ms": duration_ms,
        }

    def chat(
        self,
        model: str,
        messages: list[dict[str, str]],
        *,
        temperature: float = 0.2,
        disable_thinking: bool = True,
        num_predict: int | None = None,
    ) -> tuple[str, dict[str, Any]]:
        """Non-streaming convenience wrapper around chat_stream."""
        parts: list[str] = []
        stats: dict[str, Any] = {}
        for event in self.chat_stream(
            model,
            messages,
            temperature=temperature,
            disable_thinking=disable_thinking,
            num_predict=num_predict,
        ):
            if event["type"] == "token":
                parts.append(event["text"])
            elif event["type"] == "done":
                stats = event
        text = _THINK_TAG_RE.sub("", "".join(parts)).strip()
        return text, stats

    def pull_model_stream(self, model_name: str) -> Generator[dict[str, Any], None, None]:
        """OpenAI-compatible endpoints cannot pull weights. Point the user at local Ollama.

        The model name is still echoed so the UI can surface it as a pull *recommendation*.
        """
        raise OllamaConnectionError(
            f"OpenAI-compatible endpoints cannot pull models. "
            f"To use {model_name!r} fully offline, pull it into your local Ollama "
            "(switch the backend to Ollama in Settings and pull there)."
        )
