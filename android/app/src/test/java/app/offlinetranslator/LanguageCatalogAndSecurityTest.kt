package app.offlinetranslator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import app.offlinetranslator.engine.LanguageCatalog
import app.offlinetranslator.engine.LocalInferenceEngine
import app.offlinetranslator.engine.PromptBuilder
import app.offlinetranslator.engine.PromptRequest
import app.offlinetranslator.engine.TtsVoiceCatalog
import app.offlinetranslator.ui.ProjectLinks

class LanguageCatalogAndSecurityTest {

    @Test
    fun all55LanguagesResolveRoundTripCaseInsensitively() {
        assertEquals(55, LanguageCatalog.languages.size)
        for (lang in LanguageCatalog.languages) {
            assertEquals("Exact code failed for ${lang.code}", lang.code, LanguageCatalog.find(lang.code).code)
            assertEquals("Lowercase failed for ${lang.code}", lang.code, LanguageCatalog.find(lang.code.lowercase()).code)
            assertEquals("Uppercase failed for ${lang.code}", lang.code, LanguageCatalog.find(lang.code.uppercase()).code)
        }
        // Explicitly verify previously broken regional locales
        assertEquals("es-MX", LanguageCatalog.find("es-MX").code)
        assertEquals("Spanish (Mexico)", LanguageCatalog.find("es-MX").nameEn)
        assertEquals("fr-CA", LanguageCatalog.find("fr-CA").code)
        assertEquals("French (Canada)", LanguageCatalog.find("fr-CA").nameEn)
        assertEquals("pt-BR", LanguageCatalog.find("pt-BR").code)
        assertEquals("ar-EG", LanguageCatalog.find("ar-EG").code)
        assertEquals("zh-TW", LanguageCatalog.find("zh-TW").code)
    }

    @Test
    fun promptBuilderHandlesRegionalLocalesAndGemmaTurnTags() {
        val req = PromptRequest(
            text = "Hello friend",
            sourceLang = LanguageCatalog.find("en"),
            targetLang = LanguageCatalog.find("es-MX"),
            tone = LanguageCatalog.findTone("neutral"),
        )
        val body = PromptBuilder.buildTranslateGemmaUserBody(req)
        assertTrue(!body.contains("<start_of_turn>"))
        assertTrue(body.startsWith("You are a professional English (en) to Spanish (es-MX) translator."))
        val prompt = PromptBuilder.buildOnDevicePrompt(req, "translategemma")
        assertEquals("<start_of_turn>user\n$body<end_of_turn>\n<start_of_turn>model\n", prompt)
        assertEquals("Mohol som ťa milovať.", PromptBuilder.cleanOutput("Mohol som ťa milovať.<end_of_turn>"))
        assertEquals("sk", app.offlinetranslator.engine.LanguageDetector.detect("škaredo").code)
    }

    @Test
    fun ttsVoiceCatalogCoversKeyLanguagesAndSelectionOrder() {
        assertTrue(TtsVoiceCatalog.voices.size >= 45)
        assertEquals("piper-sk", TtsVoiceCatalog.recommendedForLanguage("sk")?.id)
        assertEquals("piper-de", TtsVoiceCatalog.recommendedForLanguage("de")?.id)
        assertEquals("kokoro-multi-v1", TtsVoiceCatalog.recommendedForLanguage("ja")?.id)
        // Prefers Kokoro studio voice for English when installed alongside Piper
        assertEquals(
            "kokoro-multi-v1",
            TtsVoiceCatalog.pickInstalledForLanguage("en", setOf("kokoro-multi-v1", "piper-en"))?.id
        )
        // Prefers exact regional Mexican Spanish Piper voice when explicitly installed
        assertEquals(
            "piper-es-mx",
            TtsVoiceCatalog.pickInstalledForLanguage("es-MX", setOf("kokoro-multi-v1", "piper-es-mx"))?.id
        )
        // Falls back to Kokoro for Mexican Spanish if only Kokoro is installed
        assertEquals(
            "kokoro-multi-v1",
            TtsVoiceCatalog.pickInstalledForLanguage("es-MX", setOf("kokoro-multi-v1"))?.id
        )
        // All voice pack URLs must be HTTPS from official Sherpa-ONNX tts-models
        for (v in TtsVoiceCatalog.voices) {
            assertTrue(v.downloadUrl.startsWith("https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/"))
        }
    }

    @Test
    fun lanGuardBlocksPublicCloudAndNonHttpSchemes() {
        // Private LAN addresses allowed
        LocalInferenceEngine.assertPrivateLanUrl("http://127.0.0.1:8765")
        LocalInferenceEngine.assertPrivateLanUrl("http://192.168.1.50:8765")
        LocalInferenceEngine.assertPrivateLanUrl("http://10.0.0.5:8765")
        LocalInferenceEngine.assertPrivateLanUrl("http://100.64.0.10:8765")

        // Public IP and dangerous schemes blocked
        for (bad in listOf("https://8.8.8.8:8765", "http://1.1.1.1:8765", "file:///etc/passwd", "ftp://192.168.1.1")) {
            try {
                LocalInferenceEngine.assertPrivateLanUrl(bad)
                fail("Should have blocked $bad")
            } catch (_: IllegalStateException) {
                // expected
            }
        }
    }

    @Test
    fun donationAddressesExactMatch() {
        assertEquals("https://offlinetranslator.app", ProjectLinks.WEBSITE_URL)
        assertEquals("liberationtravel@getalby.com", ProjectLinks.LIGHTNING_ADDRESS)
        assertEquals(
            "85jbhNcDuhhC9YXUFFbcEaN38Gv42T4xwCoMPqxbhZC1jJBtVPcsAxXb1BTk7ZzZKdefHGF18BEdGiy1Z11uTv7G77YKjK5",
            ProjectLinks.XMR_ADDRESS
        )
        assertEquals(
            "u1q5xmxesfqkkfxlg7vg4hywk6zvzuqlfnmwcve45a4h6a087g83x5c6uesg2dl25gvzeexqnun6t0flvph37wpry8ywjqqm7339j029nuyyvz8tdcdhdvcy2jyzaw4uyvy75ul9l0lhg00x4s9dvhm29l0kwttd0ge0f5f2urrg63hjtf",
            ProjectLinks.ZEC_ADDRESS
        )
    }

    @Test
    fun ttsVoiceExplicitPreferenceOverridesDefault() {
        val installed = setOf("kokoro-multi-v1", "piper-en", "piper-sk")
        // Default: Kokoro wins for English when both are installed
        assertEquals("kokoro-multi-v1", app.offlinetranslator.engine.TtsVoiceCatalog.pickInstalledForLanguage("en", installed)?.id)
        // Explicit user Switch to English Lessac overrides Kokoro for English only
        val prefs = mapOf("en" to "piper-en")
        assertEquals("piper-en", app.offlinetranslator.engine.TtsVoiceCatalog.pickInstalledForLanguage("en", installed, prefs)?.id)
        assertEquals("kokoro-multi-v1", app.offlinetranslator.engine.TtsVoiceCatalog.pickInstalledForLanguage("es", installed, prefs)?.id)
        assertEquals("piper-sk", app.offlinetranslator.engine.TtsVoiceCatalog.pickInstalledForLanguage("sk", installed, prefs)?.id)
    }

