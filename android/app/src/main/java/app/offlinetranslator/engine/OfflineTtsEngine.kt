package app.offlinetranslator.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsKokoroModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsMatchaModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.ZipInputStream
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class TtsSpeakOutcome(
    val engineLabel: String,
    val usedNeural: Boolean,
    val suggestedPackId: String? = null,
)

data class SynthesizedAudio(
    val pcm16: ShortArray,
    val sampleRate: Int,
    val engineLabel: String,
)

/**
 * 100% offline Text-to-Speech engine for Android:
 * 1) Primary: Sherpa-ONNX on-device neural TTS (Kokoro-82M + Piper VITS + Coqui/Mimic3/MMS)
 *    with real-time streaming AudioTrack playback and instant cancellation.
 * 2) Automatic fallback: Android's built-in offline TextToSpeech engine (zero extra downloads).
 */
class OfflineTtsEngine(private val context: Context) {
    companion object {
        /**
         * Trims dead leading/trailing air and compresses overly long Piper/VITS internal pauses
         * so audiobooks play smoothly even at 1.25x–2.0x speed.
         */
        fun compressSpeechPauses(
            samples: FloatArray,
            sampleRate: Int,
            speed: Float = 1.0f,
            threshold: Float = 0.008f,
        ): ShortArray {
            val n = samples.size
            if (n == 0 || sampleRate <= 0) return ShortArray(0)
            val spd = speed.coerceIn(0.6f, 2.0f)
            val leadKeep = (sampleRate * 0.015f).toInt().coerceAtLeast(1)
            val trailKeep = (sampleRate * 0.035f).toInt().coerceAtLeast(1)
            val maxPauseSec = (0.18f / spd).coerceIn(0.08f, 0.22f)
            val maxInternalPause = (sampleRate * maxPauseSec).toInt().coerceAtLeast(1)

            var firstVoice = -1
            for (i in 0 until n) {
                val av = if (samples[i] < 0f) -samples[i] else samples[i]
                if (av >= threshold) {
                    firstVoice = i
                    break
                }
            }
            if (firstVoice == -1) {
                val keep = minOf(n, (sampleRate * 0.05f).toInt())
                return ShortArray(keep)
            }

            var lastVoice = firstVoice
            for (i in n - 1 downTo firstVoice) {
                val av = if (samples[i] < 0f) -samples[i] else samples[i]
                if (av >= threshold) {
                    lastVoice = i
                    break
                }
            }

            val start = (firstVoice - leadKeep).coerceAtLeast(0)
            val end = (lastVoice + trailKeep + 1).coerceAtMost(n)
            val tmp = ShortArray(end - start)
            var outLen = 0
            var silentRun = 0
            for (i in start until end) {
                val v = samples[i].coerceIn(-1f, 1f)
                val av = if (v < 0f) -v else v
                if (av < threshold) {
                    silentRun++
                    if (silentRun <= maxInternalPause) {
                        tmp[outLen++] = (v * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                    }
                } else {
                    silentRun = 0
                    tmp[outLen++] = (v * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                }
            }
            return if (outLen == tmp.size) tmp else tmp.copyOf(outLen)
        }

        internal fun buildWavHeader(sampleRate: Int, dataBytes: Long): ByteArray {
            val totalDataLen = (dataBytes + 36L).coerceAtMost(0xFFFFFFFFL)
            val clampedData = dataBytes.coerceAtMost(0xFFFFFFFFL)
            val byteRate = sampleRate * 2 // mono 16-bit PCM
            val bb = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            bb.put("RIFF".toByteArray(Charsets.US_ASCII))
            bb.putInt(totalDataLen.toInt())
            bb.put("WAVE".toByteArray(Charsets.US_ASCII))
            bb.put("fmt ".toByteArray(Charsets.US_ASCII))
            bb.putInt(16) // PCM chunk size
            bb.putShort(1) // PCM format
            bb.putShort(1) // mono
            bb.putInt(sampleRate)
            bb.putInt(byteRate)
            bb.putShort(2) // block align
            bb.putShort(16) // bits per sample
            bb.put("data".toByteArray(Charsets.US_ASCII))
            bb.putInt(clampedData.toInt())
            return bb.array()
        }

        const val LOCAL_META_FILE = "local_voice.json"
        const val LOCAL_ID_PREFIX = "local-"
        private const val MAX_VOICE_BYTES = 600L * 1024L * 1024L
        private const val MAX_VOICE_ENTRIES = 10_000
        private const val MAX_TREE_DEPTH = 8

        private val VOCODER_HINTS = listOf(
            "vocos", "vocoder", "hifigan", "hifi-gan", "hifi_gan", "melgan", "istftnet", "bigvgan",
        )

        data class DetectedLocalVoiceLayout(
            val type: TtsVoiceType,
            val primaryModel: File,
            val vocoderModel: File? = null,
            val tokensFile: File,
            val piperJsonFile: File? = null,
            val voicesBin: File? = null,
            val inferredLanguage: String? = null,
            val engineBadge: String,
        )

        internal fun isVocoderOnnx(name: String): Boolean {
            val low = name.lowercase(Locale.ROOT)
            return low.endsWith(".onnx") && VOCODER_HINTS.any { low.contains(it) }
        }

        internal fun isArchiveFileName(name: String): Boolean {
            val low = name.lowercase(Locale.ROOT)
            return low.endsWith(".tar.bz2") ||
                low.endsWith(".tbz2") ||
                low.endsWith(".tar.gz") ||
                low.endsWith(".tgz") ||
                low.endsWith(".zip")
        }

        internal fun formatVoiceSizeLabel(bytes: Long): String {
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb < 10.0) "%.1f MB".format(Locale.US, mb.coerceAtLeast(0.1)) else "%.0f MB".format(Locale.US, mb)
        }

        internal fun buildLocalVoiceId(displayName: String, existingIds: Set<String>): String {
            val rawSlug = displayName.lowercase(Locale.ROOT)
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
                .take(40)
                .ifBlank { "voice" }
            val base = "$LOCAL_ID_PREFIX$rawSlug"
            if (base !in existingIds) return base
            var suffix = 2
            while ("$base-$suffix" in existingIds) suffix++
            return "$base-$suffix"
        }

        internal fun findOnnxModelInDir(dir: File): File? {
            val files = dir.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".onnx", ignoreCase = true) && !isVocoderOnnx(it.name) }
                ?.sortedBy { it.name }
                .orEmpty()
            return files.firstOrNull { it.name.contains("int8", ignoreCase = true) }
                ?: files.firstOrNull()
                ?: dir.listFiles()
                    ?.filter { it.isFile && it.name.endsWith(".onnx", ignoreCase = true) }
                    ?.sortedBy { it.name }
                    ?.firstOrNull()
        }

        internal fun findVocoderOnnxInDir(dir: File): File? {
            val files = dir.listFiles()
                ?.filter { it.isFile && isVocoderOnnx(it.name) }
                ?.sortedBy { it.name }
                .orEmpty()
            return files.firstOrNull { it.name.contains("int8", ignoreCase = true) } ?: files.firstOrNull()
        }

        /**
         * Minimal pure-Kotlin JSON parser & serializer so Piper `.onnx.json` and `local_voice.json`
         * work identically on Android devices and JVM unit tests (without android.jar `org.json` stubs).
         */
        internal object MinimalJson {
            private class Parser(private val src: String) {
                var pos = 0

                fun skipWs() {
                    while (pos < src.length && src[pos].isWhitespace()) pos++
                }

                fun parseValue(): Any? {
                    skipWs()
                    if (pos >= src.length) error("Unexpected end of JSON")
                    return when (val ch = src[pos]) {
                        '{' -> parseObject()
                        '[' -> parseArray()
                        '"' -> parseString()
                        't' -> { expect("true"); true }
                        'f' -> { expect("false"); false }
                        'n' -> { expect("null"); null }
                        '-', in '0'..'9' -> parseNumber()
                        else -> error("Unexpected JSON char '$ch' at $pos")
                    }
                }

                private fun expect(lit: String) {
                    if (!src.startsWith(lit, pos)) error("Expected '$lit' at $pos")
                    pos += lit.length
                }

