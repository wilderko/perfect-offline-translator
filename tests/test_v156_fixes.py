"""Unit tests for v1.5.6 Desktop lifecycle resilience, proxy-immune loopback Ollama, and OfflineDictionary."""

from __future__ import annotations

import threading
import time
import unittest
from unittest.mock import patch

from offlinetranslator.desktop_launcher import DesktopLifecycle
from offlinetranslator.offline_dict import OfflineDictionary, is_eligible_query
from offlinetranslator.ollama_client import OllamaClient


SAMPLE_DICT_LINES = [
    "#v1\tWiktionary CC-BY-SA 4.0\ten\tsk\tpt\tpt-BR\tcs\tde\n",
    "plumber\tinštalatér|vodoinštalatér\tcanalizador|encanador\tencanador|canalizador\tinstalatér\tKlempner|Installateur\n",
    "honeymoon\tsvadobná cesta|medové týždne\tlua de mel\tlua de mel\tsvatební cesta|líbánky\tFlitterwochen\n",
    "apple\tjablko\tmaçã\tmaçã\tjablko\tApfel\n",
]


class TestDesktopLifecycleResilience(unittest.TestCase):
    def test_default_heartbeat_timeout_survives_background_throttling(self):
        lc = DesktopLifecycle(lambda: None)
        self.assertGreaterEqual(lc._heartbeat_timeout, 300.0)

    def test_touch_prevents_idle_shutdown_while_active(self):
        fired = threading.Event()
        lc = DesktopLifecycle(fired.set, bye_grace_seconds=0.05, heartbeat_timeout_seconds=0.25)
        lc.ping("tab-1")
        time.sleep(0.15)
        lc.touch()
        # Should still be alive after touch refreshed activity timestamp
        self.assertFalse(fired.is_set())

    def test_bye_triggers_clean_shutdown(self):
        fired = threading.Event()
        lc = DesktopLifecycle(fired.set, bye_grace_seconds=0.05, heartbeat_timeout_seconds=10.0)
        lc.ping("tab-1")
        lc.bye("tab-1")
        self.assertTrue(fired.wait(timeout=1.0))

    def test_ollama_client_disables_env_proxies(self):
        client = OllamaClient()
        captured_kwargs: dict = {}

        class _DummyResp:
            def raise_for_status(self):
                pass

            def json(self):
                return {"version": "0.18.0"}

        class _DummyClient:
            def __init__(self, **kwargs):
                captured_kwargs.update(kwargs)

            def __enter__(self):
                return self

            def __exit__(self, *args):
                return False

            def get(self, url):
                return _DummyResp()

        with patch("offlinetranslator.ollama_client.httpx.Client", _DummyClient):
            res = client.health()
        self.assertTrue(res["online"])
        self.assertIs(captured_kwargs.get("trust_env"), False)


class TestOfflineDictionary(unittest.TestCase):
    def setUp(self):
        self.dct = OfflineDictionary.from_lines(SAMPLE_DICT_LINES)
        assert self.dct is not None

    def test_plumber_and_honeymoon_across_en_ptbr_sk(self):
        r1 = self.dct.lookup("plumber", "en", "sk")
        assert r1 is not None
        self.assertEqual(r1.primary, "inštalatér")
        self.assertIn("vodoinštalatér", r1.alternatives)

        r2 = self.dct.lookup("honeymoon", "en", "sk")
        assert r2 is not None
        self.assertEqual(r2.primary, "svadobná cesta")
        self.assertIn("medové týždne", r2.alternatives)

        r3 = self.dct.lookup("encanador", "pt-BR", "sk")
        assert r3 is not None
        self.assertEqual(r3.primary, "inštalatér")

        r4 = self.dct.lookup("lua de mel", "pt-BR", "sk")
        assert r4 is not None
        self.assertEqual(r4.primary, "svadobná cesta")

        # Brazilian Portuguese preference over European Portuguese for pt-BR target
        r5 = self.dct.lookup("plumber", "en", "pt-BR")
        assert r5 is not None
        self.assertEqual(r5.primary, "encanador")

        r6 = self.dct.lookup("plumber", "en", "pt")
        assert r6 is not None
        self.assertEqual(r6.primary, "canalizador")

    def test_case_preservation_and_sentence_exclusion(self):
        cap = self.dct.lookup("Honeymoon", "en", "sk")
        assert cap is not None
        self.assertEqual(cap.primary, "Svadobná cesta")

        upper = self.dct.lookup("PLUMBER", "en", "sk")
        assert upper is not None
        self.assertEqual(upper.primary, "INŠTALATÉR")

        self.assertFalse(is_eligible_query("The plumber fixed the sink."))
        self.assertFalse(is_eligible_query("a"))
        self.assertIsNone(self.dct.lookup("The plumber fixed the sink.", "en", "sk"))

    def test_single_word_language_disambiguation(self):
        self.assertEqual(self.dct.detect_language_for_short_term("encanador", "sk"), "pt")
        self.assertEqual(self.dct.detect_language_for_short_term("lua de mel", "sk"), "pt")
        self.assertEqual(self.dct.detect_language_for_short_term("plumber", "sk"), "en")
        self.assertEqual(self.dct.detect_language_for_short_term("inštalatér", "en"), "sk")


if __name__ == "__main__":
    unittest.main()