    @Test
    fun downloadNotificationStringsAreLocalized() {
        val enNotif = app.offlinetranslator.engine.DownloadNotifStrings.forCode("en")
        val skNotif = app.offlinetranslator.engine.DownloadNotifStrings.forCode("sk")
        val deNotif = app.offlinetranslator.engine.DownloadNotifStrings.forCode("de")
        assertTrue(enNotif.startingTitle.contains("downloading model", ignoreCase = true))
        assertEquals("Pause", enNotif.pauseAction)
        assertTrue(skNotif.startingTitle.contains("sťahuje model", ignoreCase = true))
        assertEquals("Pozastaviť", skNotif.pauseAction)
        assertEquals("Pausieren", deNotif.pauseAction)
    }

    @Test
    fun hyMt3PromptAndSttCatalogVerification() {
        val req = PromptRequest(
            text = "Ahoj, ako sa máš?",
            sourceLang = LanguageCatalog.find("sk"),
            targetLang = LanguageCatalog.find("de"),
            tone = LanguageCatalog.findTone("neutral"),
        )
        val prompt = PromptBuilder.buildOnDevicePrompt(req, "hymt3")
        assertTrue(prompt.startsWith("<｜hy_begin▁of▁sentence｜><｜hy_User｜>"))
        assertTrue(prompt.contains("German"))
        assertTrue(prompt.endsWith("<｜hy_Assistant｜>"))
        assertEquals("Hallo, wie geht es dir?", PromptBuilder.cleanOutput("Hallo, wie geht es dir?<｜hy_place▁holder▁no▁2｜>"))

        // Verify Tencent Hy-MT3 1.8B Q4 & IQ2_XXS lightweight models exist with HTTPS URLs
        val hyQ4 = LanguageCatalog.recommendedGgufs.firstOrNull { it.id == "hy-mt3-1.8b-q4" }
        val hyIq2 = LanguageCatalog.recommendedGgufs.firstOrNull { it.id == "hy-mt3-1.8b-iq2" }
        assertTrue(hyQ4 != null && hyQ4.downloadUrl.startsWith("https://huggingface.co/tencent/Hy-MT3-1.8B-GGUF/"))
        assertTrue(hyIq2 != null && hyIq2.downloadUrl.startsWith("https://huggingface.co/Xylolabs/Hy-MT3-1.8B-GGUF/"))

        // Verify Offline Speech Recognition (ASR) catalog & selection
        val stt = app.offlinetranslator.engine.SttModelCatalog
        assertEquals("parakeet-tdt-0.6b-v3", stt.recommendedForLanguage("sk").id)
        assertEquals("parakeet-tdt-0.6b-v3", stt.recommendedForLanguage("cs").id)
        assertEquals("whisper-turbo", stt.recommendedForLanguage("ja").id)
        assertEquals(
            "parakeet-tdt-0.6b-v3",
            stt.pickInstalled(setOf("parakeet-tdt-0.6b-v3", "whisper-turbo"), null, "sk")?.id
        )
        assertEquals(
            "whisper-turbo",
            stt.pickInstalled(setOf("parakeet-tdt-0.6b-v3", "whisper-turbo"), null, "ja")?.id
        )
        assertTrue(stt.SILERO_VAD_URL.startsWith("https://github.com/k2-fsa/sherpa-onnx/"))
        assertEquals(
            "https://huggingface.co/TelegramMessenger/TinyASR/resolve/0b8ad96c026b90e3d47e20fa2b3d7b0c87a68239/models/tinylid.bin.gz",
            stt.TINYLID_URL,
        )
        assertEquals(3_877_996L, stt.TINYLID_EXACT_BYTES)
        assertEquals("40237963d6012b31ac8a62a3efe887f0a1a1a07ed6dd99bf0b3e48b739029876", stt.TINYLID_SHA256)
        for (m in stt.models) {
            assertTrue(
                m.downloadUrl.startsWith("https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/") ||
                    m.downloadUrl.startsWith("https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/")
            )
        }
        assertEquals("tinyasr-pl-cs-sk", stt.recommendedTinyAsrForLanguage("sk")?.id)
        assertEquals(
            "tinyasr-pl-cs-sk",
            stt.pickInstalled(setOf("tinyasr-pl-cs-sk"), null, "sk")?.id
        )
        assertEquals(
            "sk",
            app.offlinetranslator.engine.TinyAsrBridge.pickModelLanguage(listOf("pl", "cs", "sk"), "sk")
        )
        assertEquals(
            "Dobrý deň, ako sa máš?",
            app.offlinetranslator.engine.TinyAsrBridge.parseTranscriptJson(
                """[[{"text":"Dobrý"},{"text":"deň,"},{"text":"ako"},{"text":"sa"},{"text":"máš?"}]]"""
            )
        )

        // Verify First-Run full-language auto-bootstrap picks user's language + English by default
        val tts = app.offlinetranslator.engine.TtsVoiceCatalog
        assertEquals(listOf("piper-sk", "kokoro-multi-v1"), tts.firstRunVoicePacks("sk", isLiteDevice = false).map { it.id })
        assertEquals(listOf("piper-sk", "piper-en"), tts.firstRunVoicePacks("sk", isLiteDevice = true).map { it.id })
        assertEquals(listOf("kokoro-multi-v1"), tts.firstRunVoicePacks("en", isLiteDevice = false).map { it.id })
        assertEquals(listOf("kokoro-multi-v1"), tts.firstRunVoicePacks("ja", isLiteDevice = false).map { it.id })
        assertEquals(listOf("piper-es-mx", "kokoro-multi-v1"), tts.firstRunVoicePacks("es-MX", isLiteDevice = false).map { it.id })
    }

    @Test
    fun v14ThemesAndOcrLanguageMappingVerification() {
        assertEquals(app.offlinetranslator.ui.AppThemeMode.CARBON, app.offlinetranslator.ui.AppThemeMode.fromId("carbon"))
        assertEquals(app.offlinetranslator.ui.AppThemeMode.SNOW, app.offlinetranslator.ui.AppThemeMode.fromId("snow"))
        assertEquals(app.offlinetranslator.ui.AppThemeMode.CYPHERPUNK, app.offlinetranslator.ui.AppThemeMode.fromId("cypherpunk"))

        val ocr = app.offlinetranslator.engine.OfflineOcrEngine
        assertEquals("slk", ocr.toTessCode("sk"))
        assertEquals("ces", ocr.toTessCode("cs"))
        assertEquals("deu", ocr.toTessCode("de"))
        assertEquals("jpn", ocr.toTessCode("ja"))
        assertEquals("chi_tra", ocr.toTessCode("zh-TW"))
        assertEquals("ara", ocr.toTessCode("ar-EG"))
        assertEquals("eng", ocr.toTessCode("auto"))
        assertTrue(ocr.tessDataUrl("slk").startsWith("https://github.com/tesseract-ocr/tessdata_fast/"))
    }

