package app.offlinetranslator

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import org.json.JSONObject
import app.offlinetranslator.data.GlossaryItem
import app.offlinetranslator.data.HistoryItem
import app.offlinetranslator.data.LocalDatabase
import app.offlinetranslator.engine.AndroidDocResult
import app.offlinetranslator.engine.AppRuntime
import app.offlinetranslator.engine.BluetoothDiscussionMesh
import app.offlinetranslator.engine.BtMeshMessage
import app.offlinetranslator.engine.BtMeshUiState
import app.offlinetranslator.engine.DeviceBenchmarkReport
import app.offlinetranslator.engine.DeviceProfiler
import app.offlinetranslator.engine.DeviceTier
import app.offlinetranslator.engine.DocumentTranslator
import app.offlinetranslator.engine.DownloadBus
import app.offlinetranslator.engine.EngineMode
import app.offlinetranslator.engine.LanguageCatalog
import app.offlinetranslator.engine.LanguageDetector
import app.offlinetranslator.engine.LocalGgufFile
import app.offlinetranslator.engine.LocalInferenceEngine
import app.offlinetranslator.engine.ModelDownloadService
import app.offlinetranslator.engine.ModelManager
import app.offlinetranslator.engine.NetworkGuard
import app.offlinetranslator.engine.OfflineDictionary
import app.offlinetranslator.engine.OfflineOcrEngine
import app.offlinetranslator.engine.OfflineSttEngine
import app.offlinetranslator.engine.OfflineTtsEngine
import app.offlinetranslator.engine.PromptBuilder
import app.offlinetranslator.engine.PromptRequest
import app.offlinetranslator.engine.RecommendedGguf
import app.offlinetranslator.engine.StreamEvent
import app.offlinetranslator.engine.SttModelCatalog
import app.offlinetranslator.engine.SttModelPack
import app.offlinetranslator.engine.SttModelType
import app.offlinetranslator.engine.TinyAsrRoutePlanner
import app.offlinetranslator.engine.TinyLidUnavailableException
import app.offlinetranslator.engine.TtsVoiceCatalog
import app.offlinetranslator.engine.TtsVoicePack
import app.offlinetranslator.ui.AppStringsCatalog
import app.offlinetranslator.ui.AppThemeMode

data class AlternativeItem(val style: String, val translation: String)
data class NuanceItem(val sourcePhrase: String, val explanation: String)
data class PendingVoiceDownloadPrompt(
    val pack: TtsVoicePack,
    val langCode: String,
    val textToSpeak: String,
    val speakTag: String,
)
data class PendingSttDownloadPrompt(
    val recommended: SttModelPack,
    val forLiveMode: Boolean,
)
data class PendingTinyLidDownloadPrompt(
    val coveredLanguages: List<String>,
    val autoAction: String? = null, // "dictate" | "live" | "bt_ptt" | null
)
data class LiveTurnItem(
    val id: Long,
    val sourceLang: String,
    val targetLang: String,
    val sourceText: String,
    val translatedText: String,
    val asrMs: Long,
    val translateMs: Long,
)
data class BtDiscussionEntry(
    val id: String,
    val senderName: String,
    val isSelf: Boolean,
    val sourceLang: String,
    val targetLang: String,
    val originalText: String,
    val translatedText: String,
    val timestampMs: Long,
    val isTranslating: Boolean = false,
)
data class PendingVulgarModelPrompt(
    val spec: RecommendedGguf,
)

data class TranslatorUiState(
    val uiLang: String = "auto",
    val sourceText: String = "",
    val translatedText: String = "",
    val lastTranslatedSource: String = "",
    val sourceLang: String = "auto",
    val targetLang: String = "en",
    val detectedLang: String? = null,
    val detectedConfidence: Float = 0f,
    val toneId: String = "neutral",
    val contextNote: String = "",
    val preserveCode: Boolean = true,
    val isTranslating: Boolean = false,
    // Direct Photo Scan / Upload OCR input in Translate tab
    val sourcePhotoThumbnail: android.graphics.Bitmap? = null,
    val isScanningPhoto: Boolean = false,
    val photoOcrInfo: String = "",
    val statusLine: String = "Ready (100% offline)",
    val errorMessage: String? = null,
    val lastHistoryId: Long? = null,
    val lastIsFavorite: Boolean = false,
    val appliedGlossaryCount: Int = 0,
    val alternatives: List<AlternativeItem> = emptyList(),
    val nuances: List<NuanceItem> = emptyList(),
    val isLoadingAlternatives: Boolean = false,
    // Engine & models
    val engineMode: EngineMode = EngineMode.ON_DEVICE_GGUF,
    val installedModels: List<LocalGgufFile> = emptyList(),
    val activeModelPath: String? = null,
    val isLoadingModel: Boolean = false,
    val downloadingModelId: String? = null,
    val downloadProgress: Float = 0f,
    val downloadLabel: String = "",
    val isAutoDownload: Boolean = false,
    val deviceReport: DeviceBenchmarkReport? = null,
    val deviceRamGb: Double = 8.0,
    val recommendedAutoTitle: String = "",
    val lanServerUrl: String = "http://192.168.1.100:8765",
    val lanModelName: String = "huihui_ai/Qwen4-abliterated",
    // Documents tab
    val selectedDocUri: Uri? = null,
    val selectedDocName: String = "",
    val isTranslatingDoc: Boolean = false,
    val docProgress: Float = 0f,
    val docProgressLabel: String = "",
    val docResult: AndroidDocResult? = null,
    val docError: String? = null,
    // Offline Document / PDF Voice Reader
    val isExtractingReaderDoc: Boolean = false,
    val readerExtractLabel: String = "",
    val readerDocName: String = "",
    val readerLang: String = "sk",
    val readerVoiceId: String? = null,
    val readerSections: List<String> = emptyList(),
    val readerIndex: Int = 0,
    val readerIsPlaying: Boolean = false,
    val readerSpeed: Float = 1.0f,
    val readerEngineLabel: String = "",
    val readerError: String? = null,
    val isExportingReaderWav: Boolean = false,
    val readerExportProgress: Float = 0f,
    val readerExportLabel: String = "",
    // Offline Neural TTS
    val isSpeaking: Boolean = false,
    val speakingTag: String? = null,
    val speakingEngineLabel: String = "",
    val installedVoiceIds: Set<String> = emptySet(),
    val localVoicePacks: List<TtsVoicePack> = emptyList(),
    val preferredTtsVoices: Map<String, String> = emptyMap(),
    val pendingVoicePrompt: PendingVoiceDownloadPrompt? = null,
    val downloadingVoiceId: String? = null,
    val voiceDownloadProgress: Float = 0f,
    val voiceDownloadLabel: String = "",
    val isImportingLocalVoice: Boolean = false,
    val localVoiceImportLabel: String = "",
    // Offline Neural Speech Recognition (ASR) & Live Translation
    val installedSttIds: Set<String> = emptySet(),
    val preferredSttModelId: String? = null,
    val spokenLanguages: List<String> = listOf("sk", "en"),
    val tinyLidInstalled: Boolean = false,
    val downloadingTinyLid: Boolean = false,
    val tinyLidProgress: Float = 0f,
    val tinyLidLabel: String = "",
    val pendingTinyLidPrompt: PendingTinyLidDownloadPrompt? = null,
    val tinyAsrReadiness: TinyAsrRoutePlanner.TinyAsrReadiness? = null,
    val downloadingSttId: String? = null,
    val sttDownloadProgress: Float = 0f,
    val sttDownloadLabel: String = "",
    val pendingSttPrompt: PendingSttDownloadPrompt? = null,
    val isDictating: Boolean = false,
    val isLiveTranslating: Boolean = false,
    val liveAutoSpeak: Boolean = true,
    val liveTwoWay: Boolean = true,
    val liveMicLevel: Float = 0f,
    val liveSpeechDetected: Boolean = false,
    val liveStatusText: String = "",
    val liveTurns: List<LiveTurnItem> = emptyList(),
    // Themes, Settings & Offline Lockdown
    val themeMode: AppThemeMode = AppThemeMode.CARBON,
    val showThemeOnboarding: Boolean = false,
    val networkLockdown: Boolean = false,
    val installedOcrLangs: Set<String> = emptySet(),
    // Optional 18+ Vulgar Mode (9 dialects) — OFF by default
    val vulgarModeEnabled: Boolean = false,
    val vulgarLoraInstalled: Boolean = false,
    val vulgarLoraSizeLabel: String = "",
    val pendingVulgarPrompt: PendingVulgarModelPrompt? = null,
    // 100% Offline Bluetooth Multi-Device Discussion Mode
    val btMeshState: BtMeshUiState = BtMeshUiState(),
    val btMessages: List<BtDiscussionEntry> = emptyList(),
    val btAutoSpeak: Boolean = true,
    val btPttRecording: Boolean = false,
    val btPttTranscribing: Boolean = false,
    val btPttMicLevel: Float = 0f,
    val btUserDisplayName: String = "",
    val btSavedRoomCode: String = "",
    // Data tabs
    val glossary: List<GlossaryItem> = emptyList(),
    val history: List<HistoryItem> = emptyList(),
    val historyQuery: String = "",
    val historyFavoritesOnly: Boolean = false,
)

class TranslatorViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = AppRuntime.prefs(app)
    init {
        AppRuntime.ensureInit(app)
    }
    private val db = AppRuntime.db
    private val modelManager = AppRuntime.modelManager
    private val docTranslator = AppRuntime.docTranslator
    private val engine = AppRuntime.inferenceEngine
    private val ttsEngine = AppRuntime.ttsEngine
    private val sttEngine = AppRuntime.sttEngine
    private val ocrEngine = AppRuntime.ocrEngine
    private val btMesh = AppRuntime.btMesh

    private val _ui = MutableStateFlow(
        run {
            val savedUiLang = prefs.getString("ui_lang", "auto") ?: "auto"
            val savedTheme = prefs.getString("theme_mode", null)
            TranslatorUiState(
                uiLang = savedUiLang,
                statusLine = AppStringsCatalog.resolve(savedUiLang).readyOffline,
                sourceLang = prefs.getString("source_lang", "auto") ?: "auto",
                targetLang = prefs.getString("target_lang", if (java.util.Locale.getDefault().language == "en") "es" else "en") ?: "en",
                toneId = prefs.getString("tone", "neutral") ?: "neutral",
                engineMode = EngineMode.valueOf(
                    prefs.getString("engine_mode", EngineMode.ON_DEVICE_GGUF.name)
                        ?: EngineMode.ON_DEVICE_GGUF.name
                ),
                lanServerUrl = prefs.getString("lan_url", "http://192.168.1.100:8765") ?: "http://192.168.1.100:8765",
                lanModelName = prefs.getString("lan_model", "translategemma:12b") ?: "translategemma:12b",
                preferredTtsVoices = loadPreferredTtsVoices(prefs),
                preferredSttModelId = prefs.getString("stt_preferred_model", null),
                spokenLanguages = loadSpokenLanguages(
                    prefs,
                    previousSingleChoice = prefs.getString("source_lang", null),
                    deviceLocaleLang = java.util.Locale.getDefault().language,
                ),
                tinyLidInstalled = sttEngine.isTinyLidInstalled(),
                liveAutoSpeak = prefs.getBoolean("live_auto_speak", true),
                liveTwoWay = prefs.getBoolean("live_two_way", true),
                themeMode = AppThemeMode.fromId(savedTheme),
                showThemeOnboarding = savedTheme == null,
                networkLockdown = NetworkGuard.isLockedDown(),
                installedOcrLangs = ocrEngine.listInstalledTessCodes(),
                vulgarModeEnabled = prefs.getBoolean("vulgar_mode_enabled", false),
                btAutoSpeak = prefs.getBoolean("bt_auto_speak", true),
                btUserDisplayName = prefs.getString("bt_display_name", android.os.Build.MODEL ?: "Phone") ?: (android.os.Build.MODEL ?: "Phone"),
                btSavedRoomCode = prefs.getString("bt_room_code", BluetoothDiscussionMesh.generateRoomCode()) ?: BluetoothDiscussionMesh.generateRoomCode(),
            )
        }
    )
    val ui: StateFlow<TranslatorUiState> = _ui.asStateFlow()

    private val modelLoadMutex = AppRuntime.modelLoadMutex
    private var translateJob: Job? = null
    private var photoOcrJob: Job? = null
    private var docJob: Job? = null
    private var readerJob: Job? = null
    private var readerExportJob: Job? = null
    private var downloadJob: Job? = null
    private var ttsJob: Job? = null
    private var voiceDownloadJob: Job? = null
    private var sttJob: Job? = null
    private var sttDownloadJob: Job? = null
    private var tinyLidDownloadJob: Job? = null
    private var firstRunVoiceJob: Job? = null
    private var ocrPrefetchJob: Job? = null
    private var btPttJob: Job? = null
    private val btIncomingQueue = Channel<BtMeshMessage>(Channel.UNLIMITED)
    private var liveTurnSeq = 0L

    init {
        val report = DeviceProfiler.evaluate(app, modelManager.modelsDir)
        _ui.update {
            it.copy(
                deviceReport = report,
                deviceRamGb = report.totalRamGb,
                recommendedAutoTitle = report.recommendedModel.title,
            )
        }

        refreshInstalledModels()
        refreshInstalledVoices()
        refreshInstalledSttModels()
        refreshInstalledOcrLangs()
        refreshGlossary()
        refreshHistory()
        observeDownloadService()

        val installed = _ui.value.installedModels
        if (installed.isNotEmpty() && _ui.value.engineMode == EngineMode.ON_DEVICE_GGUF) {
            ensureModelReadyInBackground()
        } else if (installed.isEmpty() && _ui.value.engineMode == EngineMode.ON_DEVICE_GGUF && !NetworkGuard.isLockedDown()) {
            // Automatic first-launch download matched to actual hardware benchmark tier
            val dismissed = prefs.getBoolean("auto_download_dismissed", false)
            if (!dismissed && !DownloadBus.state.value.active) {
                downloadRecommendedModel(report.recommendedModel, isAuto = true)
            }
        }

        bootstrapFirstRunVoiceAndStt(report)
        ensureOcrPacksInBackground()
        viewModelScope.launch(Dispatchers.IO) {
            OfflineDictionary.getInstance(getApplication())
        }
        viewModelScope.launch {
            btMesh.state.collect { meshState ->
                _ui.update { it.copy(btMeshState = meshState) }
            }
        }
        viewModelScope.launch {
            for (incoming in btIncomingQueue) {
                processIncomingBtMessage(incoming)
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode, markOnboarded: Boolean = false) {
        prefs.edit().putString("theme_mode", mode.id).apply()
        _ui.update {
            it.copy(
                themeMode = mode,
                showThemeOnboarding = if (markOnboarded) false else it.showThemeOnboarding,
            )
        }
    }

    fun confirmThemeOnboarding() {
        val mode = _ui.value.themeMode
        prefs.edit().putString("theme_mode", mode.id).apply()
        _ui.update { it.copy(showThemeOnboarding = false) }
    }

    fun setVulgarModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("vulgar_mode_enabled", enabled).apply()
        val curTgt = _ui.value.targetLang
        val resetTgt = if (!enabled && LanguageCatalog.isVulgarCode(curTgt)) {
            prefs.edit().putString("target_lang", "en").apply()
            "en"
        } else {
            curTgt
        }
        _ui.update {
            it.copy(
                vulgarModeEnabled = enabled,
                targetLang = resetTgt,
                pendingVulgarPrompt = if (!enabled) null else it.pendingVulgarPrompt,
            )
        }
        if (enabled && _ui.value.vulgarLoraInstalled && _ui.value.engineMode == EngineMode.ON_DEVICE_GGUF) {
            viewModelScope.launch { ensureModelLoaded(targetFile = null, isExplicitSwitch = false) }
        }
    }

    fun dismissVulgarPrompt() {
        _ui.update { it.copy(pendingVulgarPrompt = null) }
    }

    fun downloadPreferredVulgarModel() {
        val spec = LanguageCatalog.preferredVulgarSpec(_ui.value.installedModels)
        downloadRecommendedModel(spec, isAuto = false)
    }

    fun deleteVulgarLora() {
        modelManager.deleteVulgarLora()
        refreshInstalledModels()
        if (engine.currentAttachedLoraPath != null && _ui.value.activeModelPath != null) {
            val active = _ui.value.installedModels.firstOrNull { it.path == _ui.value.activeModelPath }
            if (active != null) {
                viewModelScope.launch { ensureModelLoaded(targetFile = active, isExplicitSwitch = false) }
            }
        }
    }

    fun confirmDownloadVulgarModel() {
        val spec = _ui.value.pendingVulgarPrompt?.spec ?: LanguageCatalog.preferredVulgarSpec(_ui.value.installedModels)
        _ui.update { it.copy(pendingVulgarPrompt = null) }
        downloadRecommendedModel(spec, isAuto = false)
    }

    fun continueVulgarWithFallbackModel() {
        _ui.update { it.copy(pendingVulgarPrompt = null) }
        translate(skipVulgarModelPrompt = true)
    }

    fun setNetworkLockdown(enabled: Boolean) {
        NetworkGuard.setLockedDown(getApplication(), enabled)
        if (enabled) {
            firstRunVoiceJob?.cancel()
            voiceDownloadJob?.cancel()
            sttDownloadJob?.cancel()
            if (_ui.value.engineMode == EngineMode.PRIVATE_LAN_PC) {
                setEngineMode(EngineMode.ON_DEVICE_GGUF)
            }
        }
        val s = AppStringsCatalog.resolve(_ui.value.uiLang)
        _ui.update {
            it.copy(
                networkLockdown = enabled,
                statusLine = if (enabled) s.networkLockActiveBadge else s.readyOffline,
            )
        }
    }

    fun refreshInstalledOcrLangs() {
        _ui.update { it.copy(installedOcrLangs = ocrEngine.listInstalledTessCodes()) }
    }

    /**
     * Always unpack bundled offline OCR packs (eng + slk) immediately and quietly auto-download
     * any missing ~2-4 MB Tesseract packs for the user's active languages whenever network is allowed.
     * Independent of first_run_voice_bootstrap_done so upgrading users get automatic OCR setup too.
     */
    private fun ensureOcrPacksInBackground(vararg extraLangs: String) {
        ocrPrefetchJob?.cancel()
        ocrPrefetchJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                ocrEngine.ensureBundledTessData()
                refreshInstalledOcrLangs()
                if (NetworkGuard.isLockedDown() || !ocrEngine.hasOsInternetPermission()) return@launch

                val st = _ui.value
                val appLang = resolveEnvironmentLanguageCode(st.uiLang)
                val wanted = linkedSetOf<String>()
                wanted += OfflineOcrEngine.toTessCode(appLang)
                wanted += "eng"
                if (st.sourceLang.isNotBlank() && st.sourceLang != "auto") {
                    wanted += OfflineOcrEngine.toTessCode(st.sourceLang)
                }
                if (st.targetLang.isNotBlank() && st.targetLang != "auto") {
                    wanted += OfflineOcrEngine.toTessCode(st.targetLang)
                }
                for (l in extraLangs) {
                    if (l.isNotBlank() && l != "auto") {
                        wanted += OfflineOcrEngine.toTessCode(l)
                    }
                }
                val installed = ocrEngine.listInstalledTessCodes()
                for (tessCode in wanted) {
                    if (tessCode in installed) continue
                    if (NetworkGuard.isLockedDown() || !ocrEngine.hasOsInternetPermission()) break
                    try {
                        ocrEngine.ensureTessData(tessCode)
                        refreshInstalledOcrLangs()
                    } catch (t: Throwable) {
                        if (t is kotlinx.coroutines.CancellationException) return@launch
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Resolve the user's active environment / app language code (e.g. "sk", "cs", "de", "es-MX", "en").
     */
    private fun resolveEnvironmentLanguageCode(uiLang: String): String {
        if (uiLang.isNotBlank() && uiLang != "auto") return uiLang
        val loc = java.util.Locale.getDefault()
        val lang = loc.language.lowercase()
        val country = loc.country.uppercase()
        val regional = when {
            lang == "es" && country == "MX" -> "es-MX"
            lang == "fr" && country == "CA" -> "fr-CA"
            lang == "pt" && country == "BR" -> "pt-BR"
            lang == "ar" && country == "EG" -> "ar-EG"
            lang == "zh" && country in setOf("TW", "HK", "MO") -> "zh-TW"
            else -> lang
        }
        return regional.ifBlank { "en" }
    }

    /**
     * On first launch, automatically downloads the best offline neural TTS voice(s) for the
     * user's environment language + English AND the best offline ASR model (Parakeet-TDT 0.6B v3
     * or Whisper Large-v3-Turbo + Silero VAD v5) so full voice & live translation works out of the box.
     */
    private fun bootstrapFirstRunVoiceAndStt(report: DeviceBenchmarkReport) {
        if (_ui.value.engineMode != EngineMode.ON_DEVICE_GGUF) return
        if (NetworkGuard.isLockedDown()) return
        if (prefs.getBoolean("first_run_voice_bootstrap_done", false)) return
        if (prefs.getBoolean("auto_download_dismissed", false)) return

        val appLang = resolveEnvironmentLanguageCode(_ui.value.uiLang)
        val isLite = report.tier == DeviceTier.LITE

        // Also quietly ensure tiny ~2 MB OCR tessdata packs (device lang + English) are ready offline
        val missingOcr = ocrEngine.firstRunTessCodes(appLang).filter { it !in ocrEngine.listInstalledTessCodes() }

        val curVoices = _ui.value.installedVoiceIds
        val localVoices = _ui.value.localVoicePacks
        val desiredVoices = TtsVoiceCatalog.firstRunVoicePacks(appLang, isLite)
        val missingVoices = desiredVoices.filter { pack ->
            // Skip if exact pack is already installed OR every language it represents already has an installed neural voice
            pack.id !in curVoices && !pack.languages.all { l ->
                TtsVoiceCatalog.pickInstalledForLanguage(l, curVoices, extraPacks = localVoices) != null
            }
        }

        val curStt = _ui.value.installedSttIds
        val desiredStt = if (curStt.isEmpty()) SttModelCatalog.recommendedForLanguage(appLang) else null

        if (missingVoices.isEmpty() && desiredStt == null && missingOcr.isEmpty()) {
            prefs.edit().putBoolean("first_run_voice_bootstrap_done", true).apply()
            return
        }

        firstRunVoiceJob?.cancel()
        firstRunVoiceJob = viewModelScope.launch {
            var allSucceeded = true

            // 0) Download tiny (~2 MB) offline Tesseract OCR packs for device language + English
            for (tessCode in missingOcr) {
                if (NetworkGuard.isLockedDown()) break
                try {
                    ocrEngine.ensureTessData(tessCode)
                    refreshInstalledOcrLangs()
                } catch (t: Throwable) {
                    if (t is kotlinx.coroutines.CancellationException) return@launch
                }
            }

            // 1) Download best offline neural TTS voice(s) for user's language + English first (fast, ~21-153 MB)
            for (voice in missingVoices) {
                if (voice.id in ttsEngine.listInstalledVoiceIds()) continue
                _ui.update {
                    it.copy(
                        downloadingVoiceId = voice.id,
                        voiceDownloadProgress = 0.02f,
                        voiceDownloadLabel = "Auto-setup TTS: ${voice.title} (${voice.sizeLabel})...",
                    )
                }
                try {
                    ttsEngine.downloadVoice(voice) { p, lbl ->
                        _ui.update { it.copy(voiceDownloadProgress = p, voiceDownloadLabel = lbl) }
                    }
                    refreshInstalledVoices()
                } catch (t: Throwable) {
                    allSucceeded = false
                    if (t is kotlinx.coroutines.CancellationException) {
                        _ui.update { it.copy(downloadingVoiceId = null, voiceDownloadProgress = 0f, voiceDownloadLabel = "") }
                        return@launch
                    }
                    // Fail quietly during automatic background setup (e.g. offline / Network permission disabled)
                } finally {
                    _ui.update { it.copy(downloadingVoiceId = null, voiceDownloadProgress = 0f, voiceDownloadLabel = "") }
                }
            }

            // 2) Download best offline ASR model (Parakeet-TDT 0.6B v3 or Whisper Large-v3-Turbo + Silero VAD v5)
            if (desiredStt != null && sttEngine.listInstalledModelIds().isEmpty()) {
                _ui.update {
                    it.copy(
                        downloadingSttId = desiredStt.id,
                        sttDownloadProgress = 0.01f,
                        sttDownloadLabel = "Auto-setup ASR: ${desiredStt.engineBadge} (${desiredStt.sizeLabel})...",
                    )
                }
                try {
                    sttEngine.downloadModel(desiredStt) { p, lbl ->
                        _ui.update { it.copy(sttDownloadProgress = p, sttDownloadLabel = lbl) }
                    }
                    refreshInstalledSttModels()
                    selectPreferredSttModel(desiredStt.id)
                } catch (t: Throwable) {
                    allSucceeded = false
                    if (t is kotlinx.coroutines.CancellationException) {
                        _ui.update { it.copy(downloadingSttId = null, sttDownloadProgress = 0f, sttDownloadLabel = "") }
                        return@launch
                    }
                } finally {
                    _ui.update { it.copy(downloadingSttId = null, sttDownloadProgress = 0f, sttDownloadLabel = "") }
                }
            }

            if (allSucceeded) {
                prefs.edit().putBoolean("first_run_voice_bootstrap_done", true).apply()
            }
        }
    }

    /**
     * Picks which installed model should be active by default:
     * - If only 1 model is installed: always pick it automatically.
     * - If multiple models are installed: respect an explicit user 'Switch' choice;
     *   otherwise automatically pick the highest-quality model that fits available RAM.
     */
    private fun pickPreferredModel(installed: List<LocalGgufFile>): LocalGgufFile? {
        if (installed.isEmpty()) return null
        val regularInstalled = installed.filter { it.profile != "vulgar_sk_cz" }
        val pool = regularInstalled.ifEmpty { installed }
        if (pool.size == 1) return pool.first()

        val explicitPath = prefs.getString("user_explicit_model_path", null)
        if (explicitPath != null) {
            pool.firstOrNull { it.path == explicitPath }?.let { return it }
        }

        val totalRam = modelManager.getDeviceTotalRamBytes()
        fun maxSafeFor(file: LocalGgufFile): Long =
            if (file.isLiteRt) (totalRam * 0.58).toLong() else (totalRam * 0.42).toLong()
        fun qualityRank(file: LocalGgufFile): Int {
            val low = file.name.lowercase()
            return when {
                low.contains("translategemma-12b") -> 116
                file.isLiteRt && low.contains("translategemma") &&
                    (low.contains("int8") || low.contains("tensor") || low.contains("_npu")) -> 114
                low.contains("translategemma-4b") && low.contains("q6") -> 112
                low.contains("translategemma-4b") && low.contains("q5") -> 106
                low.contains("translategemma-4b") && low.contains("q4") -> 102
                file.isLiteRt && low.contains("translategemma") -> 98
                low.contains("translategemma") -> 96
                file.isLiteRt && (low.contains("hy-mt3") || low.contains("hy-mt")) -> 95
                low.contains("hy-mt3") && low.contains("q6") -> 94
                low.contains("hy-mt3") && low.contains("q4") -> 90
                file.isLiteRt && low.contains("gemma-4-e4b") -> 86
                file.isLiteRt && low.contains("gemma-4-e2b") -> 82
                file.isLiteRt -> 80
                low.contains("hy-mt3") -> 72
                low.contains("hy-mt") -> 68
                low.contains("qwen") && low.contains("4b") -> 75
                low.contains("qwen") && low.contains("2b") -> 60
                else -> 70
            }
        }

        val sorted = pool.sortedWith(
            compareByDescending<LocalGgufFile> { qualityRank(it) }
                .thenByDescending { it.sizeBytes }
        )
        // Prefer the best model that safely fits within the device's total RAM budget
        val ramSafe = sorted.firstOrNull { f -> f.sizeBytes <= maxSafeFor(f) }
        return ramSafe ?: sorted.first()
    }

    fun onAppResumed() {
        refreshInstalledModels()
        ensureModelReadyInBackground()
    }

    fun ensureModelReadyInBackground() {
        val cur = _ui.value
        if (cur.engineMode != EngineMode.ON_DEVICE_GGUF) return
        if (cur.activeModelPath != null && engine.currentLoadedPath == cur.activeModelPath) return
        if (cur.isLoadingModel) return
        if (cur.installedModels.isEmpty()) return
        viewModelScope.launch {
            ensureModelLoaded(targetFile = null, isExplicitSwitch = false)
        }
    }

    private suspend fun ensureModelLoaded(
        targetFile: LocalGgufFile? = null,
        isExplicitSwitch: Boolean = false,
    ): Boolean = modelLoadMutex.withLock {
        if (_ui.value.engineMode != EngineMode.ON_DEVICE_GGUF) return@withLock true
        refreshInstalledModels()
        val installed = _ui.value.installedModels
        if (installed.isEmpty()) return@withLock false

        val file = targetFile ?: pickPreferredModel(installed) ?: return@withLock false
        val desiredLoraPath = if (
            (_ui.value.vulgarModeEnabled || LanguageCatalog.isVulgarCode(_ui.value.targetLang)) &&
            LanguageCatalog.isTranslateGemma4bGguf(file.name)
        ) {
            modelManager.getInstalledVulgarLoraFile()?.absolutePath
        } else {
            null
        }

        if (
            engine.currentLoadedPath == file.path &&
            _ui.value.activeModelPath == file.path &&
            engine.currentAttachedLoraPath == desiredLoraPath
        ) {
            if (isExplicitSwitch) {
                prefs.edit().putString("user_explicit_model_path", file.path).apply()
            }
            return@withLock true
        }

        // On Android, LiteRT-LM uses mmap + <1 GB CPU RAM (allow up to 58% total RAM);
        // GGUF llama.cpp uses ~42% max safe file size relative to total RAM.
        val totalRam = modelManager.getDeviceTotalRamBytes()
        val maxSafeModelBytes = if (file.isLiteRt) (totalRam * 0.58).toLong() else (totalRam * 0.42).toLong()
        if (file.sizeBytes > maxSafeModelBytes) {
            val totalGb = totalRam / (1024.0 * 1024.0 * 1024.0)
            val sizeGb = file.sizeBytes / (1024.0 * 1024.0 * 1024.0)
            _ui.update {
                it.copy(
                    isLoadingModel = false,
                    errorMessage = "Model ${file.name} (%.1f GB) is too large for this device's RAM (%.1f GB total) and Android lmkd would kill the app. Please choose a smaller model in Models.".format(sizeGb, totalGb),
                )
            }
            return@withLock false
        }

        _ui.update { it.copy(isLoadingModel = true, errorMessage = null, statusLine = "Loading ${file.name}...") }
        return@withLock try {
            val ok = engine.loadOnDeviceModel(file.path, file.profile, desiredLoraPath)
            if (ok) {
                val ed = prefs.edit().putString("active_model_path", file.path)
                if (isExplicitSwitch) {
                    ed.putString("user_explicit_model_path", file.path)
                }
                ed.apply()
                _ui.update {
                    it.copy(
                        isLoadingModel = false,
                        activeModelPath = file.path,
                        statusLine = "Ready (100% offline • ${engine.activeBackendLabel} • ${file.name})",
                    )
                }
                true
            } else {
                _ui.update {
                    it.copy(
                        isLoadingModel = false,
                        errorMessage = "Failed to load ${file.name} (insufficient RAM or unsupported model format).",
                    )
                }
                false
            }
        } catch (t: Throwable) {
            _ui.update { it.copy(isLoadingModel = false, errorMessage = "Model load error: ${t.message}") }
            false
        }
    }

    private fun observeDownloadService() {
        viewModelScope.launch {
            DownloadBus.state.collect { ds ->
                if (ds.active) {
                    _ui.update {
                        it.copy(
                            downloadingModelId = ds.modelId,
                            isAutoDownload = ds.isAuto,
                            downloadProgress = ds.progress,
                            downloadLabel = ds.label,
                            errorMessage = null,
                        )
                    }
                } else {
                    if (ds.completedPath != null) {
                        refreshInstalledModels()
                        _ui.update {
                            it.copy(
                                downloadingModelId = null,
                                isAutoDownload = false,
                                downloadProgress = 1f,
                                downloadLabel = "",
                            )
                        }
                        val installed = _ui.value.installedModels.firstOrNull { it.path == ds.completedPath }
                        val wasManual = !ds.isAuto
                        val wasLora = ds.completedPath == modelManager.getInstalledVulgarLoraFile()?.absolutePath
                        DownloadBus.clearCompletionAndError()
                        if (installed != null) {
                            viewModelScope.launch {
                                ensureModelLoaded(
                                    targetFile = if (wasManual) installed else null,
                                    isExplicitSwitch = wasManual,
                                )
                            }
                        } else if (wasLora) {
                            // Bind the newly downloaded ~48 MB LoRA adapter onto TranslateGemma 4B right away
                            val tg4b = _ui.value.installedModels.firstOrNull { LanguageCatalog.isTranslateGemma4bGguf(it.name) }
                            if (tg4b != null) {
                                viewModelScope.launch {
                                    ensureModelLoaded(targetFile = tg4b, isExplicitSwitch = false)
                                }
                            }
                        }
                    } else if (ds.error != null) {
                        _ui.update {
                            it.copy(
                                downloadingModelId = null,
                                isAutoDownload = false,
                                downloadLabel = "",
                                errorMessage = ds.error,
                            )
                        }
                        DownloadBus.clearCompletionAndError()
                    } else if (_ui.value.downloadingModelId != "import") {
                        _ui.update {
                            it.copy(
                                downloadingModelId = null,
                                isAutoDownload = false,
                                downloadLabel = "",
                            )
                        }
                    }
                }
            }
        }
    }

    fun onIncomingExternalText(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        onSourceTextChange(cleaned)
        if (_ui.value.activeModelPath != null || _ui.value.installedModels.isNotEmpty() || _ui.value.engineMode == EngineMode.PRIVATE_LAN_PC) {
            translate()
        }
    }

    fun onIncomingExternalImage(uri: Uri) {
        scanPhotoUri(uri)
    }

    fun createCameraCaptureFile(): File {
        val dir = File(getApplication<Application>().cacheDir, "camera_scans").apply { mkdirs() }
        // Clean up any stale temporary camera captures older than 5 minutes
        val cutoff = System.currentTimeMillis() - 5 * 60 * 1000L
        dir.listFiles()?.forEach { f ->
            if (f.isFile && f.lastModified() < cutoff) f.delete()
        }
        return File(dir, "scan_${System.currentTimeMillis()}.jpg")
    }

    fun clearSourcePhoto() {
        photoOcrJob?.cancel()
        photoOcrJob = null
        _ui.update {
            it.copy(
                sourcePhotoThumbnail = null,
                isScanningPhoto = false,
                photoOcrInfo = "",
            )
        }
    }

    /**
     * Take a scanned camera photo or uploaded gallery image as direct translation input:
     * 100% offline Tesseract OCR -> automatic language detection -> instant translation.
     */
    fun scanPhotoUri(uri: Uri, tempFileToClean: File? = null) {
        photoOcrJob?.cancel()
        translateJob?.cancel()
        stopSpeaking()
        ensureModelReadyInBackground()

        val cur = _ui.value
        val s = AppStringsCatalog.resolve(cur.uiLang)
        _ui.update {
            it.copy(
                isScanningPhoto = true,
                photoOcrInfo = s.photoOcrRunning,
                statusLine = "📷 ${s.photoOcrRunning}",
                errorMessage = null,
            )
        }

        photoOcrJob = viewModelScope.launch {
            try {
                val thumb = ocrEngine.decodeThumbnailBitmap(uri)
                _ui.update { it.copy(sourcePhotoThumbnail = thumb) }

                val res = ocrEngine.ocrAndDetectImageUri(
                    uri = uri,
                    langHint = _ui.value.sourceLang,
                    targetLang = _ui.value.targetLang,
                )
                refreshInstalledOcrLangs()

                if (res.text.isBlank()) {
                    _ui.update {
                        it.copy(
                            isScanningPhoto = false,
                            photoOcrInfo = s.photoOcrEmpty,
                            statusLine = s.readyOffline,
                            errorMessage = s.photoOcrEmpty,
                        )
                    }
                    return@launch
                }

                val latest = _ui.value
                val detCode = res.detectedLang
                var resolvedTarget = latest.targetLang
                if (latest.sourceLang == "auto" && detCode.isNotBlank() && resolvedTarget.equals(detCode, ignoreCase = true)) {
                    resolvedTarget = if (detCode.equals("sk", ignoreCase = true)) "en" else "sk"
                    prefs.edit().putString("target_lang", resolvedTarget).apply()
                }
                val detDisplay = LanguageCatalog.displayName(LanguageCatalog.find(detCode), s.code)
                val confPct = (res.confidence * 100f).toInt().coerceIn(0, 100)
                val infoParts = buildList {
                    add(if (latest.sourceLang == "auto" && confPct > 0) "$detDisplay ($confPct%)" else detDisplay)
                    add("OCR: ${res.tessLangs}")
                    add("${res.durationMs} ms")
                }
                val summary = infoParts.joinToString(" • ")

                _ui.update {
                    it.copy(
                        sourceText = res.text,
                        detectedLang = if (it.sourceLang == "auto") detCode else null,
                        detectedConfidence = res.confidence,
                        targetLang = resolvedTarget,
                        isScanningPhoto = false,
                        photoOcrInfo = summary,
                        statusLine = "📷 $summary",
                        errorMessage = null,
                    )
                }

                val ready = _ui.value
                if (ready.activeModelPath != null || ready.installedModels.isNotEmpty() || ready.engineMode == EngineMode.PRIVATE_LAN_PC) {
                    translate()
                }
            } catch (t: Throwable) {
                val cancelled = t is kotlinx.coroutines.CancellationException
                _ui.update {
                    it.copy(
                        isScanningPhoto = false,
                        photoOcrInfo = if (cancelled) "" else (t.message ?: s.photoOcrEmpty),
                        errorMessage = if (cancelled) it.errorMessage else (t.message ?: s.photoOcrEmpty),
                    )
                }
            } finally {
                try {
                    tempFileToClean?.delete()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun onSourceTextChange(text: String) {
        if (text.isNotBlank()) {
            ensureModelReadyInBackground()
        }
        var detCode: String? = null
        var detConf = 0f
        var newTarget = _ui.value.targetLang
        if (_ui.value.sourceLang == "auto" && text.trim().length >= 3) {
            val d = LanguageDetector.detect(text)
            val dictLang = if (d.confidence < 0.45f) {
                OfflineDictionary.peekLoaded()
                    ?.detectLanguageForShortTerm(text, newTarget)
            } else {
                null
            }
            if (dictLang != null) {
                detCode = dictLang
                detConf = 0.90f
            } else if (d.confidence >= 0.35f) {
                detCode = d.code
                detConf = d.confidence
                if (newTarget == d.code) {
                    newTarget = if (d.code == "sk") "en" else "sk"
                }
            }
        }
        _ui.update {
            it.copy(
                sourceText = text,
                detectedLang = detCode,
                detectedConfidence = detConf,
                targetLang = newTarget,
                errorMessage = null,
            )
        }
    }

    fun setUiLang(code: String) {
        prefs.edit().putString("ui_lang", code).apply()
        _ui.update { it.copy(uiLang = code) }
        refreshTinyAsrReadiness()
        ensureOcrPacksInBackground(code)
    }

    fun setSourceLang(code: String) {
        prefs.edit().putString("source_lang", code).apply()
        _ui.update { it.copy(sourceLang = code, detectedLang = if (code == "auto") it.detectedLang else null) }
        refreshTinyAsrReadiness()
        ensureOcrPacksInBackground(code)
    }

    fun setTargetLang(code: String) {
        prefs.edit().putString("target_lang", code).apply()
        _ui.update { it.copy(targetLang = code) }
        if (btMesh.state.value.active) {
            btMesh.updateLocalLanguage(code)
        }
        ensureOcrPacksInBackground(LanguageCatalog.ttsLangCode(code))
    }

    fun swapLanguages() {
        val cur = _ui.value
        if (LanguageCatalog.isVulgarCode(cur.targetLang)) return
        val effSrc = if (cur.sourceLang == "auto") (cur.detectedLang ?: "sk") else cur.sourceLang
        val newSrc = cur.targetLang
        val newTgt = effSrc
        prefs.edit().putString("source_lang", newSrc).putString("target_lang", newTgt).apply()
        // Only swap translated text back into source when the user hasn't typed a new sentence yet.
        // If they already edited sourceText (e.g. typed a new sentence before noticing wrong direction),
        // preserve their newly typed text instead of overwriting it with the previous translation!
        val shouldRoundTripTranslation = cur.translatedText.isNotBlank() &&
            cur.lastTranslatedSource.isNotBlank() &&
            cur.sourceText.trim() == cur.lastTranslatedSource
        _ui.update {
            it.copy(
                sourceLang = newSrc,
                targetLang = newTgt,
                detectedLang = null,
                sourceText = if (shouldRoundTripTranslation) cur.translatedText else cur.sourceText,
                translatedText = "",
                lastTranslatedSource = "",
                alternatives = emptyList(),
                nuances = emptyList(),
            )
        }
    }

    fun setTone(toneId: String) {
        prefs.edit().putString("tone", toneId).apply()
        _ui.update { it.copy(toneId = toneId) }
    }

    fun setContextNote(note: String) {
        _ui.update { it.copy(contextNote = note) }
    }

    fun applyPreset(toneId: String, note: String) {
        setTone(toneId)
        _ui.update { it.copy(contextNote = note) }
    }

    fun setPreserveCode(enabled: Boolean) {
        _ui.update { it.copy(preserveCode = enabled) }
    }

    fun clearEditor() {
        photoOcrJob?.cancel()
        photoOcrJob = null
        cancelTranslation()
        stopSpeaking()
        _ui.update {
            it.copy(
                sourceText = "",
                translatedText = "",
                lastTranslatedSource = "",
                sourcePhotoThumbnail = null,
                isScanningPhoto = false,
                photoOcrInfo = "",
                detectedLang = null,
                alternatives = emptyList(),
                nuances = emptyList(),
                lastHistoryId = null,
                errorMessage = null,
                appliedGlossaryCount = 0,
                statusLine = AppStringsCatalog.resolve(_ui.value.uiLang).readyOffline,
            )
        }
    }

    fun adoptAlternative(text: String) {
        _ui.update { it.copy(translatedText = text) }
    }

    fun translate(skipVulgarModelPrompt: Boolean = false) {
        val cur = _ui.value
        val raw = cur.sourceText.trim()
        if (raw.isEmpty()) return

        val isVulgarTarget = LanguageCatalog.isVulgarCode(cur.targetLang)
        if (isVulgarTarget && cur.engineMode == EngineMode.ON_DEVICE_GGUF && !skipVulgarModelPrompt) {
            val hasLoraReady = cur.vulgarLoraInstalled &&
                cur.installedModels.any { LanguageCatalog.isTranslateGemma4bGguf(it.name) }
            val hasStandaloneVulgar = cur.installedModels.any { it.name == LanguageCatalog.vulgarModelSpec.filename }
            if (!hasLoraReady && !hasStandaloneVulgar && cur.downloadingModelId == null) {
                val recommendedVulgar = LanguageCatalog.preferredVulgarSpec(cur.installedModels)
                _ui.update {
                    it.copy(pendingVulgarPrompt = PendingVulgarModelPrompt(recommendedVulgar))
                }
                return
            }
        }

        translateJob?.cancel()

        val resolvedSrcCode = if (cur.sourceLang == "auto") {
            val det = LanguageDetector.detect(raw)
            if (det.confidence >= 0.45f) {
                det.code
            } else {
                OfflineDictionary.peekLoaded()
                    ?.detectLanguageForShortTerm(raw, cur.targetLang)
                    ?: det.code
            }
        } else {
            cur.sourceLang
        }
        val srcLang = LanguageCatalog.find(resolvedSrcCode)
        val tgtLang = LanguageCatalog.find(cur.targetLang)
        val tone = LanguageCatalog.findTone(cur.toneId)
        val fullGlossary = db.activeGlossaryMap(srcLang.code, tgtLang.code)
        val relevantGlossary = PromptBuilder.relevantGlossary(raw, fullGlossary)

        val modelLabel = when (cur.engineMode) {
            EngineMode.ON_DEVICE_GGUF -> cur.installedModels.firstOrNull { it.path == cur.activeModelPath }?.name ?: ""
            EngineMode.PRIVATE_LAN_PC -> cur.lanModelName.ifBlank { "LAN Qwen4" }
        }

        // Instant Translation Memory check (0 ms)
        val tmKey = db.computeTmKey(raw, srcLang.code, tgtLang.code, tone.id, cur.contextNote, relevantGlossary, modelLabel)
        val cached = db.lookupTm(tmKey)
        if (cached != null) {
            val hid = db.addHistory(srcLang.code, tgtLang.code, tone.id, cur.contextNote, modelLabel, raw, cached, 0L)
            refreshHistory()
            val uiStrings = AppStringsCatalog.resolve(cur.uiLang)
            _ui.update {
                it.copy(
                    translatedText = cached,
                    lastTranslatedSource = raw.trim(),
                    detectedLang = if (cur.sourceLang == "auto") srcLang.code else null,
                    appliedGlossaryCount = relevantGlossary.size,
                    lastHistoryId = hid,
                    lastIsFavorite = false,
                    statusLine = "${uiStrings.cacheHit} • $modelLabel",
                    errorMessage = null,
                )
            }
            return
        }

        val protected = if (cur.preserveCode) PromptBuilder.protectInline(raw) else null
        val promptText = protected?.masked ?: raw
        val uiStrings = AppStringsCatalog.resolve(cur.uiLang)

        _ui.update {
            it.copy(
                isTranslating = true,
                translatedText = "",
                lastTranslatedSource = "",
                errorMessage = null,
                alternatives = emptyList(),
                nuances = emptyList(),
                appliedGlossaryCount = relevantGlossary.size,
                detectedLang = if (cur.sourceLang == "auto") srcLang.code else null,
                statusLine = if (cur.engineMode == EngineMode.ON_DEVICE_GGUF)
                    uiStrings.translatingLocal
                else
                    "${uiStrings.translatingLan} (${cur.lanModelName})",
            )
        }

        translateJob = viewModelScope.launch {
            // Instant Offline Dictionary fast-path (<5 ms off UI thread, before model load!)
            // for neutral isolated words & idioms (prevents 4B single-word latency & lexical drift).
            var effectiveSrcLang = srcLang
            if (
                !isVulgarTarget &&
                cur.engineMode == EngineMode.ON_DEVICE_GGUF &&
                tone.id == "neutral" &&
                cur.contextNote.isBlank() &&
                relevantGlossary.isEmpty() &&
                OfflineDictionary.isEligibleQuery(raw)
            ) {
                val dict = withContext(Dispatchers.IO) { OfflineDictionary.getInstance(getApplication()) }
                if (cur.sourceLang == "auto" && dict != null && LanguageDetector.detect(raw).confidence < 0.45f) {
                    val refined = withContext(Dispatchers.IO) {
                        dict.detectLanguageForShortTerm(raw, tgtLang.code)
                    }
                    if (refined != null) {
                        effectiveSrcLang = LanguageCatalog.find(refined)
                    }
                }
                val dictHit = if (dict != null) {
                    withContext(Dispatchers.IO) {
                        dict.lookup(raw, effectiveSrcLang.code, tgtLang.code)
                    }
                } else null
                if (dictHit != null) {
                    val dictLabel = if (cur.uiLang == "sk") "Offline Slovník" else "Offline Dictionary"
                    val altStyle = if (cur.uiLang == "sk") "Slovník" else "Dictionary"
                    val hid = db.addHistory(effectiveSrcLang.code, tgtLang.code, tone.id, "", dictLabel, raw, dictHit.primary, 1L)
                    refreshHistory()
                    _ui.update {
                        it.copy(
                            isTranslating = false,
                            translatedText = dictHit.primary,
                            lastTranslatedSource = raw,
                            detectedLang = if (cur.sourceLang == "auto") effectiveSrcLang.code else null,
                            appliedGlossaryCount = 0,
                            alternatives = dictHit.alternatives.map { alt -> AlternativeItem(altStyle, alt) },
                            nuances = emptyList(),
                            lastHistoryId = hid,
                            lastIsFavorite = false,
                            statusLine = "⚡ 0.00s • $dictLabel (Wiktionary)",
                            errorMessage = null,
                        )
                    }
                    return@launch
                }
            }

            if (cur.engineMode == EngineMode.ON_DEVICE_GGUF) {
                val installedNow = _ui.value.installedModels
                val loraFile = modelManager.getInstalledVulgarLoraFile()
                val tg4bFile = installedNow.firstOrNull {
                    it.path == _ui.value.activeModelPath && LanguageCatalog.isTranslateGemma4bGguf(it.name)
                } ?: installedNow.firstOrNull { LanguageCatalog.isTranslateGemma4bGguf(it.name) }
                val vulgarFile = installedNow.firstOrNull { it.name == LanguageCatalog.vulgarModelSpec.filename }
                    ?: installedNow.firstOrNull { it.profile == "vulgar_sk_cz" }
                val activeFile = installedNow.firstOrNull { it.path == _ui.value.activeModelPath }
                val desiredFile = when {
                    isVulgarTarget && loraFile != null && tg4bFile != null -> tg4bFile
                    isVulgarTarget && vulgarFile != null -> vulgarFile
                    !isVulgarTarget && activeFile?.profile == "vulgar_sk_cz" -> pickPreferredModel(installedNow)
                    _ui.value.activeModelPath == null || engine.currentLoadedPath == null -> null
                    else -> activeFile
                }
                val needsLoraAttach = isVulgarTarget && loraFile != null &&
                    desiredFile != null && LanguageCatalog.isTranslateGemma4bGguf(desiredFile.name) &&
                    engine.currentAttachedLoraPath != loraFile.absolutePath
                val needsLoad = engine.currentLoadedPath == null ||
                    _ui.value.activeModelPath == null ||
                    needsLoraAttach ||
                    (desiredFile != null && engine.currentLoadedPath != desiredFile.path)
                if (needsLoad) {
                    val loaded = ensureModelLoaded(targetFile = desiredFile, isExplicitSwitch = false)
                    if (!loaded) {
                        val s = AppStringsCatalog.resolve(_ui.value.uiLang)
                        _ui.update {
                            it.copy(
                                isTranslating = false,
                                errorMessage = it.errorMessage ?: s.docNeedModel,
                                statusLine = s.noInstalledModels,
                            )
                        }
                        return@launch
                    }
                }
            }

            val effCur = _ui.value
            val effModelLabel = when (effCur.engineMode) {
                EngineMode.ON_DEVICE_GGUF -> effCur.installedModels.firstOrNull { it.path == effCur.activeModelPath }?.name ?: modelLabel
                EngineMode.PRIVATE_LAN_PC -> effCur.lanModelName.ifBlank { "LAN" }
            }
            val effTmKey = db.computeTmKey(raw, effectiveSrcLang.code, tgtLang.code, tone.id, effCur.contextNote, relevantGlossary, effModelLabel)

            val flow = when (effCur.engineMode) {
                EngineMode.ON_DEVICE_GGUF -> {
                    val req = PromptRequest(
                        text = promptText,
                        sourceLang = effectiveSrcLang,
                        targetLang = tgtLang,
                        tone = tone,
                        contextNote = effCur.contextNote,
                        glossary = relevantGlossary,
                        hasPlaceholders = protected != null && protected.tokens.isNotEmpty(),
                    )
                    engine.streamOnDevice(req)
                }
                EngineMode.PRIVATE_LAN_PC -> {
                    engine.streamPrivateLanPc(
                        serverBaseUrl = effCur.lanServerUrl,
                        sourceText = raw,
                        sourceLang = effectiveSrcLang.code,
                        targetLang = tgtLang.code,
                        toneId = tone.id,
                        contextNote = effCur.contextNote,
                        glossary = relevantGlossary,
                        preserveCode = effCur.preserveCode,
                        modelName = effCur.lanModelName.ifBlank { null },
                    )
                }
            }

            val streamBuf = StringBuilder()
            flow.collect { ev ->
                when (ev) {
                    is StreamEvent.Token -> {
                        streamBuf.append(ev.text)
                        val live = if (protected != null && protected.tokens.isNotEmpty()) {
                            PromptBuilder.restoreInline(PromptBuilder.cleanOutput(streamBuf.toString()), protected.tokens)
                        } else {
                            PromptBuilder.cleanOutput(streamBuf.toString())
                        }
                        _ui.update { it.copy(translatedText = live) }
                    }
                    is StreamEvent.Done -> {
                        val finalOut = if (protected != null && protected.tokens.isNotEmpty()) {
                            PromptBuilder.restoreInline(ev.fullText, protected.tokens)
                        } else {
                            ev.fullText
                        }
                        if (finalOut.isNotBlank()) {
                            db.saveTm(effTmKey, finalOut)
                        }
                        val hid = if (finalOut.isNotBlank()) {
                            db.addHistory(srcLang.code, tgtLang.code, tone.id, effCur.contextNote, effModelLabel, raw, finalOut, ev.durationMs)
                        } else null
                        refreshHistory()
                        val sec = "%.2f".format(ev.durationMs / 1000.0)
                        val tps = "%.1f".format(ev.tokensPerSec)
                        val backendBadge = if (effCur.engineMode == EngineMode.ON_DEVICE_GGUF) "${engine.activeBackendLabel} • " else ""
                        _ui.update {
                            it.copy(
                                isTranslating = false,
                                translatedText = finalOut,
                                lastTranslatedSource = if (finalOut.isNotBlank()) raw.trim() else "",
                                lastHistoryId = hid,
                                lastIsFavorite = false,
                                statusLine = "${sec}s • $tps tok/s • ${backendBadge}$effModelLabel",
                            )
                        }
                    }
                    is StreamEvent.Error -> {
                        _ui.update {
                            it.copy(
                                isTranslating = false,
                                errorMessage = ev.message,
                                statusLine = AppStringsCatalog.resolve(_ui.value.uiLang).stopped,
                            )
                        }
                    }
                }
            }
        }
    }

    fun cancelTranslation() {
        translateJob?.cancel()
        engine.cancelGeneration()
        val s = AppStringsCatalog.resolve(_ui.value.uiLang)
        _ui.update { it.copy(isTranslating = false, statusLine = s.stopped) }
    }

    fun analyzeAlternatives() {
        val cur = _ui.value
        if (cur.sourceText.isBlank() || cur.translatedText.isBlank()) return
        if (cur.engineMode != EngineMode.ON_DEVICE_GGUF || cur.activeModelPath == null) return

        val src = LanguageCatalog.find(cur.detectedLang ?: if (cur.sourceLang == "auto") "en" else cur.sourceLang)
        val tgt = LanguageCatalog.find(cur.targetLang)
        val prompt = PromptBuilder.buildAlternativesPrompt(
            cur.sourceText, cur.translatedText, src, tgt, cur.contextNote
        )

        _ui.update { it.copy(isLoadingAlternatives = true) }
        viewModelScope.launch {
            try {
                val raw = engine.generateRawOnDevice(prompt)
                val start = raw.indexOf('{')
                val end = raw.lastIndexOf('}')
                val json = if (start != -1 && end > start) JSONObject(raw.substring(start, end + 1)) else JSONObject()
                val alts = mutableListOf<AlternativeItem>()
                val altArr = json.optJSONArray("alternatives")
                if (altArr != null) {
                    for (i in 0 until altArr.length()) {
                        val o = altArr.getJSONObject(i)
                        alts += AlternativeItem(o.optString("style", "Alternative"), o.optString("translation"))
                    }
                }
                val nu = mutableListOf<NuanceItem>()
                val nuArr = json.optJSONArray("nuances")
                if (nuArr != null) {
                    for (i in 0 until nuArr.length()) {
                        val o = nuArr.getJSONObject(i)
                        nu += NuanceItem(o.optString("source_phrase"), o.optString("explanation"))
                    }
                }
                _ui.update { it.copy(isLoadingAlternatives = false, alternatives = alts, nuances = nu) }
            } catch (t: Throwable) {
                val isSk = AppStringsCatalog.resolve(_ui.value.uiLang).code == "sk"
                val prefix = if (isSk) "Analýza zlyhala" else "Analysis failed"
                _ui.update { it.copy(isLoadingAlternatives = false, errorMessage = "$prefix: ${t.message}") }
            }
        }
    }

    fun toggleCurrentFavorite() {
        val id = _ui.value.lastHistoryId ?: return
        val fav = db.toggleFavorite(id)
        _ui.update { it.copy(lastIsFavorite = fav) }
        refreshHistory()
    }

    // ---- Offline Document Translation (.docx / .odt / .txt / .md) ----

    fun pickDocument(uri: Uri) {
        ensureModelReadyInBackground()
        stopReaderPlayback()
        val name = docTranslator.resolveFilename(uri)
        _ui.update {
            it.copy(
                selectedDocUri = uri,
                selectedDocName = name,
                docResult = null,
                docError = null,
                docProgress = 0f,
                docProgressLabel = "",
                readerError = null,
            )
        }
    }

    fun startDocumentTranslation() {
        val cur = _ui.value
        val uri = cur.selectedDocUri ?: return
        if (cur.isTranslatingDoc) return
        val s = AppStringsCatalog.resolve(cur.uiLang)
        if (cur.engineMode == EngineMode.ON_DEVICE_GGUF && cur.installedModels.isEmpty()) {
            _ui.update { it.copy(docError = s.docNeedModel) }
            return
        }

        docJob?.cancel()
        _ui.update {
            it.copy(
                isTranslatingDoc = true,
                docProgress = 0.02f,
                docProgressLabel = if (s.code == "sk")
                    "Pripravujem model a dokument ${cur.selectedDocName}..."
                else
                    "Preparing model and document ${cur.selectedDocName}...",
                docResult = null,
                docError = null,
            )
        }

        docJob = viewModelScope.launch {
            try {
                if (cur.engineMode == EngineMode.ON_DEVICE_GGUF && (_ui.value.activeModelPath == null || engine.currentLoadedPath == null)) {
                    val loaded = ensureModelLoaded(targetFile = null, isExplicitSwitch = false)
                    if (!loaded) {
                        error(_ui.value.errorMessage ?: "Failed to auto-load offline model.")
                    }
                }
                val tone = LanguageCatalog.findTone(cur.toneId)
                val res = docTranslator.translateUri(
                    uri = uri,
                    sourceLang = cur.sourceLang,
                    targetLang = cur.targetLang,
                    translateUnit = { unitText, srcCode, tgtCode, prevSrc, prevTgt ->
                        translateSingleUnit(
                            unitText = unitText,
                            srcCode = srcCode,
                            tgtCode = tgtCode,
                            tone = tone,
                            contextNote = cur.contextNote,
                            preserveCode = cur.preserveCode,
                            prevSrc = prevSrc,
                            prevTgt = prevTgt,
                        )
                    },
                    onProgress = { done, total, label ->
                        val pct = (done.toFloat() / total.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        _ui.update { it.copy(docProgress = pct, docProgressLabel = "$label (${(pct * 100).toInt()}%)") }
                    },
                )
                val doneStrings = AppStringsCatalog.resolve(_ui.value.uiLang)
                _ui.update {
                    it.copy(
                        isTranslatingDoc = false,
                        docProgress = 1f,
                        docProgressLabel = "${doneStrings.docDoneTitle} • ${res.unitsTranslated} ${doneStrings.docUnits} (${res.sourceLang} → ${res.targetLang})",
                        docResult = res,
                    )
                }
            } catch (t: Throwable) {
                val cancelled = t is kotlinx.coroutines.CancellationException
                val errStrings = AppStringsCatalog.resolve(_ui.value.uiLang)
                _ui.update {
                    it.copy(
                        isTranslatingDoc = false,
                        docProgressLabel = if (cancelled) errStrings.stopped else "",
                        docError = if (cancelled) null else (t.message ?: "Document translation failed."),
                    )
                }
            }
        }
    }

    fun cancelDocumentTranslation() {
        docJob?.cancel()
        engine.cancelGeneration()
        val s = AppStringsCatalog.resolve(_ui.value.uiLang)
        _ui.update { it.copy(isTranslatingDoc = false, docProgressLabel = s.stopped) }
    }

    fun saveTranslatedDocumentTo(targetUri: Uri, onDone: (Boolean, String) -> Unit) {
        val result = _ui.value.docResult ?: return
        val isSk = AppStringsCatalog.resolve(_ui.value.uiLang).code == "sk"
        viewModelScope.launch {
            try {
                getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
                    result.outputFile.inputStream().use { inp -> inp.copyTo(out) }
                } ?: error("Failed to write output file.")
                onDone(true, if (isSk) "Uložené: ${result.outputFilename}" else "Saved: ${result.outputFilename}")
            } catch (t: Throwable) {
                onDone(false, if (isSk) "Chyba ukladania: ${t.message}" else "Save error: ${t.message}")
            }
        }
    }

    // ---- Offline Document & PDF Audio Reader (Sherpa-ONNX TTS Audiobook Mode) ----

    fun startReadDocumentAloud() {
        val cur = _ui.value
        val uri = cur.selectedDocUri ?: return
        if (cur.isExtractingReaderDoc) return
        stopSpeaking()
        stopReaderPlayback()
        val isSk = AppStringsCatalog.resolve(cur.uiLang).code == "sk"
        _ui.update {
            it.copy(
                isExtractingReaderDoc = true,
                readerExtractLabel = if (isSk) "Načítavam text z ${cur.selectedDocName}..." else "Extracting text from ${cur.selectedDocName}...",
                readerError = null,
            )
        }
        readerJob = viewModelScope.launch {
            try {
                val extracted = docTranslator.extractTextFromUri(
                    uri = uri,
                    langHint = cur.sourceLang,
                    onProgress = { _, _, label ->
                        _ui.update { it.copy(readerExtractLabel = label) }
                    },
                )
                _ui.update {
                    it.copy(
                        isExtractingReaderDoc = false,
                        readerExtractLabel = "",
                        readerDocName = extracted.filename,
                        readerLang = extracted.detectedLang,
                        readerSections = extracted.sections,
                        readerIndex = 0,
                        readerError = null,
                    )
                }
                playReaderFrom(0)
            } catch (t: Throwable) {
                val cancelled = t is kotlinx.coroutines.CancellationException
                _ui.update {
                    it.copy(
                        isExtractingReaderDoc = false,
                        readerExtractLabel = "",
                        readerError = if (cancelled) null else (t.message ?: "Failed to extract document text."),
                    )
                }
            }
        }
    }

    fun startReadTranslatedDocument() {
        val res = _ui.value.docResult ?: return
        stopSpeaking()
        stopReaderPlayback()
        viewModelScope.launch {
            val sections = try {
                if (res.outputFilename.endsWith(".epub", true)) {
                    DocumentTranslator.extractEpubSectionsFromBytes(res.outputFile.readBytes()).first
                } else if (res.outputFilename.endsWith(".txt", true) || res.outputFilename.endsWith(".md", true)) {
                    DocumentTranslator.splitForSpeech(res.outputFile.readText(Charsets.UTF_8))
                } else {
                    DocumentTranslator.splitForSpeech(res.previewText)
                }
            } catch (_: Throwable) {
                DocumentTranslator.splitForSpeech(res.previewText)
            }
            if (sections.isEmpty()) {
                _ui.update { it.copy(readerError = "No readable text found.") }
                return@launch
            }
            _ui.update {
                it.copy(
                    readerDocName = res.outputFilename,
                    readerLang = res.targetLang,
                    readerSections = sections,
                    readerIndex = 0,
                    readerError = null,
                )
            }
            playReaderFrom(0)
        }
    }

    fun toggleReaderPlayPause() {
        val cur = _ui.value
        if (cur.readerSections.isEmpty()) return
        if (cur.readerIsPlaying) {
            stopReaderPlayback()
        } else {
            val startIdx = if (cur.readerIndex >= cur.readerSections.size) 0 else cur.readerIndex
            playReaderFrom(startIdx)
        }
    }

    fun readerNext() {
        val cur = _ui.value
        if (cur.readerSections.isEmpty()) return
        val next = (cur.readerIndex + 1).coerceAtMost(cur.readerSections.lastIndex)
        stopReaderPlayback()
        _ui.update { it.copy(readerIndex = next) }
        playReaderFrom(next)
    }

    fun readerPrev() {
        val cur = _ui.value
        if (cur.readerSections.isEmpty()) return
        val prev = (cur.readerIndex - 1).coerceAtLeast(0)
        stopReaderPlayback()
        _ui.update { it.copy(readerIndex = prev) }
        playReaderFrom(prev)
    }

    fun readerJumpTo(index: Int) {
        val cur = _ui.value
        if (cur.readerSections.isEmpty()) return
        val target = index.coerceIn(0, cur.readerSections.lastIndex)
        stopReaderPlayback()
        _ui.update { it.copy(readerIndex = target) }
        playReaderFrom(target)
    }

    fun setReaderLang(langCode: String) {
        val wasPlaying = _ui.value.readerIsPlaying
        val idx = _ui.value.readerIndex
        stopReaderPlayback()
        _ui.update { it.copy(readerLang = langCode, readerVoiceId = null) }
        if (wasPlaying && _ui.value.readerSections.isNotEmpty()) {
            playReaderFrom(idx)
        }
    }

    fun setReaderVoiceId(voiceId: String?) {
        val wasPlaying = _ui.value.readerIsPlaying
        val idx = _ui.value.readerIndex
        stopReaderPlayback()
        _ui.update { it.copy(readerVoiceId = voiceId) }
        if (wasPlaying && _ui.value.readerSections.isNotEmpty()) {
            playReaderFrom(idx)
        }
    }

    fun defaultReaderWavFilename(): String {
        val cur = _ui.value
        val rawStem = cur.readerDocName.substringBeforeLast('.').ifBlank { "audiobook" }
            .replace(Regex("[^A-Za-z0-9._\\-]"), "_")
            .trim('.', '_')
            .ifBlank { "audiobook" }
        val tag = cur.readerVoiceId ?: cur.readerLang
        return "${rawStem}_${tag}.wav"
    }

    fun exportReaderWavTo(targetUri: Uri, onDone: (Boolean, String) -> Unit) {
        val cur = _ui.value
        if (cur.readerSections.isEmpty() || cur.isExportingReaderWav) return
        val isSk = AppStringsCatalog.resolve(cur.uiLang).code == "sk"
        stopReaderPlayback()
        readerExportJob?.cancel()
        _ui.update {
            it.copy(
                isExportingReaderWav = true,
                readerExportProgress = 0.02f,
                readerExportLabel = if (isSk) "Pripravujem offline WAV audioknihu..." else "Preparing offline WAV audiobook...",
                readerError = null,
            )
        }
        readerExportJob = viewModelScope.launch {
            val tmpFile = File(getApplication<Application>().cacheDir, "reader_export_${System.currentTimeMillis()}.wav")
            try {
                val sections = cur.readerSections
                val outcome = ttsEngine.exportSectionsToWav(
                    sections = sections,
                    langCode = cur.readerLang,
                    speed = cur.readerSpeed,
                    preferredVoiceByLang = cur.preferredTtsVoices,
                    forcedVoiceId = cur.readerVoiceId,
                    outFile = tmpFile,
                    onProgress = { done, total ->
                        val frac = if (total > 0) done.toFloat() / total.toFloat() else 0f
                        _ui.update {
                            it.copy(
                                readerExportProgress = frac.coerceIn(0.02f, 0.98f),
                                readerExportLabel = if (isSk) {
                                    "Syntetizujem WAV: $done / $total odsekov..."
                                } else {
                                    "Synthesizing WAV: $done / $total paragraphs..."
                                },
                            )
                        }
                    },
                )
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
                        tmpFile.inputStream().use { inp -> inp.copyTo(out) }
                    } ?: error("Could not write WAV file.")
                }
                val mb = tmpFile.length() / (1024.0 * 1024.0)
                val msg = if (isSk) {
                    "Audiokniha uložená (%.1f MB • %s) ✓".format(mb, outcome.engineLabel)
                } else {
                    "Audiobook saved (%.1f MB • %s) ✓".format(mb, outcome.engineLabel)
                }
                _ui.update {
                    it.copy(
                        isExportingReaderWav = false,
                        readerExportProgress = 1f,
                        readerExportLabel = "",
                        readerEngineLabel = outcome.engineLabel,
                    )
                }
                onDone(true, msg)
            } catch (t: Throwable) {
                val cancelled = t is kotlinx.coroutines.CancellationException
                val errMsg = if (cancelled) {
                    if (isSk) "Export WAV zrušený." else "WAV export cancelled."
                } else {
                    t.message ?: (if (isSk) "Chyba pri exporte WAV." else "WAV export failed.")
                }
                _ui.update {
                    it.copy(
                        isExportingReaderWav = false,
                        readerExportProgress = 0f,
                        readerExportLabel = "",
                        readerError = if (cancelled) null else errMsg,
                    )
                }
                onDone(false, errMsg)
            } finally {
                tmpFile.delete()
            }
        }
    }

    fun cancelReaderWavExport() {
        readerExportJob?.cancel()
        readerExportJob = null
        _ui.update { it.copy(isExportingReaderWav = false, readerExportProgress = 0f, readerExportLabel = "") }
    }

    fun setReaderSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.6f, 2.0f)
        val wasPlaying = _ui.value.readerIsPlaying
        val idx = _ui.value.readerIndex
        stopReaderPlayback()
        _ui.update { it.copy(readerSpeed = clamped) }
        if (wasPlaying && _ui.value.readerSections.isNotEmpty()) {
            playReaderFrom(idx)
        }
    }

    fun stopReaderPlayback() {
        readerJob?.cancel()
        readerJob = null
        ttsEngine.stop()
        _ui.update { it.copy(readerIsPlaying = false, isExtractingReaderDoc = false, readerExtractLabel = "") }
    }

    fun closeDocumentReader() {
        cancelReaderWavExport()
        stopReaderPlayback()
        _ui.update {
            it.copy(
                readerDocName = "",
                readerSections = emptyList(),
                readerIndex = 0,
                readerEngineLabel = "",
                readerError = null,
            )
        }
    }

    private fun playReaderFrom(startIndex: Int) {
        val snap = _ui.value
        val sections = snap.readerSections
        if (sections.isEmpty()) return
        val clampedStart = startIndex.coerceIn(0, sections.lastIndex)
        ttsJob?.cancel()
        readerJob?.cancel()
        ttsEngine.stop()
        _ui.update {
            it.copy(
                isSpeaking = false,
                speakingTag = null,
                readerIsPlaying = true,
                readerIndex = clampedStart,
                readerError = null,
            )
        }
        readerJob = viewModelScope.launch {
            var prefetched: Deferred<app.offlinetranslator.engine.SynthesizedAudio?>? = null
            try {
                for (idx in clampedStart until sections.size) {
                    val cur = _ui.value
                    _ui.update { it.copy(readerIndex = idx) }
                    val currentAudio = if (prefetched != null) {
                        val ready = prefetched.await()
                        prefetched = null
                        ready
                    } else {
                        ttsEngine.synthesizePcm(
                            text = sections[idx],
                            langCode = cur.readerLang,
                            speed = cur.readerSpeed,
                            preferredVoiceByLang = cur.preferredTtsVoices,
                            forcedVoiceId = cur.readerVoiceId,
                        )
                    }

                    if (currentAudio != null) {
                        _ui.update { it.copy(readerEngineLabel = currentAudio.engineLabel) }
                        // Lookahead pre-synthesis: generate next paragraph in parallel while current plays!
                        if (idx + 1 < sections.size) {
                            val nextText = sections[idx + 1]
                            val nextLang = cur.readerLang
                            val nextSpeed = cur.readerSpeed
                            val nextPrefs = cur.preferredTtsVoices
                            val nextVoice = cur.readerVoiceId
                            prefetched = async(Dispatchers.IO) {
                                ttsEngine.synthesizePcm(
                                    text = nextText,
                                    langCode = nextLang,
                                    speed = nextSpeed,
                                    preferredVoiceByLang = nextPrefs,
                                    forcedVoiceId = nextVoice,
                                )
                            }
                        }
                        ttsEngine.playPreSynthesized(currentAudio)
                    } else {
                        // System offline TTS fallback (when no Sherpa-ONNX pack is installed for this language)
                        val outcome = ttsEngine.speak(
                            text = sections[idx],
                            langCode = cur.readerLang,
                            speed = cur.readerSpeed,
                            preferredVoiceByLang = cur.preferredTtsVoices,
                            forcedVoiceId = cur.readerVoiceId,
                            onEngineResolved = { info ->
                                _ui.update { it.copy(readerEngineLabel = info.engineLabel) }
                            },
                        )
                        _ui.update { it.copy(readerEngineLabel = outcome.engineLabel) }
                    }
                }
                _ui.update { it.copy(readerIsPlaying = false) }
            } catch (t: Throwable) {
                prefetched?.cancel()
                val cancelled = t is kotlinx.coroutines.CancellationException
                _ui.update {
                    it.copy(
                        readerIsPlaying = false,
                        readerError = if (cancelled) null else (t.message ?: "TTS playback failed."),
                    )
                }
            } finally {
                prefetched?.cancel()
            }
        }
    }

    private suspend fun translateSingleUnit(
        unitText: String,
        srcCode: String,
        tgtCode: String,
        tone: app.offlinetranslator.engine.ToneProfile,
        contextNote: String,
        preserveCode: Boolean,
        prevSrc: String,
        prevTgt: String,
    ): String {
        val cur = _ui.value
        val srcLang = LanguageCatalog.find(srcCode)
        val tgtLang = LanguageCatalog.find(tgtCode)
        val glossary = PromptBuilder.relevantGlossary(unitText, db.activeGlossaryMap(srcCode, tgtCode))
        val protected = if (preserveCode) PromptBuilder.protectInline(unitText) else null
        val promptText = protected?.masked ?: unitText

        val event = when (cur.engineMode) {
            EngineMode.ON_DEVICE_GGUF -> {
                val req = PromptRequest(
                    text = promptText,
                    sourceLang = srcLang,
                    targetLang = tgtLang,
                    tone = tone,
                    contextNote = contextNote,
                    glossary = glossary,
                    previousSource = prevSrc,
                    previousTranslation = prevTgt,
                    hasPlaceholders = protected != null && protected.tokens.isNotEmpty(),
                )
                engine.streamOnDevice(req).last()
            }
            EngineMode.PRIVATE_LAN_PC -> {
                engine.streamPrivateLanPc(
                    serverBaseUrl = cur.lanServerUrl,
                    sourceText = unitText,
                    sourceLang = srcCode,
                    targetLang = tgtCode,
                    toneId = tone.id,
                    contextNote = contextNote,
                    glossary = glossary,
                    preserveCode = preserveCode,
                    modelName = cur.lanModelName.ifBlank { null },
                ).last()
            }
        }

        return when (event) {
            is StreamEvent.Done -> {
                if (protected != null && protected.tokens.isNotEmpty()) {
                    PromptBuilder.restoreInline(event.fullText, protected.tokens)
                } else {
                    event.fullText
                }
            }
            is StreamEvent.Error -> error(event.message)
            else -> unitText
        }
    }

    // ---- Models & Engine Mode ----

    fun setEngineMode(mode: EngineMode) {
        prefs.edit().putString("engine_mode", mode.name).apply()
        _ui.update { it.copy(engineMode = mode, errorMessage = null) }
        if (mode == EngineMode.ON_DEVICE_GGUF) {
            ensureModelReadyInBackground()
        }
    }

    fun updateLanSettings(url: String, modelName: String) {
        prefs.edit().putString("lan_url", url.trim()).putString("lan_model", modelName.trim()).apply()
        _ui.update { it.copy(lanServerUrl = url.trim(), lanModelName = modelName.trim()) }
    }

    fun refreshInstalledModels() {
        val list = modelManager.listInstalledModels()
        val loraFile = modelManager.getInstalledVulgarLoraFile()
        val loraLabel = if (loraFile != null) {
            "%.1f MB".format(loraFile.length() / (1024.0 * 1024.0))
        } else {
            ""
        }
        _ui.update {
            it.copy(
                installedModels = list,
                vulgarLoraInstalled = loraFile != null,
                vulgarLoraSizeLabel = loraLabel,
            )
        }
    }

    fun switchToModel(file: LocalGgufFile) {
        viewModelScope.launch {
            ensureModelLoaded(targetFile = file, isExplicitSwitch = true)
        }
    }

    fun downloadRecommendedModel(spec: RecommendedGguf, isAuto: Boolean = false) {
        if (DownloadBus.state.value.active) return
        if (!isAuto) {
            prefs.edit().putBoolean("auto_download_dismissed", false).apply()
        }
        ModelDownloadService.start(getApplication(), spec.id, isAuto)
    }

    fun cancelDownload() {
        prefs.edit().putBoolean("auto_download_dismissed", true).apply()
        downloadJob?.cancel()
        ModelDownloadService.cancel(getApplication())
        _ui.update { it.copy(downloadingModelId = null, isAutoDownload = false, downloadLabel = "") }
    }

    fun importLocalGguf(uri: Uri) {
        val isSk = AppStringsCatalog.resolve(_ui.value.uiLang).code == "sk"
        viewModelScope.launch {
            _ui.update {
                it.copy(
                    downloadingModelId = "import",
                    downloadLabel = if (isSk) "Kopírujem lokálny .gguf súbor..." else "Copying local .gguf file...",
                )
            }
            try {
                val dest = modelManager.importLocalGguf(uri) { bytes ->
                    val mb = bytes / (1024 * 1024)
                    _ui.update {
                        it.copy(downloadLabel = if (isSk) "Kopírujem GGUF: $mb MB" else "Copying GGUF: $mb MB")
                    }
                }
                refreshInstalledModels()
                _ui.update { it.copy(downloadingModelId = null, downloadLabel = "") }
                _ui.value.installedModels.firstOrNull { it.path == dest.absolutePath }?.let { switchToModel(it) }
            } catch (t: Throwable) {
                _ui.update { it.copy(downloadingModelId = null, downloadLabel = "", errorMessage = t.message) }
            }
        }
    }

    fun deleteInstalledModel(file: LocalGgufFile) {
        if (prefs.getString("user_explicit_model_path", null) == file.path) {
            prefs.edit().remove("user_explicit_model_path").apply()
        }
        if (_ui.value.activeModelPath == file.path) {
            engine.unloadModel()
            _ui.update { it.copy(activeModelPath = null) }
        }
        modelManager.deleteModel(file.path)
        refreshInstalledModels()
        if (_ui.value.installedModels.isNotEmpty()) {
            ensureModelReadyInBackground()
        }
    }

    // ---- Offline Neural Text-to-Speech (Sherpa-ONNX Kokoro / Piper / MMS + System Offline Fallback) ----

    fun refreshInstalledVoices() {
        _ui.update {
            it.copy(
                installedVoiceIds = ttsEngine.listInstalledVoiceIds(),
                localVoicePacks = ttsEngine.listLocalVoicePacks(),
            )
        }
    }

    fun speakText(text: String, langCode: String, tag: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return

        // Toggle off if tapping the currently playing button
        if (_ui.value.isSpeaking && _ui.value.speakingTag == tag) {
            stopSpeaking()
            return
        }

        stopSpeaking()
        val effLang = if (langCode == "auto") {
            _ui.value.detectedLang ?: LanguageDetector.detect(cleaned).code
        } else {
            LanguageCatalog.ttsLangCode(langCode)
        }

        _ui.update {
            it.copy(
                isSpeaking = true,
                speakingTag = tag,
                speakingEngineLabel = "...",
                errorMessage = null,
            )
        }

        ttsJob = viewModelScope.launch {
            try {
                val outcome = ttsEngine.speak(
                    text = cleaned,
                    langCode = effLang,
                    speed = 1.0f,
                    preferredVoiceByLang = _ui.value.preferredTtsVoices,
                    onEngineResolved = { info ->
                        _ui.update { cur ->
                            cur.copy(
                                speakingEngineLabel = info.engineLabel,
                                statusLine = "🔊 ${info.engineLabel} (${effLang.uppercase()})",
                            )
                        }
                    },
                )
                _ui.update { cur ->
                    if (cur.speakingTag == tag) {
                        cur.copy(
                            isSpeaking = false,
                            speakingTag = null,
                            speakingEngineLabel = outcome.engineLabel,
                        )
                    } else cur
                }
            } catch (t: Throwable) {
                val cancelled = t is kotlinx.coroutines.CancellationException
                if (!cancelled) {
                    val recommended = app.offlinetranslator.engine.TtsVoiceCatalog.recommendedForLanguage(effLang)
                    val alreadyHasRecommended = recommended != null && recommended.id in _ui.value.installedVoiceIds
                    if (recommended != null && !alreadyHasRecommended && _ui.value.downloadingVoiceId == null) {
                        _ui.update { cur ->
                            cur.copy(
                                isSpeaking = false,
                                speakingTag = null,
                                errorMessage = null,
                                pendingVoicePrompt = PendingVoiceDownloadPrompt(
                                    pack = recommended,
                                    langCode = effLang,
                                    textToSpeak = cleaned,
                                    speakTag = tag,
                                ),
                            )
                        }
                        return@launch
                    }
                }
                _ui.update { cur ->
                    cur.copy(
                        isSpeaking = false,
                        speakingTag = null,
                        errorMessage = if (cancelled) cur.errorMessage else (t.message ?: "TTS synthesis error."),
                    )
                }
            }
        }
    }

    fun dismissVoicePrompt() {
        _ui.update { it.copy(pendingVoicePrompt = null) }
    }

    fun confirmDownloadPendingVoice() {
        val prompt = _ui.value.pendingVoicePrompt ?: return
        _ui.update { it.copy(pendingVoicePrompt = null) }
        downloadVoicePack(
            pack = prompt.pack,
            autoSpeakText = prompt.textToSpeak,
            autoSpeakLang = prompt.langCode,
            autoSpeakTag = prompt.speakTag,
        )
    }

    fun stopSpeaking() {
        ttsJob?.cancel()
        ttsJob = null
        readerJob?.cancel()
        readerJob = null
        ttsEngine.stop()
        _ui.update { it.copy(isSpeaking = false, speakingTag = null, readerIsPlaying = false) }
    }

    fun downloadVoicePack(
        pack: TtsVoicePack,
        autoSpeakText: String? = null,
        autoSpeakLang: String? = null,
        autoSpeakTag: String? = null,
    ) {
        if (_ui.value.downloadingVoiceId != null) return
        voiceDownloadJob?.cancel()
        _ui.update {
            it.copy(
                downloadingVoiceId = pack.id,
                voiceDownloadProgress = 0.02f,
                voiceDownloadLabel = "Downloading ${pack.title}...",
                errorMessage = null,
            )
        }
        voiceDownloadJob = viewModelScope.launch {
            try {
                ttsEngine.downloadVoice(pack) { progress, label ->
                    _ui.update {
                        it.copy(
                            voiceDownloadProgress = progress,
                            voiceDownloadLabel = label,
                        )
                    }
                }
                refreshInstalledVoices()
                _ui.update {
                    it.copy(
                        downloadingVoiceId = null,
                        voiceDownloadProgress = 1f,
                        voiceDownloadLabel = "",
                        statusLine = "🔊 ${pack.title} (100% offline)",
                    )
                }
                if (!autoSpeakText.isNullOrBlank() && !autoSpeakLang.isNullOrBlank()) {
                    speakText(autoSpeakText, autoSpeakLang, autoSpeakTag ?: "target")
                }
            } catch (t: Throwable) {
                val cancelled = t is kotlinx.coroutines.CancellationException
                _ui.update {
                    it.copy(
                        downloadingVoiceId = null,
                        voiceDownloadProgress = 0f,
                        voiceDownloadLabel = "",
                        errorMessage = if (cancelled) null else (t.message ?: "Voice download failed."),
                    )
                }
            }
        }
    }

    fun importLocalVoiceFolder(treeUri: Uri, customTitle: String?, preferredLangCode: String?) {
        if (_ui.value.isImportingLocalVoice) return
        _ui.update {
            it.copy(
                isImportingLocalVoice = true,
                localVoiceImportLabel = "Importing local Sherpa-ONNX voice folder...",
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            try {
                val pack = ttsEngine.importLocalVoiceFromTreeUri(
                    treeUri = treeUri,
                    customTitle = customTitle,
                    preferredLangCode = preferredLangCode,
                    onProgress = { label ->
                        _ui.update { it.copy(localVoiceImportLabel = label) }
                    },
                )
                refreshInstalledVoices()
                selectPreferredTtsVoice(pack)
                _ui.update {
                    it.copy(
                        isImportingLocalVoice = false,
                        localVoiceImportLabel = "",
                        statusLine = "🔊 Imported local voice: ${pack.title} (${pack.engineBadge})",
                    )
                }
            } catch (t: Throwable) {
                val cancelled = t is kotlinx.coroutines.CancellationException
                _ui.update {
                    it.copy(
                        isImportingLocalVoice = false,
                        localVoiceImportLabel = "",
                        errorMessage = if (cancelled) null else (t.message ?: "Local voice import failed."),
                    )
                }
            }
        }
    }

    fun importLocalVoiceFiles(uris: List<Uri>, customTitle: String?, preferredLangCode: String?) {
        if (uris.isEmpty() || _ui.value.isImportingLocalVoice) return
        _ui.update {
            it.copy(
                isImportingLocalVoice = true,
                localVoiceImportLabel = "Importing local Sherpa-ONNX voice files...",
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            try {
                val pack = ttsEngine.importLocalVoiceFromFileUris(
                    uris = uris,
                    customTitle = customTitle,
                    preferredLangCode = preferredLangCode,
                    onProgress = { label ->
                        _ui.update { it.copy(localVoiceImportLabel = label) }
                    },
                )
                refreshInstalledVoices()
                selectPreferredTtsVoice(pack)
                _ui.update {
                    it.copy(
                        isImportingLocalVoice = false,
                        localVoiceImportLabel = "",
                        statusLine = "🔊 Imported local voice: ${pack.title} (${pack.engineBadge})",
                    )
                }
            } catch (t: Throwable) {
                val cancelled = t is kotlinx.coroutines.CancellationException
                _ui.update {
                    it.copy(
                        isImportingLocalVoice = false,
                        localVoiceImportLabel = "",
                        errorMessage = if (cancelled) null else (t.message ?: "Local voice import failed."),
                    )
                }
            }
        }
    }

    fun selectPreferredTtsVoice(pack: TtsVoicePack) {
        val updated = _ui.value.preferredTtsVoices.toMutableMap()
        if (pack.languages.contains("*")) {
            updated["*"] = pack.id
            val curTarget = LanguageCatalog.ttsLangCode(_ui.value.targetLang)
            if (curTarget.isNotBlank()) updated[curTarget] = pack.id
        } else {
            pack.languages.forEach { lang -> updated[lang] = pack.id }
        }
        savePreferredTtsVoices(updated)
        _ui.update {
            it.copy(
                preferredTtsVoices = updated,
                statusLine = "🔊 ${pack.title}",
            )
        }
    }

    fun cancelVoiceDownload() {
        firstRunVoiceJob?.cancel()
        firstRunVoiceJob = null
        voiceDownloadJob?.cancel()
        voiceDownloadJob = null
        prefs.edit().putBoolean("first_run_voice_bootstrap_done", true).apply()
        _ui.update { it.copy(downloadingVoiceId = null, voiceDownloadProgress = 0f, voiceDownloadLabel = "") }
    }

    fun deleteVoicePack(voiceId: String) {
        ttsEngine.deleteVoice(voiceId)
        val cleanedPrefs = _ui.value.preferredTtsVoices.filterValues { it != voiceId }
        val clearedReaderVoice = if (_ui.value.readerVoiceId == voiceId) null else _ui.value.readerVoiceId
        if (cleanedPrefs.size != _ui.value.preferredTtsVoices.size) {
            savePreferredTtsVoices(cleanedPrefs)
        }
        _ui.update {
            it.copy(
                preferredTtsVoices = cleanedPrefs,
                readerVoiceId = clearedReaderVoice,
            )
        }
        refreshInstalledVoices()
    }

    private fun savePreferredTtsVoices(map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("tts_preferred_voices", obj.toString()).apply()
    }

    private fun loadPreferredTtsVoices(sp: android.content.SharedPreferences): Map<String, String> {
        val raw = sp.getString("tts_preferred_voices", null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val out = mutableMapOf<String, String>()
            val it = obj.keys()
            while (it.hasNext()) {
                val k = it.next()
                val v = obj.optString(k, "")
                if (v.isNotBlank()) out[k] = v
            }
            out
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    // ---- Offline Neural Speech Recognition (ASR) & Live Translation ----

    fun refreshInstalledSttModels() {
        val ids = sttEngine.listInstalledModelIds()
        val lidOk = sttEngine.isTinyLidInstalled()
        _ui.update { it.copy(installedSttIds = ids, tinyLidInstalled = lidOk) }
        refreshTinyAsrReadiness()
    }

    fun refreshTinyAsrReadiness() {
        val cur = _ui.value
        val activePack = SttModelCatalog.pickInstalled(cur.installedSttIds, cur.preferredSttModelId, cur.sourceLang)
        val readiness = if (activePack != null && activePack.type == SttModelType.TINY_ASR) {
            sttEngine.evaluateTinyAsrReadiness(
                activePack = activePack,
                allowedLanguages = cur.spokenLanguages,
                hint = if (cur.sourceLang != "auto") cur.sourceLang else null,
                uiLangCode = AppStringsCatalog.resolve(cur.uiLang).code,
            )
        } else {
            null
        }
        _ui.update { it.copy(tinyAsrReadiness = readiness, tinyLidInstalled = sttEngine.isTinyLidInstalled()) }
    }

    private fun saveSpokenLanguages(langs: List<String>) {
        prefs.edit().putString("stt_spoken_languages", langs.joinToString(",")).apply()
    }

    private fun loadSpokenLanguages(
        sp: android.content.SharedPreferences,
        previousSingleChoice: String?,
        deviceLocaleLang: String,
    ): List<String> {
        val raw = sp.getString("stt_spoken_languages", null)
        if (!raw.isNullOrBlank()) {
            val parsed = raw.split(',')
                .map { TinyAsrRoutePlanner.normalizeLangCode(it) }
                .filter { it.isNotEmpty() && it != "auto" }
                .distinct()
                .take(TinyAsrRoutePlanner.MAX_SPOKEN_LANGUAGES)
            if (parsed.size >= TinyAsrRoutePlanner.MIN_SPOKEN_LANGUAGES) {
                return parsed
            }
        }
        return TinyAsrRoutePlanner.defaultSpokenLanguages(previousSingleChoice, deviceLocaleLang)
    }

    /**
     * Add or remove a language from the ordered "Languages I speak" list (2–8 languages).
     * Prompts a one-time `tinylid.bin.gz` (~3.9 MB) download whenever 2+ languages are selected and no detector is installed.
     */
    fun toggleSpokenLanguage(code: String) {
        val norm = TinyAsrRoutePlanner.normalizeLangCode(code)
        if (norm.isEmpty() || norm == "auto") return
        val curList = _ui.value.spokenLanguages
        val updated = if (norm in curList) {
            if (curList.size <= TinyAsrRoutePlanner.MIN_SPOKEN_LANGUAGES) return
            curList.filterNot { it == norm }
        } else {
            if (curList.size >= TinyAsrRoutePlanner.MAX_SPOKEN_LANGUAGES) return
            curList + norm
        }
        saveSpokenLanguages(updated)
        _ui.update { it.copy(spokenLanguages = updated) }
        refreshTinyAsrReadiness()
        maybePromptTinyLidDownload(autoAction = null)
    }

    /** Promote a language in "Languages I speak" to index 0 (primary short-clip fallback). */
    fun makePrimarySpokenLanguage(code: String) {
        val norm = TinyAsrRoutePlanner.normalizeLangCode(code)
        val curList = _ui.value.spokenLanguages
        if (norm !in curList || curList.firstOrNull() == norm) return
        val updated = listOf(norm) + curList.filterNot { it == norm }
        saveSpokenLanguages(updated)
        _ui.update { it.copy(spokenLanguages = updated) }
        refreshTinyAsrReadiness()
    }

    private fun maybePromptTinyLidDownload(autoAction: String?) {
        val cur = _ui.value
        val hasTinyAsr = cur.installedSttIds.any { SttModelCatalog.findById(it)?.type == SttModelType.TINY_ASR }
        if (cur.spokenLanguages.size >= 2 && hasTinyAsr && !sttEngine.isTinyLidInstalled() && !cur.downloadingTinyLid && !cur.networkLockdown) {
            val covered = cur.tinyAsrReadiness?.coveredLanguages?.takeIf { it.isNotEmpty() } ?: cur.spokenLanguages
            _ui.update {
                it.copy(
                    pendingTinyLidPrompt = PendingTinyLidDownloadPrompt(
                        coveredLanguages = covered,
                        autoAction = autoAction,
                    )
                )
            }
        }
    }

    fun dismissTinyLidPrompt() {
        _ui.update { it.copy(pendingTinyLidPrompt = null) }
    }

    fun confirmDownloadTinyLid() {
        val action = _ui.value.pendingTinyLidPrompt?.autoAction
        _ui.update { it.copy(pendingTinyLidPrompt = null) }
        downloadTinyLid(autoAction = action)
    }

    fun downloadTinyLid(autoAction: String? = null) {
        if (_ui.value.downloadingTinyLid) return
        tinyLidDownloadJob?.cancel()
        _ui.update {
            it.copy(
                downloadingTinyLid = true,
                tinyLidProgress = 0.05f,
                tinyLidLabel = "Downloading TinyLID (3.9 MB)...",
                errorMessage = null,
            )
        }
        tinyLidDownloadJob = viewModelScope.launch {
            try {
                sttEngine.downloadTinyLid { progress, label ->
                    _ui.update { it.copy(tinyLidProgress = progress, tinyLidLabel = label) }
                }
                refreshInstalledSttModels()
                val display = _ui.value.tinyAsrReadiness?.statusDisplay ?: "TinyLID (3.9 MB)"
                _ui.update {
                    it.copy(
                        downloadingTinyLid = false,
                        tinyLidProgress = 1f,
                        tinyLidLabel = "",
                        statusLine = "🎤 $display",
                    )
                }
                when (autoAction) {
                    "live" -> startLiveTranslation()
                    "dictate" -> startDictate()
                    "bt_ptt" -> startBtPushToTalk()
                }
            } catch (t: Throwable) {
                val cancelled = t is kotlinx.coroutines.CancellationException
                _ui.update {
                    it.copy(
                        downloadingTinyLid = false,
                        tinyLidProgress = 0f,
                        tinyLidLabel = "",
                        errorMessage = if (cancelled) null else (t.message ?: "TinyLID download failed."),
                    )
                }
            }
        }
    }

    fun selectPreferredSttModel(modelId: String) {
        prefs.edit().putString("stt_preferred_model", modelId).apply()
        val pack = SttModelCatalog.findById(modelId)
        _ui.update {
            it.copy(
                preferredSttModelId = modelId,
                statusLine = if (pack != null) "🎤 ${pack.engineBadge}" else it.statusLine,
            )
        }
        refreshTinyAsrReadiness()
        _ui.value.tinyAsrReadiness?.let { r ->
            _ui.update { it.copy(statusLine = "🎤 ${r.statusDisplay}") }
        }
    }

    fun toggleLiveAutoSpeak() {
        val next = !_ui.value.liveAutoSpeak
        prefs.edit().putBoolean("live_auto_speak", next).apply()
        _ui.update { it.copy(liveAutoSpeak = next) }
    }

    fun toggleLiveTwoWay() {
        val next = !_ui.value.liveTwoWay
        prefs.edit().putBoolean("live_two_way", next).apply()
        _ui.update { it.copy(liveTwoWay = next) }
    }

    fun clearLiveTurns() {
        _ui.update { it.copy(liveTurns = emptyList()) }
    }

    fun dismissSttPrompt() {
        _ui.update { it.copy(pendingSttPrompt = null) }
    }

    fun confirmDownloadPendingStt(pack: SttModelPack) {
        val prompt = _ui.value.pendingSttPrompt
        _ui.update { it.copy(pendingSttPrompt = null) }
        downloadSttModel(
            pack = pack,
            autoStartDictate = prompt != null && !prompt.forLiveMode,
            autoStartLive = prompt != null && prompt.forLiveMode,
        )
    }

    fun downloadSttModel(
        pack: SttModelPack,
        autoStartDictate: Boolean = false,
        autoStartLive: Boolean = false,
    ) {
        if (_ui.value.downloadingSttId != null) return
        sttDownloadJob?.cancel()
        _ui.update {
            it.copy(
                downloadingSttId = pack.id,
                sttDownloadProgress = 0.01f,
                sttDownloadLabel = "Downloading ${pack.engineBadge} (${pack.sizeLabel})...",
                errorMessage = null,
            )
        }
        sttDownloadJob = viewModelScope.launch {
            try {
                sttEngine.downloadModel(pack) { progress, label ->
                    _ui.update {
                        it.copy(
                            sttDownloadProgress = progress,
                            sttDownloadLabel = label,
                        )
                    }
                }
                refreshInstalledSttModels()
                selectPreferredSttModel(pack.id)
                _ui.update {
                    it.copy(
                        downloadingSttId = null,
                        sttDownloadProgress = 1f,
                        sttDownloadLabel = "",
                        statusLine = "🎤 ${it.tinyAsrReadiness?.statusDisplay ?: pack.engineBadge} (100% offline)",
                    )
                }
                if (pack.type == SttModelType.TINY_ASR && _ui.value.tinyAsrReadiness?.requiresLid == true && !sttEngine.isTinyLidInstalled()) {
                    maybePromptTinyLidDownload(
                        autoAction = when {
                            autoStartLive -> "live"
                            autoStartDictate -> "dictate"
                            else -> null
                        }
                    )
                    return@launch
                }
                if (autoStartLive) {
                    startLiveTranslation()
                } else if (autoStartDictate) {
                    startDictate()
                }
            } catch (t: Throwable) {
                val cancelled = t is kotlinx.coroutines.CancellationException
                _ui.update {
                    it.copy(
                        downloadingSttId = null,
                        sttDownloadProgress = 0f,
                        sttDownloadLabel = "",
                        errorMessage = if (cancelled) null else (t.message ?: "ASR download failed."),
                    )
                }
            }
        }
    }

    fun cancelSttDownload() {
        firstRunVoiceJob?.cancel()
        firstRunVoiceJob = null
        sttDownloadJob?.cancel()
        sttDownloadJob = null
        prefs.edit().putBoolean("first_run_voice_bootstrap_done", true).apply()
        _ui.update { it.copy(downloadingSttId = null, sttDownloadProgress = 0f, sttDownloadLabel = "") }
    }

    fun deleteSttModel(modelId: String) {
        stopVoiceCapture()
        sttEngine.deleteModel(modelId)
        if (_ui.value.preferredSttModelId == modelId) {
            prefs.edit().remove("stt_preferred_model").apply()
            _ui.update { it.copy(preferredSttModelId = null) }
        }
        refreshInstalledSttModels()
    }

    fun startDictate() {
        if (_ui.value.isDictating) {
            stopDictate()
            return
        }
        if (_ui.value.isLiveTranslating) {
            stopLiveTranslation()
        }
        val cur = _ui.value
        val pack = SttModelCatalog.pickInstalled(cur.installedSttIds, cur.preferredSttModelId, cur.sourceLang)
        if (pack == null) {
            val rec = SttModelCatalog.recommendedForLanguage(cur.sourceLang)
            _ui.update { it.copy(pendingSttPrompt = PendingSttDownloadPrompt(rec, forLiveMode = false)) }
            return
        }
        val useMultiLangAllowed = if (pack.type == SttModelType.TINY_ASR && cur.sourceLang == "auto") cur.spokenLanguages else emptyList()
        if (pack.type == SttModelType.TINY_ASR && useMultiLangAllowed.size >= 2) {
            val r = sttEngine.evaluateTinyAsrReadiness(pack, useMultiLangAllowed, null, AppStringsCatalog.resolve(cur.uiLang).code)
            if (r.requiresLid && !r.lidInstalled) {
                _ui.update {
                    it.copy(
                        pendingTinyLidPrompt = PendingTinyLidDownloadPrompt(r.coveredLanguages, autoAction = "dictate")
                    )
                }
                return
            }
        }

        stopSpeaking()
        val uiStrings = AppStringsCatalog.resolve(cur.uiLang)
        _ui.update {
            it.copy(
                isDictating = true,
                liveMicLevel = 0f,
                liveSpeechDetected = false,
                statusLine = "🎤 ${uiStrings.liveListening}",
                errorMessage = null,
            )
        }
        sttJob?.cancel()
        sttJob = viewModelScope.launch {
            try {
                val res = sttEngine.recordAndTranscribeOnce(
                    pack = pack,
                    langHint = cur.sourceLang,
                    allowedLanguages = useMultiLangAllowed,
                    onLevel = { lvl, speech ->
                        _ui.update {
                            it.copy(
                                liveMicLevel = lvl,
                                liveSpeechDetected = speech,
                                statusLine = if (speech) "🎤 ${uiStrings.liveSpeechDetected}" else "🎤 ${uiStrings.liveListening}",
                            )
                        }
                    },
                )
                _ui.update {
                    it.copy(
                        isDictating = false,
                        liveMicLevel = 0f,
                        liveSpeechDetected = false,
                    )
                }
                if (res.text.isNotBlank()) {
                    onSourceTextChange(res.text)
                    _ui.update { it.copy(statusLine = "🎤 ${res.engineBadge} (${res.durationMs} ms)") }
                    translate()
                } else {
                    _ui.update { it.copy(statusLine = uiStrings.readyOffline) }
                }
            } catch (t: Throwable) {
                val cancelled = t is kotlinx.coroutines.CancellationException
                if (t is TinyLidUnavailableException && t.missingFile) {
                    maybePromptTinyLidDownload(autoAction = "dictate")
                }
                _ui.update {
                    it.copy(
                        isDictating = false,
                        liveMicLevel = 0f,
                        liveSpeechDetected = false,
                        errorMessage = if (cancelled) it.errorMessage else (t.message ?: "Voice recognition failed."),
                    )
                }
            }
        }
    }

    fun stopDictate() {
        sttEngine.stopRecording()
    }

    fun toggleLiveTranslation() {
        if (_ui.value.isLiveTranslating) {
            stopLiveTranslation()
        } else {
            startLiveTranslation()
        }
    }

    fun startLiveTranslation() {
        if (_ui.value.isLiveTranslating) return
        if (_ui.value.isDictating) stopVoiceCapture()

        val cur = _ui.value
        val pack = SttModelCatalog.pickInstalled(cur.installedSttIds, cur.preferredSttModelId, cur.sourceLang)
        if (pack == null) {
            val rec = SttModelCatalog.recommendedForLanguage(cur.sourceLang)
            _ui.update { it.copy(pendingSttPrompt = PendingSttDownloadPrompt(rec, forLiveMode = true)) }
            return
        }
        if (pack.type == SttModelType.TINY_ASR && (cur.liveTwoWay || cur.sourceLang == "auto")) {
            val r = sttEngine.evaluateTinyAsrReadiness(pack, cur.spokenLanguages, null, AppStringsCatalog.resolve(cur.uiLang).code)
            if (r.requiresLid && !r.lidInstalled) {
                _ui.update {
                    it.copy(
                        pendingTinyLidPrompt = PendingTinyLidDownloadPrompt(r.coveredLanguages, autoAction = "live")
                    )
                }
                return
            }
        }

        val uiStrings = AppStringsCatalog.resolve(cur.uiLang)
        _ui.update {
            it.copy(
                isLiveTranslating = true,
                liveMicLevel = 0f,
                liveSpeechDetected = false,
                liveStatusText = uiStrings.liveListening,
                errorMessage = null,
            )
        }

        sttJob?.cancel()
        sttJob = viewModelScope.launch {
            try {
                // Ensure translation model is warm in RAM before starting continuous live loop
                if (_ui.value.engineMode == EngineMode.ON_DEVICE_GGUF &&
                    (_ui.value.activeModelPath == null || engine.currentLoadedPath == null)
                ) {
                    val loaded = ensureModelLoaded(targetFile = null, isExplicitSwitch = false)
                    if (!loaded) {
                        _ui.update {
                            it.copy(
                                isLiveTranslating = false,
                                errorMessage = it.errorMessage ?: uiStrings.docNeedModel,
                            )
                        }
                        return@launch
                    }
                }

                sttEngine.runLiveSession(
                    pack = pack,
                    langHintProvider = {
                        val s = _ui.value
                        // In 2-way auto mode, leave hint empty so TinyLID/Parakeet/Whisper detects strictly among allowed languages
                        if (s.liveTwoWay) "auto" else s.sourceLang
                    },
                    allowedLanguagesProvider = {
                        val s = _ui.value
                        if (s.liveTwoWay || s.sourceLang == "auto") s.spokenLanguages else emptyList()
                    },
                    isMutedForTts = { _ui.value.isSpeaking },
                    onLevel = { lvl, speech ->
                        _ui.update { st ->
                            if (!st.isLiveTranslating) st else st.copy(
                                liveMicLevel = lvl,
                                liveSpeechDetected = speech,
                                liveStatusText = when {
                                    st.isSpeaking -> "🔊 ${st.speakingEngineLabel}"
                                    st.isTranslating -> uiStrings.liveTranscribing
                                    speech -> uiStrings.liveSpeechDetected
                                    else -> uiStrings.liveListening
                                },
                            )
                        }
                    },
                    onUtterance = { asrRes ->
                        handleLiveUtterance(asrRes)
                    },
                )
            } catch (t: Throwable) {
                val cancelled = t is kotlinx.coroutines.CancellationException
                if (t is TinyLidUnavailableException && t.missingFile) {
                    maybePromptTinyLidDownload(autoAction = "live")
                }
                _ui.update {
                    it.copy(
                        isLiveTranslating = false,
                        liveMicLevel = 0f,
                        liveSpeechDetected = false,
                        liveStatusText = "",
                        errorMessage = if (cancelled) it.errorMessage else (t.message ?: "Live Translation error."),
                    )
                }
            }
        }
    }

    private suspend fun handleLiveUtterance(asrRes: app.offlinetranslator.engine.SttResult) {
        val spoken = asrRes.text.trim()
        if (spoken.isBlank()) return
        translateJob?.cancel()
        val cur = _ui.value
        val uiStrings = AppStringsCatalog.resolve(cur.uiLang)

        val detCode = asrRes.detectedLang.ifBlank { LanguageDetector.detect(spoken).code }
        val configuredSrc = cur.sourceLang
        val configuredTgt = cur.targetLang

        // Smart 2-way Live Interpreter routing:
        // If user speaks Language B while set to A -> B (and 2-Way is enabled), auto-flip to B -> A for this turn!
        val (srcCode, tgtCode) = when {
            configuredSrc == "auto" -> {
                val baseDet = detCode.substringBefore('-').lowercase()
                val baseTgt = configuredTgt.substringBefore('-').lowercase()
                if (baseDet == baseTgt) {
                    // Speaker spoke target language -> translate to UI language or English
                    val altTgt = if (baseTgt == "en") (if (cur.uiLang == "sk") "sk" else "de") else "en"
                    detCode to altTgt
                } else {
                    detCode to configuredTgt
                }
            }
            cur.liveTwoWay && detCode.substringBefore('-').equals(configuredTgt.substringBefore('-'), ignoreCase = true) -> {
                configuredTgt to configuredSrc
            }
            else -> configuredSrc to configuredTgt
        }

        val srcLang = LanguageCatalog.find(srcCode)
        val tgtLang = LanguageCatalog.find(tgtCode)
        val tone = LanguageCatalog.findTone(cur.toneId)
        val relevantGlossary = PromptBuilder.relevantGlossary(spoken, db.activeGlossaryMap(srcLang.code, tgtLang.code))

        _ui.update {
            it.copy(
                sourceText = spoken,
                translatedText = "",
                isTranslating = true,
                liveStatusText = "${uiStrings.liveTranscribing} (${srcLang.code.uppercase()} → ${tgtLang.code.uppercase()})",
            )
        }

        val t0 = System.currentTimeMillis()
        var finalTranslation = ""
        val req = PromptRequest(
            text = spoken,
            sourceLang = srcLang,
            targetLang = tgtLang,
            tone = tone,
            contextNote = cur.contextNote,
            glossary = relevantGlossary,
            hasPlaceholders = false,
        )
        val flow = when (cur.engineMode) {
            EngineMode.ON_DEVICE_GGUF -> engine.streamOnDevice(req)
            EngineMode.PRIVATE_LAN_PC -> engine.streamPrivateLanPc(
                serverBaseUrl = cur.lanServerUrl,
                sourceText = spoken,
                sourceLang = srcLang.code,
                targetLang = tgtLang.code,
                toneId = tone.id,
                contextNote = cur.contextNote,
                glossary = relevantGlossary,
                preserveCode = cur.preserveCode,
                modelName = cur.lanModelName.ifBlank { null },
            )
        }

        val acc = StringBuilder()
        flow.collect { ev ->
            when (ev) {
                is StreamEvent.Token -> {
                    acc.append(ev.text)
                    val live = PromptBuilder.cleanOutput(acc.toString())
                    _ui.update { it.copy(translatedText = live) }
                }
                is StreamEvent.Done -> {
                    finalTranslation = ev.fullText.trim()
                }
                is StreamEvent.Error -> {
                    _ui.update { it.copy(errorMessage = ev.message) }
                }
            }
        }
        val trMs = (System.currentTimeMillis() - t0).coerceAtLeast(1L)

        if (finalTranslation.isNotBlank()) {
            val turn = LiveTurnItem(
                id = ++liveTurnSeq,
                sourceLang = srcLang.code,
                targetLang = tgtLang.code,
                sourceText = spoken,
                translatedText = finalTranslation,
                asrMs = asrRes.durationMs,
                translateMs = trMs,
            )
            val modelName = _ui.value.installedModels.firstOrNull { it.path == _ui.value.activeModelPath }?.name ?: "live"
            db.addHistory(srcLang.code, tgtLang.code, tone.id, cur.contextNote, modelName, spoken, finalTranslation, trMs)
            refreshHistory()
            _ui.update { st ->
                st.copy(
                    isTranslating = false,
                    translatedText = finalTranslation,
                    lastTranslatedSource = spoken,
                    liveTurns = (listOf(turn) + st.liveTurns).take(20),
                    statusLine = "🎙️ Live • ASR ${asrRes.durationMs}ms + ${trMs}ms",
                )
            }
            if (_ui.value.liveAutoSpeak && _ui.value.isLiveTranslating) {
                try {
                    _ui.update { it.copy(isSpeaking = true, speakingTag = "live_${turn.id}") }
                    ttsEngine.speak(
                        text = finalTranslation,
                        langCode = tgtLang.code,
                        speed = 1.0f,
                        preferredVoiceByLang = _ui.value.preferredTtsVoices,
                        onEngineResolved = { info ->
                            _ui.update { it.copy(speakingEngineLabel = info.engineLabel) }
                        },
                    )
                } catch (_: Throwable) {
                    // Don't interrupt live translation loop if TTS voice isn't installed for that language
                } finally {
                    _ui.update { it.copy(isSpeaking = false, speakingTag = null) }
                }
            }
        } else {
            _ui.update { it.copy(isTranslating = false) }
        }
    }

    fun stopLiveTranslation() {
        stopVoiceCapture()
    }

    fun stopVoiceCapture() {
        sttEngine.stopRecording()
        sttJob?.cancel()
        sttJob = null
        _ui.update {
            it.copy(
                isDictating = false,
                isLiveTranslating = false,
                liveMicLevel = 0f,
                liveSpeechDetected = false,
                liveStatusText = "",
            )
        }
    }

    // ---- 100% Offline Bluetooth Multi-Device Discussion Mode (2–8+ Android phones, BLE L2CAP Mesh) ----

    fun startBtDiscussionRoom(roomCode: String, displayName: String) {
        val cleanCode = roomCode.trim().uppercase().ifBlank { BluetoothDiscussionMesh.generateRoomCode() }
        val cleanName = displayName.trim().ifBlank { android.os.Build.MODEL ?: "Phone" }
        prefs.edit()
            .putString("bt_room_code", cleanCode)
            .putString("bt_display_name", cleanName)
            .apply()
        _ui.update {
            it.copy(
                btSavedRoomCode = cleanCode,
                btUserDisplayName = cleanName,
                errorMessage = null,
            )
        }
        ensureModelReadyInBackground()
        val myLang = _ui.value.targetLang
        btMesh.startRoom(
            roomCode = cleanCode,
            displayName = cleanName,
            languageCode = myLang,
            onMessage = { incoming ->
                btIncomingQueue.trySend(incoming)
            },
        )
    }

    fun stopBtDiscussionRoom() {
        stopBtPushToTalk()
        btMesh.stopRoom()
    }

    fun generateNewBtRoomCode(): String {
        val code = BluetoothDiscussionMesh.generateRoomCode()
        prefs.edit().putString("bt_room_code", code).apply()
        _ui.update { it.copy(btSavedRoomCode = code) }
        return code
    }

    fun toggleBtAutoSpeak() {
        val next = !_ui.value.btAutoSpeak
        prefs.edit().putBoolean("bt_auto_speak", next).apply()
        _ui.update { it.copy(btAutoSpeak = next) }
    }

    fun clearBtMessages() {
        _ui.update { it.copy(btMessages = emptyList()) }
    }

    fun startBtPushToTalk() {
        val cur = _ui.value
        if (!cur.btMeshState.active || cur.btPttRecording || cur.btPttTranscribing) return
        val spokenHint = if (cur.sourceLang != "auto") cur.sourceLang else "auto"
        val btAllowed = if (spokenHint == "auto") cur.spokenLanguages else emptyList()
        val pack = SttModelCatalog.pickInstalled(cur.installedSttIds, cur.preferredSttModelId, if (spokenHint == "auto") LanguageCatalog.ttsLangCode(cur.targetLang) else spokenHint)
        if (pack == null) {
            val rec = SttModelCatalog.recommendedForLanguage(LanguageCatalog.ttsLangCode(cur.targetLang))
            _ui.update { it.copy(pendingSttPrompt = PendingSttDownloadPrompt(rec, forLiveMode = false)) }
            return
        }
        if (pack.type == SttModelType.TINY_ASR && btAllowed.size >= 2) {
            val r = sttEngine.evaluateTinyAsrReadiness(pack, btAllowed, null, AppStringsCatalog.resolve(cur.uiLang).code)
            if (r.requiresLid && !r.lidInstalled) {
                _ui.update {
                    it.copy(pendingTinyLidPrompt = PendingTinyLidDownloadPrompt(r.coveredLanguages, autoAction = "bt_ptt"))
                }
                return
            }
        }
        stopSpeaking()
        if (cur.isDictating || cur.isLiveTranslating) stopVoiceCapture()

        _ui.update { it.copy(btPttRecording = true, btPttTranscribing = false, btPttMicLevel = 0f, errorMessage = null) }
        btPttJob?.cancel()
        btPttJob = viewModelScope.launch {
            try {
                val res = sttEngine.recordPushToTalkAndTranscribe(
                    pack = pack,
                    langHint = spokenHint,
                    allowedLanguages = btAllowed,
                    onLevel = { lvl ->
                        _ui.update { it.copy(btPttMicLevel = lvl) }
                    },
                    onTranscribing = {
                        _ui.update { it.copy(btPttRecording = false, btPttTranscribing = true, btPttMicLevel = 0f) }
                    },
                )
                _ui.update { it.copy(btPttRecording = false, btPttTranscribing = false, btPttMicLevel = 0f) }
                val spoken = res.text.trim()
                if (spoken.isNotEmpty() && _ui.value.btMeshState.active) {
                    val srcCode = res.detectedLang.ifBlank { LanguageDetector.detect(spoken).code }
                    val sent = btMesh.broadcastUtterance(srcCode, spoken)
                    if (sent != null) {
                        val entry = BtDiscussionEntry(
                            id = sent.msgId,
                            senderName = sent.senderName,
                            isSelf = true,
                            sourceLang = srcCode,
                            targetLang = _ui.value.targetLang,
                            originalText = spoken,
                            translatedText = spoken,
                            timestampMs = sent.timestampMs,
                        )
                        _ui.update { it.copy(btMessages = (it.btMessages + entry).takeLast(60)) }
                    }
                }
            } catch (t: Throwable) {
                val cancelled = t is kotlinx.coroutines.CancellationException
                _ui.update {
                    it.copy(
                        btPttRecording = false,
                        btPttTranscribing = false,
                        btPttMicLevel = 0f,
                        errorMessage = if (cancelled) it.errorMessage else (t.message ?: "Bluetooth PTT failed."),
                    )
                }
            }
        }
    }

    fun stopBtPushToTalk() {
        if (_ui.value.btPttRecording) {
            sttEngine.stopRecording()
        }
    }

    fun sendBtTextMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || !_ui.value.btMeshState.active) return
        val cur = _ui.value
        val srcCode = if (cur.sourceLang != "auto") cur.sourceLang else LanguageDetector.detect(text).code
        val sent = btMesh.broadcastUtterance(srcCode, text) ?: return
        val entry = BtDiscussionEntry(
            id = sent.msgId,
            senderName = sent.senderName,
            isSelf = true,
            sourceLang = srcCode,
            targetLang = cur.targetLang,
            originalText = text,
            translatedText = text,
            timestampMs = sent.timestampMs,
        )
        _ui.update { it.copy(btMessages = (it.btMessages + entry).takeLast(60)) }
    }

    private suspend fun processIncomingBtMessage(msg: BtMeshMessage) {
        val cur = _ui.value
        val myTarget = cur.targetLang
        val isVulgarTarget = LanguageCatalog.isVulgarCode(myTarget)
        val sameLang = !isVulgarTarget &&
            msg.sourceLang.substringBefore('-').equals(myTarget.substringBefore('-'), ignoreCase = true)

        val placeholder = BtDiscussionEntry(
            id = msg.msgId,
            senderName = msg.senderName,
            isSelf = false,
            sourceLang = msg.sourceLang,
            targetLang = myTarget,
            originalText = msg.text,
            translatedText = if (sameLang) msg.text else "",
            timestampMs = msg.timestampMs,
            isTranslating = !sameLang,
        )
        _ui.update { it.copy(btMessages = (it.btMessages + placeholder).takeLast(60)) }

        var finalTranslation = msg.text
        if (!sameLang) {
            try {
                if (cur.engineMode == EngineMode.ON_DEVICE_GGUF) {
                    val installedNow = _ui.value.installedModels
                    val loraFile = modelManager.getInstalledVulgarLoraFile()
                    val tg4bFile = installedNow.firstOrNull { LanguageCatalog.isTranslateGemma4bGguf(it.name) }
                    val vulgarFile = installedNow.firstOrNull { it.name == LanguageCatalog.vulgarModelSpec.filename }
                        ?: installedNow.firstOrNull { it.profile == "vulgar_sk_cz" }
                    val desired = when {
                        isVulgarTarget && loraFile != null && tg4bFile != null -> tg4bFile
                        isVulgarTarget && vulgarFile != null -> vulgarFile
                        else -> null
                    }
                    val needsLoraAttach = isVulgarTarget && loraFile != null &&
                        desired != null && LanguageCatalog.isTranslateGemma4bGguf(desired.name) &&
                        engine.currentAttachedLoraPath != loraFile.absolutePath
                    if (engine.currentLoadedPath == null || needsLoraAttach || (desired != null && engine.currentLoadedPath != desired.path)) {
                        ensureModelLoaded(targetFile = desired, isExplicitSwitch = false)
                    }
                }
                val srcLang = LanguageCatalog.find(msg.sourceLang)
                val tgtLang = LanguageCatalog.find(myTarget)
                val tone = LanguageCatalog.findTone(cur.toneId)
                val glossary = PromptBuilder.relevantGlossary(msg.text, db.activeGlossaryMap(srcLang.code, tgtLang.code))
                val req = PromptRequest(
                    text = msg.text,
                    sourceLang = srcLang,
                    targetLang = tgtLang,
                    tone = tone,
                    contextNote = cur.contextNote,
                    glossary = glossary,
                    hasPlaceholders = false,
                    strictUntrustedInput = true,
                )
                val ev = when (cur.engineMode) {
                    EngineMode.ON_DEVICE_GGUF -> engine.streamOnDevice(req).last()
                    EngineMode.PRIVATE_LAN_PC -> engine.streamPrivateLanPc(
                        serverBaseUrl = cur.lanServerUrl,
                        sourceText = msg.text,
                        sourceLang = srcLang.code,
                        targetLang = tgtLang.code,
                        toneId = tone.id,
                        contextNote = cur.contextNote,
                        glossary = glossary,
                        preserveCode = false,
                        modelName = cur.lanModelName.ifBlank { null },
                    ).last()
                }
                if (ev is StreamEvent.Done && ev.fullText.isNotBlank()) {
                    finalTranslation = ev.fullText.trim()
                }
            } catch (_: Throwable) {
                finalTranslation = msg.text
            }
            _ui.update { st ->
                st.copy(
                    btMessages = st.btMessages.map { item ->
                        if (item.id == msg.msgId) {
                            item.copy(translatedText = finalTranslation, isTranslating = false)
                        } else item
                    }
                )
            }
        }

        if (_ui.value.btAutoSpeak && _ui.value.btMeshState.active && finalTranslation.isNotBlank()) {
            try {
                val ttsCode = LanguageCatalog.ttsLangCode(myTarget)
                _ui.update { it.copy(isSpeaking = true, speakingTag = "bt_${msg.msgId}") }
                ttsEngine.speak(
                    text = finalTranslation,
                    langCode = ttsCode,
                    speed = 1.0f,
                    preferredVoiceByLang = _ui.value.preferredTtsVoices,
                )
            } catch (_: Throwable) {
            } finally {
                _ui.update { it.copy(isSpeaking = false, speakingTag = null) }
            }
        }
    }

    // ---- Glossary & History ----

    fun refreshGlossary() {
        _ui.update { it.copy(glossary = db.listGlossary()) }
    }

    fun addGlossary(srcLang: String, tgtLang: String, srcTerm: String, tgtTerm: String) {
        db.upsertGlossary(srcLang, tgtLang, srcTerm, tgtTerm)
        refreshGlossary()
    }

    fun toggleGlossary(id: Long, enabled: Boolean) {
        db.toggleGlossary(id, enabled)
        refreshGlossary()
    }

    fun deleteGlossary(id: Long) {
        db.deleteGlossary(id)
        refreshGlossary()
    }

    fun refreshHistory() {
        val cur = _ui.value
        _ui.update { it.copy(history = db.listHistory(cur.historyQuery, cur.historyFavoritesOnly)) }
    }

    fun setHistoryFilter(query: String, favOnly: Boolean) {
        _ui.update { it.copy(historyQuery = query, historyFavoritesOnly = favOnly) }
        refreshHistory()
    }

    fun toggleHistoryFavorite(id: Long) {
        db.toggleFavorite(id)
        refreshHistory()
    }

    fun deleteHistoryItem(id: Long) {
        db.deleteHistory(id)
        refreshHistory()
    }

    fun clearTranslationMemory(onDone: (String) -> Unit = {}) {
        val count = db.clearTm()
        val isSk = AppStringsCatalog.resolve(_ui.value.uiLang).code == "sk"
        val msg = if (isSk) {
            "Cache prekladov (TM) vyčistená ($count záznamov). História ostala zachovaná."
        } else {
            "Translation cache (TM) cleared ($count entries). History kept."
        }
        _ui.update { it.copy(statusLine = msg) }
        onDone(msg)
    }

    fun clearAllHistory(keepFavorites: Boolean = true, onDone: (String) -> Unit = {}) {
        val count = db.clearHistory(keepFavorites)
        refreshHistory()
        val isSk = AppStringsCatalog.resolve(_ui.value.uiLang).code == "sk"
        val msg = if (isSk) {
            if (keepFavorites) "História vymazaná ($count záznamov, obľúbené ★ zachované)"
            else "Celá história vymazaná ($count záznamov)"
        } else {
            if (keepFavorites) "History cleared ($count items, ★ favorites kept)"
            else "All history cleared ($count items)"
        }
        _ui.update { it.copy(statusLine = msg) }
        onDone(msg)
    }

    fun restoreFromHistory(item: HistoryItem) {
        _ui.update {
            it.copy(
                sourceText = item.sourceText,
                translatedText = item.translatedText,
                sourceLang = item.sourceLang,
                targetLang = item.targetLang,
                toneId = item.tone,
                contextNote = item.contextNote,
                lastHistoryId = item.id,
                lastIsFavorite = item.favorite,
            )
        }
    }

    fun onMemoryPressure() {
        if (!_ui.value.isTranslating && !_ui.value.isTranslatingDoc && _ui.value.activeModelPath != null) {
            engine.unloadModel()
            _ui.update { it.copy(activeModelPath = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        btMesh.stopRoom()
        sttEngine.stopRecording()
        ttsEngine.stop()
        // Shared AppRuntime inferenceEngine stays warm so QuickTranslateActivity reuses it with zero delay.
    }
}
