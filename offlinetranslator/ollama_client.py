"""Local-only Ollama client with strict offline privacy guardrails."""

from __future__ import annotations

import json
import re
from dataclasses import dataclass
from pathlib import Path
from typing import Any, Generator
from urllib.parse import urlparse

import httpx

from .config import load_ollama_config

_LOOPBACK_HOSTS = {"127.0.0.1", "localhost", "::1"}
_THINK_TAG_RE = re.compile(r"<think>.*?</think>", re.DOTALL)

# Hugging Face converts the Jinja chat template of the Hy-MT 1.8B GGUFs into a broken Ollama
# template without a prompt slot, so the model never sees the text and answers with nonsense.
# This is Tencent's official template in Ollama syntax (Ollama adds the BOS token itself).
_HYMT_TOKEN_PREFIX = "<｜hy_"
_HYMT_TEMPLATE = (
    "{{ if .System }}{{ .System }}<｜hy_place▁holder▁no▁3｜>{{ end }}"
    "{{ if .Prompt }}<｜hy_User｜>{{ .Prompt }}{{ end }}"
    "<｜hy_Assistant｜>{{ .Response }}<｜hy_place▁holder▁no▁2｜>"
)
_HYMT_STOP_TOKENS = ["<｜hy_place▁holder▁no▁2｜>", "<｜hy_place▁holder▁no▁8｜>"]


class OfflineViolationError(RuntimeError):
    """Raised when a remote Ollama host or cloud-routed model is requested."""


class OllamaConnectionError(RuntimeError):
    """Raised when the local Ollama daemon is unreachable."""


@dataclass(frozen=True)
class ModelInfo:
    name: str
    size_bytes: int
    parameter_size: str
    quantization: str
    family: str
    capabilities: tuple[str, ...]
    is_cloud: bool
    is_embedding_only: bool
    is_translation_specialized: bool
    supports_thinking: bool
    remote_host: str = ""

    @property
    def is_usable_offline_translator(self) -> bool:
        return (not self.is_cloud) and (not self.is_embedding_only)

    @property
    def size_gb(self) -> float:
        return round(self.size_bytes / (1024**3), 2)

    def to_dict(self) -> dict[str, Any]:
        return {
            "name": self.name,
            "size_bytes": self.size_bytes,
            "size_gb": self.size_gb,
            "parameter_size": self.parameter_size,
            "quantization": self.quantization,
            "family": self.family,
            "capabilities": list(self.capabilities),
            "is_cloud": self.is_cloud,
            "is_embedding_only": self.is_embedding_only,
            "is_translation_specialized": self.is_translation_specialized,
            "supports_thinking": self.supports_thinking,
            "usable": self.is_usable_offline_translator,
            "remote_host": self.remote_host,
        }


def is_cloud_model_entry(entry: dict[str, Any]) -> bool:
    """Detect whether an Ollama model entry proxies to a remote cloud service."""
    name = (entry.get("name") or "").lower()
    if entry.get("remote_host") or entry.get("remote_model"):
        return True
    if name.endswith(":cloud") or "-cloud" in name:
        return True
    # Tiny manifest-only stubs (< 1 MB) are cloud pointers, not real local GGUF weights
    size = entry.get("size") or 0
    if 0 < size < 1_000_000:
        return True
    return False


def detect_model_profile(model_name: str, family: str = "") -> str:
    """Identify prompt family: 'vulgar_sk_cz', 'translategemma', 'hymt', or 'llm'."""
    low = (model_name or "").lower()
    fam = (family or "").lower()
    if "vulgar" in low:
        return "vulgar_sk_cz"
    if "translategemma" in low:
        return "translategemma"
    if "hy-mt" in low or "hunyuan-mt" in low or "hymt" in low:
        return "hymt"
    if "qwen-mt" in low:
        return "llm"
    if "gemma" in fam and "translate" in low:
        return "translategemma"
    return "llm"


