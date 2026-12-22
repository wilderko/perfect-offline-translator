package app.offlinetranslator.engine

import android.content.Context
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.Locale
import java.util.zip.GZIPInputStream

data class DictLookupResult(
    val primary: String,
    val alternatives: List<String>,
    val matchedSourceLang: String,
    val matchedTargetLang: String,
)

/**
 * Ultra-fast 100% offline multilingual dictionary (Wiktionary CC-BY-SA 4.0) for instant (<5 ms)
 * single-word and short-idiom lookups across major language pairs (en, sk, pt/pt-BR, cs, de, es,
 * fr, it, pl, hu, uk, ru, nl, hr), plus single-word language disambiguation for Auto-detect.
 */
class OfflineDictionary private constructor(
    private val langCols: List<String>,
    private val colByLang: Map<String, Int>,
    private val rows: Array<String>,
) {
    private val indexCache = HashMap<Int, HashMap<String, IntArray>>()

    @Synchronized
    private fun indexForColumn(colIdx: Int): HashMap<String, IntArray> {
        indexCache[colIdx]?.let { return it }
        val tmp = HashMap<String, MutableList<Int>>(rows.size / 2)
        for (rowIdx in rows.indices) {
            val cell = extractColumn(rows[rowIdx], colIdx)
            if (cell.isEmpty()) continue
            val parts = cell.split('|')
            for (rawTerm in parts) {
                val key = rawTerm.trim().lowercase(Locale.ROOT)
                if (key.isEmpty()) continue
                val bucket = tmp.getOrPut(key) { ArrayList(2) }
                if (bucket.size < 4 && (bucket.isEmpty() || bucket.last() != rowIdx)) {
                    bucket.add(rowIdx)
                }
            }
        }
        val compact = HashMap<String, IntArray>(tmp.size)
        for ((k, v) in tmp) {
            compact[k] = v.toIntArray()
        }
        indexCache[colIdx] = compact
        return compact
    }

    private fun resolveSourceColumns(langCode: String): List<Int> {
        val norm = normalizeLangCode(langCode)
        val out = ArrayList<Int>(2)
        colByLang[norm]?.let { out.add(it) }
        val base = norm.substringBefore('-')
        colByLang[base]?.let { if (it !in out) out.add(it) }
        if (base == "pt") {
            colByLang["pt-br"]?.let { if (it !in out) out.add(it) }
        }
        return out
    }

    private fun resolveTargetColumns(langCode: String): List<Int> {
        val norm = normalizeLangCode(langCode)
        val out = ArrayList<Int>(2)
        colByLang[norm]?.let { out.add(it) }
        val base = norm.substringBefore('-')
        colByLang[base]?.let { if (it !in out) out.add(it) }
        return out
    }

    fun lookup(rawText: String, sourceLangCode: String, targetLangCode: String): DictLookupResult? {
        if (!isEligibleQuery(rawText)) return null
        val srcCols = resolveSourceColumns(sourceLangCode)
        val tgtCols = resolveTargetColumns(targetLangCode)
        if (srcCols.isEmpty() || tgtCols.isEmpty()) return null
        if (normalizeLangCode(sourceLangCode).substringBefore('-') == normalizeLangCode(targetLangCode).substringBefore('-')) {
            return null
        }

        val trimmed = rawText.trim()
        val key = trimmed.lowercase(Locale.ROOT)
        val matchedRowIndices = LinkedHashSet<Int>()

        for (sc in srcCols) {
            val hits = indexForColumn(sc)[key]
            if (hits != null) {
                for (r in hits) matchedRowIndices.add(r)
            }
        }
        if (matchedRowIndices.isEmpty()) return null

        val collected = LinkedHashSet<String>()
        for (rowIdx in matchedRowIndices) {
            val line = rows[rowIdx]
            var cell = ""
            for (tc in tgtCols) {
                val c = extractColumn(line, tc)
                if (c.isNotEmpty()) {
                    cell = c
                    break
                }
            }
            if (cell.isEmpty()) continue
            for (term in cell.split('|')) {
                val clean = term.trim()
                if (clean.isNotEmpty()) {
                    collected.add(clean)
                    if (collected.size >= 5) break
                }
            }
            if (collected.size >= 5) break
        }

        if (collected.isEmpty()) return null
        val formatted = collected.map { applyCase(trimmed, it) }.distinct()
        return DictLookupResult(
            primary = formatted.first(),
            alternatives = formatted.drop(1).take(3),
            matchedSourceLang = sourceLangCode,
            matchedTargetLang = targetLangCode,
        )
    }

    /**
     * Single-word / short-phrase language disambiguation for Auto-detect when heuristic
     * LanguageDetector has low confidence (e.g., Portuguese "encanador" or "lua de mel" without diacritics).
     * Returns a language code only when uniquely matched among candidate languages (excluding targetLang).
     */
    fun detectLanguageForShortTerm(rawText: String, targetLangCode: String): String? {
        if (!isEligibleQuery(rawText)) return null
        val key = rawText.trim().lowercase(Locale.ROOT)
        val targetBase = normalizeLangCode(targetLangCode).substringBefore('-')
        val matchedLangs = LinkedHashSet<String>()

        for (colIdx in langCols.indices) {
            val code = langCols[colIdx]
            val base = code.substringBefore('-')
            if (base == targetBase) continue
            if (indexForColumn(colIdx).containsKey(key)) {
                // Map pt-br back to pt-BR (preferred when user works with pt-BR/pt)
                matchedLangs.add(if (code == "pt-br") "pt" else base)
                if (matchedLangs.size > 1) return null // ambiguous across multiple languages
            }
        }
        return matchedLangs.singleOrNull()
    }

    companion object {
        private const val ASSET_PATH = "dict/offline_dict.bin"

        @Volatile
        private var cachedInstance: OfflineDictionary? = null

        @Volatile
        private var loadAttempted: Boolean = false

        fun peekLoaded(): OfflineDictionary? = cachedInstance

        fun getInstance(context: Context): OfflineDictionary? {
            cachedInstance?.let { return it }
            if (loadAttempted) return null
            synchronized(this) {
                cachedInstance?.let { return it }
                if (loadAttempted) return null
                loadAttempted = true
                cachedInstance = try {
                    context.assets.open(ASSET_PATH).use { inp ->
                        fromAutoStream(inp)
                    }
                } catch (_: Throwable) {
                    null
                }
                return cachedInstance
            }
        }

        internal fun fromAutoStream(input: InputStream): OfflineDictionary? {
            val bis = BufferedInputStream(input, 16 * 1024)
            bis.mark(4)
            val b0 = bis.read()
            val b1 = bis.read()
            bis.reset()
            val isGzip = (b0 == 0x1F && b1 == 0x8B)
            val stream: InputStream = if (isGzip) GZIPInputStream(bis) else bis
            return stream.use { s ->
                fromReader(BufferedReader(InputStreamReader(s, Charsets.UTF_8)))
            }
        }

        internal fun fromGzipStream(input: InputStream): OfflineDictionary? = fromAutoStream(input)

        internal fun fromReader(reader: BufferedReader): OfflineDictionary? {
            val header = reader.readLine() ?: return null
            if (!header.startsWith("#v1\t")) return null
            val headerParts = header.split('\t')
            if (headerParts.size < 4) return null
            val langs = headerParts.drop(2).map { it.trim().lowercase(Locale.ROOT) }
            val colMap = HashMap<String, Int>(langs.size * 2)
            langs.forEachIndexed { idx, code -> colMap[code] = idx }

            val list = ArrayList<String>(32_000)
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isNotEmpty() && !line.startsWith('#')) {
                    list.add(line)
                }
            }
            if (list.isEmpty()) return null
            return OfflineDictionary(langs, colMap, list.toTypedArray())
        }

        internal fun isEligibleQuery(raw: String): Boolean {
            val s = raw.trim()
            if (s.length < 2 || s.length > 42) return false
            var words = 1
            var prevSpace = false
            var hasLetter = false
            for (ch in s) {
                when {
                    ch == '\n' || ch == '\r' || ch == '\t' -> return false
                    ch in ".!?:;()[]{}\",/\\@#\$%^&*_+=<>~`|" -> return false
                    ch.isDigit() -> return false
                    ch.isWhitespace() -> {
                        if (!prevSpace) {
                            words++
                            if (words > 3) return false
                            prevSpace = true
                        }
                    }
                    else -> {
                        if (ch.isLetter()) hasLetter = true
                        prevSpace = false
                    }
                }
            }
            return hasLetter
        }

        private fun normalizeLangCode(code: String): String {
            return code.trim().replace('_', '-').lowercase(Locale.ROOT)
        }

        private fun extractColumn(line: String, targetCol: Int): String {
            var col = 0
            var start = 0
            val len = line.length
            var i = 0
            while (i < len) {
                if (line[i] == '\t') {
                    if (col == targetCol) {
                        return line.substring(start, i)
                    }
                    col++
                    start = i + 1
                }
                i++
            }
            return if (col == targetCol && start <= len) line.substring(start) else ""
        }

        private fun applyCase(source: String, target: String): String {
            if (target.isEmpty()) return target
            val letters = source.filter { it.isLetter() }
            if (letters.length >= 2 && letters.all { it.isUpperCase() }) {
                return target.uppercase(Locale.ROOT)
            }
            val firstLetter = letters.firstOrNull()
            if (firstLetter != null && firstLetter.isUpperCase() && target[0].isLowerCase()) {
                return target.replaceFirstChar { it.titlecase(Locale.ROOT) }
            }
            return target
        }
    }
}
