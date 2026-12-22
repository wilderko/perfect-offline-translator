"""Ultra-fast 100% offline multilingual dictionary (Wiktionary CC-BY-SA 4.0) for instant single-word lookups."""

from __future__ import annotations

import gzip
import sys
import threading
from dataclasses import dataclass
from pathlib import Path

from .config import BASE_DIR


@dataclass(frozen=True)
class DictLookupResult:
    primary: str
    alternatives: list[str]
    source_lang: str
    target_lang: str


_DISALLOWED_CHARS = set("\n\r\t.!?:;()[]{}\",/\\@#$%^&*_+=<>~`|")


def is_eligible_query(raw: str) -> bool:
    s = (raw or "").strip()
    if len(s) < 2 or len(s) > 42:
        return False
    if any(ch in _DISALLOWED_CHARS or ch.isdigit() for ch in s):
        return False
    words = s.split()
    if not words or len(words) > 3:
        return False
    return any(ch.isalpha() for ch in s)


def _norm_lang(code: str) -> str:
    return (code or "").strip().replace("_", "-").lower()


def _apply_case(source: str, target: str) -> str:
    if not target:
        return target
    letters = [ch for ch in source if ch.isalpha()]
    if len(letters) >= 2 and all(ch.isupper() for ch in letters):
        return target.upper()
    if letters and letters[0].isupper() and target[0].islower():
        return target[0].upper() + target[1:]
    return target


def _extract_col(line: str, target_col: int) -> str:
    parts = line.split("\t")
    if 0 <= target_col < len(parts):
        return parts[target_col]
    return ""