def build_model_info(
    name: str,
    size_bytes: int,
    parameter_size: str,
    quantization: str,
    family: str,
    capabilities: tuple[str, ...],
    *,
    is_cloud: bool,
    remote_host: str = "",
) -> ModelInfo:
    """Classify a model entry with the SAME evaluation both backends use.

    Ollama and OpenAI-compatible endpoints advertise models differently, but the flags
    that drive the UI (embedding-only, translation-specialized, thinking) and default
    ranking must agree, so both clients funnel their entries through this one helper.
    """
    caps = tuple(capabilities or ())
    low = (name or "").lower()
    is_embed = (
        ("embedding" in caps and "completion" not in caps)
        or ("embed" in low and "completion" not in caps)
    )
    specialized = detect_model_profile(name, family) in {"translategemma", "hymt"}
    supports_thinking = "thinking" in caps or any(
        tag in low for tag in ("qwen4", "qwen3", "deepseek-r1", "qwq")
    )
    return ModelInfo(
        name=name,
        size_bytes=int(size_bytes or 0),
        parameter_size=parameter_size or "",
        quantization=quantization or "",
        family=family or "",
        capabilities=caps,
        is_cloud=is_cloud,
        is_embedding_only=is_embed,
        is_translation_specialized=specialized,
        supports_thinking=supports_thinking,
        remote_host=remote_host or "",
    )


def rank_model(m: ModelInfo) -> tuple[int, int, int]:
    """Priority for auto-selecting a default translation model (shared by both backends)."""
    low = m.name.lower()
    if "vulgar" in low:
        return (9, 0, m.size_bytes)
    if "translategemma:4b" in low:
        return (0, 0, m.size_bytes)
    if "translategemma" in low:
        return (1, 0, m.size_bytes)
    if m.is_translation_specialized:
        return (2, 0, m.size_bytes)
    if "qwen4" in low and ("abliterated" in low or "uncensored" in low):
        return (3, 0, m.size_bytes)
    return (4, 0, m.size_bytes)


def select_default(usable: list[ModelInfo], error_msg: str) -> str:
    """Return the highest-ranked usable model name, or raise OllamaConnectionError."""
    if not usable:
        raise OllamaConnectionError(error_msg)
    return sorted(usable, key=rank_model)[0].name


def _is_broken_hymt_template(template: str) -> bool:
    """True for a Hy-MT 1.8B template that has no slot for the user's text."""
    has_prompt_slot = re.search(r"{{-?\s*(\.Prompt|\$?\.Content|\$\w+\.Content)\b", template) is not None
    return _HYMT_TOKEN_PREFIX in template and not has_prompt_slot


def is_loopback_ollama_url(url: str) -> bool:
    parsed = urlparse((url or "").strip())
    return (parsed.hostname or "").lower() in _LOOPBACK_HOSTS


