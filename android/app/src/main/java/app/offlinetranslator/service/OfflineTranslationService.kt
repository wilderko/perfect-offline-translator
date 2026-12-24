package app.offlinetranslator.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.RemoteException
import app.offlinetranslator.aidl.ITranslationCallback
import app.offlinetranslator.aidl.ITranslationService
import app.offlinetranslator.engine.AppRuntime
import app.offlinetranslator.engine.OfflineDictionary
import app.offlinetranslator.engine.PromptRequest
import app.offlinetranslator.engine.StreamEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Exported bound AIDL service allowing other Android apps (e.g. messaging apps) to translate
 * text inline 100% offline using the user's already-downloaded TranslateGemma or Hy-MT model,
 * while keeping Perfect Offline Translator's UI closed.
 */
class OfflineTranslationService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var controller: TranslationServiceController

    private val binder = object : ITranslationService.Stub() {
        override fun getProtocolVersion(): Int = TranslationServiceContract.PROTOCOL_VERSION

        override fun isModelInstalled(): Boolean = controller.isModelInstalled()

        override fun getSupportedLanguages(): Array<String> = controller.supportedLanguages()

        override fun translate(
            text: String?,
            fromLanguage: String?,
            toLanguage: String?,
            callback: ITranslationCallback?,
        ): String {
            val sink = object : ServiceCallbackSink {
                override fun onResult(
                    requestId: String,
                    translatedText: String,
                    detectedSourceLanguage: String,
                ) {
                    try {
                        callback?.onTranslationResult(requestId, translatedText, detectedSourceLanguage)
                    } catch (_: RemoteException) {
                    }
                }

                override fun onError(requestId: String, errorCode: Int, errorMessage: String) {
                    try {
                        callback?.onTranslationError(requestId, errorCode, errorMessage)
                    } catch (_: RemoteException) {
                    }
                }
            }
            return controller.enqueue(text, fromLanguage, toLanguage, sink)
        }

        override fun cancel(requestId: String?): Boolean = controller.cancel(requestId)
    }

    override fun onCreate() {
        super.onCreate()
        AppRuntime.ensureInit(applicationContext)
        controller = TranslationServiceController(
            backend = AndroidRuntimeServiceBackend(),
            scope = serviceScope,
        )
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onUnbind(intent: Intent?): Boolean {
        controller.cancelAll()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        controller.cancelAll()
        serviceScope.cancel()
        super.onDestroy()
    }

    private inner class AndroidRuntimeServiceBackend : ServiceBackend {
        override fun hasInstalledModel(): Boolean =
            AppRuntime.modelManager.listInstalledModels().isNotEmpty()

        override fun detectShortTermLanguage(text: String, targetCode: String): String? =
            OfflineDictionary.getInstance(applicationContext)?.detectLanguageForShortTerm(text, targetCode)

        override suspend fun translateStrict(request: PromptRequest, rawText: String): String {
            // 0 ms Offline Dictionary fast-path for neutral single words/idioms (primary translation only)
            if (OfflineDictionary.isEligibleQuery(rawText)) {
                val dictHit = withContext(Dispatchers.IO) {
                    OfflineDictionary.getInstance(applicationContext)
                        ?.lookup(rawText, request.sourceLang.code, request.targetLang.code)
                }
                if (dictHit != null && dictHit.primary.isNotBlank()) {
                    return dictHit.primary
                }
            }

            // Ensure the user's preferred offline model is loaded into shared AppRuntime
            if (AppRuntime.inferenceEngine.currentLoadedPath == null) {
                val installed = AppRuntime.modelManager.listInstalledModels()
                val savedPath = AppRuntime.prefs(applicationContext).getString("active_model_path", null)
                val picked = installed.firstOrNull { it.path == savedPath }
                    ?: installed.firstOrNull { it.profile == "translategemma" }
                    ?: installed.firstOrNull { it.profile == "litert_translategemma" }
                    ?: installed.firstOrNull { it.isLiteRt }
                    ?: installed.firstOrNull()
                    ?: error("No offline model downloaded.")
                val ok = AppRuntime.modelLoadMutex.withLock {
                    if (AppRuntime.inferenceEngine.currentLoadedPath != null) {
                        true
                    } else {
                        AppRuntime.inferenceEngine.loadOnDeviceModel(picked.path, picked.profile)
                    }
                }
                if (!ok) error("Failed to load offline translation model.")
            }

            val acc = StringBuilder()
            var finalText: String? = null
            var failureMessage: String? = null
            AppRuntime.inferenceEngine.streamOnDevice(request).collect { ev ->
                when (ev) {
                    is StreamEvent.Token -> acc.append(ev.text)
                    is StreamEvent.Done -> finalText = ev.fullText
                    is StreamEvent.Error -> failureMessage = ev.message
                }
            }
            failureMessage?.let { error(it) }
            return finalText ?: acc.toString()
        }

        override fun cancelActiveInference() {
            AppRuntime.inferenceEngine.cancelGeneration()
        }
    }
}