    @Test
    fun v15QualityFirstCatalogVerification() {
        // Quality-first auto-selection always picks dedicated TranslateGemma 4B on capable devices
        assertEquals(
            "translategemma-4b-q6",
            LanguageCatalog.modelForTier(app.offlinetranslator.engine.DeviceTier.FLAGSHIP, "Tensor G5", "Pixel 10 Pro Fold", 16.0).id
        )
        assertEquals(
            "translategemma-4b-i1",
            LanguageCatalog.modelForTier(app.offlinetranslator.engine.DeviceTier.BALANCED, "Tensor G3", "Pixel 8", 8.0).id
        )
        assertEquals(
            "hy-mt3-1.8b-q4",
            LanguageCatalog.modelForTier(app.offlinetranslator.engine.DeviceTier.LITE, "Tensor", "Pixel 6a", 6.0).id
        )
        // Generic low-quality Gemma 4 E2B/E4B chat models and Hy-MT3 LiteRT are not in the catalog
        assertTrue(LanguageCatalog.recommendedGgufs.none { it.id.startsWith("gemma4-") })
        assertTrue(LanguageCatalog.recommendedGgufs.none { it.id == "hy-mt3-1.8b-litert-gpu" })
    }

    @Test
    fun liteRtTranslateGemmaPromptAndChatMlStripping() {
        val req = PromptRequest(
            text = "Check [[LL_TOKEN_0]] immediately.",
            sourceLang = LanguageCatalog.find("en"),
            targetLang = LanguageCatalog.find("zh-TW"),
            tone = LanguageCatalog.findTone("formal"),
            contextNote = "Security alert",
            glossary = mapOf("alert" to "警報"),
            hasPlaceholders = true,
        )
        val body = PromptBuilder.buildTranslateGemmaUserBody(req)
        assertTrue(!body.contains("<start_of_turn>"))
        assertTrue(body.contains("Chinese (zh-Hant)"))
        assertTrue(body.contains("Security alert"))
        assertTrue(body.contains("\"alert\" -> \"警報\""))
        assertTrue(body.contains("[[LL_TOKEN_0]]"))

        val rawAlt = PromptBuilder.buildAlternativesPrompt(
            "Break a leg", "Zlom väz", LanguageCatalog.find("en"), LanguageCatalog.find("sk"), ""
        )
        val stripped = LocalInferenceEngine.stripChatMlForLiteRt(rawAlt)
        assertTrue(!stripped.contains("<|im_start|>"))
        assertTrue(!stripped.contains("<|im_end|>"))
        assertTrue(!stripped.contains("<think>"))
        assertTrue(stripped.contains("Break a leg"))
    }

    @Test
    fun documentReaderSplitsHyphenatedPdfAndStripsPageMarkers() {
        val raw = """
            ## Page 1
            ---
            Tento doku-
            ment obsahuje slovens${'\u00AD'}ký text na čítanie.

            <!-- Page 2 -->
            # Druhá kapitola
            Prvá veta je krátka. Druhá veta má zmysel. Tretia veta uzatvára dlhší odsek.
        """.trimIndent()
        val sections = app.offlinetranslator.engine.DocumentTranslator.splitForSpeech(raw, maxChars = 75)
        assertTrue(sections.size >= 2)
        assertTrue(sections[0].contains("dokument obsahuje slovenský text na čítanie."))
        for (sec in sections) {
            assertTrue("Page marker leaked: $sec", !sec.contains("Page 1") && !sec.contains("Page 2"))
            assertTrue("Markdown heading leaked: $sec", !sec.startsWith("#"))
            assertTrue("Section too long (${sec.length}): $sec", sec.length <= 75)
        }
    }