class OllamaClient:
    """HTTP client talking to a local (or, when explicitly enabled, self-hosted) Ollama server."""

    def __init__(
        self,
        base_url: str | None = None,
        allow_non_loopback: bool | None = None,
        api_key: str | None = None,
        timeout: float = 300.0,
        data_dir: Path | str | None = None,
    ) -> None:
        if base_url is None or allow_non_loopback is None or api_key is None:
            cfg = load_ollama_config(data_dir)
            base_url = base_url if base_url is not None else cfg["host"]
            allow_non_loopback = allow_non_loopback if allow_non_loopback is not None else cfg["allow_remote"]
            api_key = api_key if api_key is not None else cfg["api_key"]
        self.base_url = base_url.strip().rstrip("/")
        self.api_key = (api_key or "").strip()
        self.timeout = timeout
        parsed = urlparse(self.base_url)
        host = (parsed.hostname or "").lower()
        if parsed.scheme not in {"http", "https"} or not host:
            raise ValueError(f"Invalid Ollama URL {self.base_url!r}: expected http:// or https:// host.")
        if not allow_non_loopback and host not in _LOOPBACK_HOSTS:
            raise OfflineViolationError(
                f"Refusing to connect to non-local Ollama host {self.base_url!r}. "
                "Perfect Offline Translator enforces 100% offline loopback operation."
            )

    def _client(self, timeout: float | None) -> httpx.Client:
        """Build an httpx client, attaching a Bearer token when an api_key is set."""
        headers = {"Authorization": f"Bearer {self.api_key}"} if self.api_key else {}
        return httpx.Client(timeout=timeout, trust_env=False, headers=headers)

    def health(self) -> dict[str, Any]:
        """Check if Ollama daemon is up and return version info."""
        try:
            with self._client(3.0) as client:
                r = client.get(f"{self.base_url}/api/version")
                r.raise_for_status()
                data = r.json()
                return {"online": True, "version": data.get("version", "unknown"), "host": self.base_url}
        except Exception as exc:
            return {"online": False, "error": str(exc), "host": self.base_url}

    def list_models(self) -> list[ModelInfo]:
        """Return all models known to Ollama with offline/cloud classification."""
        try:
            with self._client(5.0) as client:
                r = client.get(f"{self.base_url}/api/tags")
                r.raise_for_status()
                payload = r.json()
        except Exception as exc:
            raise OllamaConnectionError(
                f"Cannot reach local Ollama at {self.base_url}. Is 'ollama serve' running? ({exc})"
            ) from exc

        models: list[ModelInfo] = []
        for entry in payload.get("models", []):
            details = entry.get("details") or {}
            models.append(
                build_model_info(
                    name=entry.get("name", ""),
                    size_bytes=entry.get("size") or 0,
                    parameter_size=details.get("parameter_size") or "",
                    quantization=details.get("quantization_level") or "",
                    family=details.get("family") or "",
                    capabilities=tuple(entry.get("capabilities") or ()),
                    is_cloud=is_cloud_model_entry(entry),
                    remote_host=entry.get("remote_host") or "",
                )
            )
        return models

    def pick_default_model(self) -> str:
        """Pick the best available strictly-offline local model for translation."""
        usable = [m for m in self.list_models() if m.is_usable_offline_translator]
        return select_default(
            usable,
            "No local offline models found in Ollama. Run: ollama pull translategemma:4b",
        )

    def assert_offline_model(self, model_name: str) -> ModelInfo | None:
        """Verify the chosen model is strictly local and never cloud-routed."""
        if model_name.lower().endswith(":cloud") or "-cloud" in model_name.lower():
            raise OfflineViolationError(
                f"Model {model_name!r} is a cloud-routed model and is blocked in offline mode."
            )
        try:
            models = self.list_models()
        except OllamaConnectionError:
            return None
        for m in models:
            if m.name == model_name or m.name == f"{model_name}:latest":
                if m.is_cloud:
                    raise OfflineViolationError(
                        f"Model {m.name!r} routes to remote host {m.remote_host!r} and is blocked."
                    )
                if m.is_embedding_only:
                    raise ValueError(
                        f"Model {m.name!r} is an embedding model and cannot generate translations."
                    )
                return m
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
        """Stream chat completion chunks from local Ollama, stripping any <think> tags."""
        self.assert_offline_model(model)
        self._repair_hymt_template(model)

        low_name = (model or "").lower()
        is_vulgar = "vulgar" in low_name
        is_tg = not is_vulgar and (
            "translategemma" in low_name or "hy-mt" in low_name or "hymt" in low_name or "hunyuan-mt" in low_name
        )
        options: dict[str, Any] = {
            "temperature": max(temperature, 0.30) if is_vulgar else (min(temperature, 0.05) if is_tg else temperature),
            "top_p": 0.90 if is_vulgar else (0.95 if is_tg else 0.9),
            "top_k": 64 if (is_tg or is_vulgar) else 40,
            "repeat_penalty": 1.06 if is_vulgar else (1.0 if is_tg else 1.05),
        }
        if num_predict is not None:
            options["num_predict"] = num_predict

        payload: dict[str, Any] = {
            "model": model,
            "messages": messages,
            "stream": True,
            "options": options,
        }
        if disable_thinking:
            payload["think"] = False

        in_think = False
        pending = ""

        try:
            with self._client(self.timeout) as client:
                with client.stream("POST", f"{self.base_url}/api/chat", json=payload) as resp:
                    if resp.status_code >= 400:
                        body = resp.read().decode("utf-8", errors="replace")
                        raise OllamaConnectionError(f"Ollama error ({resp.status_code}): {body}")
                    for line in resp.iter_lines():
                        if not line:
                            continue
                        chunk = json.loads(line)
                        msg = chunk.get("message") or {}
                        raw_token = msg.get("content") or ""
                        if raw_token:
                            clean_token, in_think, pending = _filter_think_stream(
                                raw_token, in_think, pending
                            )
                            if clean_token:
                                yield {"type": "token", "text": clean_token}
                        if chunk.get("done"):
                            if pending and not in_think:
                                yield {"type": "token", "text": pending}
                            eval_count = int(chunk.get("eval_count") or 0)
                            eval_dur_ns = int(chunk.get("eval_duration") or 0)
                            total_dur_ns = int(chunk.get("total_duration") or 0)
                            tps = (
                                round(eval_count / (eval_dur_ns / 1e9), 2)
                                if eval_dur_ns > 0
                                else 0.0
                            )
                            yield {
                                "type": "done",
                                "eval_count": eval_count,
                                "tokens_per_sec": tps,
                                "duration_ms": int(total_dur_ns / 1e6),
                            }
                            return
        except httpx.ConnectError as exc:
            raise OllamaConnectionError(
                f"Cannot connect to local Ollama at {self.base_url}. Install Ollama (https://ollama.com/download) or start it with: ollama serve"
            ) from exc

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

    def _repair_hymt_template(self, model_name: str) -> None:
        """Replace the broken template of an installed Hy-MT 1.8B model (local, reuses the weights)."""
        if detect_model_profile(model_name) != "hymt":
            return
        try:
            with self._client(self.timeout) as client:
                shown = client.post(f"{self.base_url}/api/show", json={"model": model_name})
                if shown.status_code >= 400 or not _is_broken_hymt_template(shown.json().get("template") or ""):
                    return
                created = client.post(
                    f"{self.base_url}/api/create",
                    json={
                        "model": model_name,
                        "from": model_name,
                        "template": _HYMT_TEMPLATE,
                        "parameters": {"stop": _HYMT_STOP_TOKENS},
                        "stream": False,
                    },
                )
        except httpx.ConnectError:
            return  # Ollama is down: the caller's own request reports that.
        if created.status_code >= 400:
            raise OllamaConnectionError(
                f"Could not repair the prompt template of {model_name!r} ({created.status_code}): {created.text}"
            )

    def pull_model_stream(self, model_name: str) -> Generator[dict[str, Any], None, None]:
        """Stream progress while pulling an offline model into local Ollama (requires internet during pull only)."""
        if model_name.lower().endswith(":cloud") or "-cloud" in model_name.lower():
            raise OfflineViolationError("Refusing to pull a cloud-routed model.")
        payload = {"name": model_name, "stream": True}
        with self._client(None) as client:
            with client.stream("POST", f"{self.base_url}/api/pull", json=payload) as resp:
                if resp.status_code == 412:
                    raise OllamaConnectionError(
                        f"Model {model_name!r} requires a newer version of Ollama. "
                        "Update with: curl -fsSL https://ollama.com/install.sh | sh"
                    )
                if resp.status_code >= 400:
                    body = resp.read().decode("utf-8", errors="replace")
                    raise OllamaConnectionError(f"Pull failed ({resp.status_code}): {body}")
                for line in resp.iter_lines():
                    if not line:
                        continue
                    data = json.loads(line)
                    total = data.get("total") or 0
                    completed = data.get("completed") or 0
                    pct = round((completed / total) * 100, 1) if total > 0 else None
                    yield {
                        "status": data.get("status", ""),
                        "completed": completed,
                        "total": total,
                        "percent": pct,
                    }
        self._repair_hymt_template(model_name)


def _filter_think_stream(
    token: str, in_think: bool, pending: str
) -> tuple[str, bool, str]:
    """Filter <think>...</think> spans cleanly even when tags split across chunks."""
    buf = pending + token
    out: list[str] = []

    while buf:
        if in_think:
            end_idx = buf.find("</think>")
            if end_idx != -1:
                buf = buf[end_idx + len("</think>") :]
                in_think = False
            else:
                # Keep tail in case </think> is partially present
                keep = min(len(buf), len("</think>") - 1)
                return "".join(out), True, buf[-keep:]
        else:
            start_idx = buf.find("<think>")
            if start_idx != -1:
                out.append(buf[:start_idx])
                buf = buf[start_idx + len("<think>") :]
                in_think = True
            else:
                # Check if buf ends with a prefix of "<think>"
                partial = 0
                for n in range(min(len(buf), len("<think>") - 1), 0, -1):
                    if "<think>".startswith(buf[-n:]):
                        partial = n
                        break
                if partial:
                    out.append(buf[:-partial])
                    return "".join(out), False, buf[-partial:]
                out.append(buf)
                buf = ""

    return "".join(out), in_think, ""