                private fun parseObject(): Map<String, Any?> {
                    pos++ // '{'
                    val out = linkedMapOf<String, Any?>()
                    skipWs()
                    if (pos < src.length && src[pos] == '}') {
                        pos++
                        return out
                    }
                    while (pos < src.length) {
                        skipWs()
                        val key = parseString()
                        skipWs()
                        if (pos >= src.length || src[pos] != ':') error("Expected ':' at $pos")
                        pos++
                        out[key] = parseValue()
                        skipWs()
                        if (pos < src.length && src[pos] == ',') {
                            pos++
                            continue
                        }
                        if (pos < src.length && src[pos] == '}') {
                            pos++
                            return out
                        }
                        error("Expected ',' or '}' at $pos")
                    }
                    error("Unterminated JSON object")
                }

                private fun parseArray(): List<Any?> {
                    pos++ // '['
                    val out = mutableListOf<Any?>()
                    skipWs()
                    if (pos < src.length && src[pos] == ']') {
                        pos++
                        return out
                    }
                    while (pos < src.length) {
                        out.add(parseValue())
                        skipWs()
                        if (pos < src.length && src[pos] == ',') {
                            pos++
                            continue
                        }
                        if (pos < src.length && src[pos] == ']') {
                            pos++
                            return out
                        }
                        error("Expected ',' or ']' at $pos")
                    }
                    error("Unterminated JSON array")
                }

                private fun parseString(): String {
                    if (pos >= src.length || src[pos] != '"') error("Expected '\"' at $pos")
                    pos++
                    val sb = StringBuilder()
                    while (pos < src.length) {
                        val c = src[pos++]
                        when (c) {
                            '"' -> return sb.toString()
                            '\\' -> {
                                if (pos >= src.length) error("Unterminated JSON escape")
                                when (val esc = src[pos++]) {
                                    '"' -> sb.append('"')
                                    '\\' -> sb.append('\\')
                                    '/' -> sb.append('/')
                                    'b' -> sb.append('\b')
                                    'f' -> sb.append('\u000C')
                                    'n' -> sb.append('\n')
                                    'r' -> sb.append('\r')
                                    't' -> sb.append('\t')
                                    'u' -> {
                                        if (pos + 4 > src.length) error("Invalid \\u escape")
                                        val code = src.substring(pos, pos + 4).toInt(16)
                                        pos += 4
                                        sb.append(code.toChar())
                                    }
                                    else -> sb.append(esc)
                                }
                            }
                            else -> sb.append(c)
                        }
                    }
                    error("Unterminated JSON string")
                }

                private fun parseNumber(): Number {
                    val start = pos
                    if (src[pos] == '-') pos++
                    while (pos < src.length && src[pos] in '0'..'9') pos++
                    var isFloat = false
                    if (pos < src.length && src[pos] == '.') {
                        isFloat = true
                        pos++
                        while (pos < src.length && src[pos] in '0'..'9') pos++
                    }
                    if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                        isFloat = true
                        pos++
                        if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                        while (pos < src.length && src[pos] in '0'..'9') pos++
                    }
                    val token = src.substring(start, pos)
                    return if (isFloat) token.toDouble() else token.toLong()
                }
            }

            @Suppress("UNCHECKED_CAST")
            fun parseObject(json: String): Map<String, Any?> = Parser(json).parseValue() as? Map<String, Any?>
                ?: error("Expected JSON object")