    @Test
    fun epubReaderFollowsSpineDecodesEntitiesAndBlocksXxe() {
        fun buildEpub(ch1: String, ch2: String): ByteArray {
            val baos = java.io.ByteArrayOutputStream()
            java.util.zip.ZipOutputStream(baos).use { zos ->
                fun put(name: String, content: String) {
                    zos.putNextEntry(java.util.zip.ZipEntry(name))
                    zos.write(content.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
                put("mimetype", "application/epub+zip")
                put(
                    "META-INF/container.xml",
                    """<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>"""
                )
                put(
                    "OEBPS/content.opf",
                    """<?xml version="1.0"?><package xmlns="http://www.idpf.org/2007/opf" version="2.0"><manifest><item id="a" href="a_second.xhtml" media-type="application/xhtml+xml"/><item id="b" href="z_first.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="b"/><itemref idref="a"/></spine></package>"""
                )
                put("OEBPS/a_second.xhtml", ch2)
                put("OEBPS/z_first.xhtml", ch1)
            }
            return baos.toByteArray()
        }

        val ch1 = """<?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.1//EN" "http://www.w3.org/TR/xhtml11/DTD/xhtml11.dtd">
            <html xmlns="http://www.w3.org/1999/xhtml"><head><title>Skip</title><style>p{color:red}</style></head>
            <body><h1>Prvá kapitola</h1><p>Dobrý&nbsp;deň &mdash; slovenská kniha.</p></body></html>"""
        val ch2 = """<?xml version="1.0" encoding="UTF-8"?>
            <html xmlns="http://www.w3.org/1999/xhtml"><body><p>Druhá kapitola&hellip;</p></body></html>"""

        val (sections, chCount) = app.offlinetranslator.engine.DocumentTranslator.extractEpubSectionsFromBytes(
            buildEpub(ch1, ch2)
        )
        assertEquals(2, chCount)
        assertEquals("Prvá kapitola", sections[0])
        assertTrue(sections[1].contains("Dobrý"))
        assertTrue(sections[1].contains("— slovenská kniha."))
        assertTrue(sections.last().contains("Druhá kapitola…"))
        assertTrue(sections.none { it.contains("color:red") })

        val evil = """<?xml version="1.0"?><!DOCTYPE html [<!ENTITY xxe SYSTEM "file:///etc/passwd">]><html><body><p>&xxe;</p></body></html>"""
        try {
            app.offlinetranslator.engine.DocumentTranslator.extractEpubSectionsFromBytes(buildEpub(evil, ch2))
            fail("Expected XXE EPUB to be blocked")
        } catch (_: IllegalStateException) {
            // expected
        }
    }

    @Test
    fun ttsPauseCompressionAndWavHeaderValid() {
        val sr = 1000
        // 500ms lead + 200ms voice + 800ms pause + 200ms voice + 500ms trail = 2200 samples
        val raw = FloatArray(2200) { i ->
            when {
                i in 500 until 700 -> 0.4f
                i in 1500 until 1700 -> 0.4f
                else -> 0.0f
            }
        }
        val tight = app.offlinetranslator.engine.OfflineTtsEngine.compressSpeechPauses(raw, sr, 1.5f)
        assertTrue("Expected tight length < 650, got ${tight.size}", tight.size < 650)
        assertTrue("Expected voice preserved (>= 450), got ${tight.size}", tight.size >= 450)

        val hdr = app.offlinetranslator.engine.OfflineTtsEngine.buildWavHeader(22050, 4000L)
        assertEquals(44, hdr.size)
        assertEquals("RIFF", String(hdr, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(hdr, 8, 4, Charsets.US_ASCII))
        assertEquals("data", String(hdr, 36, 4, Charsets.US_ASCII))
        assertTrue(TtsVoiceCatalog.findById("coqui-sk") != null)
        assertEquals("piper-sk", TtsVoiceCatalog.recommendedForLanguage("sk")?.id)
    }

    @Test
    fun epubOpfLanguageUpdatePreservesNamespacesAndUpdatesChapterXmlLang() {
        val opfXml = """<?xml version="1.0" encoding="utf-8"?>
            <package xmlns="http://www.idpf.org/2007/opf" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:opf="http://www.idpf.org/2007/opf" unique-identifier="uuid_id" version="2.0">
              <metadata>
                <!-- <dc:language>commented</dc:language> -->
                <dc:creator opf:file-as="Doe, Jane" opf:role="aut">Jane Doe</dc:creator>
                <dc:identifier id="uuid_id" opf:scheme="uuid">1234</dc:identifier>
                <dc:title>Sample Book</dc:title>
                <dc:language>en</dc:language>
              </metadata>
              <manifest><item id="ch1" href="ch1.xhtml" media-type="application/xhtml+xml"/></manifest>
              <spine><itemref idref="ch1"/></spine>
            </package>""".trimIndent()

        val updatedOpf = app.offlinetranslator.engine.DocumentTranslator
            .updateOpfLanguage(opfXml.toByteArray(Charsets.UTF_8), "cs")
            .toString(Charsets.UTF_8)

        assertTrue(updatedOpf.contains("""<package xmlns="http://www.idpf.org/2007/opf""""))
        assertTrue(!updatedOpf.contains("ns0:"))
        assertTrue(updatedOpf.contains("""opf:file-as="Doe, Jane""""))
        assertTrue(updatedOpf.contains("""opf:role="aut""""))
        assertTrue(updatedOpf.contains("""opf:scheme="uuid""""))
        assertTrue(updatedOpf.contains("<!-- <dc:language>commented</dc:language> -->"))
        assertTrue(updatedOpf.contains("<dc:language>cs</dc:language>"))

        val titlepage = """<?xml version="1.0" encoding="utf-8"?>
            <html xmlns="http://www.w3.org/1999/xhtml" xmlns:xlink="http://www.w3.org/1999/xlink" xml:lang="en" lang="en-US">
            <head><title>Cover</title></head>
            <body xml:lang="en-US" lang="en-US"><div><svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"><image width="100" height="100" xlink:href="cover.jpeg"/></svg></div></body>
            </html>""".trimIndent()
        val doc = app.offlinetranslator.engine.DocumentTranslator.parseEpubXml(titlepage.toByteArray(Charsets.UTF_8))
        app.offlinetranslator.engine.DocumentTranslator.updateEpubChapterLangAttributes(doc, "cs")
        val serialized = app.offlinetranslator.engine.DocumentTranslator.serializeXmlDocument(doc).toString(Charsets.UTF_8)

        assertTrue(!Regex("""\bns\d+:""").containsMatchIn(serialized))
        assertTrue(serialized.contains("""xlink:href="cover.jpeg""""))
        assertTrue(serialized.contains("""xml:lang="cs""""))
        assertTrue(serialized.contains("""lang="cs""""))
        assertTrue(!serialized.contains("en-US"))
    }

    @Test
    fun photoOcrAutoTessLangSelectionRespectsHintAndCapsAtFour() {
        val ocr = app.offlinetranslator.engine.OfflineOcrEngine
        assertEquals(
            listOf("deu", "eng"),
            ocr.buildAutoTessLangList("de", "sk", setOf("slk", "eng", "deu", "fra", "osd")),
        )
        val autoList = ocr.buildAutoTessLangList("auto", "sk", setOf("slk", "eng", "ces", "deu", "fra", "osd"))
        assertEquals(4, autoList.size)
        assertEquals("slk", autoList[0])
        assertTrue("eng" in autoList)
        assertTrue("osd" !in autoList)

        // English phone UI + Slovak target language puts slk BEFORE eng so Slovak diacritics survive stylized fonts
        val enPhoneSkTarget = ocr.buildAutoTessLangList("auto", "en", setOf("eng", "slk"), targetLang = "sk")
        assertEquals(listOf("slk", "eng"), enPhoneSkTarget)

        val mirrors = ocr.tessDataMirrorUrls("slk")
        assertEquals(2, mirrors.size)
        assertTrue(mirrors[0].startsWith("https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/"))
        assertTrue(mirrors[1].startsWith("https://github.com/tesseract-ocr/tessdata_fast/"))

        // Verify ImagePrep noise-line filter, illumination flattening, adaptive threshold, and rotations
        val prep = app.offlinetranslator.engine.OfflineOcrEngine.ImagePrep
        val filtered = prep.filterScoredLines(
            listOf(
                listOf("M" to 38f, "Z" to 42f),
                listOf("Darčekový" to 92f),
                listOf("poukaz" to 95f),
            ),
            "flat_psm6",
        )
        assertEquals("Darčekový\npoukaz", filtered.text)
        assertTrue(filtered.score > 10.0)

        // Illumination flattening turns a shadowed beige card with dark text into bright white paper + dark ink
        val w = 160
        val h = 120
        val shadowed = ByteArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val bg = (220 - (x * 110) / w).coerceIn(80, 220)
                val isInk = (x in 40..120 && y in 52..62)
                shadowed[y * w + x] = (if (isInk) bg / 4 else bg).toByte()
            }
        }
        val flat = prep.flattenIllumination(shadowed, w, h)
        val rightBg = flat[10 * w + 140].toInt() and 0xFF
        val rightInk = flat[57 * w + 110].toInt() and 0xFF
        assertTrue("Expected flattened shadowed background >= 220, got $rightBg", rightBg >= 220)
        assertTrue("Expected flattened dark ink <= 90, got $rightInk", rightInk <= 90)

        val (rot90, rw, rh) = prep.rotateGray90CW(shadowed, w, h)
        assertEquals(h, rw)
        assertEquals(w, rh)
        assertEquals(w * h, rot90.size)

        val (ds, dw, dh) = prep.downscaleGray(shadowed, w, h, 80)
        assertEquals(80, dw)
        assertEquals(60, dh)
        assertEquals(dw * dh, ds.size)

        // Verify PP-OCRv5 NeuralOcrEngine language support, CTC greedy decoding, and box reading-order clustering
        val neural = app.offlinetranslator.engine.NeuralOcrEngine
        assertTrue(neural.supportsLangHint("auto"))
        assertTrue(neural.supportsLangHint("sk"))
        assertTrue(neural.supportsLangHint("de"))
        assertTrue(!neural.supportsLangHint("ar"))
        assertTrue(!neural.supportsLangHint("ja"))

        val charset = listOf("", "A", "č", "o", " ")
        // Timesteps: A, A (collapsed), blank, č, o
        val probs = floatArrayOf(
            0.05f, 0.90f, 0.02f, 0.02f, 0.01f,
            0.05f, 0.88f, 0.03f, 0.02f, 0.02f,
            0.95f, 0.01f, 0.02f, 0.01f, 0.01f,
            0.02f, 0.02f, 0.92f, 0.02f, 0.02f,
            0.02f, 0.01f, 0.02f, 0.93f, 0.02f,
        )
        val (decoded, conf) = neural.decodeCtc(probs, seqLen = 5, numClasses = 5, charset = charset)
        assertEquals("Ačo", decoded)
        assertTrue(conf > 0.85f)

        val probMap = FloatArray(100 * 60)
        for (y in 10..18) for (x in 15..55) probMap[y * 100 + x] = 0.92f
        for (y in 36..44) for (x in 20..70) probMap[y * 100 + x] = 0.88f
        val rows = neural.extractOrientedBoxes(probMap, 100, 60, 1000, 600)
        assertEquals(2, rows.size)
        assertTrue(rows[0][0].centerYOrig < rows[1][0].centerYOrig)
    }

    @Test
    fun v17BluetoothMeshCryptoAndOptInVulgarMode() {
        val bt = app.offlinetranslator.engine.BluetoothDiscussionMesh
        val (key1, tag1) = bt.deriveRoomKeyAndTag("4821")
        val (key2, tag2) = bt.deriveRoomKeyAndTag(" 4821 ")
        val (keyOther, tagOther) = bt.deriveRoomKeyAndTag("9999")
        assertEquals(32, key1.size)
        assertEquals(4, tag1.size)
        assertTrue(key1.contentEquals(key2))
        assertTrue(tag1.contentEquals(tag2))
        assertTrue(!key1.contentEquals(keyOther))
        assertTrue(!tag1.contentEquals(tagOther))

        val plain = "Prechádzame sa výrobnou halou v Hamburgu!".toByteArray(Charsets.UTF_8)
        val enc = bt.encryptPayload(key1, plain)
        val dec = bt.decryptPayload(key1, enc)
        assertTrue(dec != null && dec.contentEquals(plain))
        // Wrong room key must fail GCM authentication
        assertEquals(null, bt.decryptPayload(keyOther, enc))
        // Tampered ciphertext must fail GCM authentication
        val tampered = enc.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0xFF).toByte()
        assertEquals(null, bt.decryptPayload(key1, tampered))

        val svc = bt.encodeServiceData(tag1, 0x0085)
        assertEquals(6, svc.size)
        val decoded = bt.decodeServiceData(svc)
        assertTrue(decoded != null && decoded.first.contentEquals(tag1) && decoded.second == 0x0085)

        // Opt-in 18+ Vulgar Mode (9 dialects, OFF by default -> excluded from standard target list unless opted in)
        assertEquals(55, LanguageCatalog.targetLanguages(includeVulgar = false).size)
        assertEquals(64, LanguageCatalog.targetLanguages(includeVulgar = true).size)
        listOf(
            "vulgar-sk", "vulgar-sk-zahorie", "vulgar-sk-vychod",
            "vulgar-cz-ostrava", "vulgar-cz-praha",
            "vulgar-en-us", "vulgar-en-uk", "vulgar-es-es", "vulgar-es-latam",
        ).forEach { assertTrue(LanguageCatalog.isVulgarCode(it)) }
        assertTrue(!LanguageCatalog.isVulgarCode("sk"))
        assertEquals("sk", LanguageCatalog.ttsLangCode("vulgar-sk"))
        assertEquals("sk", LanguageCatalog.ttsLangCode("vulgar-sk-zahorie"))
        assertEquals("sk", LanguageCatalog.ttsLangCode("vulgar-sk-vychod"))
        assertEquals("cs", LanguageCatalog.ttsLangCode("vulgar-cz-ostrava"))
        assertEquals("cs", LanguageCatalog.ttsLangCode("vulgar-cz-praha"))
        assertEquals("en", LanguageCatalog.ttsLangCode("vulgar-en-us"))
        assertEquals("en", LanguageCatalog.ttsLangCode("vulgar-en-uk"))
        assertEquals("es", LanguageCatalog.ttsLangCode("vulgar-es-es"))
        assertEquals("es", LanguageCatalog.ttsLangCode("vulgar-es-latam"))
        assertTrue(LanguageCatalog.vulgarModelSpec.downloadUrl.startsWith("https://github.com/wilderko/perfect-offline-translator/releases/download/"))
        assertEquals(LanguageCatalog.vulgarModelSpec.id, LanguageCatalog.findModelSpecById("vulgar-multi-4b")?.id)

        val vReq = PromptRequest(
            text = "Dobrý deň, idem do práce.",
            sourceLang = LanguageCatalog.find("sk"),
            targetLang = LanguageCatalog.find("vulgar-sk"),
            tone = LanguageCatalog.findTone("neutral"),
        )
        val dedicatedPrompt = PromptBuilder.buildOnDevicePrompt(vReq, "vulgar_sk_cz")
        assertTrue(dedicatedPrompt.startsWith("<start_of_turn>user\nPrelož nasledujúci text do štýlu: Slovenský vulgárny simplifikovaný jazyk (vulgar-sk)."))
        assertTrue(dedicatedPrompt.endsWith("<end_of_turn>\n<start_of_turn>model\n"))
    }

    @Test
    fun v172BitChatBlePacketCodecAndFragmentationReassembly() {
        val bt = app.offlinetranslator.engine.BluetoothDiscussionMesh
        val senderId = 0x1122334455667788L
        val msgId = 0x0102030405060708L
        val (roomKey, _) = bt.deriveRoomKeyAndTag("7742")

        val body = """{"n":"Pixel","l":"sk","m":"Ahoj všetci cez BitChat BLE Mesh!","ts":1700000000000}"""
            .toByteArray(Charsets.UTF_8)
        val encrypted = bt.encryptPayload(roomKey, body)
        val wire = bt.encodeBitChatPacket(
            type = bt.TYPE_MESSAGE,
            ttl = bt.DEFAULT_TTL,
            flags = bt.FLAG_ENCRYPTED_GCM,
            senderId = senderId,
            msgId = msgId,
            payload = encrypted,
        )

        val decoded = bt.decodeBitChatPacket(wire)
        assertTrue(decoded != null)
        assertEquals(bt.PROTOCOL_VERSION, decoded!!.version)
        assertEquals(bt.TYPE_MESSAGE, decoded.type)
        assertEquals(7, decoded.ttl)
        assertEquals(senderId, decoded.senderId)
        assertEquals(msgId, decoded.msgId)
        val decrypted = bt.decryptPayload(roomKey, decoded.payload)
        assertTrue(decrypted != null && decrypted.contentEquals(body))

        // At negotiated MTU 517, packet fits in a single ATT frame (no fragmentation overhead)
        val single = bt.fragmentForMtu(wire, mtu = 517, senderId = senderId, fragId = 99L)
        assertEquals(1, single.size)
        assertTrue(single[0].contentEquals(wire))

        // At constrained MTU 64, packet splits into TYPE_FRAGMENT frames and reassembles even out-of-order!
        val frags = bt.fragmentForMtu(wire, mtu = 64, senderId = senderId, fragId = 4242L)
        assertTrue("Expected >= 3 fragments at MTU 64, got ${frags.size}", frags.size >= 3)
        val reassembler = app.offlinetranslator.engine.BitChatFragmentReassembler()
        var reassembled: ByteArray? = null
        for (f in frags.reversed()) {
            val fp = bt.decodeBitChatPacket(f)!!
            assertEquals(bt.TYPE_FRAGMENT, fp.type)
            reassembled = reassembler.feed(fp.payload, nowMs = 1_000L)
        }
        assertTrue(reassembled != null && reassembled.contentEquals(wire))

        // At minimum legacy MTU 23 (20B ATT payload), compact 0xFE chunks all stay <= 20 bytes
        val tinyFrags = bt.fragmentForMtu(wire, mtu = 23, senderId = senderId, fragId = 55L)
        assertTrue(tinyFrags.size > 5)
        assertTrue(tinyFrags.all { it.size <= 20 && it[0] == 0xFE.toByte() })
    }

    @Test
    fun v172TinyAsrFilenameParsingMultiPackRoutingAndReadiness() {
        val planner = app.offlinetranslator.engine.TinyAsrRoutePlanner

        // 1) Pack filename language parsing (valid multi-language, case-insensitivity, legacy iw->he, rejecting invalid)
        assertEquals(listOf("pl", "cs", "sk"), planner.parsePackFilenameLangs("pl-cs-sk.tzf.gz"))
        assertEquals(listOf("en", "es", "it", "pt"), planner.parsePackFilenameLangs("EN-ES-IT-PT.TZF.GZ"))
        assertEquals(listOf("he", "en"), planner.parsePackFilenameLangs("iw-en.tzf.gz"))
        assertEquals(listOf("vi"), planner.parsePackFilenameLangs("vi.tzf.gz"))
        assertEquals(null, planner.parsePackFilenameLangs("tinylid.bin.gz"))
        assertEquals(null, planner.parsePackFilenameLangs("silero_vad.onnx.gz"))
        assertEquals(null, planner.parsePackFilenameLangs("pl-cs-sk.tzf"))
        assertEquals(null, planner.parsePackFilenameLangs("en--de.tzf.gz"))
        assertEquals(null, planner.parsePackFilenameLangs("-en.tzf.gz"))
        assertEquals(null, planner.parsePackFilenameLangs("123-en.tzf.gz"))
        assertEquals(null, planner.parsePackFilenameLangs("model.tzf.gz"))
        assertEquals(null, planner.parsePackFilenameLangs("asr-vad.tzf.gz"))

        // 2) 2-pack and 3-pack routing strictly in user's `allowed` order (including companion language first!)
        val compEn = app.offlinetranslator.engine.TinyAsrRoutePlanner.CompanionPack(
            id = "tinyasr-en-es-it-pt", filename = "en-es-it-pt.tzf.gz", langs = listOf("en", "es", "it", "pt"),
        )
        val compDe = app.offlinetranslator.engine.TinyAsrRoutePlanner.CompanionPack(
            id = "tinyasr-fr-de", filename = "fr-de.tzf.gz", langs = listOf("fr", "de"),
        )
        val plan2 = planner.planPackRoutes(
            activeLangs = listOf("pl", "cs", "sk"),
            companions = listOf(compDe, compEn),
            allowed = listOf("en", "sk"),
            hint = null,
            activeId = "tinyasr-pl-cs-sk",
        )
        assertEquals(listOf("en", "sk"), plan2.coveredLanguages)
        assertEquals(1, plan2.routes[0].ownerPack) // companion language listed first -> routes[0] is "en"!
        assertEquals("tinyasr-en-es-it-pt", plan2.routes[0].packId)
        assertEquals(0, plan2.routes[1].ownerPack) // active pack owns "sk"
        assertEquals(1, plan2.selectedCompanions.size)

        val plan3 = planner.planPackRoutes(
            activeLangs = listOf("pl", "cs", "sk"),
            companions = listOf(compDe, compEn),
            allowed = listOf("de", "en", "sk"),
            hint = null,
            activeId = "tinyasr-pl-cs-sk",
        )
        assertEquals(listOf("de", "en", "sk"), plan3.coveredLanguages)
        assertEquals(listOf("tinyasr-fr-de", "tinyasr-en-es-it-pt", "tinyasr-pl-cs-sk"), plan3.routes.map { it.packId })
        assertEquals(2, plan3.selectedCompanions.size)

        // 3) Greedy cover preference (picking a pack covering 2 uncovered langs over one covering 1) + max_packs cap
        val compSingleEarly = app.offlinetranslator.engine.TinyAsrRoutePlanner.CompanionPack(
            id = "a-en", filename = "a-en.tzf.gz", langs = listOf("en"),
        )
        val compMultiLate = app.offlinetranslator.engine.TinyAsrRoutePlanner.CompanionPack(
            id = "z-en-es", filename = "z-en-es.tzf.gz", langs = listOf("en", "es"),
        )
        val greedyPlan = planner.planPackRoutes(
            activeLangs = listOf("pl", "cs", "sk"),
            companions = listOf(compSingleEarly, compMultiLate),
            allowed = listOf("sk", "en", "es"),
            hint = null,
            maxPacks = 2,
            activeId = "tinyasr-pl-cs-sk",
        )
        assertEquals(listOf("sk", "en", "es"), greedyPlan.coveredLanguages)
        assertEquals(listOf("z-en-es"), greedyPlan.selectedCompanions.map { it.id })

        // max_packs = 2 cap prevents loading a 2nd companion when 3 packs would be needed
        val cappedPlan = planner.planPackRoutes(
            activeLangs = listOf("pl", "cs", "sk"),
            companions = listOf(compEn, compDe),
            allowed = listOf("sk", "en", "de"),
            hint = null,
            maxPacks = 2,
            activeId = "tinyasr-pl-cs-sk",
        )
        assertEquals(listOf("sk", "en"), cappedPlan.coveredLanguages)
        assertEquals(1, cappedPlan.selectedCompanions.size)
        assertEquals("tinyasr-en-es-it-pt", cappedPlan.selectedCompanions[0].id)

        // 4) Single-language hint NEVER loads companion packs
        val singleHintPlan = planner.planPackRoutes(
            activeLangs = listOf("pl", "cs", "sk"),
            companions = listOf(compEn, compDe),
            allowed = emptyList(),
            hint = "sk",
            activeId = "tinyasr-pl-cs-sk",
        )
        assertEquals(emptyList<Any>(), singleHintPlan.selectedCompanions)
        assertEquals(listOf("sk"), singleHintPlan.coveredLanguages)

        val singleAllowedPlan = planner.planPackRoutes(
            activeLangs = listOf("pl", "cs", "sk"),
            companions = listOf(compEn, compDe),
            allowed = listOf("en"),
            hint = null,
            activeId = "tinyasr-pl-cs-sk",
        )
        assertEquals(emptyList<Any>(), singleAllowedPlan.selectedCompanions)

        // 5) RestrictedLidDetector: iw->he normalization, short-clip <4800 fallback, strict candidate check, fail-closed
        var detectCalls = 0
        val fakeBackend = object : app.offlinetranslator.engine.LidModelBackend {
            var nextReturn: String? = "en"
            override fun languages(): List<String> = listOf("sk", "en", "cs", "he", "de")
            override fun detect(samples: FloatArray, candidates: List<String>, minSpeechSamples: Int): String? {
                detectCalls++
                return nextReturn
            }
            override fun close() {}
        }
        val det = app.offlinetranslator.engine.RestrictedLidDetector(fakeBackend, listOf("sk", "iw"))
        assertEquals(listOf("sk", "he"), det.candidates)
        assertEquals("sk", det.previous)
        // Short clip (<4800 samples) must NOT invoke backend and must return `previous` ("sk")
        val shortSpeech = FloatArray(3200) { 0.5f }
        assertEquals("sk", det.detect(shortSpeech))
        assertEquals(0, detectCalls)
        // Long clip (>=4800 samples) returning unlisted "cs" must NOT escape candidate list
        val longSpeech = FloatArray(6400) { 0.5f }
        fakeBackend.nextReturn = "cs"
        assertEquals("sk", det.detect(longSpeech))
        assertEquals(1, detectCalls)
        // Long clip returning allowed "iw" normalizes to "he" and updates `previous`
        fakeBackend.nextReturn = "iw"
        assertEquals("he", det.detect(longSpeech))
        assertEquals("he", det.previous)
        // Next short clip uses updated `previous` ("he")
        assertEquals("he", det.detect(shortSpeech))
        assertEquals(2, detectCalls)
        // Fail closed when candidate is unsupported by tinylid model
        var threwUnsupported = false
        try {
            app.offlinetranslator.engine.RestrictedLidDetector(fakeBackend, listOf("sk", "zz"))
        } catch (_: app.offlinetranslator.engine.TinyLidUnavailableException) {
            threwUnsupported = true
        }
        assertTrue(threwUnsupported)

        // 6) Readiness checks with 2 and 3 installed packs before/after tinylid.bin.gz is installed
        val r2Before = planner.evaluateReadiness(
            activePackId = "tinyasr-pl-cs-sk",
            activeLangs = listOf("pl", "cs", "sk"),
            installedCompanions = listOf(compEn),
            allowedLanguages = listOf("sk", "en"),
            lidInstalled = false,
            uiLangCode = "en",
        )
        assertEquals(listOf("sk", "en"), r2Before.coveredLanguages)
        assertTrue(r2Before.requiresLid)
        assertTrue(!r2Before.isReady)
        assertEquals("TinyASR · Slovak, English", r2Before.statusDisplay)

        val r2After = planner.evaluateReadiness(
            activePackId = "tinyasr-pl-cs-sk",
            activeLangs = listOf("pl", "cs", "sk"),
            installedCompanions = listOf(compEn),
            allowedLanguages = listOf("sk", "en"),
            lidInstalled = true,
            uiLangCode = "en",
        )
        assertTrue(r2After.isReady)
        assertEquals("TinyASR · Slovak, English", r2After.statusDisplay)

        val r3Before = planner.evaluateReadiness(
            activePackId = "tinyasr-pl-cs-sk",
            activeLangs = listOf("pl", "cs", "sk"),
            installedCompanions = listOf(compEn, compDe),
            allowedLanguages = listOf("sk", "en", "de"),
            lidInstalled = false,
            uiLangCode = "en",
        )
        assertEquals(listOf("sk", "en", "de"), r3Before.coveredLanguages)
        assertEquals(2, r3Before.selectedCompanions.size)
        assertTrue(r3Before.requiresLid && !r3Before.isReady)
        assertEquals("TinyASR · Slovak, English, German", r3Before.statusDisplay)

        val r3After = planner.evaluateReadiness(
            activePackId = "tinyasr-pl-cs-sk",
            activeLangs = listOf("pl", "cs", "sk"),
            installedCompanions = listOf(compEn, compDe),
            allowedLanguages = listOf("sk", "en", "de"),
            lidInstalled = true,
            uiLangCode = "en",
        )
        assertTrue(r3After.isReady)
    }

    @Test
    fun vulgarLoraSpecPreferredForTranslateGemma4bAndStandaloneFallbackOtherwise() {
        assertTrue(LanguageCatalog.isTranslateGemma4bGguf("translategemma-4b-it.i1-Q6_K.gguf"))
        assertTrue(LanguageCatalog.isTranslateGemma4bGguf("translategemma-4b-it.i1-Q4_K_M.gguf"))
        assertTrue(!LanguageCatalog.isTranslateGemma4bGguf("translategemma-12b-it.i1-Q4_K_M.gguf"))
        assertTrue(!LanguageCatalog.isTranslateGemma4bGguf("Hy-MT3-1.8B-Q4_K_M.gguf"))
        assertTrue(!LanguageCatalog.isTranslateGemma4bGguf("translategemma-4b-it.litertlm"))
        assertTrue(!LanguageCatalog.isTranslateGemma4bGguf("perfect-vulgar-translategemma-4b-lora-q8_0.gguf"))

        val tg4b = app.offlinetranslator.engine.LocalGgufFile(
            name = "translategemma-4b-it.i1-Q6_K.gguf",
            path = "/models/translategemma-4b-it.i1-Q6_K.gguf",
            sizeBytes = 3_190_000_000L,
            profile = "translategemma",
        )
        val hymt = app.offlinetranslator.engine.LocalGgufFile(
            name = "Hy-MT3-1.8B-Q4_K_M.gguf",
            path = "/models/Hy-MT3-1.8B-Q4_K_M.gguf",
            sizeBytes = 1_348_000_000L,
            profile = "hymt3",
        )

        val prefWithTg4b = LanguageCatalog.preferredVulgarSpec(listOf(tg4b))
        assertEquals(LanguageCatalog.vulgarLoraSpec.id, prefWithTg4b.id)
        assertTrue(prefWithTg4b.isLoraAdapter)
        assertTrue(prefWithTg4b.downloadUrl.startsWith("https://"))
        assertEquals(70_248_320L, prefWithTg4b.sizeBytesEstimate)
        assertEquals("07a279e5a5e1eb01dc41633e639a63383d67ef63de28e079f1f67b800918c048", prefWithTg4b.expectedSha256)

        val prefWithHyMtOnly = LanguageCatalog.preferredVulgarSpec(listOf(hymt))
        assertEquals(LanguageCatalog.vulgarModelSpec.id, prefWithHyMtOnly.id)
        assertTrue(!prefWithHyMtOnly.isLoraAdapter)

        assertEquals(LanguageCatalog.vulgarLoraSpec.id, LanguageCatalog.findModelSpecById(LanguageCatalog.vulgarLoraSpec.id)?.id)
        assertEquals(LanguageCatalog.vulgarModelSpec.id, LanguageCatalog.findModelSpecById(LanguageCatalog.vulgarModelSpec.id)?.id)
    }

    @Test
    fun localSherpaTtsImportSupportsPiperJsonMatchaKokoroZipAndBlocksZipSlip() {
        val tts = app.offlinetranslator.engine.OfflineTtsEngine
        val root = java.nio.file.Files.createTempDirectory("pot_local_tts_test").toFile()
        try {
            val voicesRoot = java.io.File(root, "tts_voices").apply { mkdirs() }

            // 1) Piper VITS (.onnx + .onnx.json without tokens.txt) -> auto-generates tokens.txt & detects sk
            val piperStage = java.io.File(root, "stage_piper").apply { mkdirs() }
            java.io.File(piperStage, "sk_SK-custom-medium.onnx").writeBytes(byteArrayOf(1, 2, 3, 4))
            java.io.File(piperStage, "sk_SK-custom-medium.onnx.json").writeText(
                """
                {
                  "audio": {"sample_rate": 22050},
                  "espeak": {"voice": "sk"},
                  "language": {"code": "sk_SK", "family": "sk"},
                  "phoneme_id_map": {
                    "_": [0],
                    "^": [1],
                    "$": [2],
                    "a": [14],
                    "č": [42]
                  }
                }
                """.trimIndent(),
                Charsets.UTF_8,
            )
            val piperPack = tts.finalizeLocalVoiceImport(
                voicesRoot = voicesRoot,
                stagingDir = piperStage,
                suggestedName = "sk_SK-custom-medium",
                customTitle = "My Custom Slovak Piper",
                preferredLangCode = "auto",
            )
            assertTrue(piperPack.isLocal)
            assertEquals(app.offlinetranslator.engine.TtsVoiceType.VITS, piperPack.type)
            assertEquals(listOf("sk"), piperPack.languages)
            assertEquals("Local • Piper VITS", piperPack.engineBadge)
            assertEquals("", piperPack.downloadUrl)
            val installedPiperDir = java.io.File(voicesRoot, piperPack.id)
            assertTrue(java.io.File(installedPiperDir, ".ready").isFile)
            assertTrue(java.io.File(installedPiperDir, "tokens.txt").isFile)
            val tokensText = java.io.File(installedPiperDir, "tokens.txt").readText(Charsets.UTF_8)
            assertTrue(tokensText.contains("_ 0\n"))
            assertTrue(tokensText.contains("a 14\n"))
            assertTrue(tokensText.contains("č 42\n"))
            val roundTrip = tts.readLocalVoiceMeta(installedPiperDir)
            assertEquals(piperPack.id, roundTrip?.id)
            assertEquals("My Custom Slovak Piper", roundTrip?.title)
            assertEquals(listOf("sk"), roundTrip?.languages)

            // 2) Matcha TTS (acoustic .onnx + vocos vocoder .onnx + tokens.txt)
            val matchaStage = java.io.File(root, "stage_matcha").apply { mkdirs() }
            java.io.File(matchaStage, "model-steps-3.onnx").writeBytes(byteArrayOf(5, 6, 7, 8))
            java.io.File(matchaStage, "vocos-22khz-univ.onnx").writeBytes(byteArrayOf(9, 10, 11, 12))
            java.io.File(matchaStage, "tokens.txt").writeText("_ 0\na 1\n", Charsets.UTF_8)
            val matchaPack = tts.finalizeLocalVoiceImport(
                voicesRoot = voicesRoot,
                stagingDir = matchaStage,
                suggestedName = "matcha-icefall-en_US-ljspeech",
                customTitle = null,
                preferredLangCode = "auto",
            )
            assertTrue(matchaPack.isLocal)
            assertEquals(app.offlinetranslator.engine.TtsVoiceType.MATCHA, matchaPack.type)
            assertEquals(listOf("en"), matchaPack.languages)
            assertEquals("Local • Matcha", matchaPack.engineBadge)

            // Matcha without vocoder must fail with clear actionable error
            val badMatchaStage = java.io.File(root, "stage_bad_matcha").apply { mkdirs() }
            java.io.File(badMatchaStage, "matcha-en-only.onnx").writeBytes(byteArrayOf(1, 2))
            java.io.File(badMatchaStage, "tokens.txt").writeText("_ 0\n", Charsets.UTF_8)
            try {
                tts.inspectAndPrepareVoiceDir(badMatchaStage)
                fail("Expected Matcha without vocoder to fail")
            } catch (e: IllegalStateException) {
                assertTrue(e.message.orEmpty().contains("vocoder", ignoreCase = true))
            }

            // 3) Kokoro (.onnx + voices.bin + tokens.txt) inside a nested .zip archive
            val kokoroZip = java.io.File(root, "kokoro-custom.zip")
            java.util.zip.ZipOutputStream(kokoroZip.outputStream()).use { zos ->
                fun put(name: String, bytes: ByteArray) {
                    zos.putNextEntry(java.util.zip.ZipEntry(name))
                    zos.write(bytes)
                    zos.closeEntry()
                }
                put("kokoro-v1/model.int8.onnx", byteArrayOf(1, 2, 3))
                put("kokoro-v1/voices.bin", byteArrayOf(4, 5, 6))
                put("kokoro-v1/tokens.txt", "_ 0\nh 1\n".toByteArray(Charsets.UTF_8))
            }
            val kokoroStage = java.io.File(root, "stage_kokoro").apply { mkdirs() }
            tts.extractArchiveSafely(kokoroZip, kokoroZip.name, kokoroStage)
            val kokoroPack = tts.finalizeLocalVoiceImport(
                voicesRoot = voicesRoot,
                stagingDir = kokoroStage,
                suggestedName = kokoroZip.name,
                customTitle = "Custom Kokoro",
                preferredLangCode = "*",
            )
            assertEquals(app.offlinetranslator.engine.TtsVoiceType.KOKORO_MULTI, kokoroPack.type)
            assertEquals("Local • Kokoro", kokoroPack.engineBadge)
            assertEquals(listOf("*"), kokoroPack.languages)

            // 4) Zip-Slip protection blocks '../' traversal inside archives
            val evilZip = java.io.File(root, "evil.zip")
            java.util.zip.ZipOutputStream(evilZip.outputStream()).use { zos ->
                zos.putNextEntry(java.util.zip.ZipEntry("../escape.onnx"))
                zos.write(byteArrayOf(1, 2, 3))
                zos.closeEntry()
            }
            val evilStage = java.io.File(root, "stage_evil").apply { mkdirs() }
            try {
                tts.extractArchiveSafely(evilZip, evilZip.name, evilStage)
                fail("Expected Zip-Slip archive to be rejected")
            } catch (_: IllegalStateException) {
                // expected
            }

            // 5) Catalog resolution & Switch preference work seamlessly with local voices
            val localPacks = listOf(piperPack, matchaPack, kokoroPack)
            val installedIds = setOf("piper-sk", piperPack.id, matchaPack.id, kokoroPack.id)
            // Explicit Switch to local Slovak Piper overrides catalog piper-sk
            assertEquals(
                piperPack.id,
                TtsVoiceCatalog.pickInstalledForLanguage("sk", installedIds, mapOf("sk" to piperPack.id), localPacks)?.id,
            )
            // Explicit Switch back to catalog piper-sk works too
            assertEquals(
                "piper-sk",
                TtsVoiceCatalog.pickInstalledForLanguage("sk", installedIds, mapOf("sk" to "piper-sk"), localPacks)?.id,
            )
            // Matcha local voice auto-resolves for English when no catalog EN voice is installed
            assertEquals(
                matchaPack.id,
                TtsVoiceCatalog.pickInstalledForLanguage("en", installedIds, emptyMap(), localPacks)?.id,
            )
            // Wildcard ("*") local Kokoro voice serves languages without a dedicated installed voice (e.g. German)
            assertEquals(
                kokoroPack.id,
                TtsVoiceCatalog.pickInstalledForLanguage("de", installedIds, emptyMap(), localPacks)?.id,
            )
        } finally {
            root.deleteRecursively()
        }
    }
}
