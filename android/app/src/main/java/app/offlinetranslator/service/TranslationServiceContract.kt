package app.offlinetranslator.service

import app.offlinetranslator.engine.LanguageCatalog
import app.offlinetranslator.engine.LanguageDetector
import app.offlinetranslator.engine.LanguageInfo
import app.offlinetranslator.engine.PromptBuilder
import app.offlinetranslator.engine.PromptRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

object TranslationServiceContract {
    const val ACTION_TRANSLATE_SERVICE = "app.offlinetranslator.action.TRANSLATE_SERVICE"
    const val PROTOCOL_VERSION = 1
    const val MAX_INPUT_CHARS = 8000
    const val MAX_PENDING_REQUESTS = 4
    const val DEFAULT_TIMEOUT_MS = 120_000L

    const val ERROR_EMPTY_INPUT = 1
    const val ERROR_INPUT_TOO_LONG = 2
    const val ERROR_UNSUPPORTED_LANGUAGE = 3
    const val ERROR_MODEL_NOT_DOWNLOADED = 4
    const val ERROR_BUSY = 5
    const val ERROR_CANCELLED = 6
    const val ERROR_TIMEOUT = 7
    const val ERROR_ENGINE_FAILURE = 8
}

data class ServiceTranslationOutcome(
    val translatedText: String,
    val detectedSourceLanguage: String,
)

interface ServiceBackend {
    fun hasInstalledModel(): Boolean
    fun detectShortTermLanguage(text: String, targetCode: String): String? = null
    suspend fun translateStrict(request: PromptRequest, rawText: String): String
    fun cancelActiveInference()
}

interface ServiceCallbackSink {
    fun onResult(requestId: String, translatedText: String, detectedSourceLanguage: String)
    fun onError(requestId: String, errorCode: Int, errorMessage: String)
}

/**
 * Pure-Kotlin coordinator for the bound AIDL translation service.
 * Enforces input validation, typed errors, bounded concurrency, prompt-injection hardening,
 * per-request cancellation, and clear timeouts without requiring an Activity or UI.
 */
