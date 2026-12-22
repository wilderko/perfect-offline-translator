package app.offlinetranslator

import app.offlinetranslator.engine.LanguageCatalog
import app.offlinetranslator.engine.LocalInferenceEngine
import app.offlinetranslator.engine.OfflineDictionary
import app.offlinetranslator.engine.PromptBuilder
import app.offlinetranslator.engine.PromptRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.StringReader

class InferenceAndDictionaryTest {

    @Test
    fun bigLittleThreadDetectionExcludesSlowLittleCores() {
        // 2 Big + 6 LITTLE mid-range phone (e.g. Snapdragon 695 / Helio G99 / Exynos 1280)
        val midRange = listOf(1800000, 1800000, 1800000, 1800000, 1800000, 1800000, 2400000, 2400000)
        assertEquals(2, LocalInferenceEngine.computeOptimalCpuThreads(8, midRange))

        // 1 Prime + 3 Big + 4 LITTLE flagship (Snapdragon 8 Gen 1 / Pixel Tensor)
        val flagship134 = listOf(1800000, 1800000, 1800000, 1800000, 2500000, 2500000, 2500000, 3100000)
        assertEquals(4, LocalInferenceEngine.computeOptimalCpuThreads(8, flagship134))

        // 1 Prime + 5 Big + 2 LITTLE (Snapdragon 8 Gen 3 / Tensor G5) -> capped at 4 for LPDDR5 efficiency
        val flagship152 = listOf(2250000, 2250000, 2960000, 2960000, 3150000, 3150000, 3150000, 3300000)
        assertEquals(4, LocalInferenceEngine.computeOptimalCpuThreads(8, flagship152))

        // Unreadable sysfs fallback on 8-core device -> safe 4 threads (never 6 across LITTLE cores)
        assertEquals(4, LocalInferenceEngine.computeOptimalCpuThreads(8, emptyList()))
    }

    @Test
    fun hyMt3UserBodyOmitsTurnDelimitersForNativeChatTemplate() {
        val req = PromptRequest(
            text = "Hello world",
            sourceLang = LanguageCatalog.find("en"),
            targetLang = LanguageCatalog.find("sk"),
            tone = LanguageCatalog.findTone("neutral"),
        )
        val body = PromptBuilder.buildHyMt3UserBody(req)
        assertFalse(body.contains("<｜hy_begin▁of▁sentence｜>"))
        assertTrue(body.contains("Translate the following text into Slovak"))
        assertTrue(body.endsWith("Hello world"))
    }

    @Test
    fun offlineDictionaryResolvesPlumberHoneymoonAndPtBrInstantly() {
        val sample = """
            #v1	Wiktionary CC-BY-SA 4.0	en	sk	pt	pt-BR	cs	de
            plumber	inštalatér|vodoinštalatér	canalizador|encanador	encanador|canalizador	instalatér	Klempner|Installateur
            honeymoon	svadobná cesta|medové týždne	lua de mel	lua de mel	svatební cesta|líbánky	Flitterwochen
        """.trimIndent()
        val dict = OfflineDictionary.fromReader(BufferedReader(StringReader(sample)))
        assertNotNull(dict)
        dict!!

        val plumberSk = dict.lookup("plumber", "en", "sk")
        assertNotNull(plumberSk)
        assertEquals("inštalatér", plumberSk!!.primary)
        assertEquals(listOf("vodoinštalatér"), plumberSk.alternatives)

        val honeymoonSk = dict.lookup("Honeymoon", "en", "sk")
        assertNotNull(honeymoonSk)
        assertEquals("Svadobná cesta", honeymoonSk!!.primary)
        assertEquals(listOf("Medové týždne"), honeymoonSk.alternatives)

        val encanadorSk = dict.lookup("encanador", "pt-BR", "sk")
        assertNotNull(encanadorSk)
        assertEquals("inštalatér", encanadorSk!!.primary)

        val luaDeMelSk = dict.lookup("lua de mel", "pt-BR", "sk")
        assertNotNull(luaDeMelSk)
        assertEquals("svadobná cesta", luaDeMelSk!!.primary)

        val plumberPtBr = dict.lookup("plumber", "en", "pt-BR")
        assertNotNull(plumberPtBr)
        assertEquals("encanador", plumberPtBr!!.primary)

        // Single-word Auto-detect disambiguation
        assertEquals("pt", dict.detectLanguageForShortTerm("encanador", "sk"))
        assertEquals("pt", dict.detectLanguageForShortTerm("lua de mel", "sk"))
        assertEquals("en", dict.detectLanguageForShortTerm("plumber", "sk"))

        // Full sentences must bypass dictionary fast-path
        assertNull(dict.lookup("The plumber fixed the pipe.", "en", "sk"))
    }

    @Test
    fun bundledOfflineDictAssetLoadsAndTranslatesInstantly() {
        val assetFile = java.io.File("src/main/assets/dict/offline_dict.bin")
        assertTrue("Expected bundled asset at ${assetFile.absolutePath}", assetFile.isFile)
        val dict = assetFile.inputStream().use { OfflineDictionary.fromAutoStream(it) }
        assertNotNull(dict)
        dict!!
        assertEquals("inštalatér", dict.lookup("plumber", "en", "sk")?.primary)
        assertEquals("svadobná cesta", dict.lookup("honeymoon", "en", "sk")?.primary)
        assertEquals("inštalatér", dict.lookup("encanador", "pt-BR", "sk")?.primary)
        assertEquals("svadobná cesta", dict.lookup("lua de mel", "pt-BR", "sk")?.primary)
        assertEquals("pt", dict.detectLanguageForShortTerm("encanador", "sk"))
    }
}