            fun escape(s: String): String {
                val sb = StringBuilder(s.length + 2)
                sb.append('"')
                for (c in s) {
                    when (c) {
                        '"' -> sb.append("\\\"")
                        '\\' -> sb.append("\\\\")
                        '\b' -> sb.append("\\b")
                        '\u000C' -> sb.append("\\f")
                        '\n' -> sb.append("\\n")
                        '\r' -> sb.append("\\r")
                        '\t' -> sb.append("\\t")
                        else -> if (c.code < 0x20) {
                            sb.append("\\u%04x".format(Locale.US, c.code))
                        } else {
                            sb.append(c)
                        }
                    }
                }
                sb.append('"')
                return sb.toString()
            }
        }

        /**
         * Converts a Piper `.onnx.json` config (`phoneme_id_map`) into Sherpa-ONNX `tokens.txt` format (`<phoneme> <id>`).
         * Returns the number of tokens written.
         */
        @Suppress("UNCHECKED_CAST")
        fun generateTokensFromPiperJson(piperJsonFile: File, outTokensFile: File): Int {
            val root = MinimalJson.parseObject(piperJsonFile.readText(Charsets.UTF_8))
            val phonemeMap = root["phoneme_id_map"] as? Map<String, Any?>
                ?: error("Piper config ${piperJsonFile.name} does not contain phoneme_id_map.")
            val entries = mutableListOf<Pair<String, Long>>()
            for ((phoneme, rawIds) in phonemeMap) {
                val list = rawIds as? List<Any?> ?: continue
                val firstId = (list.firstOrNull() as? Number)?.toLong() ?: continue
                if (phoneme.contains('\n') || phoneme.contains('\r')) continue
                entries.add(phoneme to firstId)
            }
            if (entries.isEmpty()) {
                error("Piper config ${piperJsonFile.name} has an empty phoneme_id_map.")
            }
            entries.sortBy { it.second }
            val sb = StringBuilder(entries.size * 8)
            for ((phoneme, id) in entries) {
                sb.append(phoneme).append(' ').append(id).append('\n')
            }
            outTokensFile.writeText(sb.toString(), Charsets.UTF_8)
            return entries.size
        }

        internal fun mapLocaleTagToCatalogCode(rawTag: String?): String? {
            if (rawTag.isNullOrBlank()) return null
            val norm = rawTag.trim().replace('_', '-')
            val low = norm.lowercase(Locale.ROOT)
            val exactRegional = when {
                low == "es-mx" || low == "es-419" -> "es-MX"
                low == "fr-ca" -> "fr-CA"
                low == "pt-br" -> "pt-BR"
                low == "ar-eg" -> "ar-EG"
                low == "zh-tw" || low == "zh-hant" || low == "zh-hk" -> "zh-TW"
                else -> null
            }
            if (exactRegional != null) return exactRegional
            val base = low.substringBefore('-')
            val mappedBase = when (base) {
                "cz" -> "cs"
                "iw" -> "he"
                "in" -> "id"
                "nb", "nn" -> "no"
                "tl" -> "fil"
                "cmn", "yue" -> "zh"
                "eng" -> "en"
                "slk", "slo" -> "sk"
                "ces", "cze" -> "cs"
                "deu", "ger" -> "de"
                "fra", "fre" -> "fr"
                "spa" -> "es"
                "ita" -> "it"
                "pol" -> "pl"
                "hun" -> "hu"
                "ukr" -> "uk"
                "rus" -> "ru"
                "por" -> "pt"
                "nld", "dut" -> "nl"
                "swe" -> "sv"
                "nor" -> "no"
                "dan" -> "da"
                "fin" -> "fi"
                "ron", "rum" -> "ro"
                "bul" -> "bg"
                "hrv" -> "hr"
                "srp" -> "sr"
                "slv" -> "sl"
                "ell", "gre" -> "el"
                "tur" -> "tr"
                "lit" -> "lt"
                "lav" -> "lv"
                "est" -> "et"
                "cat" -> "ca"
                "isl", "ice" -> "is"
                "ara" -> "ar"
                "heb" -> "he"
                "fas", "per" -> "fa"
                "zho", "chi" -> "zh"
                "jpn" -> "ja"
                "kor" -> "ko"
                "vie" -> "vi"
                "tha" -> "th"
                "ind" -> "id"
                "hin" -> "hi"
                "ben" -> "bn"
                "urd" -> "ur"
                "tam" -> "ta"
                "tel" -> "te"
                "mar" -> "mr"
                "guj" -> "gu"
                "kan" -> "kn"
                "mal" -> "ml"
                "pan" -> "pa"
                "swa" -> "sw"
                else -> base
            }
            return LanguageCatalog.languages.firstOrNull {
                it.code.equals(mappedBase, ignoreCase = true)
            }?.code
        }

        @Suppress("UNCHECKED_CAST")
        fun inferLanguageFromPiperJson(piperJsonFile: File): String? = runCatching {
            val root = MinimalJson.parseObject(piperJsonFile.readText(Charsets.UTF_8))
            val langObj = root["language"] as? Map<String, Any?>
            val espeakObj = root["espeak"] as? Map<String, Any?>
            val candidates = listOfNotNull(
                langObj?.get("code") as? String,
                langObj?.get("family") as? String,
                espeakObj?.get("voice") as? String,
            )
            candidates.firstNotNullOfOrNull { mapLocaleTagToCatalogCode(it) }
        }.getOrNull()

        fun inferLanguageFromName(name: String): String? {
            val low = name.lowercase(Locale.ROOT)
            if (low.contains("multi-lang") || low.contains("multilang") || low.contains("kokoro-multi")) {
                return "*"
            }
            // Match standard locale tags like sk_SK, en_US, es_MX, pt_BR, zh_CN, de-DE (scan all matches)
            Regex("""(?:^|[-_.\s/])([a-z]{2,3})[_-]([a-z]{2})(?=$|[-_.\s/])""")
                .findAll(low)
                .forEach { m ->
                    mapLocaleTagToCatalogCode("${m.groupValues[1]}-${m.groupValues[2]}")?.let { return it }
                }
            // Match Sherpa-ONNX naming like vits-coqui-sk-cv, vits-mms-tha, matcha-icefall-zh-baker
            Regex("""(?:vits|piper|coqui|mms|mimic3|matcha|kokoro)[-_](?:[a-z0-9]+[-_])?([a-z]{2,3})(?=$|[-_.\s/])""")
                .findAll(low)
                .forEach { m ->
                    val tok = m.groupValues[1]
                    if (tok !in setOf("int", "vits", "tts", "low", "mid", "med", "cv", "en8")) {
                        mapLocaleTagToCatalogCode(tok)?.let { return it }
                    }
                }
            return null
        }

        /**
         * Inspects a staged voice directory, auto-generating `tokens.txt` from a Piper `.onnx.json` if needed,
         * and detects whether the voice is Kokoro, Matcha, or Piper/VITS.
         */
        fun inspectAndPrepareVoiceDir(dir: File): DetectedLocalVoiceLayout {
            val allFiles = dir.listFiles()?.filter { it.isFile }.orEmpty().sortedBy { it.name }
            val onnxFiles = allFiles.filter { it.name.endsWith(".onnx", ignoreCase = true) }
            if (onnxFiles.isEmpty()) {
                error("No .onnx model file found in selected voice folder or files.")
            }

            val voicesBin = allFiles.firstOrNull { it.name.equals("voices.bin", ignoreCase = true) }
            val vocoderOnnx = findVocoderOnnxInDir(dir)
            val primaryOnnx = findOnnxModelInDir(dir)
                ?: error("No acoustic/TTS .onnx model found.")
            val piperJson = allFiles.firstOrNull {
                it.name.endsWith(".onnx.json", ignoreCase = true)
            } ?: allFiles.firstOrNull {
                it.name.endsWith(".json", ignoreCase = true) &&
                    !it.name.equals(LOCAL_META_FILE, ignoreCase = true) &&
                    runCatching { it.readText(Charsets.UTF_8).contains("phoneme_id_map") }.getOrDefault(false)
            }

            val tokensFile = File(dir, "tokens.txt")
            if (!tokensFile.isFile && piperJson != null) {
                generateTokensFromPiperJson(piperJson, tokensFile)
            }
            if (!tokensFile.isFile) {
                error("Missing tokens.txt (or Piper .onnx.json with phoneme_id_map) in voice directory.")
            }

            val inferredLang = piperJson?.let { inferLanguageFromPiperJson(it) }
                ?: inferLanguageFromName(primaryOnnx.nameWithoutExtension)
                ?: inferLanguageFromName(dir.name)

            return when {
                voicesBin != null -> DetectedLocalVoiceLayout(
                    type = TtsVoiceType.KOKORO_MULTI,
                    primaryModel = primaryOnnx,
                    tokensFile = tokensFile,
                    piperJsonFile = piperJson,
                    voicesBin = voicesBin,
                    inferredLanguage = inferredLang ?: "*",
                    engineBadge = "Local • Kokoro",
                )
                vocoderOnnx != null && vocoderOnnx != primaryOnnx -> DetectedLocalVoiceLayout(
                    type = TtsVoiceType.MATCHA,
                    primaryModel = primaryOnnx,
                    vocoderModel = vocoderOnnx,
                    tokensFile = tokensFile,
                    piperJsonFile = piperJson,
                    inferredLanguage = inferredLang,
                    engineBadge = "Local • Matcha",
                )
                primaryOnnx.name.contains("matcha", ignoreCase = true) && vocoderOnnx == null -> {
                    error("Matcha voice requires both an acoustic .onnx model and a vocoder .onnx (e.g. vocos-22khz-univ.onnx).")
                }
                else -> DetectedLocalVoiceLayout(
                    type = TtsVoiceType.VITS,
                    primaryModel = primaryOnnx,
                    tokensFile = tokensFile,
                    piperJsonFile = piperJson,
                    inferredLanguage = inferredLang,
                    engineBadge = if (piperJson != null || primaryOnnx.name.contains("piper", ignoreCase = true)) {
                        "Local • Piper VITS"
                    } else {
                        "Local • Sherpa VITS"
                    },
                )
            }
        }

        fun writeLocalVoiceMeta(dir: File, pack: TtsVoicePack) {
            val langsJson = pack.languages.joinToString(",") { MinimalJson.escape(it) }
            val json = buildString {
                append("{\n")
                append("  \"id\": ").append(MinimalJson.escape(pack.id)).append(",\n")
                append("  \"title\": ").append(MinimalJson.escape(pack.title)).append(",\n")
                append("  \"engineBadge\": ").append(MinimalJson.escape(pack.engineBadge)).append(",\n")
                append("  \"type\": ").append(MinimalJson.escape(pack.type.name)).append(",\n")
                append("  \"languages\": [").append(langsJson).append("],\n")
                append("  \"sizeLabel\": ").append(MinimalJson.escape(pack.sizeLabel)).append(",\n")
                append("  \"sizeBytesEstimate\": ").append(pack.sizeBytesEstimate).append("\n")
                append("}\n")
            }
            File(dir, LOCAL_META_FILE).writeText(json, Charsets.UTF_8)
        }

        @Suppress("UNCHECKED_CAST")
        fun readLocalVoiceMeta(dir: File): TtsVoicePack? {
            val metaFile = File(dir, LOCAL_META_FILE)
            if (!metaFile.isFile) return null
            return runCatching {
                val root = MinimalJson.parseObject(metaFile.readText(Charsets.UTF_8))
                val id = (root["id"] as? String)?.takeIf { it.isNotBlank() } ?: dir.name
                val title = (root["title"] as? String)?.takeIf { it.isNotBlank() } ?: dir.name
                val badge = (root["engineBadge"] as? String)?.takeIf { it.isNotBlank() } ?: "Local • Sherpa-ONNX"
                val typeStr = (root["type"] as? String) ?: TtsVoiceType.VITS.name
                val type = runCatching { TtsVoiceType.valueOf(typeStr) }.getOrDefault(TtsVoiceType.VITS)
                val langs = (root["languages"] as? List<Any?>)
                    ?.mapNotNull { it as? String }
                    ?.filter { it.isNotBlank() }
                    ?.ifEmpty { listOf("*") }
                    ?: listOf("*")
                val bytes = (root["sizeBytesEstimate"] as? Number)?.toLong()
                    ?: dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                val sizeLabel = (root["sizeLabel"] as? String)?.takeIf { it.isNotBlank() }
                    ?: formatVoiceSizeLabel(bytes)
                TtsVoicePack(
                    id = id,
                    title = title,
                    engineBadge = badge,
                    type = type,
                    languages = langs,
                    archiveName = "",
                    sizeLabel = sizeLabel,
                    sizeBytesEstimate = bytes,
                    featured = false,
                    isLocal = true,
                )
            }.getOrNull()
        }

        internal fun validateArchiveEntryPath(name: String, destRoot: File, canonicalRoot: String): File {
            if (name.isBlank() || name.contains("..") || name.startsWith("/") || name.startsWith("\\") || name.contains('\u0000')) {
                error("Invalid path in voice archive: $name")
            }
            val outFile = File(destRoot, name)
            val canon = outFile.canonicalPath
            if (!canon.startsWith(canonicalRoot) && canon != destRoot.canonicalPath) {
                error("Zip-Slip protection blocked path: $name")
            }
            return outFile
        }

        /**
         * Path-traversal-safe extraction for `.tar.bz2`, `.tar.gz`/`.tgz`, and `.zip` Sherpa-ONNX archives.
         */
        fun extractArchiveSafely(archive: File, fileName: String, destRoot: File) {
            val low = fileName.lowercase(Locale.ROOT)
            val canonicalRoot = destRoot.canonicalPath + File.separator
            var totalWritten = 0L
            var entryCount = 0
            val buf = ByteArray(64 * 1024)

            fun writeBounded(inp: InputStream, outFile: File) {
                outFile.parentFile?.mkdirs()
                FileOutputStream(outFile).use { fos ->
                    while (true) {
                        val n = inp.read(buf)
                        if (n <= 0) break
                        totalWritten += n
                        if (totalWritten > MAX_VOICE_BYTES) {
                            error("Voice archive exceeded safety size limit (600 MB).")
                        }
                        fos.write(buf, 0, n)
                    }
                }
            }

            if (low.endsWith(".zip")) {
                BufferedInputStream(archive.inputStream()).use { bis ->
                    ZipInputStream(bis).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            if (++entryCount > MAX_VOICE_ENTRIES) error("Voice archive exceeded maximum entry limit.")
                            val outFile = validateArchiveEntryPath(entry.name, destRoot, canonicalRoot)
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                writeBounded(zis, outFile)
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                }
                return
            }

            BufferedInputStream(archive.inputStream()).use { bis ->
                val decompressed: InputStream = when {
                    low.endsWith(".tar.gz") || low.endsWith(".tgz") -> GzipCompressorInputStream(bis)
                    low.endsWith(".tar.bz2") || low.endsWith(".tbz2") -> BZip2CompressorInputStream(bis)
                    else -> error("Unsupported voice archive format: $fileName (use .tar.bz2, .tar.gz, .tgz, or .zip).")
                }
                decompressed.use { comp ->
                    TarArchiveInputStream(comp).use { tis ->
                        var entry = tis.nextEntry
                        while (entry != null) {
                            if (++entryCount > MAX_VOICE_ENTRIES) error("Voice archive exceeded maximum entry limit.")
                            val outFile = validateArchiveEntryPath(entry.name, destRoot, canonicalRoot)
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else if (entry.isFile) {
                                writeBounded(tis, outFile)
                            }
                            entry = tis.nextEntry
                        }
                    }
                }
            }
        }

        /**
         * Pure file-system installer for a staged local voice directory (used by SAF folder/file/archive importers
         * and directly verifiable in JVM unit tests).
         */
        fun finalizeLocalVoiceImport(
            voicesRoot: File,
            stagingDir: File,
            suggestedName: String,
            customTitle: String? = null,
            preferredLangCode: String? = null,
        ): TtsVoicePack {
            voicesRoot.mkdirs()
            // Flatten single nested root directory (common inside Sherpa-ONNX archives or zipped folders)
            val children = stagingDir.listFiles().orEmpty().filter { it.name != "__MACOSX" && !it.name.startsWith("._") }
            val contentRoot = if (children.size == 1 && children[0].isDirectory) children[0] else stagingDir

            val layout = inspectAndPrepareVoiceDir(contentRoot)
            val cleanTitle = customTitle?.trim()?.takeIf { it.isNotBlank() }
                ?: suggestedName
                    .removeSuffix(".tar.bz2")
                    .removeSuffix(".tar.gz")
                    .removeSuffix(".tbz2")
                    .removeSuffix(".tgz")
                    .removeSuffix(".zip")
                    .removeSuffix(".onnx")
                    .trim()
                    .ifBlank { layout.primaryModel.nameWithoutExtension }

            val existingIds = voicesRoot.listFiles()?.filter { it.isDirectory }?.map { it.name }?.toSet().orEmpty()
            val voiceId = buildLocalVoiceId(cleanTitle, existingIds)
            val targetDir = File(voicesRoot, voiceId)

            val autoLang = layout.inferredLanguage
                ?: inferLanguageFromName(suggestedName)
                ?: inferLanguageFromName(cleanTitle)
            val resolvedLangs: List<String> = when {
                preferredLangCode == "*" -> listOf("*")
                !preferredLangCode.isNullOrBlank() && preferredLangCode != "auto" -> listOf(preferredLangCode)
                layout.type == TtsVoiceType.KOKORO_MULTI -> TtsVoiceCatalog.kokoroSpeakers.keys.toList()
                !autoLang.isNullOrBlank() -> listOf(autoLang)
                else -> listOf("*")
            }

            if (targetDir.exists()) targetDir.deleteRecursively()
            if (contentRoot != stagingDir) {
                if (!contentRoot.renameTo(targetDir)) {
                    contentRoot.copyRecursively(targetDir, overwrite = true)
                }
                stagingDir.deleteRecursively()
            } else {
                if (!stagingDir.renameTo(targetDir)) {
                    stagingDir.copyRecursively(targetDir, overwrite = true)
                    stagingDir.deleteRecursively()
                }
            }

            val totalBytes = targetDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            val pack = TtsVoicePack(
                id = voiceId,
                title = cleanTitle,
                engineBadge = layout.engineBadge,
                type = layout.type,
                languages = resolvedLangs,
                archiveName = "",
                sizeLabel = formatVoiceSizeLabel(totalBytes),
                sizeBytesEstimate = totalBytes,
                featured = false,
                isLocal = true,
            )
            writeLocalVoiceMeta(targetDir, pack)
            File(targetDir, ".ready").writeText("ok\n")
            return pack
        }
    }

    private val tag = "OfflineTtsEngine"
    val voicesDir: File = File(context.filesDir, "tts_voices").apply { mkdirs() }

    private val ttsMutex = Mutex()
    private var loadedVoiceId: String? = null
    private var loadedSherpaTts: OfflineTts? = null

    @Volatile
    private var activeTrack: AudioTrack? = null
    private val stopRequested = AtomicBoolean(false)

    @Volatile
    private var systemTts: TextToSpeech? = null
    private val systemTtsReady = AtomicBoolean(false)

    fun listInstalledVoiceIds(): Set<String> {
        return voicesDir.listFiles()
            ?.filter { dir -> dir.isDirectory && File(dir, ".ready").exists() && findOnnxModel(dir) != null }
            ?.map { it.name }
            ?.toSet()
            ?: emptySet()
    }

    fun listLocalVoicePacks(): List<TtsVoicePack> {
        return voicesDir.listFiles()
            ?.filter { dir ->
                dir.isDirectory &&
                    File(dir, ".ready").exists() &&
                    File(dir, LOCAL_META_FILE).isFile &&
                    findOnnxModel(dir) != null
            }
            ?.mapNotNull { readLocalVoiceMeta(it) }
            ?.sortedBy { it.title.lowercase(Locale.ROOT) }
            ?: emptyList()
    }

    /**
     * Imports a local Sherpa-ONNX TTS voice folder selected via Android SAF (`OpenDocumentTree`).
     * Works 100% offline (even with Offline Network Lockdown enabled).
     */
    suspend fun importLocalVoiceFromTreeUri(
        treeUri: Uri,
        customTitle: String? = null,
        preferredLangCode: String? = null,
        onProgress: (label: String) -> Unit = {},
    ): TtsVoicePack = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        val folderName = queryDocumentDisplayName(rootDocUri)
            ?: treeDocId.substringAfterLast('/').substringAfterLast(':').ifBlank { "Local Voice" }

        val stagingDir = File(voicesDir, "import_${System.currentTimeMillis()}.staging")
        stagingDir.mkdirs()
        var totalBytes = 0L
        var fileCount = 0

        fun copyTreeRecursive(parentDocId: String, destDir: File, depth: Int) {
            if (depth > MAX_TREE_DEPTH) error("Voice folder nesting exceeded maximum depth ($MAX_TREE_DEPTH).")
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
            )
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val buf = ByteArray(64 * 1024)
                while (cursor.moveToNext()) {
                    if (!coroutineContext.isActive) error("Voice import cancelled.")
                    val childId = cursor.getString(idCol) ?: continue
                    val rawName = cursor.getString(nameCol)?.trim() ?: continue
                    val mime = cursor.getString(mimeCol) ?: ""
                    if (rawName.isBlank() || rawName == "." || rawName == ".." || rawName.contains('/') || rawName.contains('\\')) {
                        continue
                    }
                    val target = File(destDir, rawName)
                    if (!target.canonicalPath.startsWith(stagingDir.canonicalPath + File.separator)) {
                        error("Blocked invalid path during import: $rawName")
                    }
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        target.mkdirs()
                        copyTreeRecursive(childId, target, depth + 1)
                    } else {
                        if (++fileCount > MAX_VOICE_ENTRIES) error("Too many files in voice folder (max $MAX_VOICE_ENTRIES).")
                        if (fileCount == 1 || fileCount % 25 == 0 || rawName.endsWith(".onnx", ignoreCase = true)) {
                            onProgress("Copying $rawName...")
                        }
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                        resolver.openInputStream(docUri)?.use { inp ->
                            FileOutputStream(target).use { out ->
                                while (true) {
                                    val n = inp.read(buf)
                                    if (n <= 0) break
                                    totalBytes += n
                                    if (totalBytes > MAX_VOICE_BYTES) {
                                        error("Voice folder exceeded 600 MB safety limit.")
                                    }
                                    out.write(buf, 0, n)
                                }
                            }
                        } ?: error("Could not read file: $rawName")
                    }
                }
            } ?: error("Could not open selected folder.")
        }

        try {
            onProgress("Copying local voice folder ($folderName)...")
            copyTreeRecursive(treeDocId, stagingDir, 0)
            onProgress("Validating Sherpa-ONNX model files...")
            finalizeLocalVoiceImport(
                voicesRoot = voicesDir,
                stagingDir = stagingDir,
                suggestedName = folderName,
                customTitle = customTitle,
                preferredLangCode = preferredLangCode,
            )
        } catch (t: Throwable) {
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            throw t
        }
    }

    /**
     * Imports a local Sherpa-ONNX voice from one or more SAF document URIs:
     * - Single archive (`.tar.bz2`, `.tar.gz`, `.tgz`, `.zip`), OR
     * - Individual model files (e.g., Piper `.onnx` + `.onnx.json`, Matcha acoustic `.onnx` + vocoder `.onnx` + `tokens.txt`, Kokoro `.onnx` + `voices.bin` + `tokens.txt`).
     */
    suspend fun importLocalVoiceFromFileUris(
        uris: List<Uri>,
        customTitle: String? = null,
        preferredLangCode: String? = null,
        onProgress: (label: String) -> Unit = {},
    ): TtsVoicePack = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) error("No voice files selected.")
        val resolver = context.contentResolver
        val stagingDir = File(voicesDir, "import_${System.currentTimeMillis()}.staging")
        val tmpArchive = File(voicesDir, "import_${System.currentTimeMillis()}.archive.tmp")
        stagingDir.mkdirs()

        try {
            val namedUris = uris.mapIndexed { idx, uri ->
                val rawName = queryDocumentDisplayName(uri)
                    ?: uri.lastPathSegment?.substringAfterLast('/')
                    ?: "voice_file_$idx"
                val safeName = rawName.substringAfterLast('/').substringAfterLast('\\').trim()
                if (safeName.isBlank() || safeName == "." || safeName == "..") {
                    error("Invalid filename in selection: $rawName")
                }
                safeName to uri
            }

            if (namedUris.size == 1 && isArchiveFileName(namedUris[0].first)) {
                val (archName, archUri) = namedUris[0]
                onProgress("Reading archive $archName...")
                var copied = 0L
                val buf = ByteArray(64 * 1024)
                resolver.openInputStream(archUri)?.use { inp ->
                    FileOutputStream(tmpArchive).use { out ->
                        while (true) {
                            if (!coroutineContext.isActive) error("Voice import cancelled.")
                            val n = inp.read(buf)
                            if (n <= 0) break
                            copied += n
                            if (copied > MAX_VOICE_BYTES) error("Voice archive exceeded 600 MB safety limit.")
                            out.write(buf, 0, n)
                        }
                    }
                } ?: error("Could not read archive: $archName")

                onProgress("Extracting $archName...")
                extractArchiveSafely(tmpArchive, archName, stagingDir)
                tmpArchive.delete()

                onProgress("Validating Sherpa-ONNX model files...")
                return@withContext finalizeLocalVoiceImport(
                    voicesRoot = voicesDir,
                    stagingDir = stagingDir,
                    suggestedName = archName,
                    customTitle = customTitle,
                    preferredLangCode = preferredLangCode,
                )
            }

            var totalBytes = 0L
            val buf = ByteArray(64 * 1024)
            for ((safeName, uri) in namedUris) {
                if (!coroutineContext.isActive) error("Voice import cancelled.")
                onProgress("Copying $safeName...")
                val destFile = File(stagingDir, safeName)
                if (!destFile.canonicalPath.startsWith(stagingDir.canonicalPath + File.separator)) {
                    error("Invalid filename: $safeName")
                }
                resolver.openInputStream(uri)?.use { inp ->
                    FileOutputStream(destFile).use { out ->
                        while (true) {
                            val n = inp.read(buf)
                            if (n <= 0) break
                            totalBytes += n
                            if (totalBytes > MAX_VOICE_BYTES) error("Voice files exceeded 600 MB safety limit.")
                            out.write(buf, 0, n)
                        }
                    }
                } ?: error("Could not read file: $safeName")
            }

            val suggested = namedUris.firstOrNull { (n, _) ->
                n.endsWith(".onnx", ignoreCase = true) && !isVocoderOnnx(n)
            }?.first ?: namedUris.first().first

            onProgress("Validating Sherpa-ONNX model files...")
            finalizeLocalVoiceImport(
                voicesRoot = voicesDir,
                stagingDir = stagingDir,
                suggestedName = suggested,
                customTitle = customTitle,
                preferredLangCode = preferredLangCode,
            )
        } catch (t: Throwable) {
            tmpArchive.delete()
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            throw t
        }
    }

    private fun queryDocumentDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0)?.takeIf { it.isNotBlank() } else null
        }
    }.getOrNull()

    fun voiceDiskSizeLabel(voiceId: String): String {
        val dir = File(voicesDir, voiceId)
        if (!dir.exists()) return ""
        val bytes = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return "%.0f MB".format(bytes / (1024.0 * 1024.0))
    }

    fun deleteVoice(voiceId: String) {
        stop()
        if (loadedVoiceId?.startsWith(voiceId) == true) {
            unloadSherpaLocked()
        }
        val dir = File(voicesDir, voiceId)
        if (dir.canonicalFile.parentFile == voicesDir.canonicalFile && dir.exists()) {
            dir.deleteRecursively()
        }
    }

    /**
     * One-time HTTPS download + path-traversal-safe .tar.bz2 extraction of a neural TTS voice pack.
     */
    suspend fun downloadVoice(
        pack: TtsVoicePack,
        onProgress: (progress: Float, label: String) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        NetworkGuard.assertNetworkAllowed("TTS voice download (${pack.id})")
        val archiveFile = File(voicesDir, "${pack.id}.tar.bz2.part")
        val stagingDir = File(voicesDir, "${pack.id}.staging")
        val targetDir = File(voicesDir, pack.id)
        if (stagingDir.exists()) stagingDir.deleteRecursively()

        var urlStr = pack.downloadUrl
        var conn: HttpURLConnection
        var redirects = 0
        while (true) {
            val parsed = URL(urlStr)
            if (!parsed.protocol.equals("https", ignoreCase = true)) {
                error("Voice download requires HTTPS.")
            }
            conn = (parsed.openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "PerfectOfflineTranslator-Android/1.2")
            }
            val code = conn.responseCode
            if (code in 301..308) {
                val loc = conn.getHeaderField("Location") ?: break
                conn.disconnect()
                urlStr = URL(URL(urlStr), loc).toString()
                if (++redirects > 10) error("Too many redirects while downloading voice.")
            } else {
                break
            }
        }

        val respCode = conn.responseCode
        if (respCode !in 200..299) {
            conn.disconnect()
            error("Voice download failed (HTTP $respCode)")
        }

        val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: pack.sizeBytesEstimate
        var downloaded = 0L
        var lastReport = 0L

        try {
            onProgress(0.02f, "Downloading ${pack.title}...")
            conn.inputStream.use { inp ->
                FileOutputStream(archiveFile).use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (coroutineContext.isActive) {
                        val n = inp.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        downloaded += n
                        val now = System.currentTimeMillis()
                        if (now - lastReport > 180) {
                            val pct = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) * 0.8f
                            val dlMb = downloaded / (1024.0 * 1024.0)
                            val totMb = totalBytes / (1024.0 * 1024.0)
                            onProgress(pct, "${pack.id}: %.1f / %.1f MB".format(dlMb, totMb))
                            lastReport = now
                        }
                    }
                }
            }
            if (!coroutineContext.isActive) {
                archiveFile.delete()
                error("Voice download cancelled.")
            }

            onProgress(0.85f, "Extracting neural voice (${pack.id})...")
            stagingDir.mkdirs()
            extractTarBz2Safely(archiveFile, stagingDir)
            archiveFile.delete()

            // Flatten single top-level directory inside Sherpa-ONNX archives
            val children = stagingDir.listFiles().orEmpty()
            val contentRoot = if (children.size == 1 && children[0].isDirectory) children[0] else stagingDir
            if (findOnnxModel(contentRoot) == null || !File(contentRoot, "tokens.txt").isFile) {
                error("Invalid voice archive (missing .onnx or tokens.txt).")
            }

            if (targetDir.exists()) targetDir.deleteRecursively()
            if (contentRoot != stagingDir) {
                if (!contentRoot.renameTo(targetDir)) {
                    contentRoot.copyRecursively(targetDir, overwrite = true)
                }
                stagingDir.deleteRecursively()
            } else {
                if (!stagingDir.renameTo(targetDir)) {
                    stagingDir.copyRecursively(targetDir, overwrite = true)
                    stagingDir.deleteRecursively()
                }
            }
            File(targetDir, ".ready").writeText("ok\n")
            onProgress(1f, "Voice ready (100% offline)")
            targetDir
        } catch (t: Throwable) {
            archiveFile.delete()
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            throw t
        } finally {
            conn.disconnect()
        }
    }

    private fun extractTarBz2Safely(archive: File, destRoot: File) {
        extractArchiveSafely(archive, "${archive.name}.tar.bz2", destRoot)
    }

    fun stop() {
        stopRequested.set(true)
        try {
            activeTrack?.let { tr ->
                if (tr.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    tr.pause()
                    tr.flush()
                }
                tr.stop()
            }
        } catch (_: Throwable) {
        }
        try {
            systemTts?.stop()
        } catch (_: Throwable) {
        }
    }

    suspend fun speak(
        text: String,
        langCode: String,
        speed: Float = 1.0f,
        preferredVoiceByLang: Map<String, String> = emptyMap(),
        forcedVoiceId: String? = null,
        onEngineResolved: (TtsSpeakOutcome) -> Unit = {},
    ): TtsSpeakOutcome = withContext(Dispatchers.IO) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return@withContext TtsSpeakOutcome("", false)

        stop()
        stopRequested.set(false)

        val pack = resolveSherpaPack(langCode, preferredVoiceByLang, forcedVoiceId)

        if (pack != null) {
            val outcome = TtsSpeakOutcome(
                engineLabel = pack.title,
                usedNeural = true,
                suggestedPackId = null,
            )
            onEngineResolved(outcome)
            speakWithSherpa(pack, cleaned, langCode, speed)
            return@withContext outcome
        }

        // Instant zero-download fallback to Android's built-in offline TextToSpeech
        val suggested = TtsVoiceCatalog.recommendedForLanguage(langCode)?.id
        val outcome = TtsSpeakOutcome(
            engineLabel = "System Offline TTS",
            usedNeural = false,
            suggestedPackId = suggested,
        )
        onEngineResolved(outcome)
        speakWithSystemOfflineTts(cleaned, langCode, speed)
        outcome
    }

    private fun resolveSherpaPack(
        langCode: String,
        preferredVoiceByLang: Map<String, String>,
        forcedVoiceId: String?,
    ): TtsVoicePack? {
        val installedIds = listInstalledVoiceIds()
        val localPacks = listLocalVoicePacks()
        if (!forcedVoiceId.isNullOrBlank() && forcedVoiceId in installedIds) {
            TtsVoiceCatalog.findById(forcedVoiceId, localPacks)?.let { return it }
        }
        return TtsVoiceCatalog.pickInstalledForLanguage(langCode, installedIds, preferredVoiceByLang, localPacks)
    }

    /**
     * Synthesize a paragraph into silence-trimmed PCM16 audio off the playback thread
     * for seamless lookahead audiobook playback (returns null when falling back to system TTS).
     */
    suspend fun synthesizePcm(
        text: String,
        langCode: String,
        speed: Float = 1.0f,
        preferredVoiceByLang: Map<String, String> = emptyMap(),
        forcedVoiceId: String? = null,
    ): SynthesizedAudio? = withContext(Dispatchers.IO) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return@withContext null
        val pack = resolveSherpaPack(langCode, preferredVoiceByLang, forcedVoiceId) ?: return@withContext null

        ttsMutex.withLock {
            if (!coroutineContext.isActive) return@withLock null
            val (tts, sid) = prepareSherpaLocked(pack, langCode)
            val sentences = splitIntoSpeechSentences(cleaned)
            if (sentences.isEmpty()) return@withLock null

            val chunks = mutableListOf<ShortArray>()
            var sr = tts.sampleRate().coerceIn(8000, 48000)
            val gapSamples = (sr * (0.065f / speed.coerceIn(0.6f, 2.0f)).coerceIn(0.03f, 0.1f)).toInt()

            for ((idx, sentence) in sentences.withIndex()) {
                if (!coroutineContext.isActive) return@withLock null
                val audio = tts.generate(text = sentence, sid = sid, speed = speed.coerceIn(0.5f, 2.0f))
                if (audio.samples.isEmpty()) continue
                sr = audio.sampleRate.takeIf { it in 8000..48000 } ?: sr
                val tight = compressSpeechPauses(audio.samples, sr, speed)
                if (tight.isNotEmpty()) {
                    if (chunks.isNotEmpty() && gapSamples > 0) {
                        chunks += ShortArray(gapSamples)
                    }
                    chunks += tight
                }
            }
            if (chunks.isEmpty()) return@withLock null
            val totalLen = chunks.sumOf { it.size }
            val merged = ShortArray(totalLen)
            var pos = 0
            for (c in chunks) {
                System.arraycopy(c, 0, merged, pos, c.size)
                pos += c.size
            }
            SynthesizedAudio(pcm16 = merged, sampleRate = sr, engineLabel = pack.title)
        }
    }

    /** Play pre-synthesized PCM16 audio directly with minimal gap and instant cancellation. */
    suspend fun playPreSynthesized(audio: SynthesizedAudio) = withContext(Dispatchers.IO) {
        if (audio.pcm16.isEmpty()) return@withContext
        stopRequested.set(false)
        val sr = audio.sampleRate.coerceIn(8000, 48000)
        val minBuf = AudioTrack.getMinBufferSize(
            sr,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(sr / 2 * 2)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sr)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        var totalFramesWritten = 0L
        try {
            activeTrack = track
            track.play()
            var offset = 0
            val chunkSize = 4096
            while (offset < audio.pcm16.size && !stopRequested.get() && coroutineContext.isActive) {
                val toWrite = minOf(chunkSize, audio.pcm16.size - offset)
                val written = track.write(audio.pcm16, offset, toWrite, AudioTrack.WRITE_BLOCKING)
                if (written <= 0) break
                offset += written
                totalFramesWritten += written.toLong()
            }
            if (!stopRequested.get() && coroutineContext.isActive && totalFramesWritten > 0L) {
                val padFrames = (sr * 5) / 100 // crisp 50ms tail so last syllable never clips
                if (padFrames > 0) {
                    val silence = ShortArray(padFrames)
                    val written = track.write(silence, 0, silence.size, AudioTrack.WRITE_BLOCKING)
                    if (written > 0) totalFramesWritten += written.toLong()
                }
                val drainStart = System.currentTimeMillis()
                while (!stopRequested.get() && coroutineContext.isActive && System.currentTimeMillis() - drainStart < 6000L) {
                    val played = track.playbackHeadPosition.toLong() and 0xFFFFFFFFL
                    if (played >= totalFramesWritten) break
                    try {
                        Thread.sleep(15)
                    } catch (_: InterruptedException) {
                        break
                    }
                }
                try { track.stop() } catch (_: Throwable) {}
            }
        } finally {
            if (activeTrack === track) activeTrack = null
            try { track.release() } catch (_: Throwable) {}
        }
    }

    /**
     * Synthesize an entire list of document/book sections directly into a single offline RIFF/WAVE file
     * on disk with constant memory usage and crisp speed-scaled pauses between paragraphs.
     */
    suspend fun exportSectionsToWav(
        sections: List<String>,
        langCode: String,
        speed: Float = 1.0f,
        preferredVoiceByLang: Map<String, String> = emptyMap(),
        forcedVoiceId: String? = null,
        outFile: File,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): TtsSpeakOutcome = withContext(Dispatchers.IO) {
        val pack = resolveSherpaPack(langCode, preferredVoiceByLang, forcedVoiceId)
            ?: error("No offline Sherpa-ONNX neural voice installed for '$langCode'. Download a voice in the Models tab first.")
        if (sections.isEmpty()) error("No readable text sections to export.")

        val spd = speed.coerceIn(0.5f, 2.0f)
        val pauseSec = (0.14f / spd).coerceIn(0.07f, 0.20f)
        var sampleRate = 22050
        var totalDataBytes = 0L

        ttsMutex.withLock {
            val (tts, sid) = prepareSherpaLocked(pack, langCode)
            sampleRate = tts.sampleRate().coerceIn(8000, 48000)
            val paraPauseBytes = ByteArray((sampleRate * pauseSec).toInt() * 2)

            RandomAccessFile(outFile, "rw").use { raf ->
                raf.setLength(0L)
                raf.write(buildWavHeader(sampleRate, 0L))

                for ((idx, sec) in sections.withIndex()) {
                    if (!coroutineContext.isActive) {
                        outFile.delete()
                        error("WAV export cancelled.")
                    }
                    onProgress(idx, sections.size)
                    val sentences = splitIntoSpeechSentences(sec)
                    for (sentence in sentences) {
                        if (!coroutineContext.isActive) {
                            outFile.delete()
                            error("WAV export cancelled.")
                        }
                        val audio = tts.generate(text = sentence, sid = sid, speed = spd)
                        if (audio.samples.isEmpty()) continue
                        if (totalDataBytes == 0L && audio.sampleRate in 8000..48000) {
                            sampleRate = audio.sampleRate
                        }
                        val pcm = compressSpeechPauses(audio.samples, sampleRate, spd)
                        if (pcm.isNotEmpty()) {
                            val bytes = ByteArray(pcm.size * 2)
                            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                            for (s in pcm) bb.putShort(s)
                            raf.write(bytes)
                            totalDataBytes += bytes.size.toLong()
                        }
                    }
                    if (totalDataBytes > 0L && idx < sections.lastIndex) {
                        raf.write(paraPauseBytes)
                        totalDataBytes += paraPauseBytes.size.toLong()
                    }
                }
                if (totalDataBytes == 0L) error("TTS produced empty audio.")
                raf.seek(0L)
                raf.write(buildWavHeader(sampleRate, totalDataBytes))
            }
        }
        onProgress(sections.size, sections.size)
        TtsSpeakOutcome(engineLabel = pack.title, usedNeural = true)
    }

    private fun prepareSherpaLocked(pack: TtsVoicePack, langCode: String): Pair<OfflineTts, Int> {
        val kokoroMapping = if (pack.type == TtsVoiceType.KOKORO_MULTI) {
            TtsVoiceCatalog.kokoroSpeakers[langCode]
                ?: TtsVoiceCatalog.kokoroSpeakers[langCode.substringBefore('-')]
                ?: if (pack.isLocal) KokoroSpeakerMapping(0, "", "default") else KokoroSpeakerMapping(3, "en-us", "af_heart")
        } else {
            null
        }
        val kokoroConfigLang = when (kokoroMapping?.espeakLang) {
            null, "", "en-us", "zh" -> ""
            else -> kokoroMapping.espeakLang
        }
        val tts = ensureSherpaLoadedLocked(pack, kokoroConfigLang)
        val rawSid = kokoroMapping?.speakerId ?: 0
        val maxSpeakers = runCatching { tts.numSpeakers() }.getOrDefault(1).coerceAtLeast(1)
        val sid = rawSid.coerceIn(0, maxSpeakers - 1)
        return tts to sid
    }

    private suspend fun speakWithSherpa(
        pack: TtsVoicePack,
        text: String,
        langCode: String,
        speed: Float,
    ) = ttsMutex.withLock {
        if (stopRequested.get()) return@withLock
        val (tts, sid) = prepareSherpaLocked(pack, langCode)
        val sentences = splitIntoSpeechSentences(text)
        if (sentences.isEmpty()) return@withLock

        var track: AudioTrack? = null
        var totalFramesWritten = 0L
        var trackSampleRate = tts.sampleRate().coerceIn(8000, 48000)

        try {
            for (sentence in sentences) {
                if (stopRequested.get()) break
                val audio = tts.generate(text = sentence, sid = sid, speed = speed)
                if (stopRequested.get()) break
                val samples = audio.samples
                if (samples.isEmpty()) continue

                val sr = audio.sampleRate.takeIf { it in 8000..48000 } ?: trackSampleRate
                if (track == null) {
                    trackSampleRate = sr
                    val minBuf = AudioTrack.getMinBufferSize(
                        sr,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                    ).coerceAtLeast(sr / 2 * 2)

                    val created = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setSampleRate(sr)
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(minBuf * 2)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build()

                    track = created
                    activeTrack = created
                    created.play()
                }

                val pcm16 = compressSpeechPauses(samples, sr, speed)
                if (pcm16.isEmpty()) continue
                Log.i(tag, "Sherpa TTS playing ${pcm16.size} trimmed samples @ ${sr}Hz (raw=${samples.size})")

                var offset = 0
                val chunkSize = 4096
                while (offset < pcm16.size && !stopRequested.get()) {
                    val toWrite = minOf(chunkSize, pcm16.size - offset)
                    val written = track.write(
                        pcm16,
                        offset,
                        toWrite,
                        AudioTrack.WRITE_BLOCKING,
                    )
                    if (written <= 0) break
                    offset += written
                    totalFramesWritten += written.toLong()
                }
            }

            val tr = track
            if (tr != null && !stopRequested.get() && totalFramesWritten > 0L) {
                val padFrames = (trackSampleRate * 6) / 100
                if (padFrames > 0) {
                    val silence = ShortArray(padFrames)
                    val written = tr.write(silence, 0, silence.size, AudioTrack.WRITE_BLOCKING)
                    if (written > 0) totalFramesWritten += written.toLong()
                }
                val drainStart = System.currentTimeMillis()
                while (!stopRequested.get() && System.currentTimeMillis() - drainStart < 6000L) {
                    val played = tr.playbackHeadPosition.toLong() and 0xFFFFFFFFL
                    if (played >= totalFramesWritten) break
                    try {
                        Thread.sleep(15)
                    } catch (_: InterruptedException) {
                        break
                    }
                }
                try {
                    tr.stop()
                } catch (_: Throwable) {
                }
            }
        } finally {
            activeTrack = null
            try {
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun splitIntoSpeechSentences(text: String): List<String> {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return emptyList()
        if (cleaned.length <= 220) return listOf(cleaned)

        val parts = mutableListOf<String>()
        val current = StringBuilder()
        for (paragraph in cleaned.split(Regex("\\n+"))) {
            val trimmedPara = paragraph.trim()
            if (trimmedPara.isEmpty()) continue
            val rawSentences = trimmedPara.split(Regex("(?<=[.!?。！？;])\\s+"))
            for (s in rawSentences) {
                val piece = s.trim()
                if (piece.isEmpty()) continue
                if (current.isNotEmpty() && current.length + piece.length + 1 > 220) {
                    parts.add(current.toString().trim())
                    current.clear()
                }
                if (current.isNotEmpty()) current.append(' ')
                current.append(piece)
            }
            if (current.isNotEmpty()) {
                parts.add(current.toString().trim())
                current.clear()
            }
        }
        return if (parts.isEmpty()) listOf(cleaned) else parts
    }

    private fun findFallbackEspeakDataDir(excludeDir: File): String {
        val dirs = voicesDir.listFiles()?.filter { it.isDirectory && it != excludeDir }.orEmpty()
        for (other in dirs) {
            val espeak = File(other, "espeak-ng-data")
            if (espeak.isDirectory && espeak.listFiles()?.isNotEmpty() == true) {
                return espeak.absolutePath
            }
        }
        return ""
    }

    private fun ensureSherpaLoadedLocked(pack: TtsVoicePack, kokoroLang: String): OfflineTts {
        val cacheKey = if (kokoroLang.isEmpty()) pack.id else "${pack.id}:$kokoroLang"
        if (loadedVoiceId == cacheKey && loadedSherpaTts != null) {
            return loadedSherpaTts!!
        }
        unloadSherpaLocked()

        val dir = File(voicesDir, pack.id)
        val onnxFile = findOnnxModel(dir) ?: error("Missing .onnx model for voice ${pack.id}.")
        val tokensFile = File(dir, "tokens.txt")
        if (!tokensFile.isFile) error("Missing tokens.txt for voice ${pack.id}.")
        val ownEspeakDir = File(dir, "espeak-ng-data").takeIf { it.isDirectory }?.absolutePath ?: ""
        val espeakDir = if (ownEspeakDir.isNotEmpty()) {
            ownEspeakDir
        } else if (pack.isLocal) {
            // Allow imported raw Piper/Matcha/Kokoro voices without bundled espeak-ng-data to borrow an installed one
            findFallbackEspeakDataDir(dir)
        } else {
            ""
        }
        val dictDir = File(dir, "dict").takeIf { it.isDirectory }?.absolutePath ?: ""
        val allLexicons = dir.listFiles()
            ?.filter { it.isFile && it.name.startsWith("lexicon", ignoreCase = true) && it.name.endsWith(".txt", ignoreCase = true) }
            ?.sortedBy { it.name }
            .orEmpty()

        val ttsThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        val modelCfg = when (pack.type) {
            TtsVoiceType.KOKORO_MULTI -> {
                val voicesBin = File(dir, "voices.bin")
                if (!voicesBin.isFile) error("Missing voices.bin for Kokoro voice.")
                val lexicons = allLexicons.joinToString(",") { it.absolutePath }
                OfflineTtsModelConfig(
                    kokoro = OfflineTtsKokoroModelConfig(
                        model = onnxFile.absolutePath,
                        voices = voicesBin.absolutePath,
                        tokens = tokensFile.absolutePath,
                        dataDir = espeakDir,
                        lexicon = lexicons,
                        lang = kokoroLang,
                        dictDir = dictDir,
                    ),
                    numThreads = ttsThreads,
                    debug = false,
                    provider = "cpu",
                )
            }
            TtsVoiceType.MATCHA -> {
                val vocoderFile = findVocoderOnnxInDir(dir)
                    ?: error("Missing vocoder .onnx (e.g. vocos-22khz-univ.onnx) for Matcha voice ${pack.id}.")
                val lexFile = File(dir, "lexicon.txt").takeIf { it.isFile }?.absolutePath
                    ?: allLexicons.firstOrNull()?.absolutePath
                    ?: ""
                OfflineTtsModelConfig(
                    matcha = OfflineTtsMatchaModelConfig(
                        acousticModel = onnxFile.absolutePath,
                        vocoder = vocoderFile.absolutePath,
                        lexicon = lexFile,
                        tokens = tokensFile.absolutePath,
                        dataDir = espeakDir,
                        dictDir = dictDir,
                    ),
                    numThreads = ttsThreads,
                    debug = false,
                    provider = "cpu",
                )
            }
            TtsVoiceType.VITS -> {
                val lexFile = File(dir, "lexicon.txt").takeIf { it.isFile }?.absolutePath
                    ?: allLexicons.firstOrNull()?.absolutePath
                    ?: ""
                OfflineTtsModelConfig(
                    vits = OfflineTtsVitsModelConfig(
                        model = onnxFile.absolutePath,
                        lexicon = lexFile,
                        tokens = tokensFile.absolutePath,
                        dataDir = espeakDir,
                        dictDir = dictDir,
                    ),
                    numThreads = ttsThreads,
                    debug = false,
                    provider = "cpu",
                )
            }
        }

        val ruleFsts = dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".fst", ignoreCase = true) }
            ?.sortedBy { it.name }
            ?.joinToString(",") { it.absolutePath }
            ?: ""

        val cfg = OfflineTtsConfig(
            model = modelCfg,
            ruleFsts = ruleFsts,
            maxNumSentences = 1,
            silenceScale = 0.2f,
        )
        Log.i(tag, "Loading Sherpa-ONNX voice $cacheKey (${pack.type}) from ${onnxFile.name}")
        val tts = OfflineTts(assetManager = null, config = cfg)
        loadedVoiceId = cacheKey
        loadedSherpaTts = tts
        return tts
    }

    private fun unloadSherpaLocked() {
        try {
            loadedSherpaTts?.free()
        } catch (_: Throwable) {
        }
        loadedSherpaTts = null
        loadedVoiceId = null
    }

    private suspend fun ensureSystemTtsReady(): TextToSpeech? {
        if (systemTts != null && systemTtsReady.get()) return systemTts
        return withTimeoutOrNull(4500L) {
            suspendCancellableCoroutine { cont ->
                var engine: TextToSpeech? = null
                engine = TextToSpeech(context.applicationContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        systemTts = engine
                        systemTtsReady.set(true)
                        if (cont.isActive) cont.resume(engine)
                    } else {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        }
    }

    private suspend fun speakWithSystemOfflineTts(text: String, langCode: String, speed: Float) {
        val tts = ensureSystemTtsReady()
            ?: error("System offline TTS is not available. Download a neural voice in the Models tab.")

        val langInfo = LanguageCatalog.find(langCode)
        val locale = Locale.forLanguageTag(langInfo.bcp47)
        val avail = tts.isLanguageAvailable(locale)
        if (avail == TextToSpeech.LANG_MISSING_DATA || avail == TextToSpeech.LANG_NOT_SUPPORTED) {
            val baseAvail = tts.isLanguageAvailable(Locale.forLanguageTag(langInfo.code.substringBefore('-')))
            if (baseAvail == TextToSpeech.LANG_MISSING_DATA || baseAvail == TextToSpeech.LANG_NOT_SUPPORTED) {
                error("No offline voice installed for ${langInfo.nameEn}. Download a neural voice in the Models tab.")
            } else {
                tts.language = Locale.forLanguageTag(langInfo.code.substringBefore('-'))
            }
        } else {
            tts.language = locale
        }

        tts.setSpeechRate(speed.coerceIn(0.5f, 2.0f))

        // Prefer strictly offline voice when available on device
        try {
            val offlineVoice = tts.voices
                ?.filter { !it.isNetworkConnectionRequired }
                ?.firstOrNull { it.locale.language.equals(locale.language, ignoreCase = true) }
            if (offlineVoice != null) {
                tts.voice = offlineVoice
            }
        } catch (_: Throwable) {
        }

        val utteranceId = UUID.randomUUID().toString()
        suspendCancellableCoroutine<Unit> { cont ->
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) {
                    if (id == utteranceId && cont.isActive) cont.resume(Unit)
                }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId && cont.isActive) {
                        cont.resumeWithException(IllegalStateException("System offline TTS failed for ${langInfo.nameEn}."))
                    }
                }
                override fun onError(id: String?, errorCode: Int) {
                    if (id == utteranceId && cont.isActive) {
                        cont.resumeWithException(IllegalStateException("System offline TTS error ($errorCode) for ${langInfo.nameEn}."))
                    }
                }
            })
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_FEATURE_NETWORK_SYNTHESIS, "false")
            }
            val res = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            if (res == TextToSpeech.ERROR && cont.isActive) {
                cont.resumeWithException(IllegalStateException("System offline TTS failed for ${langInfo.nameEn}."))
            }
            cont.invokeOnCancellation {
                try { tts.stop() } catch (_: Throwable) {}
            }
        }
    }

    private fun findOnnxModel(dir: File): File? = findOnnxModelInDir(dir)

    fun release() {
        stop()
        unloadSherpaLocked()
        try {
            systemTts?.shutdown()
        } catch (_: Throwable) {
        }
        systemTts = null
        systemTtsReady.set(false)
    }
}