class TranslationServiceController(
    private val backend: ServiceBackend,
    private val scope: CoroutineScope,
    private val timeoutMs: Long = TranslationServiceContract.DEFAULT_TIMEOUT_MS,
    private val maxPending: Int = TranslationServiceContract.MAX_PENDING_REQUESTS,
) {
    private val queueMutex = Mutex()
    private val pendingCount = AtomicInteger(0)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    @Volatile
    private var runningRequestId: String? = null

    fun supportedLanguages(): Array<String> {
        if (!backend.hasInstalledModel()) return emptyArray()
        return LanguageCatalog.languages.map { it.code }.toTypedArray()
    }

    fun isModelInstalled(): Boolean = backend.hasInstalledModel()

    fun enqueue(
        text: String?,
        fromLanguage: String?,
        toLanguage: String?,
        sink: ServiceCallbackSink,
    ): String {
        val requestId = UUID.randomUUID().toString()
        val raw = text?.trim().orEmpty()
        if (raw.isEmpty()) {
            sink.onError(requestId, TranslationServiceContract.ERROR_EMPTY_INPUT, "Input text is empty.")
            return requestId
        }
        if (raw.length > TranslationServiceContract.MAX_INPUT_CHARS) {
            sink.onError(
                requestId,
                TranslationServiceContract.ERROR_INPUT_TOO_LONG,
                "Input text exceeds ${TranslationServiceContract.MAX_INPUT_CHARS} characters.",
            )
            return requestId
        }

        val targetRaw = toLanguage?.trim().orEmpty()
        val targetLang = if (targetRaw.isNotEmpty()) LanguageCatalog.findOrNull(targetRaw) else null
        if (targetLang == null) {
            sink.onError(
                requestId,
                TranslationServiceContract.ERROR_UNSUPPORTED_LANGUAGE,
                "Unsupported or missing target language: '$targetRaw'.",
            )
            return requestId
        }

        val fromRaw = fromLanguage?.trim().orEmpty()
        val explicitSource: LanguageInfo? = if (fromRaw.isEmpty() || fromRaw.equals("auto", ignoreCase = true)) {
            null
        } else {
            LanguageCatalog.findOrNull(fromRaw) ?: run {
                sink.onError(
                    requestId,
                    TranslationServiceContract.ERROR_UNSUPPORTED_LANGUAGE,
                    "Unsupported source language: '$fromRaw'.",
                )
                return requestId
            }
        }

        if (!backend.hasInstalledModel()) {
            sink.onError(
                requestId,
                TranslationServiceContract.ERROR_MODEL_NOT_DOWNLOADED,
                "No offline translation model is downloaded yet. Open Perfect Offline Translator to download one.",
            )
            return requestId
        }

        if (pendingCount.incrementAndGet() > maxPending) {
            pendingCount.decrementAndGet()
            sink.onError(
                requestId,
                TranslationServiceContract.ERROR_BUSY,
                "Translation service is busy (too many concurrent requests).",
            )
            return requestId
        }

        val job = scope.launch {
            try {
                val outcome = queueMutex.withLock {
                    runningRequestId = requestId
                    try {
                        withTimeout(timeoutMs) {
                            executeTranslation(raw, explicitSource, targetLang)
                        }
                    } finally {
                        if (runningRequestId == requestId) {
                            runningRequestId = null
                        }
                    }
                }
                sink.onResult(requestId, outcome.translatedText, outcome.detectedSourceLanguage)
            } catch (_: TimeoutCancellationException) {
                backend.cancelActiveInference()
                sink.onError(
                    requestId,
                    TranslationServiceContract.ERROR_TIMEOUT,
                    "Offline translation timed out after ${timeoutMs / 1000}s.",
                )
            } catch (_: CancellationException) {
                sink.onError(
                    requestId,
                    TranslationServiceContract.ERROR_CANCELLED,
                    "Translation request was cancelled.",
                )
            } catch (t: Throwable) {
                sink.onError(
                    requestId,
                    TranslationServiceContract.ERROR_ENGINE_FAILURE,
                    t.message ?: "Offline translation failed.",
                )
            } finally {
                activeJobs.remove(requestId)
                pendingCount.decrementAndGet()
            }
        }
        activeJobs[requestId] = job
        return requestId
    }

    fun cancel(requestId: String?): Boolean {
        if (requestId.isNullOrBlank()) return false
        val job = activeJobs.remove(requestId) ?: return false
        if (runningRequestId == requestId) {
            backend.cancelActiveInference()
        }
        job.cancel()
        return true
    }

    fun cancelAll() {
        val ids = activeJobs.keys.toList()
        ids.forEach { cancel(it) }
    }

    private suspend fun executeTranslation(
        raw: String,
        explicitSource: LanguageInfo?,
        targetLang: LanguageInfo,
    ): ServiceTranslationOutcome {
        val sourceLang = explicitSource ?: run {
            val detected = LanguageDetector.detect(raw)
            val resolvedCode = if (detected.confidence >= 0.45f) {
                detected.code
            } else {
                backend.detectShortTermLanguage(raw, targetLang.code) ?: detected.code
            }
            LanguageCatalog.find(resolvedCode)
        }

        if (sourceLang.code.equals(targetLang.code, ignoreCase = true)) {
            return ServiceTranslationOutcome(raw, sourceLang.code)
        }

        val sanitized = PromptBuilder.sanitizeUntrustedText(raw)
        val protected = PromptBuilder.protectInline(sanitized)
        val req = PromptRequest(
            text = protected.masked,
            sourceLang = sourceLang,
            targetLang = targetLang,
            tone = LanguageCatalog.findTone("neutral"),
            hasPlaceholders = protected.tokens.isNotEmpty(),
            strictUntrustedInput = true,
        )
        val rawTranslated = backend.translateStrict(req, sanitized)
        val restored = PromptBuilder.restoreInline(PromptBuilder.cleanOutput(rawTranslated), protected.tokens).trim()
        return ServiceTranslationOutcome(restored, sourceLang.code)
    }
}
