# Changelog

## v1.5.8 (2026-12-24)

### Added
- **🌐 Full-Page Offline Translation in Browser Extension (Chrome & Firefox)** — suggested by [@Mato-Z](https://github.com/Mato-Z) ([#9](https://github.com/wilderko/perfect-offline-translator/issues/9)):
  - Added **🌐 Translate page** (with **Main content (`main`/`article`)** vs **Entire page (`body`)** scope selector) to the toolbar popup and right-click context menu (`🌐 Translate entire page (100% Offline)`), working with zero new browser permissions (strict `activeTab` + `scripting` on Chrome Web Store).
  - Translates visible DOM text nodes sequentially in small batches so local models aren't overloaded, skips `script`/`style`/`code`/`pre`/inputs/hidden elements, preserves links and inline formatting, shows a floating Shadow-DOM progress bar with **Cancel**, and provides 1-click **↺ Show original / 🌐 Show translation** toggling.
- **✋ Draggable & Viewport-Clamped Floating Translation Card (Browser Extension)** — suggested by [@Mato-Z](https://github.com/Mato-Z) ([#9](https://github.com/wilderko/perfect-offline-translator/issues/9)):
  - Added pointer-event header dragging (`pointerdown`/`pointermove`/`pointerup` for mouse & touch) with a drag grip (`⋮⋮`), strict viewport clamping on drag, resize, and streaming growth, session position memory, and a **↺ Reset position** button.
- **⚡ Opt-In Real-Time Translation Mode in Desktop Web GUI (Linux / macOS / Windows)** — suggested by [@Mato-Z](https://github.com/Mato-Z) ([#9](https://github.com/wilderko/perfect-offline-translator/issues/9)):
  - Added an explicit **⚡ Real-time** toggle (**OFF by default** so local hardware isn't used unless opted in) with `650ms` typing debounce, deduplicated request signatures, automatic cancellation/discarding of superseded requests, and subtle status indicator while keeping manual **Translate (`Ctrl+Enter`)** available.
- **🤖 Android Bound AIDL Translation Service for Third-Party Apps** — proposed by [@Datawav](https://github.com/Datawav) ([#4](https://github.com/wilderko/perfect-offline-translator/issues/4)):
  - Exported `OfflineTranslationService` via intent action `app.offlinetranslator.action.TRANSLATE_SERVICE` (`ITranslationService.aidl` + `ITranslationCallback.aidl`) so external Android apps (e.g. messengers) can translate messages inline 100% offline while Perfect Offline Translator's UI stays closed.
  - Supports auto-detect (`fromLanguage=""`), `getSupportedLanguages()`, `isModelInstalled()`, `cancel(requestId)`, 120s timeout, typed error codes (`ERROR_MODEL_NOT_DOWNLOADED`, `ERROR_UNSUPPORTED_LANGUAGE`, `ERROR_BUSY`, `ERROR_CANCELLED`, `ERROR_INPUT_TOO_LONG`, `ERROR_TIMEOUT`, etc.), and prompt-injection hardening (`PromptBuilder.sanitizeUntrustedText` + literal-data framing).

### Fixed
- **🐧 Linux 1-Line CLI Installer & Rootless Ollama Auto-Setup (Fedora & All Distros)** — reported by [@rzelnik](https://github.com/rzelnik) ([#10](https://github.com/wilderko/perfect-offline-translator/issues/10)):
  - `install.sh` now automatically locates or installs local Ollama rootlessly into `~/.local` (official `ollama-linux-{amd64,arm64}.tar.zst` via `zstd`, falling back to `ollama.com/install.sh` when `sudo`/root is available), starts `ollama serve`, and pulls `translategemma:4b`.
  - `_find_system_ollama_binary()` in `desktop_launcher.py` now also searches `~/.local/bin/ollama`, `/usr/local/bin/ollama`, `/usr/bin/ollama`, `/opt/ollama/bin/ollama`, and `/snap/bin/ollama` when launched from desktop menus with a minimal `PATH`.
- **🖥️ Linux Dock Icon & Pinned Launcher Matching (`StartupWMClass`)** — reported by [@marian001](https://github.com/marian001) & analyzed by [@elkojo](https://github.com/elkojo) ([#3](https://github.com/wilderko/perfect-offline-translator/issues/3)):
  - Both `install.sh` and `desktop_launcher.py` now align `StartupWMClass` in `~/.local/share/applications/app.offlinetranslator.desktop` with the actual Chromium/Chrome/Brave/Edge/Vivaldi `--app` Wayland/X11 window ID (`<browser>-127.0.0.1__-Default`), fixing generic dock icons and broken pinned launchers on COSMIC, GNOME, and KDE.
- **📦 Linux CI Build Baseline (`ubuntu-22.04` / glibc 2.35) & Immediate Browser Exit Fallback** — suggested by [@elkojo](https://github.com/elkojo) ([#5](https://github.com/wilderko/perfect-offline-translator/issues/5)):
  - Switched Linux standalone binary & AppImage CI builds from `ubuntu-latest` to `ubuntu-22.04` for broad glibc compatibility across Ubuntu 22.04/24.04, Pop!_OS, Debian 12+, and Fedora.
  - Added immediate non-zero exit detection (`proc.poll()`) in Linux `_open_app_window()` so a broken browser wrapper cleanly falls through to the next browser or `xdg-open` with `system_env()`.

## v1.5.7 (2026-12-23)

### Added
- **📄 Document Source / OCR & Side-by-Side Comparison View (Desktop)** — thanks to [@marian001](https://github.com/marian001) ([#6](https://github.com/wilderko/perfect-offline-translator/pull/6)):
  - Added a **Translation / Original (or Recognized text OCR) / Side by side** view switch above translated document previews across `.pdf` (text & scanned OCR), `.epub`, `.docx`, `.odt`, `.srt`/`.vtt`, `.txt`/`.md`, and images.
  - Copy automatically copies the active view (original/OCR text in Source view, translated text in Translation/Side-by-side view), and view preference is persisted locally.
- **🔔 Opt-In Desktop Update Check on Start (OFF by default)** — thanks to [@elkojo](https://github.com/elkojo) ([#7](https://github.com/wilderko/perfect-offline-translator/pull/7)):
  - Added an opt-in **Check for updates on start** toggle in Settings (strictly **OFF by default**, strictly blocked by **Offline Network Lockdown**, makes at most one anonymous GET per run to GitHub Releases with zero user data, and shows a dismissible banner linking to the release page).

### Fixed
- **🐧 Linux Frozen Binary Browser & Child Process Launch (`LD_LIBRARY_PATH` / glibc)** — thanks to [@marian001](https://github.com/marian001) ([#2](https://github.com/wilderko/perfect-offline-translator/pull/2)):
  - Restores the host's original `LD_LIBRARY_PATH` / `DYLD_LIBRARY_PATH` via `system_env()` when launching system browsers, the `Ctrl+C+C` popup, and `ollama serve` from one-file PyInstaller builds — fixing silent browser launch failures on Ubuntu 24.04 / Pop!_OS 24.04 and older-glibc distros.
- **🎨 Browser Extension Toolbar Popup Theme Support** — thanks to [@elkojo](https://github.com/elkojo) ([#8](https://github.com/wilderko/perfect-offline-translator/pull/8)):
  - The Chrome/Brave/Edge/Firefox toolbar popup now respects the selected **Carbon (OLED)**, **Snow (Light)**, or **Neon Cypherpunk** theme immediately without dark flash.
- **🦊 Firefox MV3 Event-Page Lifecycle Fix for In-Page Selection Translation** — thanks to [@Mato-Z](https://github.com/Mato-Z) ([#9](https://github.com/wilderko/perfect-offline-translator/issues/9)):
  - Keeps the Firefox MV3 non-persistent background event page (and Chrome MV3 service worker) alive strictly while a local streaming or one-shot translation/TTS request is in flight (`runtime.getPlatformInfo()` + incoming content-to-background port keepalive heartbeats + transparent one-time wake-up reconnect), then stops all keepalive timers cleanly once idle.
  - Fixed Chrome Web Store and Firefox AMO extension packaging (`scripts/build_desktop_packages.py`) to emit the clean release version (`1.5.7`) instead of a stale `.3` hotfix suffix.

## v1.5.6 (2026-12-22)

### Fixed
- **🐧 Desktop / Linux `"Failed to fetch"` Background-Tab & Proxy Fix**:
  - Increased `DesktopLifecycle` heartbeat timeout from `12s` to `300s` (5 minutes) so browser background-tab timer throttling (Chrome/Firefox throttle background `setInterval` to 60s) no longer silently shuts down the local server while the tab is open.
  - Added automatic API activity tracking (`touch()` on every `/api/` request), `SIGHUP` ignore on POSIX (closing the launcher terminal no longer kills the backend), immediate heartbeat refresh on tab `visibilitychange`/`focus`, and a clear localized error message if the local backend is unreachable.
  - Disabled environment proxy inheritance (`trust_env=False` / empty `ProxyHandler`) for loopback `127.0.0.1` Ollama and single-instance checks so system `HTTP_PROXY`/`ALL_PROXY` variables never break local offline calls.
- **🔧 Android `Hy-MT3 1.8B` GGUF Double-Template Fix**:
  - Avoids double-wrapping Hunyuan turn delimiters when the loaded GGUF embeds its own native chat template.

### Added
- **⚡ Instant Offline Multilingual Dictionary (0 ms Fast-Path — Android, Floating Overlay & Desktop)**:
  - Bundled a compact, sense-aligned offline multilingual dictionary derived from Wiktionary (CC-BY-SA 4.0) covering major pairs (`en`, `sk`, `pt` / `pt-BR`, `cs`, `de`, `es`, `fr`, `it`, `pl`, `hu`, `uk`, `ru`, `nl`, `hr`).
  - Single-word and short-idiom neutral lookups (e.g., `plumber → inštalatér`, `honeymoon → svadobná cesta`, `encanador → inštalatér`, `lua de mel → svadobná cesta`) now resolve in **<5 ms** with curated dictionary alternatives — eliminating both single-word 4B model latency and 4B lexical drift in Slovak & Brazilian Portuguese.
  - Added single-word language disambiguation for **Auto-detect** (e.g., Portuguese words without diacritics like `encanador` or `lua de mel` no longer fall back to English) alongside expanded Portuguese stopwords.

### Improved
- **🚀 Significantly Faster Android On-Device GGUF Inference**:
  - **Big-Core CPU Thread Detection**: inspects `/sys/devices/system/cpu/cpu*/cpufreq/cpuinfo_max_freq` to run `llama.cpp` strictly on physical performance/big cores (`2–4` threads) instead of spilling threads onto slow LITTLE cores on 8-core Android SoCs.
  - **KV-Cache Prompt Prefix Reuse**: reuses the already-evaluated ~75-token TranslateGemma/LLM instruction prefix across consecutive translations via `LlamaBridge.generateContinueStream`, dramatically cutting prefill latency on repeat translations in the same language pair.
  - **Dynamic Short-Input Token Budget**: caps `maxTokens` dynamically for short words/phrases (`96` / `256` vs `768`) to prevent runaway decoding.

## v1.5.5 (2026-12-19)

### Added
- **📚 Full `.epub` E-Book Support (Audiobook Voice Reader & Whole-Book Offline Translation — Android & Desktop)**:
  - Open any `.epub` e-book in the **Files / Documents** tab and tap **🔊 Read aloud** to listen chapter-by-chapter in exact `<spine>` reading order using your downloaded offline Sherpa-ONNX neural voices — zero LLM required.
  - Translate entire `.epub` books completely offline into `<book>_<lang>.epub` while preserving chapters, CSS styles, cover images, OCF uncompressed `mimetype`, and updating `<dc:language>` metadata (with full Zip-Slip, XXE/ENTITY, and DRM detection guards).
- **💾 Offline `.wav` Audiobook Export on Android**:
  - Save any PDF, EPUB, DOCX, ODT, or TXT document directly into a single offline `.wav` audiobook file right from the Document Audio Reader card on Android (constant-memory streaming synthesis with live progress bar and cancel support).
- **🎙️ Explicit Installed-Voice Picker + 2nd Slovak Voice (`Coqui VITS`)**:
  - Pick any installed neural voice directly in the Audio Reader on both Android and Desktop (e.g., switch between `Slovenčina • Lili ♀`, new `Slovenčina • Coqui VITS`, `Čeština • Jirka ♂`, or `Slovenščina (Slovenian) • Artur ♂` in 1 tap). Clarified Slovenian vs. Slovak labels and added gender indicators across the voice catalog.
- **🗑️ Android History Clear Button + Instant TM Cache Feedback**:
  - Added a dedicated **Clear history** button with confirmation dialog (*Clear & keep ★ favorites* / *Delete all*) alongside clear Toast feedback when tapping **Clear TM cache** (showing exact cleared count while explaining history is preserved).

### Improved
- **⚡ Smooth Audiobook Playback & Eliminated Long Pauses**:
  - Added smart DSP silence trimming & internal pause compression (`compressSpeechPauses`) on both Android and Desktop, cutting dead air between sentences/paragraphs (e.g., capping internal pauses at `120 ms` at `1.5×` speed).
  - Added background **lookahead pre-synthesis** on Android (synthesizes paragraph `i+1` while paragraph `i` plays) and added **`1.75×` and `2.0×`** playback speed presets on both Android and Desktop.

## v1.5.4 (2026-12-19)

### Added
- **🔊 100% Offline PDF & Document Voice Reader (Audiobook Mode) — Android & Desktop**:
  - Open the **Files / Documents** tab, pick any `.pdf` (text or scanned via offline OCR), `.docx`, `.odt`, `.txt`, `.md`, `.srt/.vtt`, or image, and tap **🔊 Read aloud** to listen immediately using your downloaded Sherpa-ONNX neural voices (e.g., Slovak `sk_SK-lili-medium`, Kokoro-82M, Piper VITS) — **zero LLM translation required, 100% offline & Network-Lockdown safe**.
  - **🔊 Listen on translated documents**: play any freshly translated document aloud directly from the result card in the target language.
  - **Full Audiobook Controls**: `⏮ / ▶ / ⏸ / ⏭ / ⏹`, interactive clickable paragraph list with auto-scroll, instant voice language switching, playback speed (`0.8× / 1.0× / 1.25× / 1.5×`), lookahead gapless playback, and **💾 Save `.wav`** full-document offline audiobook export on Desktop (`/api/documents/extract`, `/api/documents/jobs/<id>/sections`, `/api/tts/export`).
- **🌐 Official Chrome Web Store & Firefox Add-ons (AMO) Browser Extensions**:
  - Highlight-to-translate directly in Chrome, Brave, Edge, Vivaldi, and Firefox with zero cloud traffic — auto-discovers the running Desktop app across shared loopback ports (`8765–8769`, `18765–18766`).
- **⚡ Faster Desktop Default Model & Shared Port Pool**:
  - Desktop now defaults to **`translategemma:4b`** for fast local responses (with `translategemma:12b` remaining available on demand in Settings/Models) and deterministic loopback port negotiation (`8765–8769`).
- **🍎 macOS Native `.dmg` & Launch Reliability Fixes**:
  - Native compiled Mach-O launcher, ad-hoc signing, quarantine stripping, Python 3.10+ discovery, and Bash 3.2 compatibility.

## v1.5.3 (2026-12-15)

### Fixed
- **📋 Desktop Clipboard Focus & Single `Ctrl+C` Trigger Fix + Settings Toggle**:
  - **Opt-In Settings Toggle (OFF by default)**: The DeepL-style `Ctrl+C+C` Quick-Translate Popup no longer runs unexpectedly on fresh installs or steals OS window focus when copying text. Enable or disable it anytime live (no restart needed) in **Settings → ⚡ Quick-Translate Hotkey (Ctrl+C+C)** (persisted in your data/portable folder).
  - **Eliminated Single-`Ctrl+C` False Triggers**: Added burst debouncing (`160 ms` minimum human inter-press interval) to `DoubleCopyDetector`, filtering out multi-format clipboard writes (`CF_UNICODETEXT` + `CF_HTML` in browsers, Electron, VS Code, Office), Windows Clipboard History echoes, and Linux XWayland clipboard bridge duplicate events.
  - **Self-Copy Suppression & Cleaner OS Watchers**: Copying inside Perfect Offline Translator's own window never self-triggers a duplicate popup; added Windows `OpenClipboard` lock-retry and clean `select()` shutdown for Linux `wl-paste`.
- **Android LiteRT-LM TranslateGemma KV Cache Optimization**:
  - Reduced TranslateGemma `.litertlm` runtime `maxNumTokens` from `4096` to `2048` in `LocalInferenceEngine` (matching llama.cpp's 2048 window), cutting GPU KV-cache memory & attention bandwidth in half for local `.litertlm` bundles.

## v1.5.2 (2026-12-14)

### Added
- **🪟 True Windows Portable Edition (Unzip & Run — Zero Install, Zero Admin, USB-Ready)**:
  - New **`perfect-offline-translator-windows-x64-portable.zip`** attached directly to GitHub Releases: unzip anywhere and double-click `PerfectOfflineTranslator.exe` — zero Python setup, zero Windows installer, zero admin rights, zero Registry writes.
  - **Self-Contained Portable Mode (`portable.txt`)**: stores SQLite database, translation history, glossary, settings, and offline TTS/ASR packs directly inside `.\data\` in the unzipped folder (delete the folder to leave zero traces on Windows).
  - **Zero-Admin Portable Ollama Support**: automatically detects & launches `.\ollama\ollama.exe` on loopback `127.0.0.1:11434` with `OLLAMA_MODELS=.\models` (and cleanly terminates it on exit), plus includes a 1-click **`Setup-Portable-Ollama.bat`** helper and custom Windows app icon (`assets/icon.ico`).
- **Dedicated `litert_translategemma` Runtime Profile on Android**:
  - Full LiteRT-LM runtime support for local/imported TranslateGemma `.litertlm` bundles (canonical Google TranslateGemma user-turn prompt body, ChatML tag stripping for alternatives/nuances, `DeviceProfiler` & `QuickTranslateActivity` integration).
  - Keeps quality-first **`TranslateGemma 4B i1-Q6_K` / `i1-Q4_K_M` GGUF** defaults after real-world Pixel 10 Pro Fold testing confirmed superior Slovak/Czech idiom accuracy over 4-bit GPU quantization, while prioritizing future lossless `int8` / official Tensor NPU TranslateGemma `.litertlm` builds automatically.

## v1.5.1 (2026-12-14)

### Added
- **🐧 Portable Linux `.AppImage` + 1-Line Linux CLI Installer (Zero Root Required)**:
  - Official standalone **`Perfect_Offline_Translator-x86_64.AppImage`** attached directly to GitHub Releases — download, `chmod +x`, and double-click (zero Python/pip setup!).
  - **1-Line Linux Installer**: `curl -fsSL https://offlinetranslator.app/install.sh | bash` — installs the standalone binary (x64) or isolated venv (ARM64) into `~/.local/bin`, adds desktop menu icon & `.desktop` entry, and checks local Ollama automatically.
- **Quality-First Android Default Model Selection (`TranslateGemma 4B`)**:
  - Removed generic non-specialized Gemma 4 E2B/E4B chat models and `Hy-MT3 LiteRT` from the Android model catalog after real-world Slovak/Czech quality testing proved dedicated **Google TranslateGemma 4B** delivers dramatically better translation accuracy, idioms, and grammar.
  - Kept the zero-Play-Services **Google LiteRT-LM** runtime bundled inside the APK so local `.litertlm` translation models can be loaded seamlessly alongside `llama.cpp` GGUF (`TranslateGemma 4B i1-Q6_K` / `i1-Q4_K_M` default, `Tencent Hy-MT3 1.8B GGUF` for low-RAM devices).

## v1.5.0 (2026-12-14)

### Added
- **🚀 Native Google LiteRT-LM Hardware Acceleration on Android (Google Tensor G5/G6 EdgeTPU NPU & GPU ML Drift — Zero Play Services)**:
  - Bundled official Apache-2.0 **Google LiteRT-LM (`litertlm-android:0.20.1`)** + **Google Tensor NPU Dispatch (`litert-npu-runtime-google-tensor:2.4.1`, `libLiteRtDispatch_GoogleTensor.so`)** with all transitive `com.google.android.play` / `com.google.android.gms` dependencies stripped (`0` Google Play Services, GrapheneOS ready!).
  - **Automatic Hardware Accelerator Pipeline (`LocalInferenceEngine`)**: `.litertlm` models run directly on **`⚡ Tensor NPU`** (`/dev/edgetpu` on Pixel 10/11) → **`⚡ LiteRT GPU`** (ML Drift / OpenCL on Pixels, Snapdragon, MediaTek) → **`LiteRT CPU`** (XNNPACK), with `ThinkingConfig(enableThinking = false)` for instant, clean translations and live accelerator badge in status/telemetry.
  - **Official Ungated Apache-2.0 Google Gemma 4 `.litertlm` Catalog**:
    - **Gemma 4 E2B — Google Tensor G5 NPU (`3.06 GB`, <1 GB CPU RAM)** — automatically detected & recommended on Pixel 10 (`Tensor G5`).
    - **Gemma 4 E2B — Google Tensor G6 NPU (`3.29 GB`)** — automatically detected & recommended on Pixel 11 (`Tensor G6`).
    - **Gemma 4 E4B — LiteRT GPU High Quality (`3.16 GB`, 140+ languages)** & **Gemma 4 E2B — LiteRT GPU Fast (`2.23 GB`, ~0.7 GB CPU RAM, up to 50 tok/s)** — works on all Android devices alongside existing `llama.cpp` GGUF models (`TranslateGemma 4B`, `Tencent Hy-MT3 1.8B`, `Qwen3.5 4B`).
  - Shared `AppRuntime` lets **Highlight-to-Translate (`Perfect Translate`)**, **Live 2-Way Voice Interpreter**, **Document + OCR Translation**, and **Alternatives** all run on the loaded Tensor NPU / GPU LiteRT-LM model seamlessly.
  - Supports importing local `.litertlm` files offline in addition to `.gguf`.
- **Android Document Preview Copy Button, Text Selection & Truncation Notice**:
  - Added a 1-click **Copy** button, free text selection (`SelectionContainer`), and an explicit truncation notice (only for huge documents >250k chars; saved file always contains 100%) on the Android translated document card.

## v1.4.1 (2026-12-14)

### Fixed
- **100% Multilingual Audit (Zero Residual Hardcoded Slovak Strings)**:
  - Replaced remaining hardcoded Slovak document-translation progress strings (`"Prekladám textový dokument..."`, `"Odsek"`, `"Strana"`, `"Hotovo"`, `"## Strana N"`) with clean English/localized strings across Desktop and Android.
  - Switched seeded default context presets (under *Translation Context & Guidance*) from Slovak to clean multilingual English with automatic seamless migration for existing installs.
  - Eliminated all remaining hardcoded Slovak strings across Android (`TranslatorViewModel`, `LanguageCatalog`, `OfflineTranslatorApp`, `LocalInferenceEngine`, `ModelManager`, `OfflineTtsEngine`, `DocumentTranslator`), native GTK 4 Linux app (`offlinetranslator/linux_app.py` now auto-detects system locale with English default), Desktop Web UI (`static/index.html`), CLI (`offlinetranslator/cli.py`), and `ollama_client.py`.
- **Uncropped Document Translation Preview + Copy Button**:
  - Raised the in-app document preview display limit from `3,000` characters to `500,000` characters on Desktop (`250,000` on Android), added a 1-click **Copy** button to the preview panel, and display an explicit truncation notice only when a massive book exceeds the preview cap (while the downloaded file always contains 100% of the document).
- **Complete Rebrand to `offlinetranslator` / `app.offlinetranslator` (Zero Legacy `lingualocal` Naming)**:
  - Renamed the Python package `lingualocal/` → `offlinetranslator/`, Linux GTK app ID `app.offlinetranslator.Desktop`, desktop entry `app.offlinetranslator.desktop`, glossary export `offlinetranslator_glossary.csv`, and Android namespace/Kotlin package `sk.lingualocal.translator` → `app.offlinetranslator`.
  - Added transparent zero-data-loss automatic migration on both Desktop (`lingualocal.db` → `offlinetranslator.db`, legacy `LINGUALOCAL_*` env var fallbacks) and Android (`lingualocal.db` → `offlinetranslator.db`, `lingualocal_prefs` → `offlinetranslator_prefs`) so upgrading users keep 100% of their downloaded models, theme, settings, history, and glossary.

## v1.4.0 (2026-12-13)

### Added
- **🎨 Complete Visual Redesign + 3 Signature Themes & First-Launch Theme Picker (Android + Desktop)**:
  - **Carbon**: pure OLED black (`#000000`) with stark crisp white text (`#FFFFFF`) and minimalist hairline borders.
  - **Snow**: pure snow white (`#FFFFFF`) with jet-black text (`#09090B`) and clean editorial cards.
  - **Neon Cypherpunk**: deep obsidian terminal (`#05060D`) with electric matrix green (`#00FF9C`), cyan (`#00F0FF`), hot magenta (`#FF2A85`), sharp angular corners, and monospace accents.
  - Interactive **First-Launch Theme Picker** with live visual preview cards right on first open (switchable anytime in Settings).
- **⚙️ Settings & Offline Network Lockdown (Android + Desktop)**:
  - Dedicated **Settings** modal with live **Offline Readiness** checklist (`LLM ✓`, `TTS ✓`, `ASR ✓`, `OCR ✓`).
  - **In-App Network Kill-Switch (`Offline Network Lockdown`)**: hard-blocks every outbound download and LAN socket inside the app once your offline models/TTS/ASR/OCR are downloaded.
  - **1-Tap Android System App Settings shortcut** (`Open Android Settings → Permissions → Network`) so Android & GrapheneOS users can revoke OS Network permission directly after downloading models.
- **👁️ 100% Offline OCR for Scanned Image-Only PDFs & Photos (Android + Desktop)**:
  - **Android**: bundled open-source **Tesseract 5 (`tesseract4android-openmp:4.9.0`)** + native `PdfRenderer` (zero Google Play Services, works on GrapheneOS!) — automatically detects scanned/non-copyable PDF pages and runs offline OCR across all 55 languages (`tessdata_fast` ~2 MB/lang, auto-bootstrapped for device lang + English), plus direct `.png`/`.jpg`/`.webp` image translation!
  - **Desktop**: automatic offline Tesseract OCR for scanned PDF pages (`pdftoppm` or direct `pypdf` embedded image extraction) and direct image files (`.png`, `.jpg`, `.jpeg`, `.webp`, `.bmp`, `.tiff`).
- **⚡ Highlight-to-Translate & DeepL-Style `Ctrl+C+C` Across ALL Platforms**:
  - **Android (`QuickTranslateActivity`)**: dedicated translucent floating overlay right over Chrome, Brave, Firefox, or any app! Highlight text → tap **`Perfect Translate`** (or `⋮ → Perfect Translate`) → instant floating popup sharing the already-loaded GGUF model in RAM (`AppRuntime`) with 🔊 Listen, 📋 Copy, target language switcher, and ↗ Open Full App.
- **On-Device Native Inference Hardening**: serialized every `llama.cpp` native call (`generateStream`, `generate`, `shutdown`, `initGenerateModel`) behind a dedicated lock with sequence guards so rapid Live Translation turns, target-language switches in `QuickTranslateActivity`, and manual translations never collide in native KV cache.
  - **Universal Browser Extension (`browser-extension/`, Manifest V3)**: works in **Chrome, Brave, Edge, Chromium, Firefox, LibreWolf & Firefox Android** — floating **"⚡ Offline Translate"** pill right above highlighted text, **`Ctrl+C+C` / `Cmd+C+C`** instant popup, **`Alt+T`**, and right-click context menu talking strictly to `127.0.0.1:8765`.
  - **System-Wide `Ctrl+C+C` / `Cmd+C+C` Anywhere on Desktop (Linux Wayland/X11, macOS, Windows)**: zero-keylogger clipboard double-copy watcher built into `desktop_launcher.py` (`lingualocal/hotkey_watcher.py`) + OS selection helpers (`linux/quick-translate-selection.sh`, `macos/quick-translate-macos.sh`, `windows/quick-translate-hotkey.ps1`) popping up a sleek compact `/?quick=1` translation window from ANY app!

## v1.3.0 (2026-12-13)

### Added
- **100% Offline Studio Speech Recognition (ASR) & Real-Time Live Translation (`🎤 Dictate` + `🎙️ Live Offline Interpreter`)** on Android and Desktop — powered by already-bundled **Sherpa-ONNX v1.13.8** (zero extra APK bloat):
  - **NVIDIA Parakeet-TDT 0.6B v3** (`487 MB` int8, `nemo_transducer`) — beats Whisper Large-v3 across 25 European languages including Slovak, Czech, German, English, Polish, Spanish, French, Italian, Hungarian, Ukrainian & Russian with automatic punctuation and 5–10× real-time mobile speed.
  - **OpenAI Whisper Large-v3-Turbo** (`564 MB` int8) & **Whisper Base** (`208 MB` int8) — 99-language global offline speech recognition (Japanese, Chinese, Korean, Arabic, Hindi, Turkish, Thai, Vietnamese & more).
  - **Silero VAD v5** (`2.3 MB`) hands-free utterance segmentation, **2-Way Auto Conversation** (`Language A ↔ Language B`), live audio RMS level meter, and echo-free **Auto-Speak** (automatically mutes mic while reading translations aloud).
  - 1-tap inline voice recognition download dialog on Android when tapping **🎤 Dictate** or **🎙️ Live**.
- **Automatic First-Launch Full-Language Setup (Android & Desktop)**:
  - On first launch, automatically detects the user's device/environment language and downloads the optimal offline translation model + best neural TTS voice(s) + best offline ASR model for **both the user's language and English by default** — so full offline translation, read-aloud, dictation, and live interpretation work right out of the box.
- **Lightweight Tencent `Hy-MT3 1.8B` Dedicated Translation Models (102 Languages incl. Slovak & Czech)**:
  - Added official **Tencent `Hy-MT3-1.8B-Q4_K_M`** (`1.35 GB`, Apache-2.0, new lightweight `LITE` tier default on Android + recommended on Desktop) and ultra-compact **`Hy-MT3-1.8B-IQ2_XXS`** (`588 MB`) for low-RAM devices, using Tencent's native `<｜hy_begin▁of▁sentence｜>` prompt template.
- **150 MB PDF & Document Upload Limit + Pure-Offline Android `.pdf` Translation**:
  - Raised the document/PDF upload cap from `50 MB` to **`150 MB`** across both Desktop and Android.
  - Added pure on-device Android `.pdf` translation powered by `pdfbox-android` with streaming temp-file handling (zero OOM even on 90–150 MB PDFs).
- **Nix Flake Support (`flake.nix`)**: Contributed by `@tg-x` (PR #1) — run directly on NixOS / Nix via `nix run github:wilderko/perfect-offline-translator` (supports `#desktop`, `#webui`, and `#cli`).

### Fixed
- **Desktop English default placeholder & full UI localization** (community/Nix feedback): Fixed hardcoded Slovak placeholders (`#source-text`, context input, glossary & search boxes) and dynamic strings so non-Slovak systems see clean English across every field.
- **Desktop server auto-exit on window close** (community/Nix feedback): Closing the desktop app window now automatically and cleanly shuts down the local backend server after a 2.5s refresh-safe grace period — no more manual `Ctrl+C` needed (`--no-auto-exit` flag available to keep it running).

## v1.2.0 (2026-12-13)

### Added
- **100% Offline Neural Text-to-Speech (TTS)** on Android and Desktop (Linux GTK 4, Web UI, macOS, Windows):
  - Bundled **Sherpa-ONNX v1.13.8** on-device neural runtime supporting **Kokoro-82M Studio Multi-Lang** (EN, ES, FR, IT, PT, JA, ZH, HI) + **44 compact Piper / Coqui / Mimic3 / MMS VITS voices (~21 MB each)** covering 47+ languages including Slovak (`sk_SK-lili-medium`), Czech, German, Polish, Ukrainian, Russian, Arabic, Hindi, Korean, and more.
  - Real-time streaming `AudioTrack` playback with clean tail drain and instant stop/cancel on Android, plus automatic zero-download fallback to Android's built-in offline `TextToSpeech` / desktop OS & browser offline speech.
  - Searchable **Offline Neural Voices (TTS)** manager inside the Models tab (Android & Desktop) with HTTPS-only downloads, progress indicator, **Switch** selector when multiple voices overlap a language (e.g. Kokoro-82M vs. Piper English Lessac), and Zip-Slip/size-capped `.tar.bz2` extraction.
- **1-Tap Copy & Listen Buttons**: Added prominent **🔊 Listen** and **📋 Copy** action buttons directly on every translated output card and History entry on Android and Desktop.

### Fixed
- **Localized Android download notifications**: Foreground Service model download notifications and status messages now follow the user's selected UI / device language across all 10 UI languages (defaulting to English) instead of Slovak.

### Improved
- **TranslateGemma Prompt & Decoding Accuracy (Android + Desktop)**:
  - Switched TranslateGemma inference to canonical Google Gemma 3 `<start_of_turn>user` / `<end_of_turn>` / `<start_of_turn>model` turn formatting with base language names (`Spanish (es-MX)`, `Chinese (zh-Hant)`), bypassing `llama.cpp`'s inability to evaluate TranslateGemma's custom JSON Jinja template.
  - Tuned translation decoding to deterministic low-temperature parameters (`temperature = 0.05`, `top_p = 0.95`, `top_k = 64`, `repeat_penalty = 1.0`) for noticeably cleaner grammar, word order, and inflection — especially on 4B mobile models.

## v1.1.1 (2026-12-13)

### Fixed
- **False "exceeds currently free RAM" error on Android**: Fixed overly strict `MemAvailable` pre-load check in `TranslatorViewModel`. On Android, `MemAvailable` excludes gigabytes of cached background apps that the OS immediately reclaims when a foreground `mmap`-ed GGUF model loads. The guard now evaluates against total device RAM budget (`42%` of total RAM), so `TranslateGemma 4B i1-Q6_K` (3.0 GB) loads reliably on 12–16 GB phones even with background apps open.

## v1.1.0 (2026-12-13)

### Fixed
- **Regional language switching (`es-MX`, `fr-CA`, `pt-BR`, `ar-EG`, `zh-TW`)**: Fixed case-sensitive key lookup in `LanguageCatalog.find()` on Android and added case-insensitive locale resolution in Python `config.py` — all 55 languages now switch reliably.
- **Automatic model loading on Android**: Stopped unloading the model on normal app switching (`TRIM_MEMORY_UI_HIDDEN`). The app now automatically loads your offline model on launch, resume, typing, or picking a document — never forcing you to click "Load".
- **Replaced "Load" with "Switch"**: When only one model is installed, it is always auto-loaded. When multiple models are installed, the best compatible model loads by default unless you explicitly tap **Switch** to pick another.

### Added
- **Official website**: [https://offlinetranslator.app](https://offlinetranslator.app) linked inside Android, Linux GTK 4, Web UI, and Zapstore metadata.
- **Cross-platform desktop builds**: Ready-to-use packages & installers for **Linux**, **macOS** (`Perfect Offline Translator.app`), and **Windows** (`install-windows.ps1`), plus automated GitHub Actions PyInstaller builds.
- **Visible Donate button** across Android, Linux, Web UI, and website supporting **BTC Lightning (AlbyHub)**, **Monero (XMR)**, and **Zcash Shielded (ZEC)** with offline scannable QR codes.
- **Deep Security Hardening**:
  - XXE / DOCTYPE rejection & Zip-Slip / Zip-Bomb protection in both Android (`DocumentTranslator.kt`) and Python (`documents.py`).
  - Eliminated DOM `innerHTML` interpolation vectors in `static/app.js`.
  - Strict CSP, `X-Frame-Options`, `X-Content-Type-Options`, upload size caps (50 MB), and `Content-Disposition` filename sanitization in Flask `server.py`.
  - Disabled Android cloud backup (`android:allowBackup="false"`), enforced HTTPS for GGUF downloads & public domains (`network_security_config.xml`), and verified all DNS records in private LAN guard.
  - Added JVM unit tests (Android) and security/language test suite (Python).

## v1.0.0 (2026-12-12)

### Initial Release
- **100% Offline Context-Aware Neural Translator** comparable to DeepL & Google Translate, running fully offline.
- **Android Native App** (Jetpack Compose Material 3 + bundled `llama.cpp` ARMv9 NEON, 3-tier hardware profiler, Foreground Service lock-screen resumable downloads, `.odt`/`.docx` translation, 10-language UI, Fold/tablet split view).
- **Linux Desktop App** (Native GTK 4 + local Web UI + CLI powered by local Ollama `translategemma:12b`).
- **55 Production Languages** with offline auto-detection, tone/register control, glossary, history, and alternatives/nuances.