class OfflineDictionary:
    """Lazy-loaded compact concept-aligned dictionary covering major European/global language pairs."""

    def __init__(self, lang_cols: list[str], rows: list[str]) -> None:
        self._lang_cols = [c.lower() for c in lang_cols]
        self._col_by_lang = {c: i for i, c in enumerate(self._lang_cols)}
        self._rows = rows
        self._index_cache: dict[int, dict[str, list[int]]] = {}
        self._lock = threading.Lock()

    @classmethod
    def from_gzip_file(cls, path: Path) -> OfflineDictionary | None:
        if not path.is_file():
            return None
        try:
            with gzip.open(path, "rt", encoding="utf-8") as fh:
                return cls.from_lines(fh)
        except Exception:
            return None

    @classmethod
    def from_lines(cls, lines) -> OfflineDictionary | None:
        it = iter(lines)
        try:
            header = next(it).rstrip("\r\n")
        except StopIteration:
            return None
        if not header.startswith("#v1\t"):
            return None
        parts = header.split("\t")
        if len(parts) < 4:
            return None
        lang_cols = [p.strip().lower() for p in parts[2:]]
        rows = [ln.rstrip("\r\n") for ln in it if ln and not ln.startswith("#")]
        if not rows:
            return None
        return cls(lang_cols, rows)

    def _index_for_col(self, col_idx: int) -> dict[str, list[int]]:
        with self._lock:
            cached = self._index_cache.get(col_idx)
            if cached is not None:
                return cached
            idx: dict[str, list[int]] = {}
            for row_idx, line in enumerate(self._rows):
                cell = _extract_col(line, col_idx)
                if not cell:
                    continue
                for term in cell.split("|"):
                    key = term.strip().lower()
                    if not key:
                        continue
                    bucket = idx.get(key)
                    if bucket is None:
                        idx[key] = [row_idx]
                    elif len(bucket) < 4 and bucket[-1] != row_idx:
                        bucket.append(row_idx)
            self._index_cache[col_idx] = idx
            return idx

    def _resolve_source_cols(self, lang_code: str) -> list[int]:
        norm = _norm_lang(lang_code)
        out: list[int] = []
        if norm in self._col_by_lang:
            out.append(self._col_by_lang[norm])
        base = norm.split("-")[0]
        if base in self._col_by_lang and self._col_by_lang[base] not in out:
            out.append(self._col_by_lang[base])
        if base == "pt" and "pt-br" in self._col_by_lang and self._col_by_lang["pt-br"] not in out:
            out.append(self._col_by_lang["pt-br"])
        return out

    def _resolve_target_cols(self, lang_code: str) -> list[int]:
        norm = _norm_lang(lang_code)
        out: list[int] = []
        if norm in self._col_by_lang:
            out.append(self._col_by_lang[norm])
        base = norm.split("-")[0]
        if base in self._col_by_lang and self._col_by_lang[base] not in out:
            out.append(self._col_by_lang[base])
        return out

    def lookup(self, raw_text: str, source_lang: str, target_lang: str) -> DictLookupResult | None:
        if not is_eligible_query(raw_text):
            return None
        src_cols = self._resolve_source_cols(source_lang)
        tgt_cols = self._resolve_target_cols(target_lang)
        if not src_cols or not tgt_cols:
            return None
        if _norm_lang(source_lang).split("-")[0] == _norm_lang(target_lang).split("-")[0]:
            return None

        trimmed = raw_text.strip()
        key = trimmed.lower()
        row_ids: list[int] = []
        seen_rows: set[int] = set()
        for sc in src_cols:
            for r in self._index_for_col(sc).get(key, ()):
                if r not in seen_rows:
                    seen_rows.add(r)
                    row_ids.append(r)
        if not row_ids:
            return None

        collected: list[str] = []
        seen_terms: set[str] = set()
        for r in row_ids:
            line = self._rows[r]
            cell = ""
            for tc in tgt_cols:
                c = _extract_col(line, tc)
                if c:
                    cell = c
                    break
            if not cell:
                continue
            for term in cell.split("|"):
                clean = term.strip()
                if clean and clean.lower() not in seen_terms:
                    seen_terms.add(clean.lower())
                    collected.append(_apply_case(trimmed, clean))
                    if len(collected) >= 5:
                        break
            if len(collected) >= 5:
                break

        if not collected:
            return None
        return DictLookupResult(
            primary=collected[0],
            alternatives=collected[1:4],
            source_lang=source_lang,
            target_lang=target_lang,
        )

    def detect_language_for_short_term(self, raw_text: str, target_lang: str) -> str | None:
        if not is_eligible_query(raw_text):
            return None
        key = raw_text.strip().lower()
        target_base = _norm_lang(target_lang).split("-")[0]
        matched: set[str] = set()
        for col_idx, code in enumerate(self._lang_cols):
            base = code.split("-")[0]
            if base == target_base:
                continue
            if key in self._index_for_col(col_idx):
                matched.add(base)
                if len(matched) > 1:
                    return None
        return next(iter(matched)) if len(matched) == 1 else None


_DEFAULT_LOCK = threading.Lock()
_DEFAULT_DICT: OfflineDictionary | None = None
_DEFAULT_TRIED = False


def _candidate_dict_paths() -> list[Path]:
    paths: list[Path] = [
        Path(__file__).resolve().parent / "data" / "offline_dict.tsv.gz",
        BASE_DIR / "offlinetranslator" / "data" / "offline_dict.tsv.gz",
        BASE_DIR / "static" / "dict" / "offline_dict.tsv.gz",
    ]
    meipass = getattr(sys, "_MEIPASS", None)
    if meipass:
        mp = Path(meipass)
        paths.insert(0, mp / "offlinetranslator" / "data" / "offline_dict.tsv.gz")
        paths.insert(1, mp / "static" / "dict" / "offline_dict.tsv.gz")
    return paths


def get_offline_dictionary() -> OfflineDictionary | None:
    global _DEFAULT_DICT, _DEFAULT_TRIED
    if _DEFAULT_TRIED:
        return _DEFAULT_DICT
    with _DEFAULT_LOCK:
        if _DEFAULT_TRIED:
            return _DEFAULT_DICT
        _DEFAULT_TRIED = True
        for p in _candidate_dict_paths():
            loaded = OfflineDictionary.from_gzip_file(p)
            if loaded is not None:
                _DEFAULT_DICT = loaded
                break
        return _DEFAULT_DICT
