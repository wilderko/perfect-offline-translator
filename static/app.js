(() => {
  "use strict";

  const I18N = {
    sk: {
      tagline: "Kontextový Offline Prekladač",
      tab_text: "Text",
      tab_documents: "Dokumenty",
      tab_glossary: "Glosár",
      tab_history: "História",
      tab_models: "Modely",
      tone_label: "Tón:",
      preserve_code: "Zachovať kód / URL",
      realtime_label: "⚡ Priebežne",
      realtime_tooltip: "Automaticky prekladať po krátkej pauze v písaní (predvolene vypnuté)",
      realtime_waiting: "⚡ Priebežný preklad...",
      realtime_enabled_toast: "⚡ Priebežný preklad zapnutý",
      realtime_disabled_toast: "Priebežný preklad vypnutý",
      context_btn: "Kontext",
      context_title: "Kontext a inštrukcie pre preklad",
      context_hint: "Pomôž modelu pochopiť situáciu, cieľovú skupinu, pohlavie hovoriaceho alebo odbor.",
      save_preset: "+ Uložiť profil",
      clear: "Vymazať",
      paste: "Vložiť",
      stop: "Zastaviť",
      translate_btn: "Preložiť",
      output_placeholder: "Tu sa zobrazí kontextový preklad v reálnom čase...",
      ready_status: "Pripravený (100% lokálne)",
      alternatives_btn: "Alternatívy a nuansy",
      speak_btn: "Prečítať",
      stop_audio: "Zastaviť",
      copy: "Kopírovať",
      tts_voices_title: "🔊 Offline neurónové hlasy (Text-to-Speech)",
      tts_voices_sub: "Sherpa-ONNX (Kokoro-82M + Piper VITS + Coqui/MMS) beží 100 % offline. Stiahnite si hlasy pre jazyky, ktoré chcete počúvať.",
      stt_models_title: "🎤 Offline rozpoznávanie reči (ASR / Live tlmočník)",
      stt_models_sub: "Telegram TinyASR (ultra-ľahké 30–37 MB balíky, 5,6 % SK / 5,3 % CZ WER), NVIDIA Parakeet-TDT 0.6B v3 a Whisper Large-v3-Turbo bežia 100 % lokálne pre diktovanie aj živý preklad.",
      live_btn: "Live",
      live_title: "Živý offline tlmočník",
      live_autospeak: "Automaticky čítať",
      live_twoway: "2-smerný auto",
      alt_title: "Alternatívne formulácie a kontextové nuansy",
      alt_sub: "Kliknutím na alternatívu ju prevezmete ako hlavný preklad.",
      alt_loading: "Analyzujem kontext, idiómy a alternatívy lokálne...",
      alt_list_heading: "Alternatívne preklady",
      nuances_heading: "Vysvetlenie kontextu a idiómov",
      doc_title: "Offline preklad a čítanie dokumentov / e-kníh (EPUB, PDF + OCR)",
      doc_sub: "Podporuje .epub (e-knihy), .pdf (textové aj naskenované cez offline OCR do 150 MB), .odt, .docx, obrázky (.png, .jpg), .md, .txt a titulky .srt / .vtt. Dokument nikdy neopustí váš počítač.",
      doc_uses_current: "Použije aktuálne nastavenie jazykov, tónu, kontextu, glosára a modelu:",
      drop_prompt: "Pretiahnite súbor sem alebo kliknite pre výber",
      choose_file: "Vybrať súbor",
      translate_doc_btn: "Preložiť dokument",
      read_doc_btn: "🔊 Prečítať nahlas",
      reader_title: "🔊 Offline čítačka dokumentu (PDF / hlas)",
      reader_export_wav: "💾 Uložiť .wav",
      doc_done: "Dokument je preložený",
      doc_view_translated: "Preklad",
      doc_view_source: "Originál",
      doc_view_source_ocr: "Rozpoznaný text (OCR)",
      doc_view_side: "Vedľa seba",
      copied_source: "Text skopírovaný do schránky",
      download_doc: "Stiahnuť preložený súbor",
      glossary_title: "Slovník pojmov (Glosár)",
      glossary_sub: "Vynúťte presný preklad odborných výrazov, firemných názvov alebo terminológie — rovnako ako v DeepL Glossary.",
      import_csv: "Import CSV",
      export_csv: "Export CSV",
      add_term: "+ Pridať",
      run_import: "Importovať riadky",
      col_active: "Aktívne",
      col_pair: "Jazyky",
      col_source: "Zdrojový pojem",
      col_target: "Cieľový pojem",
      col_note: "Poznámka",
      history_title: "Lokálna história a Pamäť prekladov",
      fav_only: "Len obľúbené ★",
      clear_tm: "Vyčistiť TM cache",
      clear_history: "Vyčistiť históriu",
      models_title: "Lokálne offline modely (Ollama)",
      models_sub: "Perfect Offline Translator prísne blokuje cloudové modely (:cloud) a spúšťa preklad výhradne lokálne na vašom hardvéri.",
      refresh: "Obnoviť zoznam",
      installed_models: "Nainštalované modely",
      recommended_models: "Odporúčané offline prekladové modely",
      pull_note: "Jednorazové stiahnutie modelu vyžaduje internet; po stiahnutí funguje model 100% offline natrvalo.",
      auto_detect: "Rozpoznať jazyk",
      any_lang: "Všetky (*)",
      chars: "znakov",
      words: "slov",
      copied: "Preklad skopírovaný do schránky",
      translating: "Prekladám lokálne...",
      cached_hit: "⚡ Pamäť prekladov",
      use_model: "Použiť model",
      active_model: "Aktívny",
      download_model: "Stiahnuť do Ollamy",
      installed: "Nainštalovaný",
      blocked_cloud: "Blokovaný (Cloud)",
      embedding_only: "Embedding (nie preklad)",
      dedicated_mt: "Špecializovaný prekladač",
      context_llm: "Kontextový LLM",
      donate_btn: "Podporiť",
      donate_title: "⚡ Podporte Perfect Offline Translator",
      donate_sub: "100 % zadarmo, open-source a bez telemetrie. Podporte vývoj súkromne cez Bitcoin Lightning (AlbyHub), Monero alebo Zcash:",
      copy_address: "Kopírovať adresu",
      open_wallet: "Otvoriť peňaženku",
      source_placeholder: "Napíšte alebo vložte text na preklad... (Ctrl+Enter pre okamžitý preklad)",
      context_placeholder: "Napr.: Dialóg dvoch programátorov, neformálne tykanie; 'branch' prekladať ako 'vetva'...",
      gloss_src_ph: "Zdrojový pojem (napr. deployment)",
      gloss_tgt_ph: "Cieľový preklad (napr. nasadenie)",
      gloss_note_ph: "Poznámka (voliteľné)",
      history_search_ph: "Hľadať v prekladoch...",
      tts_search_ph: "Filtrovať hlasy (Slovenčina, Deutsch, Kokoro)...",
      dictate_tooltip: "Diktovať hlasom (100 % offline)",
      speak_src_tooltip: "Prečítať zdrojový text (100 % offline)",
      photo_scan_tooltip: "Odfotiť text kamerou (100 % offline OCR → preklad)",
      photo_upload_tooltip: "Nahrať fotografiu na OCR a preklad (100 % offline)",
      photo_upload_btn: "🖼️ Nahrať fotku",
      photo_input_label: "📷 Vstup z fotografie (Offline OCR)",
      photo_ocr_running: "Spúšťam 100 % offline OCR a identifikáciu jazyka...",
      photo_ocr_empty: "Na fotografii sa nepodarilo rozpoznať čitateľný text.",
      camera_modal_title: "📷 Skenovať fotografiu (100 % Offline OCR)",
      camera_modal_sub: "Namierte kameru na text, nápis alebo dokument — OCR, rozpoznanie jazyka aj preklad bežia 100 % lokálne.",
      camera_capture_btn: "📸 Odfotiť a preložiť",
      camera_unavailable: "Kamera nie je dostupná alebo nemá povolenie — môžete nahrať fotografiu zo súboru nižšie.",
      no_local_model: "(Žiadny lokálny model)",
      stopped_by_user: "Zastavené používateľom",
      ollama_offline_msg: "Lokálny Ollama server nebeží na 127.0.0.1:11434. Nainštalujte Ollama (https://ollama.com/download) alebo spustite v termináli: ollama serve",
      ollama_host_title: "🔌 Vlastná inštancia Ollama",
      ollama_host_sub: "Nasmerujte aplikáciu na existujúcu inštanciu Ollama vo vašej sieti alebo na inom stroji namiesto 127.0.0.1:11434. Nechajte prázdne pre lokálny démon. Vyžaduje zaškrtnuté políčko nižšie.",
      ollama_host_remote: "Povoliť nelokálneho (LAN/vzdialeného) hostiteľa Ollama",
      ollama_host_save: "Uložiť a pripojiť",
      ollama_apikey_label: "API kľúč",
      ollama_apikey_hint: "Nechajte prázdne pre zachovanie aktuálneho kľúča. Uložený kľúč sa do prehliadača nikdy neodosiela.",
      ollama_apikey_saved: "••••• kľúč uložený",
      ollama_apikey_savetitle: "API kľúč pre Ollama za autorizačnou proxy (Bearer token)",
      ollama_host_saved: "⚙️ Nastavenia Ollama uložené",
      ollama_remote_saved: "🔌 Pripojené na vlastnú inštanciu Ollama",
      ollama_host_error: "Nepodarilo sa uložiť nastavenia Ollama",
      backend_title: "🔀 Backend prekladu (inference)",
      backend_sub: "Preklad beží cez lokálnu Ollamu (100 % offline) alebo cez kompatibilné OpenAI API (lokálny llama-server / vLLM / LM Studio alebo vlastný vzdialený server). OpenAI API modely nedokáže stiahnuť — odporučí len lokálny model na stiahnutie cez Ollamu.",
      backend_ollama: "Ollama (lokálne / self-hosted)",
      backend_openai: "OpenAI-kompatibilné API",
      openai_base_title: "🌐 OpenAI-kompatibilné API",
      openai_base_sub: "Adresa API (lokálny llama-server / vLLM / LM Studio alebo explicitne zadaný OpenAI / OpenRouter / Groq endpoint). Predvolene lokálny 127.0.0.1:8080/v1.",
      openai_base_label: "API základná adresa (base URL)",
      openai_model_label: "Model",
      openai_model_placeholder: "nechajte prázdne pre automatický výber",
      openai_apikey_hint: "Nechajte prázdne pre zachovanie aktuálneho kľúča. Uložený kľúč sa do prehliadača nikdy neodosiela.",
      openai_save: "Uložiť backend",
      openai_saved: "⚙️ Backend uložený",
      openai_save_error: "Nepodarilo sa uložiť backend",
      openai_pull_unavailable: "OpenAI-kompatibilné API modely nedokáže stiahnuť. Prejdite na Ollamu v Nastaveniach a stiahnite model tam.",
      backend_unreachable_msg: "Lokálny server Perfect Offline Translator nie je dostupný (možno bol proces ukončený). Spustite aplikáciu znova (napr. perfect-offline-translator).",
      glossary_empty: "Zatiaľ žiadne pojmy v glosári. Pridajte prvý pojem vyššie.",
      history_empty: "Žiadne záznamy v histórii.",
      settings_title: "⚙️ Nastavenia",
      theme_section_title: "Téma vzhľadu",
      theme_onboard_title: "Vyberte si tému vzhľadu",
      theme_onboard_sub: "Zvoľte si preferovaný vzhľad — tému môžete kedykoľvek zmeniť v Nastaveniach.",
      theme_carbon_name: "Carbon",
      theme_carbon_desc: "Čistá čierna OLED • Biely text",
      theme_snow_name: "Snow",
      theme_snow_desc: "Čistá biela • Čierny text",
      theme_cypher_name: "Neón Cypherpunk",
      theme_cypher_desc: "Obsidiánový terminál • Neónovo zelená a azúrová",
      continue_btn: "Pokračovať",
      network_lock_title: "🔒 Vypnúť sieť (Offline Lockdown)",
      network_lock_sub: "Zablokuje všetky sťahovania modelov, TTS a ASR v aplikácii, keď už máte všetko stiahnuté offline.",
      network_lock_active: "🔒 AIR-GAPPED • SIEŤ ZABLOKOVANÁ",
      hotkey_setting_title: "⚡ Rýchly preklad skratkou (Ctrl+C+C)",
      hotkey_setting_sub: "Predvolene vypnuté. Po zapnutí dvojité rýchle stlačenie Ctrl+C (Cmd+C+C na macOS) v ľubovoľnej aplikácii otvorí vyskakovací offline preklad.",
      hotkey_enabled_toast: "⚡ Ctrl+C+C rýchly preklad zapnutý",
      hotkey_disabled_toast: "Ctrl+C+C rýchly preklad vypnutý",
      update_check_title: "🔔 Kontrolovať aktualizácie pri štarte",
      update_check_sub: "Predvolene vypnuté. Po zapnutí sa aplikácia pri každom štarte raz opýta GitHubu, či existuje novšia verzia. Neodosiela sa žiadny text ani osobné údaje. Blokované režimom Offline Lockdown.",
      update_check_enabled_toast: "🔔 Kontrola aktualizácií zapnutá",
      update_check_disabled_toast: "Kontrola aktualizácií vypnutá",
      update_banner_text: "Je dostupná nová verzia {latest} (máte {current}).",
      update_banner_link: "Stiahnuť aktualizáciu",
      update_up_to_date_toast: "✓ Máte najnovšiu verziu ({current})",
      plugin_tip_title: "⚡ Plugin pre preklad označeného textu",
      plugin_tip_body: "Načítajte pribalené rozšírenie browser-extension/ v Chrome, Brave, Edge alebo Firefoxe (alebo systémový skript pre Linux/macOS/Windows) pre okamžitý offline preklad označeného textu.",
      vulgar_mode_title: "🔥 Vulgárny režim (18+ voliteľný • 9 dialektov)",
      vulgar_mode_sub: "Predvolene vypnuté. Pridá 9 vulgárnych dialektov (Generická slovenčina, Záhoráčtina, Východniarčina, Ostrava, Praha, US & UK Angličtina, Španielsko & LatAm Španielčina) so špeciálne dotrénovaným 100 % offline 4B GGUF modelom (~1,96 GB).",
      vulgar_install_btn: "⬇ Stiahnuť a nainštalovať vulgárny 4B model (~1,96 GB)",
      vulgar_installed_ok: "✓ Vulgárny 4B model (9 dialektov: SK / Záhorie / Východ / CZ / EN / ES) je nainštalovaný 100 % offline",
      vulgar_enabled_toast: "🔥 Vulgárny režim (9 dialektov) zapnutý",
      vulgar_disabled_toast: "Vulgárny režim vypnutý",
    },
    en: {
      tagline: "Context-Aware Offline Translator",
      tab_text: "Text",
      tab_documents: "Documents",
      tab_glossary: "Glossary",
      tab_history: "History",
      tab_models: "Models",
      tone_label: "Tone:",
      preserve_code: "Preserve code / URLs",
      realtime_label: "⚡ Real-time",
      realtime_tooltip: "Automatically translate after a short pause in typing (off by default)",
      realtime_waiting: "⚡ Translating live...",
      realtime_enabled_toast: "⚡ Real-time translation enabled",
      realtime_disabled_toast: "Real-time translation disabled",
      context_btn: "Context",
      context_title: "Translation Context & Guidance",
      context_hint: "Help the model understand the domain, audience, speaker gender, or situation.",
      save_preset: "+ Save preset",
      clear: "Clear",
      paste: "Paste",
      stop: "Stop",
      translate_btn: "Translate",
      output_placeholder: "Context-aware translation will stream here in real time...",
      ready_status: "Ready (100% local)",
      alternatives_btn: "Alternatives & nuances",
      speak_btn: "Listen",
      stop_audio: "Stop",
      copy: "Copy",
      tts_voices_title: "🔊 Offline Neural Voices (Text-to-Speech)",
      tts_voices_sub: "Sherpa-ONNX (Kokoro-82M + Piper VITS + Coqui/MMS) runs 100% offline. Download neural voices for the languages you want read aloud.",
      stt_models_title: "🎤 Offline Speech Recognition (ASR / Live Interpreter)",
      stt_models_sub: "Telegram TinyASR (ultra-light 30–37 MB packs, 5.6% SK / 5.3% CZ WER), NVIDIA Parakeet-TDT 0.6B v3 & Whisper Large-v3-Turbo run 100% locally for dictation and live translation.",
      live_btn: "Live",
      live_title: "Live Offline Interpreter",
      live_autospeak: "Auto-speak",
      live_twoway: "2-Way Auto",
      alt_title: "Alternative Phrasings & Contextual Nuances",
      alt_sub: "Click any alternative to adopt it as the main translation.",
      alt_loading: "Analyzing context, idioms, and alternatives locally...",
      alt_list_heading: "Alternative translations",
      nuances_heading: "Contextual & idiomatic notes",
      doc_title: "Offline Document & E-book Translation / Voice Reader (EPUB, PDF + OCR)",
      doc_sub: "Supports .epub (e-books), .pdf (text & scanned image-only PDFs via offline OCR up to 150 MB), .odt, .docx, images (.png, .jpg), .md, .txt, and .srt / .vtt subtitles. Files never leave your computer.",
      doc_uses_current: "Uses your currently selected languages, tone, context, glossary, and model:",
      drop_prompt: "Drag & drop a file here or click to browse",
      choose_file: "Choose file",
      translate_doc_btn: "Translate document",
      read_doc_btn: "🔊 Read aloud",
      reader_title: "🔊 Offline Document Voice Reader",
      reader_export_wav: "💾 Save .wav",
      doc_done: "Document translated",
      doc_view_translated: "Translation",
      doc_view_source: "Original",
      doc_view_source_ocr: "Recognized text (OCR)",
      doc_view_side: "Side by side",
      copied_source: "Copied text to clipboard",
      download_doc: "Download translated file",
      glossary_title: "Terminology Glossary",
      glossary_sub: "Enforce exact translations for technical terms, product names, or domain vocabulary — just like DeepL Glossary.",
      import_csv: "Import CSV",
      export_csv: "Export CSV",
      add_term: "+ Add",
      run_import: "Import rows",
      col_active: "Active",
      col_pair: "Languages",
      col_source: "Source term",
      col_target: "Target term",
      col_note: "Note",
      history_title: "Local History & Translation Memory",
      fav_only: "Favorites only ★",
      clear_tm: "Clear TM cache",
      clear_history: "Clear history",
      models_title: "Local Offline Models (Ollama)",
      models_sub: "Perfect Offline Translator strictly blocks cloud-routed models (:cloud) and runs exclusively on your local hardware.",
      refresh: "Refresh",
      installed_models: "Installed models",
      recommended_models: "Recommended offline translation models",
      pull_note: "One-time weight download requires internet; once downloaded, models run 100% offline permanently.",
      auto_detect: "Auto-detect",
      any_lang: "Any (*)",
      chars: "chars",
      words: "words",
      copied: "Copied translation to clipboard",
      translating: "Translating locally...",
      cached_hit: "⚡ Translation Memory",
      use_model: "Use model",
      active_model: "Active",
      download_model: "Pull into Ollama",
      installed: "Installed",
      blocked_cloud: "Blocked (Cloud)",
      embedding_only: "Embedding only",
      dedicated_mt: "Dedicated MT",
      context_llm: "Context LLM",
      donate_btn: "Donate",
      donate_title: "⚡ Support Perfect Offline Translator",
      donate_sub: "100% free, open-source, zero telemetry. Support independent development privately via Bitcoin Lightning (AlbyHub), Monero, or Shielded Zcash:",
      copy_address: "Copy address",
      open_wallet: "Open wallet",
      source_placeholder: "Type or paste text to translate... (Ctrl+Enter for instant translation)",
      context_placeholder: "e.g., Dialogue between two engineers, informal tone; translate 'branch' as 'vetva'...",
      gloss_src_ph: "Source term (e.g. deployment)",
      gloss_tgt_ph: "Target term (e.g. nasadenie)",
      gloss_note_ph: "Note (optional)",
      history_search_ph: "Search translations...",
      tts_search_ph: "Filter voices (English, Slovak, German, Kokoro)...",
      dictate_tooltip: "Dictate by voice (100% offline)",
      speak_src_tooltip: "Read source text aloud (100% offline)",
      photo_scan_tooltip: "Scan photo with camera (100% offline OCR → translate)",
      photo_upload_tooltip: "Upload photo to OCR & translate (100% offline)",
      photo_upload_btn: "🖼️ Upload photo",
      photo_input_label: "📷 Photo OCR input",
      photo_ocr_running: "Running 100% offline OCR & language detection...",
      photo_ocr_empty: "No readable text detected in the photo.",
      camera_modal_title: "📷 Scan Photo (100% Offline OCR)",
      camera_modal_sub: "Point your camera at text, a sign, or a document — OCR, language detection, and translation run 100% locally.",
      camera_capture_btn: "📸 Capture & Translate",
      camera_unavailable: "Camera is unavailable or permission was denied — you can upload a photo from disk below.",
      no_local_model: "(No local model installed)",
      stopped_by_user: "Stopped by user",
      ollama_offline_msg: "Local Ollama server is not running on 127.0.0.1:11434. Install Ollama (https://ollama.com/download) or start it with: ollama serve",
      ollama_host_title: "🔌 Self-hosted Ollama instance",
      ollama_host_sub: "Point the app at an existing Ollama on your LAN/another machine instead of 127.0.0.1:11434. Leave blank for the local daemon. Requires the box below.",
      ollama_host_remote: "Allow non-local (LAN/remote) Ollama host",
      ollama_host_save: "Save & Connect",
      ollama_apikey_label: "API key",
      ollama_apikey_hint: "Leave blank to keep the current key. A saved key is never sent back to the browser.",
      ollama_apikey_saved: "••••• key saved",
      ollama_apikey_savetitle: "API key for Ollama behind an auth proxy",
      ollama_host_saved: "⚙️ Ollama settings saved",
      ollama_remote_saved: "🔌 Connected to self-hosted Ollama",
      ollama_host_error: "Failed to save Ollama settings",
      backend_title: "🔀 Translation backend (inference)",
      backend_sub: "Translation runs through local Ollama (100% offline) or an OpenAI-compatible API (local llama-server / vLLM / LM Studio or your own remote server). OpenAI-compatible APIs cannot pull models — they only recommend a local model to pull via Ollama.",
      backend_ollama: "Ollama (local / self-hosted)",
      backend_openai: "OpenAI-compatible API",
      openai_base_title: "🌐 OpenAI-compatible API",
      openai_base_sub: "API endpoint (local llama-server / vLLM / LM Studio, or explicitly entered OpenAI / OpenRouter / Groq URL). Defaults to local loopback 127.0.0.1:8080/v1.",
      openai_base_label: "API base URL",
      openai_model_label: "Model",
      openai_model_placeholder: "leave blank to auto-pick",
      openai_apikey_hint: "Leave blank to keep the current key. A saved key is never sent back to the browser.",
      openai_save: "Save backend",
      openai_saved: "⚙️ Backend saved",
      openai_save_error: "Failed to save backend",
      openai_pull_unavailable: "An OpenAI-compatible API cannot pull models. Switch to Ollama in Settings and pull the model there.",
      backend_unreachable_msg: "Local Perfect Offline Translator server is unreachable (it may have been closed). Please restart the app (e.g. perfect-offline-translator).",
      glossary_empty: "No glossary terms yet. Add your first term above.",
      history_empty: "No history entries yet.",
      settings_title: "⚙️ Settings",
      theme_section_title: "Theme",
      theme_onboard_title: "Choose your theme",
      theme_onboard_sub: "Pick your preferred workspace look — you can switch anytime in Settings.",
      theme_carbon_name: "Carbon",
      theme_carbon_desc: "Pure OLED black • Crisp white text",
      theme_snow_name: "Snow",
      theme_snow_desc: "Pure white • Jet black text",
      theme_cypher_name: "Neon Cypherpunk",
      theme_cypher_desc: "Obsidian terminal • Neon green & cyan glow",
      continue_btn: "Continue",
      network_lock_title: "🔒 Offline Network Lockdown",
      network_lock_sub: "Blocks all model, TTS, and ASR downloads inside the app once your offline packs are ready.",
      network_lock_active: "🔒 AIR-GAPPED • NETWORK LOCKED",
      hotkey_setting_title: "⚡ Quick-Translate Hotkey (Ctrl+C+C)",
      hotkey_setting_sub: "Off by default. When enabled, pressing Ctrl+C twice quickly (Cmd+C+C on macOS) in any app opens an offline translation popup.",
      hotkey_enabled_toast: "⚡ Ctrl+C+C quick-translate enabled",
      hotkey_disabled_toast: "Ctrl+C+C quick-translate disabled",
      update_check_title: "🔔 Check for updates on start",
      update_check_sub: "Off by default. When enabled, the app asks GitHub once per start whether a newer version exists. No text or personal data is sent. Blocked by Offline Network Lockdown.",
      update_check_enabled_toast: "🔔 Update check enabled",
      update_check_disabled_toast: "Update check disabled",
      update_banner_text: "A new version {latest} is available (you have {current}).",
      update_banner_link: "Download update",
      update_up_to_date_toast: "✓ You have the latest version ({current})",
      plugin_tip_title: "⚡ Highlight-to-Translate Plugin",
      plugin_tip_body: "Load the bundled browser-extension/ in Chrome, Brave, Edge, or Firefox (or run our Linux/macOS/Windows helper) to translate highlighted text on any webpage or app 100% offline.",
      vulgar_mode_title: "🔥 Vulgar Mode (18+ Optional • 9 Dialects)",
      vulgar_mode_sub: "Off by default. Adds 9 vulgar dialects (Slovak Generic, Záhorie & Eastern, Ostrava & Prague Czech, US & UK English, Spain & LatAm Spanish) backed by an optional custom-trained 100% offline 4B GGUF model (~1.96 GB).",
      vulgar_install_btn: "⬇ Download & Install Vulgar 4B Model (~1.96 GB)",
      vulgar_installed_ok: "✓ Custom 9-Dialect Vulgar 4B model is installed 100% offline",
      vulgar_enabled_toast: "🔥 Vulgar Mode (9 dialects) enabled",
      vulgar_disabled_toast: "Vulgar Mode disabled",
    },
  };

  function normalizeTheme(raw) {
    if (raw === "snow" || raw === "light") return "snow";
    if (raw === "cypherpunk") return "cypherpunk";
    return "carbon";
  }

  const savedThemeV14 = localStorage.getItem("ll_theme_v14");
  const state = {
    uiLang: localStorage.getItem("ll_ui_lang") || ((navigator.language || "en").toLowerCase().startsWith("sk") ? "sk" : "en"),
    theme: normalizeTheme(savedThemeV14 || localStorage.getItem("ll_theme") || "carbon"),
    needsThemeOnboarding: !savedThemeV14,
    networkLockdown: false,
    backend: "ollama",
    doubleCopyHotkey: false,
    updateCheck: false,
    vulgarMode: false,
    vulgarModelInstalled: false,
    vulgarLanguages: [],
    vulgarInstalling: false,
    updateInfo: null,
    hotkeySupported: false,
    ocrAvailable: false,
    ttsInstalledCount: 0,
    languages: [],
    tones: [],
    presets: [],
    models: [],
    recommendedModels: [],
    selectedModel: localStorage.getItem("ll_model") || "",
    lastResult: null,
    detectedLang: null,
    abortCtrl: null,
    realtimeTranslate: localStorage.getItem("ll_realtime_translate") === "1",
    realtimeTimer: null,
    translateSeq: 0,
    lastTranslatedSig: "",
    selectedDocFile: null,
    lastDocJobId: null,
    lastDocTargetLang: "sk",
    docJob: null,
    docView: localStorage.getItem("ll_doc_view") || "translated",
    reader: {
      filename: "",
      sections: [],
      index: 0,
      playing: false,
      paused: false,
      lang: "sk",
      speed: 1.0,
      audio: null,
      audioUrl: null,
      prefetchKey: null,
      prefetchPromise: null,
      abortCtrl: null,
      runToken: 0,
    },
    detectTimer: null,
    ttsVoices: [],
    ttsSherpaAvailable: false,
    ttsOsFallback: null,
    activeAudio: null,
    activeAudioUrl: null,
    speakingBtnId: null,
    sttModels: [],
    sttSherpaAvailable: false,
    sttInstalledCount: 0,
    isDictating: false,
    isLiveActive: false,
    liveSession: null,
    dictateSession: null,
    liveTurns: [],
    ttsPlayingForLiveMute: false,
    sourcePhotoUrl: null,
    cameraStream: null,
    isScanningPhoto: false,
  };

  const $ = (id) => document.getElementById(id);

  function t(key) {
    return (I18N[state.uiLang] && I18N[state.uiLang][key]) || I18N.sk[key] || key;
  }

  function showToast(msg) {
    const el = $("toast");
    el.textContent = msg;
    el.classList.remove("hidden");
    clearTimeout(el._timer);
    el._timer = setTimeout(() => el.classList.add("hidden"), 2800);
  }

  function showBanner(msg) {
    const el = $("alert-banner");
    if (!msg) {
      el.classList.add("hidden");
      return;
    }
    el.textContent = msg;
    el.classList.remove("hidden");
  }

  function renderUpdateBanner() {
    const el = $("update-banner");
    const info = state.updateInfo;
    if (!el) return;
    if (!info || !info.update_available) {
      el.classList.add("hidden");
      return;
    }
    $("update-banner-text").textContent = t("update_banner_text")
      .replace("{latest}", `v${info.latest}`)
      .replace("{current}", `v${info.current}`);
    $("update-banner-link").href = info.url;
    el.classList.remove("hidden");
  }

  async function checkForUpdate(announceUpToDate) {
    if (!state.updateCheck || state.networkLockdown) return;
    try {
      const r = await fetch("/api/update/check");
      if (!r.ok) return;
      const info = await r.json();
      if (!info.checked) return;
      state.updateInfo = info;
      renderUpdateBanner();
      if (announceUpToDate && !info.update_available) {
        showToast(t("update_up_to_date_toast").replace("{current}", `v${info.current}`));
      }
    } catch (_) {}
  }

  const THEME_ORDER = ["carbon", "snow", "cypherpunk"];
  const THEME_LABELS = { carbon: "Carbon", snow: "Snow", cypherpunk: "Cypherpunk" };

  function applyTheme(theme, persistV14 = false) {
    const norm = normalizeTheme(theme);
    state.theme = norm;
    localStorage.setItem("ll_theme", norm);
    if (persistV14) {
      localStorage.setItem("ll_theme_v14", norm);
      state.needsThemeOnboarding = false;
    }
    document.documentElement.setAttribute("data-theme", norm);
    const tBtn = $("theme-btn");
    if (tBtn) tBtn.textContent = THEME_LABELS[norm] || "Carbon";
    document.querySelectorAll("[data-pick-theme]").forEach((card) => {
      card.classList.toggle("selected", card.getAttribute("data-pick-theme") === norm);
    });
  }

  function updateSettingsReadinessUI() {
    const setPill = (id, label, ok) => {
      const el = $(id);
      if (!el) return;
      el.textContent = ok ? `✓ ${label}` : `· ${label}`;
      el.classList.toggle("ok", !!ok);
    };
    setPill("ready-llm", "LLM", state.models.some((m) => m.usable));
    setPill("ready-tts", "TTS", state.ttsInstalledCount > 0 || state.ttsVoices.some((v) => v.installed));
    setPill("ready-asr", "ASR", state.sttInstalledCount > 0);
    setPill("ready-ocr", "OCR", state.ocrAvailable);

    const cb = $("network-lockdown-cb");
    if (cb) cb.checked = !!state.networkLockdown;
    const card = $("lockdown-card");
    if (card) card.classList.toggle("locked", !!state.networkLockdown);
    const lbl = $("lockdown-label");
    if (lbl) lbl.textContent = state.networkLockdown ? t("network_lock_active") : t("network_lock_title");

    const ucCb = $("update-check-cb");
    if (ucCb) ucCb.checked = !!state.updateCheck;

    const vCb = $("vulgar-mode-cb");
    if (vCb) vCb.checked = !!state.vulgarMode;
    const vAct = $("vulgar-model-actions");
    if (vAct) vAct.classList.toggle("hidden", !state.vulgarMode);
    const vBtn = $("vulgar-install-btn");
    const vSt = $("vulgar-model-status");
    if (vBtn && vSt) {
      if (state.vulgarModelInstalled) {
        vBtn.classList.add("hidden");
        vSt.textContent = t("vulgar_installed_ok");
        vSt.style.color = "var(--success)";
      } else {
        vBtn.classList.remove("hidden");
        vBtn.disabled = !!state.vulgarInstalling || !!state.networkLockdown;
        if (!state.vulgarInstalling) {
          vSt.textContent = "";
          vSt.style.color = "";
        }
      }
    }

    const hkCb = $("double-copy-hotkey-cb");
    if (hkCb) hkCb.checked = !!state.doubleCopyHotkey;
    const hkCard = $("hotkey-card");
    if (hkCard) hkCard.classList.toggle("hidden", !state.hotkeySupported && !state.doubleCopyHotkey);
  }

  function suppressSelfCopy(text) {
    if (!state.doubleCopyHotkey || !text || !text.trim()) return;
    fetch("/api/hotkey/suppress", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ text: text.slice(0, 6000) }),
      keepalive: true,
    }).catch(() => {});
  }

  function applyI18n() {
    document.documentElement.lang = state.uiLang;
    $("ui-lang-btn").textContent = state.uiLang.toUpperCase();
    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const k = el.getAttribute("data-i18n");
      el.textContent = t(k);
    });
    renderUpdateBanner();
    document.querySelectorAll("[data-i18n-placeholder]").forEach((el) => {
      const k = el.getAttribute("data-i18n-placeholder");
      el.setAttribute("placeholder", t(k));
    });
    document.querySelectorAll("[data-i18n-title]").forEach((el) => {
      const k = el.getAttribute("data-i18n-title");
      el.setAttribute("title", t(k));
    });
    populateLanguages();
    populateTones();
    renderPresets();
    updateCounts();
    renderDocResult();
    renderModels();
    updateDocSummary();
  }

  function langLabel(lang) {
    return state.uiLang === "sk" ? lang.name_sk : lang.name_en;
  }

  function populateLanguages() {
    const srcSel = $("source-lang");
    const tgtSel = $("target-lang");
    const gSrc = $("gloss-src-lang");
    const gTgt = $("gloss-tgt-lang");
    const rLang = $("reader-lang");
    const prevSrc = srcSel.value || localStorage.getItem("ll_src_lang") || "auto";
    const prevTgt = tgtSel.value || localStorage.getItem("ll_tgt_lang") || "en";
    const prevGSrc = gSrc.value || "*";
    const prevGTgt = gTgt.value || "*";
    const prevRLang = (rLang && rLang.value) || state.reader.lang || "sk";

    srcSel.textContent = "";
    tgtSel.textContent = "";
    gSrc.textContent = "";
    gTgt.textContent = "";
    if (rLang) rLang.textContent = "";

    const addOpt = (sel, val, label) => {
      const o = document.createElement("option");
      o.value = val;
      o.textContent = label;
      sel.appendChild(o);
    };

    addOpt(srcSel, "auto", `✦ ${t("auto_detect")}`);
    addOpt(gSrc, "*", t("any_lang"));
    addOpt(gTgt, "*", t("any_lang"));

    if (state.vulgarMode && state.vulgarLanguages.length > 0) {
      state.vulgarLanguages.forEach((vl) => {
        addOpt(tgtSel, vl.code, langLabel(vl));
      });
    }

    state.languages.forEach((l) => {
      const lbl = langLabel(l);
      addOpt(srcSel, l.code, lbl);
      addOpt(tgtSel, l.code, lbl);
      addOpt(gSrc, l.code, `${lbl} (${l.code})`);
      addOpt(gTgt, l.code, `${lbl} (${l.code})`);
      if (rLang) addOpt(rLang, l.code, `${lbl} (${l.code})`);
    });

    srcSel.value = prevSrc;
    tgtSel.value = prevTgt;
    gSrc.value = prevGSrc;
    gTgt.value = prevGTgt;
    if (rLang) rLang.value = prevRLang;
  }

  function populateTones() {
    const sel = $("tone-select");
    const prev = sel.value || localStorage.getItem("ll_tone") || "neutral";
    sel.textContent = "";
    state.tones.forEach((tone) => {
      const o = document.createElement("option");
      o.value = tone.id;
      o.textContent = state.uiLang === "sk" ? tone.label_sk : tone.label_en;
      sel.appendChild(o);
    });
    sel.value = prev;
  }

  function populateModelPicker() {
    const sel = $("model-select");
    const usable = state.models.filter((m) => m.usable);
    sel.textContent = "";
    if (usable.length === 0) {
      const o = document.createElement("option");
      o.value = "";
      o.textContent = t("no_local_model");
      sel.appendChild(o);
      return;
    }
    usable.forEach((m) => {
      const o = document.createElement("option");
      o.value = m.name;
      const tag = m.is_translation_specialized ? "⚡ " : "";
      o.textContent = `${tag}${m.name} (${m.size_gb} GB)`;
      sel.appendChild(o);
    });
    if (usable.some((m) => m.name === state.selectedModel)) {
      sel.value = state.selectedModel;
    } else {
      state.selectedModel = usable[0].name;
      sel.value = state.selectedModel;
    }
    localStorage.setItem("ll_model", state.selectedModel);
  }

  const BUILTIN_PRESET_L10N = {
    "IT / Docs": {
      en: {
        name: "IT / Docs",
        note: "Technical software documentation. Keep function names, API endpoints, and standard IT terminology accurate and natural.",
      },
      sk: {
        name: "IT / Dokumentácia",
        note: "Technická softvérová dokumentácia. Zachovaj názvy funkcií, API endpointy a bežné IT termíny v prirodzenej odbornej podobe.",
      },
    },
    "Business Email (Formal)": {
      en: {
        name: "Business Email (Formal)",
        note: "Official business communication with a client. Polite, concise, and professional formal register.",
      },
      sk: {
        name: "Biznis e-mail (vykanie)",
        note: "Oficiálna firemná komunikácia s klientom. Zdvorilé, vecné a profesionálne vykanie.",
      },
    },
    "Legal Contract": {
      en: {
        name: "Legal Contract",
        note: "Contractual or legal document. Maintain strict precision of obligations, clauses, and terminology without simplifying.",
      },
      sk: {
        name: "Právna zmluva",
        note: "Zmluvný alebo právny dokument. Absolútna presnosť záväzkov, podmienok a pojmov bez zjednodušovania.",
      },
    },
    "Games / Dialogue (Informal)": {
      en: {
        name: "Games / Dialogue (Informal)",
        note: "Natural conversational dialogue between characters in a game or film. Preserve emotion, slang, and pacing.",
      },
      sk: {
        name: "Hry / Dialóg (tykanie)",
        note: "Prirodzený hovorový dialóg medzi postavami v hre alebo filme. Zachovaj emóciu, slang a tempo reči.",
      },
    },
  };
  const LEGACY_PRESET_ALIAS = {
    "IT / Dokumentácia": "IT / Docs",
    "Biznis e-mail (vykanie)": "Business Email (Formal)",
    "Právna zmluva": "Legal Contract",
    "Hry / Dialóg (tykanie)": "Games / Dialogue (Informal)",
  };

  function localizePreset(p) {
    const canonical = BUILTIN_PRESET_L10N[p.name] ? p.name : LEGACY_PRESET_ALIAS[p.name];
    if (canonical && BUILTIN_PRESET_L10N[canonical]) {
      const entry = BUILTIN_PRESET_L10N[canonical][state.uiLang === "sk" ? "sk" : "en"];
      return { name: entry.name, tone: p.tone, context_note: entry.note };
    }
    return p;
  }

  function localizeDocProgress(msg) {
    if (!msg) return t("translating");
    if (state.uiLang !== "sk") return msg;
    if (msg === "Translating text document...") return "Prekladám textový dokument...";
    if (msg === "Done") return "Hotovo";
    if (msg === "Document translation complete") return "Preklad dokumentu dokončený";
    if (msg === "Running 100% offline OCR on image...") return "Spúšťam 100 % offline OCR na obrázku...";
    if (msg === "Translating OCR text locally...") return "Prekladám OCR text lokálne...";
    if (msg.startsWith("Paragraph ")) return msg.replace("Paragraph ", "Odsek ");
    if (msg.startsWith("Page ")) return msg.replace("Page ", "Strana ");
    if (msg.startsWith("Subtitle ")) return msg.replace("Subtitle ", "Titulok ");
    if (msg.startsWith("OCR scanned PDF page ")) return msg.replace("OCR scanned PDF page ", "OCR naskenovanej strany PDF ");
    return msg;
  }

  function renderPresets() {
    const wrap = $("preset-chips");
    wrap.textContent = "";
    state.presets.forEach((rawPreset) => {
      const p = localizePreset(rawPreset);
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "chip";
      btn.textContent = p.name;
      btn.title = p.context_note;
      btn.addEventListener("click", () => {
        $("context-note-input").value = p.context_note;
        $("tone-select").value = p.tone;
        updateContextDot();
        updateDocSummary();
        showToast(`${state.uiLang === "sk" ? "Profil" : "Preset"}: ${p.name}`);
      });
      wrap.appendChild(btn);
    });
  }

  function updateContextDot() {
    const hasCtx = $("context-note-input").value.trim().length > 0;
    $("context-active-dot").classList.toggle("hidden", !hasCtx);
  }

  function updateCounts() {
    const txt = $("source-text").value;
    const words = txt.trim() ? txt.trim().split(/\s+/).length : 0;
    $("char-count").textContent = `${txt.length} ${t("chars")}`;
    $("word-count").textContent = `${words} ${t("words")}`;
  }

  function updateDocSummary() {
    const src = $("source-lang").value;
    const tgt = $("target-lang").value;
    const tone = $("tone-select").value;
    const model = state.selectedModel || "—";
    $("doc-active-summary").textContent = ` ${src.toUpperCase()} → ${tgt.toUpperCase()} • ${tone} • ${model}`;
  }

  async function bootstrap() {
    try {
      const res = await fetch("/api/bootstrap");
      const data = await res.json();
      state.languages = data.languages || [];
      state.tones = data.tones || [];
      state.presets = data.presets || [];
      state.models = data.models || [];
      state.recommendedModels = data.recommended_models || [];
      if (!state.selectedModel && data.default_model) {
        state.selectedModel = data.default_model;
      }

      if (data.desktop_managed) {
        startDesktopLifecycleHeartbeat();
      }
      state.networkLockdown = !!data.network_lockdown;
      state.backend = data.backend || "ollama";
      applyBackendUI(state.backend);
      state.doubleCopyHotkey = !!data.double_copy_hotkey;
      state.updateCheck = !!data.update_check;
      state.vulgarMode = !!data.vulgar_mode;
      state.vulgarModelInstalled = !!data.vulgar_model_installed;
      state.vulgarLanguages = data.vulgar_languages || [];
      state.hotkeySupported = !!data.hotkey_supported;
      state.ocrAvailable = !!(data.ocr && data.ocr.available);
      state.ttsInstalledCount = data.tts_installed_count || 0;
      state.sttInstalledCount = data.stt_installed_count || 0;
      updateSettingsReadinessUI();
      checkForUpdate(false);

      const badge = $("offline-status-badge");
      if (data.ollama && data.ollama.online) {
        badge.classList.remove("offline-error");
        const isOpenAi = (data.backend || data.ollama.backend) === "openai";
        const hostStr = String(data.ollama.host || "");
        const isLocalHost = /^https?:\/\/(127\.0\.0\.1|localhost|\[::1\])(?::\d+)?(\/|$)/i.test(hostStr);
        if (state.networkLockdown) {
          $("offline-badge-text").textContent = t("network_lock_active");
        } else if (isOpenAi) {
          $("offline-badge-text").textContent = isLocalHost
            ? "100% Offline • OpenAI API (Local)"
            : `OpenAI API • ${hostStr.replace(/^https?:\/\//i, "").split("/")[0]}`;
        } else {
          $("offline-badge-text").textContent = `100% Offline • Ollama ${data.ollama.version}`;
        }
        showBanner("");
      } else {
        badge.classList.add("offline-error");
        const isOpenAi = (data.backend || (data.ollama && data.ollama.backend)) === "openai";
        $("offline-badge-text").textContent = isOpenAi ? "OpenAI API offline" : "Ollama offline";
        const host = (data.ollama && data.ollama.host) || "127.0.0.1:11434";
        showBanner(
          isOpenAi
            ? ((data.ollama && data.ollama.error) || `OpenAI-compatible endpoint unreachable (${host})`)
            : t("ollama_offline_msg").replace("127.0.0.1:11434", host)
        );
      }

      $("glossary-count-badge").textContent = (data.stats && data.stats.glossary_entries) || 0;
      populateLanguages();
      populateTones();
      populateModelPicker();
      renderPresets();
      renderModels();
      updateDocSummary();
      loadGlossary();
      loadHistory();
      loadSttModels();
    } catch (err) {
      showBanner(
        state.uiLang === "sk"
          ? `Chyba pripojenia na lokálny server: ${err.message}`
          : `Failed to connect to local server: ${err.message}`
      );
    }
  }

  // ---- Auto Language Detection ----
  async function runDetect() {
    const text = $("source-text").value.trim();
    const badge = $("detected-badge");
    if (!text || $("source-lang").value !== "auto") {
      badge.classList.add("hidden");
      state.detectedLang = null;
      return;
    }
    try {
      const r = await fetch("/api/detect", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ text }),
      });
      const d = await r.json();
      if (d.code && d.confidence > 0.3) {
        state.detectedLang = d.code;
        const name = state.uiLang === "sk" ? d.name_sk : d.name_en;
        badge.textContent = `${name} (${Math.round(d.confidence * 100)}%)`;
        badge.classList.remove("hidden");
        // Smart target auto-switch if detected == target
        if ($("target-lang").value === d.code) {
          $("target-lang").value = d.code === "sk" ? "en" : "sk";
          updateDocSummary();
        }
      } else {
        badge.classList.add("hidden");
      }
    } catch (_) {}
  }

  // ---- Streaming Translation & Opt-In Real-Time Mode ----
  function currentTranslationSignature() {
    const text = ($("source-text").value || "").trim();
    return [
      text,
      $("source-lang").value,
      $("target-lang").value,
      state.selectedModel || "",
      $("tone-select").value,
      $("context-note-input").value.trim(),
      $("preserve-code-cb").checked ? "1" : "0",
    ].join("\u0001");
  }

  function scheduleRealtimeTranslate(delayMs = 650) {
    clearTimeout(state.realtimeTimer);
    if (!state.realtimeTranslate) return;
    const text = ($("source-text").value || "").trim();
    if (!text) {
      if (state.abortCtrl) {
        state.translateSeq += 1;
        state.abortCtrl.abort();
      }
      state.lastTranslatedSig = "";
      $("target-output").innerHTML = `<span class="placeholder-text">${t("output_placeholder")}</span>`;
      $("translation-telemetry").innerHTML = `<span class="muted">${t("ready_status")}</span>`;
      return;
    }
    const sig = currentTranslationSignature();
    if (sig === state.lastTranslatedSig) return;
    if (!state.abortCtrl) {
      $("translation-telemetry").innerHTML = `<span class="muted">${t("realtime_waiting")}</span>`;
    }
    state.realtimeTimer = setTimeout(() => {
      if (!state.realtimeTranslate) return;
      if (!($("source-text").value || "").trim()) return;
      if (currentTranslationSignature() === state.lastTranslatedSig) return;
      translateNow({ fromRealtime: true });
    }, delayMs);
  }

  async function translateNow(opts = {}) {
    const fromRealtime = !!(opts && opts.fromRealtime);
    clearTimeout(state.realtimeTimer);
    const text = $("source-text").value;
    if (!text.trim()) {
      if (!fromRealtime) {
        showToast(state.uiLang === "sk" ? "Zadajte text na preklad." : "Enter text to translate.");
      }
      return;
    }

    const reqSeq = ++state.translateSeq;
    const reqSig = currentTranslationSignature();
    if (state.abortCtrl) {
      state.abortCtrl.abort();
    }
    const ctrl = new AbortController();
    state.abortCtrl = ctrl;

    const outputEl = $("target-output");
    const teleEl = $("translation-telemetry");
    const altPanel = $("alternatives-panel");
    altPanel.classList.add("hidden");
    $("alternatives-btn").classList.add("hidden");
    $("fav-btn").classList.add("hidden");
    $("applied-glossary-pill").classList.add("hidden");

    if (!fromRealtime || !outputEl.textContent.trim()) {
      outputEl.textContent = "";
    }
    outputEl.classList.add("streaming");
    $("translate-btn").disabled = !fromRealtime;
    $("stop-btn").classList.remove("hidden");
    teleEl.innerHTML = `<span>${fromRealtime ? t("realtime_waiting") : t("translating")}</span>`;

    const payload = {
      text,
      source_lang: $("source-lang").value,
      target_lang: $("target-lang").value,
      model: state.selectedModel || null,
      tone: $("tone-select").value,
      context_note: $("context-note-input").value.trim(),
      preserve_code: $("preserve-code-cb").checked,
      use_saved_glossary: true,
      use_cache: true,
      save_history: !fromRealtime,
    };

    try {
      const resp = await fetch("/api/translate/stream", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
        signal: ctrl.signal,
      });

      if (reqSeq !== state.translateSeq) return;

      if (!resp.ok) {
        const errData = await resp.json().catch(() => ({ error: resp.statusText }));
        throw new Error(errData.error || `HTTP ${resp.status}`);
      }

      const reader = resp.body.getReader();
      const decoder = new TextDecoder("utf-8");
      let buffer = "";
      let accumulated = "";

      while (true) {
        const { done, value } = await reader.read();
        if (done) break;
        if (reqSeq !== state.translateSeq) {
          try { reader.cancel(); } catch (_) {}
          return;
        }
        buffer += decoder.decode(value, { stream: true });
        const events = buffer.split("\n\n");
        buffer = events.pop() || "";

        for (const chunk of events) {
          if (reqSeq !== state.translateSeq) return;
          const line = chunk.split("\n").find((l) => l.startsWith("data: "));
          if (!line) continue;
          const ev = JSON.parse(line.slice(6));

          if (ev.type === "meta") {
            if (ev.detected_lang && $("source-lang").value === "auto") {
              const langObj = state.languages.find((l) => l.code === ev.detected_lang);
              if (langObj) {
                $("detected-badge").textContent = `${langLabel(langObj)}`;
                $("detected-badge").classList.remove("hidden");
              }
            }
            const gCount = ev.applied_glossary ? Object.keys(ev.applied_glossary).length : 0;
            if (gCount > 0) {
              const pill = $("applied-glossary-pill");
              pill.textContent = `${state.uiLang === "sk" ? "Glosár" : "Glossary"}: ${gCount}`;
              pill.title = Object.entries(ev.applied_glossary)
                .map(([k, v]) => `${k} → ${v}`)
                .join("\n");
              pill.classList.remove("hidden");
            }
          } else if (ev.type === "chunk_start" && ev.total > 1) {
            teleEl.textContent = `${t("translating")} (${ev.index}/${ev.total})`;
          } else if (ev.type === "token") {
            accumulated += ev.text;
            outputEl.textContent = accumulated;
          } else if (ev.type === "done") {
            const res = ev.result;
            state.lastResult = res;
            state.lastTranslatedSig = reqSig;
            outputEl.textContent = res.translated_text;
            const sec = (res.duration_ms / 1000).toFixed(2);
            teleEl.textContent = "";
            if (res.from_cache) {
              const chip = document.createElement("span");
              chip.className = "info-chip";
              chip.textContent = `${t("cached_hit")} (${res.duration_ms} ms)`;
              teleEl.appendChild(chip);
            } else {
              const s1 = document.createElement("span");
              s1.textContent = `${sec}s`;
              const sep1 = document.createElement("span");
              sep1.className = "sep";
              sep1.textContent = "•";
              const s2 = document.createElement("span");
              s2.textContent = `${res.tokens_per_sec} tok/s`;
              teleEl.append(s1, sep1, s2);
            }
            const sep2 = document.createElement("span");
            sep2.className = "sep";
            sep2.textContent = "•";
            const mSpan = document.createElement("span");
            mSpan.textContent = res.model || "";
            teleEl.append(sep2, mSpan);
            if (res.translated_text.trim()) {
              $("alternatives-btn").classList.remove("hidden");
              if (res.history_id) {
                const favBtn = $("fav-btn");
                favBtn.textContent = "☆";
                favBtn.classList.remove("fav-active", "hidden");
              }
            }
            if (!fromRealtime) {
              loadHistory();
            }
          } else if (ev.type === "error") {
            throw new Error(ev.error);
          }
        }
      }
    } catch (err) {
      if (reqSeq !== state.translateSeq) return;
      if (err.name === "AbortError") {
        teleEl.textContent = "";
        const sp = document.createElement("span");
        sp.className = "muted";
        sp.textContent = t("stopped_by_user");
        teleEl.appendChild(sp);
      } else {
        outputEl.textContent = "";
        const rawMsg = (err && err.message) ? String(err.message) : String(err || "Error");
        const isFetchDown = (err && err.name === "TypeError") || /failed to fetch|networkerror|load failed/i.test(rawMsg);
        const friendlyMsg = isFetchDown ? t("backend_unreachable_msg") : rawMsg;
        showBanner(friendlyMsg);
        teleEl.textContent = "";
        const sp = document.createElement("span");
        sp.style.color = "var(--danger)";
        sp.textContent = friendlyMsg;
        teleEl.appendChild(sp);
      }
    } finally {
      if (reqSeq === state.translateSeq) {
        outputEl.classList.remove("streaming");
        $("translate-btn").disabled = false;
        $("stop-btn").classList.add("hidden");
        if (state.abortCtrl === ctrl) {
          state.abortCtrl = null;
        }
      }
    }
  }

  // ---- Alternatives & Nuances ----
  async function loadAlternatives() {
    if (!state.lastResult || !state.lastResult.translated_text) return;
    const panel = $("alternatives-panel");
    const loading = $("alternatives-loading");
    const content = $("alternatives-content");
    panel.classList.remove("hidden");
    loading.classList.remove("hidden");
    content.classList.add("hidden");

    try {
      const resp = await fetch("/api/alternatives", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          source_text: $("source-text").value,
          primary_translation: state.lastResult.translated_text,
          source_lang: state.lastResult.source_lang,
          target_lang: state.lastResult.target_lang,
          model: state.selectedModel || null,
          context_note: $("context-note-input").value.trim(),
          ui_lang: state.uiLang,
        }),
      });
      const data = await resp.json();
      if (!resp.ok) throw new Error(data.error || "Failed");

      const altList = $("alternatives-list");
      const nList = $("nuances-list");
      altList.innerHTML = "";
      nList.innerHTML = "";

      (data.alternatives || []).forEach((a) => {
        const card = document.createElement("div");
        card.className = "alt-card";
        card.innerHTML = `<span class="alt-style"></span><div class="alt-text"></div>`;
        card.querySelector(".alt-style").textContent =
          a.style || (state.uiLang === "sk" ? "Alternatíva" : "Alternative");
        card.querySelector(".alt-text").textContent = a.translation || "";
        card.addEventListener("click", () => {
          $("target-output").textContent = a.translation;
          state.lastResult.translated_text = a.translation;
          showToast(state.uiLang === "sk" ? "Alternatíva použitá" : "Alternative adopted");
        });
        altList.appendChild(card);
      });

      if ((data.nuances || []).length === 0) {
        nList.innerHTML = `<div class="muted small">—</div>`;
      } else {
        data.nuances.forEach((n) => {
          const card = document.createElement("div");
          card.className = "nuance-card";
          card.innerHTML = `<strong></strong><span></span>`;
          card.querySelector("strong").textContent = n.source_phrase || "";
          card.querySelector("span").textContent = n.explanation || "";
          nList.appendChild(card);
        });
      }

      loading.classList.add("hidden");
      content.classList.remove("hidden");
    } catch (err) {
      loading.textContent = `${state.uiLang === "sk" ? "Chyba" : "Error"}: ${err.message}`;
    }
  }

  // ---- Document Translation ----
  function setSelectedDoc(file) {
    if (!file) return;
    state.selectedDocFile = file;
    $("doc-filename").textContent = file.name;
    $("doc-filesize").textContent = ` (${(file.size / 1024).toFixed(1)} KB)`;
    $("doc-selected-bar").classList.remove("hidden");
    $("doc-result-wrap").classList.add("hidden");
    state.docJob = null;
  }

  function docTruncationNotice(shown, total, isSource) {
    const s = shown.toLocaleString();
    const tot = (total || 0).toLocaleString();
    if (isSource) {
      return state.uiLang === "sk"
        ? `Zobrazených prvých ${s} z ${tot} znakov pôvodného textu.`
        : `Showing first ${s} of ${tot} characters of the source text.`;
    }
    return state.uiLang === "sk"
      ? `Zobrazených prvých ${s} z ${tot} znakov — kompletný preklad získate kliknutím na Stiahnuť.`
      : `Showing first ${s} of ${tot} characters — click Download for the full file.`;
  }

  // Shows the finished document as translation, source (OCR output for scans) or both side by side.
  function renderDocResult() {
    const job = state.docJob;
    if (!job) return;
    const srcLabel = t(job.source_ocr_used ? "doc_view_source_ocr" : "doc_view_source");
    $("doc-view-source-btn").textContent = srcLabel;
    $("doc-compare-head-source").textContent = srcLabel;

    const pairs = Array.isArray(job.preview_pairs) ? job.preview_pairs : [];
    const hasSource = !!job.source_preview_text;
    document.querySelector('[data-doc-view="source"]').disabled = !hasSource;
    document.querySelector('[data-doc-view="side"]').disabled = !pairs.length;
    let view = state.docView;
    if ((view === "source" && !hasSource) || (view === "side" && !pairs.length)) view = "translated";
    document.querySelectorAll("[data-doc-view]").forEach((b) => {
      const on = b.getAttribute("data-doc-view") === view;
      b.classList.toggle("active", on);
      b.setAttribute("aria-selected", on ? "true" : "false");
    });

    const pre = $("doc-preview");
    const cmp = $("doc-compare");
    pre.classList.toggle("hidden", view === "side");
    cmp.classList.toggle("hidden", view !== "side");
    const notices = [];
    if (view === "side") {
      const body = $("doc-compare-body");
      body.textContent = "";
      pairs.forEach(([src, tgt]) => {
        const row = document.createElement("div");
        row.className = "doc-compare-row";
        [src, tgt].forEach((txt) => {
          const cell = document.createElement("div");
          cell.className = "doc-compare-cell";
          cell.textContent = txt || "";
          row.appendChild(cell);
        });
        body.appendChild(row);
      });
      const shownTgt = pairs.reduce((n, p) => n + (p[1] || "").length, 0);
      if (job.preview_pairs_truncated) {
        notices.push(docTruncationNotice(shownTgt, job.total_chars, false));
      }
    } else if (view === "source") {
      pre.textContent = job.source_preview_text || "";
      if (job.source_preview_truncated) {
        notices.push(docTruncationNotice((job.source_preview_text || "").length, job.source_total_chars, true));
      }
    } else {
      pre.textContent = job.preview_text || "";
      if (job.preview_truncated) {
        notices.push(docTruncationNotice((job.preview_text || "").length, job.total_chars, false));
      }
    }
    const noticeEl = $("doc-preview-notice");
    noticeEl.textContent = notices.join(" ");
    noticeEl.classList.toggle("hidden", !notices.length);
  }

  function setDocView(view) {
    state.docView = view;
    localStorage.setItem("ll_doc_view", view);
    renderDocResult();
  }

  async function startDocumentTranslation() {
    if (!state.selectedDocFile) return;
    const fd = new FormData();
    fd.append("file", state.selectedDocFile);
    fd.append("source_lang", $("source-lang").value);
    fd.append("target_lang", $("target-lang").value);
    fd.append("tone", $("tone-select").value);
    fd.append("context_note", $("context-note-input").value.trim());
    fd.append("preserve_code", $("preserve-code-cb").checked ? "true" : "false");
    if (state.selectedModel) fd.append("model", state.selectedModel);

    $("start-doc-btn").disabled = true;
    $("doc-progress-wrap").classList.remove("hidden");
    $("doc-result-wrap").classList.add("hidden");
    $("doc-progress-bar").style.width = "5%";
    $("doc-progress-msg").textContent =
      state.uiLang === "sk" ? "Spúšťam offline preklad..." : "Starting offline translation...";
    $("doc-progress-pct").textContent = "5%";

    try {
      const r = await fetch("/api/documents/translate", { method: "POST", body: fd });
      const data = await r.json();
      if (!r.ok) throw new Error(data.error || "Upload failed");
      pollDocJob(data.job_id);
    } catch (err) {
      $("start-doc-btn").disabled = false;
      showBanner(err.message);
    }
  }

  async function pollDocJob(jobId) {
    try {
      const r = await fetch(`/api/documents/jobs/${jobId}`);
      const job = await r.json();
      const pct = Math.max(5, job.percent || 0);
      $("doc-progress-bar").style.width = `${pct}%`;
      $("doc-progress-pct").textContent = `${pct}%`;
      $("doc-progress-msg").textContent = localizeDocProgress(job.message);

      if (job.status === "done") {
        $("start-doc-btn").disabled = false;
        state.lastDocJobId = jobId;
        state.lastDocTargetLang = job.target_lang || $("target-lang").value || "sk";
        $("doc-result-wrap").classList.remove("hidden");
        const unitLbl = state.uiLang === "sk" ? "blokov" : "blocks";
        $("doc-result-meta").textContent = `${job.output_filename} • ${job.source_lang} → ${job.target_lang} • ${job.units_translated} ${unitLbl} • ${job.model}`;
        $("doc-download-link").href = `/api/documents/jobs/${jobId}/download`;
        $("doc-download-link").setAttribute("download", job.output_filename);
        state.docJob = job;
        renderDocResult();
        showToast(state.uiLang === "sk" ? "Dokument preložený!" : "Document translated!");
      } else if (job.status === "error") {
        $("start-doc-btn").disabled = false;
        showBanner(job.error || (state.uiLang === "sk" ? "Preklad dokumentu zlyhal" : "Document translation failed"));
      } else {
        setTimeout(() => pollDocJob(jobId), 700);
      }
    } catch (err) {
      $("start-doc-btn").disabled = false;
      showBanner(err.message);
    }
  }

  // ---- Offline Document & PDF Audio Reader (Audiobook Mode) ----
  function stopReaderPlayback({ resetIndex = false } = {}) {
    const rd = state.reader;
    rd.runToken += 1;
    rd.playing = false;
    rd.paused = false;
    if (rd.abortCtrl) {
      try { rd.abortCtrl.abort(); } catch (_) {}
      rd.abortCtrl = null;
    }
    rd.prefetchKey = null;
    rd.prefetchPromise = null;
    if (rd.audio) {
      try { rd.audio.pause(); } catch (_) {}
      rd.audio.onended = null;
      rd.audio.onerror = null;
      rd.audio = null;
    }
    if (rd.audioUrl) {
      try { URL.revokeObjectURL(rd.audioUrl); } catch (_) {}
      rd.audioUrl = null;
    }
    if ("speechSynthesis" in window) {
      try { window.speechSynthesis.cancel(); } catch (_) {}
    }
    if (resetIndex) rd.index = 0;
    updateReaderUi();
  }

  function updateReaderUi() {
    const rd = state.reader;
    const total = rd.sections.length;
    const idx = total ? Math.min(Math.max(0, rd.index), total - 1) : 0;
    const playBtn = $("reader-play-btn");
    if (playBtn) {
      if (rd.playing && !rd.paused) {
        playBtn.textContent = state.uiLang === "sk" ? "⏸ Pozastaviť" : "⏸ Pause";
      } else if (rd.paused) {
        playBtn.textContent = state.uiLang === "sk" ? "▶ Pokračovať" : "▶ Resume";
      } else {
        playBtn.textContent = state.uiLang === "sk" ? "▶ Prehrať" : "▶ Play";
      }
    }
    const progTxt = $("reader-progress-text");
    if (progTxt) {
      const label = state.uiLang === "sk" ? "Odsek" : "Section";
      progTxt.textContent = total ? `${label} ${idx + 1} / ${total}` : "0 / 0";
    }
    const progBar = $("reader-progress-bar");
    if (progBar) {
      const pct = total ? Math.round(((idx + (rd.playing ? 0.5 : 0)) / total) * 100) : 0;
      progBar.style.width = `${Math.min(100, pct)}%`;
    }
    const list = $("reader-sections-list");
    if (list) {
      const items = list.querySelectorAll(".reader-section-item");
      items.forEach((el, i) => {
        const isActive = i === idx;
        el.classList.toggle("active", isActive);
        if (isActive && rd.playing) {
          el.scrollIntoView({ block: "nearest", behavior: "smooth" });
        }
      });
    }
  }

  function renderReaderSections() {
    const rd = state.reader;
    const list = $("reader-sections-list");
    if (!list) return;
    list.textContent = "";
    rd.sections.forEach((sec, i) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "reader-section-item" + (i === rd.index ? " active" : "");
      const num = document.createElement("span");
      num.className = "reader-section-num";
      num.textContent = `${i + 1}.`;
      btn.appendChild(num);
      btn.appendChild(document.createTextNode(sec));
      btn.addEventListener("click", () => {
        stopReaderPlayback();
        rd.index = i;
        playReaderFromCurrent();
      });
      list.appendChild(btn);
    });
    updateReaderUi();
  }

  function openDocumentReader({ filename, lang, sections, totalChars, autoPlay = true }) {
    stopSpeaking();
    stopReaderPlayback({ resetIndex: true });
    const rd = state.reader;
    rd.filename = filename || "document";
    rd.sections = Array.isArray(sections) ? sections.filter((s) => String(s || "").trim()) : [];
    rd.index = 0;
    rd.lang = lang || "sk";
    const rLang = $("reader-lang");
    if (rLang) {
      const hasOpt = Array.from(rLang.options).some((o) => o.value === rd.lang);
      rLang.value = hasOpt ? rd.lang : "sk";
      rd.lang = rLang.value;
    }
    const speedSel = $("reader-speed");
    rd.speed = speedSel ? parseFloat(speedSel.value) || 1.0 : 1.0;
    rd.voiceId = "";
    populateReaderVoices();

    const secLbl = state.uiLang === "sk" ? "odsekov" : "sections";
    const chLbl = state.uiLang === "sk" ? "znakov" : "chars";
    $("reader-meta").textContent = `${rd.filename} • ${rd.sections.length} ${secLbl} • ${(totalChars || 0).toLocaleString()} ${chLbl}`;
    $("reader-engine-badge").textContent = "";
    $("doc-reader-wrap").classList.remove("hidden");
    renderReaderSections();
    $("doc-reader-wrap").scrollIntoView({ behavior: "smooth", block: "nearest" });
    if (autoPlay && rd.sections.length > 0) {
      playReaderFromCurrent();
    }
  }

  async function populateReaderVoices() {
    const sel = $("reader-voice");
    if (!sel) return;
    const prev = state.reader.voiceId || "";
    try {
      const r = await fetch("/api/tts/voices");
      if (!r.ok) return;
      const data = await r.json();
      const installed = (data.voices || []).filter((v) => v.installed);
      sel.textContent = "";
      const autoOpt = document.createElement("option");
      autoOpt.value = "";
      autoOpt.textContent = state.uiLang === "sk" ? "Auto hlas" : "Auto voice";
      sel.appendChild(autoOpt);
      for (const v of installed) {
        const opt = document.createElement("option");
        opt.value = v.id;
        opt.textContent = v.title;
        sel.appendChild(opt);
      }
      sel.value = installed.some((v) => v.id === prev) ? prev : "";
      state.reader.voiceId = sel.value;
      sel.classList.toggle("hidden", installed.length === 0);
    } catch (_) {}
  }

  function fetchReaderAudio(idx, lang, speed, voiceId, signal) {
    const rd = state.reader;
    const text = rd.sections[idx];
    if (!text) return Promise.resolve(null);
    return fetch("/api/tts/speak", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ text, lang, speed, voice_id: voiceId || undefined }),
      signal,
    }).then(async (resp) => {
      if (resp.ok) {
        const engine = resp.headers.get("X-TTS-Engine") || "Offline TTS";
        const blob = await resp.blob();
        return { blob, engine, fallbackBrowser: false };
      }
      const err = await resp.json().catch(() => ({}));
      if (err.fallback_browser) {
        return { blob: null, engine: "Browser SpeechSynthesis", fallbackBrowser: true };
      }
      throw new Error(err.error || `HTTP ${resp.status}`);
    });
  }

  async function playReaderFromCurrent() {
    const rd = state.reader;
    if (!rd.sections.length) return;
    if (rd.index >= rd.sections.length) rd.index = 0;

    if (rd.paused && rd.audio) {
      rd.paused = false;
      rd.playing = true;
      updateReaderUi();
      try {
        await rd.audio.play();
      } catch (_) {}
      return;
    }

    stopSpeaking();
    const myToken = ++rd.runToken;
    rd.playing = true;
    rd.paused = false;
    rd.abortCtrl = typeof AbortController !== "undefined" ? new AbortController() : null;
    updateReaderUi();

    try {
      while (rd.index < rd.sections.length && rd.runToken === myToken) {
        const idx = rd.index;
        const lang = rd.lang;
        const speed = rd.speed;
        const voiceId = rd.voiceId || "";
        const key = `${idx}|${lang}|${speed}|${voiceId}`;
        updateReaderUi();

        let item;
        if (rd.prefetchKey === key && rd.prefetchPromise) {
          item = await rd.prefetchPromise;
          rd.prefetchKey = null;
          rd.prefetchPromise = null;
        } else {
          item = await fetchReaderAudio(idx, lang, speed, voiceId, rd.abortCtrl ? rd.abortCtrl.signal : undefined);
        }
        if (rd.runToken !== myToken || !item) return;

        $("reader-engine-badge").textContent = item.engine || "";

        if (!item.fallbackBrowser && idx + 1 < rd.sections.length) {
          const nextKey = `${idx + 1}|${lang}|${speed}|${voiceId}`;
          rd.prefetchKey = nextKey;
          rd.prefetchPromise = fetchReaderAudio(
            idx + 1,
            lang,
            speed,
            voiceId,
            rd.abortCtrl ? rd.abortCtrl.signal : undefined
          ).catch(() => null);
        }

        if (item.fallbackBrowser) {
          if (!("speechSynthesis" in window)) {
            throw new Error(state.uiLang === "sk" ? "Žiadny offline TTS hlas nie je dostupný." : "No offline TTS voice available.");
          }
          await new Promise((resolve) => {
            const utt = new SpeechSynthesisUtterance(rd.sections[idx]);
            utt.lang = lang;
            utt.rate = speed;
            utt.onend = resolve;
            utt.onerror = () => resolve();
            window.speechSynthesis.speak(utt);
          });
        } else {
          if (rd.audioUrl) {
            try { URL.revokeObjectURL(rd.audioUrl); } catch (_) {}
          }
          rd.audioUrl = URL.createObjectURL(item.blob);
          const audio = new Audio(rd.audioUrl);
          rd.audio = audio;
          await new Promise((resolve, reject) => {
            audio.onended = resolve;
            audio.onerror = () => reject(new Error("Audio playback failed."));
            audio.play().catch(reject);
          });
          rd.audio = null;
        }

        if (rd.runToken !== myToken) return;
        rd.index += 1;
      }

      if (rd.runToken === myToken) {
        rd.playing = false;
        rd.paused = false;
        rd.index = Math.max(0, rd.sections.length - 1);
        updateReaderUi();
        showToast(state.uiLang === "sk" ? "Čítanie dokumentu dokončené ✓" : "Finished reading document ✓");
      }
    } catch (err) {
      if (rd.runToken !== myToken) return;
      if (err && err.name === "AbortError") return;
      rd.playing = false;
      rd.paused = false;
      updateReaderUi();
      showBanner((err && err.message) || (state.uiLang === "sk" ? "Chyba čítania dokumentu" : "Document reader error"));
    }
  }

  function toggleReaderPlayPause() {
    const rd = state.reader;
    if (rd.playing && !rd.paused && rd.audio) {
      rd.audio.pause();
      rd.paused = true;
      updateReaderUi();
      return;
    }
    if (rd.playing && !rd.paused) {
      stopReaderPlayback({ resetIndex: false });
      return;
    }
    playReaderFromCurrent();
  }

  async function startReadSelectedDocument() {
    if (!state.selectedDocFile) return;
    const btn = $("read-doc-btn");
    if (btn) btn.disabled = true;
    showToast(state.uiLang === "sk" ? "Načítavam text z dokumentu..." : "Extracting text from document...");
    try {
      const fd = new FormData();
      fd.append("file", state.selectedDocFile);
      fd.append("lang", $("source-lang").value || "auto");
      const r = await fetch("/api/documents/extract", { method: "POST", body: fd });
      const data = await r.json();
      if (!r.ok) throw new Error(data.error || "Extraction failed");
      openDocumentReader({
        filename: data.filename || state.selectedDocFile.name,
        lang: data.detected_lang || "sk",
        sections: data.sections || [],
        totalChars: data.total_chars || 0,
        autoPlay: true,
      });
    } catch (err) {
      showBanner(err.message || "Failed to read document");
    } finally {
      if (btn) btn.disabled = false;
    }
  }

  async function startReadTranslatedDocument() {
    const btn = $("doc-listen-result-btn");
    if (btn) btn.disabled = true;
    try {
      if (state.lastDocJobId) {
        const r = await fetch(`/api/documents/jobs/${encodeURIComponent(state.lastDocJobId)}/sections`);
        if (r.ok) {
          const data = await r.json();
          openDocumentReader({
            filename: data.filename || "translated",
            lang: data.detected_lang || state.lastDocTargetLang || $("target-lang").value || "sk",
            sections: data.sections || [],
            totalChars: data.total_chars || 0,
            autoPlay: true,
          });
          return;
        }
      }
      const preview = ($("doc-preview")?.textContent || "").trim();
      if (!preview) return;
      const chunks = preview.split(/\n{2,}/).map((s) => s.trim()).filter(Boolean);
      openDocumentReader({
        filename: "translated",
        lang: state.lastDocTargetLang || $("target-lang").value || "sk",
        sections: chunks,
        totalChars: preview.length,
        autoPlay: true,
      });
    } catch (err) {
      showBanner(err.message || "Failed to start audio reader");
    } finally {
      if (btn) btn.disabled = false;
    }
  }

  async function exportReaderAudioWav() {
    const rd = state.reader;
    if (!rd.sections.length) return;
    const btn = $("reader-export-btn");
    const orig = btn.textContent;
    btn.disabled = true;
    btn.textContent = state.uiLang === "sk" ? "⏳ Generujem .wav..." : "⏳ Generating .wav...";
    try {
      const r = await fetch("/api/tts/export", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          sections: rd.sections,
          lang: rd.lang,
          speed: rd.speed,
          voice_id: rd.voiceId || undefined,
          filename: rd.filename,
        }),
      });
      if (!r.ok) {
        const err = await r.json().catch(() => ({}));
        throw new Error(err.error || `HTTP ${r.status}`);
      }
      const blob = await r.blob();
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      const stem = (rd.filename || "document").replace(/\.[^.]+$/, "");
      a.download = `${stem}_${rd.lang}.wav`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 5000);
      showToast(state.uiLang === "sk" ? "Audio súbor .wav uložený ✓" : "Audio .wav saved ✓");
    } catch (err) {
      showBanner(err.message || "WAV export failed");
    } finally {
      btn.disabled = false;
      btn.textContent = orig;
    }
  }

  // ---- Glossary ----
  async function loadGlossary() {
    try {
      const r = await fetch("/api/glossary");
      const data = await r.json();
      const entries = data.entries || [];
      $("glossary-count-badge").textContent = entries.filter((e) => e.enabled).length;
      const tbody = $("glossary-tbody");
      tbody.innerHTML = "";
      if (entries.length === 0) {
        const tr = document.createElement("tr");
        const td = document.createElement("td");
        td.colSpan = 6;
        td.className = "muted";
        td.style.textAlign = "center";
        td.style.padding = "1.5rem";
        td.textContent = t("glossary_empty");
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
      }
      entries.forEach((e) => {
        const tr = document.createElement("tr");
        tr.innerHTML = `
          <td><input type="checkbox" /></td>
          <td><code></code></td>
          <td><strong></strong></td>
          <td></td>
          <td class="muted small"></td>
          <td style="text-align:right;"><button class="btn btn-ghost btn-xs" type="button">✕</button></td>
        `;
        tr.querySelector("input").checked = !!e.enabled;
        tr.querySelector("code").textContent = `${e.source_lang} → ${e.target_lang}`;
        tr.querySelector("strong").textContent = e.source_term;
        tr.children[3].textContent = e.target_term;
        tr.children[4].textContent = e.note || "";
        tr.querySelector("input").addEventListener("change", async (ev) => {
          await fetch(`/api/glossary/${e.id}`, {
            method: "PATCH",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ enabled: ev.target.checked }),
          });
          loadGlossary();
        });
        tr.querySelector("button").addEventListener("click", async () => {
          await fetch(`/api/glossary/${e.id}`, { method: "DELETE" });
          loadGlossary();
        });
        tbody.appendChild(tr);
      });
    } catch (_) {}
  }

  // ---- History ----
  async function loadHistory() {
    const q = encodeURIComponent($("history-search").value.trim());
    const fav = $("history-fav-only").checked ? "1" : "0";
    try {
      const r = await fetch(`/api/history?q=${q}&favorites=${fav}`);
      const data = await r.json();
      const s = data.stats || {};
      $("history-stats-line").textContent =
        state.uiLang === "sk"
          ? `Záznamy: ${s.history_count || 0} • Obľúbené: ${s.favorites_count || 0} • Pamäť prekladov (TM): ${s.tm_entries || 0}`
          : `Entries: ${s.history_count || 0} • Favorites: ${s.favorites_count || 0} • Translation Memory (TM): ${s.tm_entries || 0}`;

      const list = $("history-list");
      list.innerHTML = "";
      const entries = data.entries || [];
      if (entries.length === 0) {
        const empty = document.createElement("div");
        empty.className = "muted";
        empty.style.padding = "1.5rem";
        empty.style.textAlign = "center";
        empty.textContent = t("history_empty");
        list.appendChild(empty);
        return;
      }

      entries.forEach((item) => {
        const div = document.createElement("div");
        div.className = "history-item";
        div.innerHTML = `
          <div class="history-item-head">
            <span class="hist-meta"><strong></strong><span class="hist-meta-rest"></span></span>
            <div class="row-actions">
              <button class="btn btn-ghost btn-xs fav-toggle" type="button"></button>
              <button class="btn btn-ghost btn-xs del-hist" type="button">✕</button>
            </div>
          </div>
          <div class="history-item-body">
            <div class="history-text src-col"></div>
            <div class="history-text tgt-col" style="color: var(--primary);"></div>
          </div>
        `;
        div.querySelector(".hist-meta strong").textContent =
          `${(item.source_lang || "").toUpperCase()} → ${(item.target_lang || "").toUpperCase()}`;
        div.querySelector(".hist-meta-rest").textContent =
          ` • ${item.tone || ""} • ${item.model || ""} • ${(item.created_at || "").replace("T", " ").slice(0, 16)}`;
        div.querySelector(".fav-toggle").textContent = item.favorite ? "★" : "☆";
        div.querySelector(".src-col").textContent = item.source_text;
        div.querySelector(".tgt-col").textContent = item.translated_text;
        div.querySelector(".history-item-body").addEventListener("click", () => {
          $("source-text").value = item.source_text;
          $("source-lang").value = item.source_lang;
          $("target-lang").value = item.target_lang;
          $("tone-select").value = item.tone || "neutral";
          $("context-note-input").value = item.context_note || "";
          $("target-output").textContent = item.translated_text;
          state.lastResult = {
            translated_text: item.translated_text,
            source_lang: item.source_lang,
            target_lang: item.target_lang,
            model: item.model,
            history_id: item.id,
          };
          $("alternatives-btn").classList.remove("hidden");
          updateCounts();
          updateContextDot();
          switchTab("text");
        });
        div.querySelector(".fav-toggle").addEventListener("click", async () => {
          await fetch(`/api/history/${item.id}/favorite`, { method: "POST" });
          loadHistory();
        });
        div.querySelector(".del-hist").addEventListener("click", async () => {
          await fetch(`/api/history/${item.id}`, { method: "DELETE" });
          loadHistory();
        });
        list.appendChild(div);
      });
    } catch (_) {}
  }

  // ---- Models ----
  function renderModels() {
    const instGrid = $("installed-models-grid");
    const recGrid = $("recommended-models-grid");
    instGrid.innerHTML = "";
    recGrid.innerHTML = "";

    const installedNames = new Set(state.models.map((m) => m.name));

    state.models.forEach((m) => {
      const card = document.createElement("div");
      const isActive = m.name === state.selectedModel;
      card.className = `model-card ${isActive ? "active-model" : ""} ${!m.usable ? "blocked-model" : ""}`;

      const meta = [m.parameter_size, m.quantization, `${m.size_gb} GB`].filter(Boolean).join(" • ");
      const topDiv = document.createElement("div");
      topDiv.className = "model-card-top";
      const nameDiv = document.createElement("div");
      nameDiv.className = "model-name";
      nameDiv.textContent = m.name;
      const badgeEl = document.createElement("span");
      if (m.is_cloud) {
        badgeEl.className = "badge badge-blocked";
        badgeEl.textContent = t("blocked_cloud");
      } else if (m.is_embedding_only) {
        badgeEl.className = "badge badge-warn";
        badgeEl.textContent = t("embedding_only");
      } else if (m.is_translation_specialized) {
        badgeEl.className = "badge badge-ok";
        badgeEl.textContent = t("dedicated_mt");
      } else {
        badgeEl.className = "badge badge-info";
        badgeEl.textContent = t("context_llm");
      }
      topDiv.append(nameDiv, badgeEl);

      const metaDiv = document.createElement("div");
      metaDiv.className = "muted small";
      metaDiv.textContent = meta;

      const actionDiv = document.createElement("div");
      if (m.usable) {
        const btn = document.createElement("button");
        btn.className = `btn ${isActive ? "btn-secondary" : "btn-primary"} btn-xs use-model-btn`;
        btn.disabled = isActive;
        btn.textContent = isActive ? t("active_model") : t("use_model");
        btn.addEventListener("click", () => {
          state.selectedModel = m.name;
          localStorage.setItem("ll_model", m.name);
          $("model-select").value = m.name;
          renderModels();
          updateDocSummary();
          showToast(`${state.uiLang === "sk" ? "Aktívny model" : "Active model"}: ${m.name}`);
        });
        actionDiv.appendChild(btn);
      } else {
        const sp = document.createElement("span");
        sp.className = "muted small";
        sp.textContent = m.is_cloud
          ? (state.uiLang === "sk"
              ? `Blokované pre ochranu súkromia (${m.remote_host || "cloud"})`
              : `Blocked for privacy (${m.remote_host || "cloud"})`)
          : (state.uiLang === "sk" ? "Určené pre embeddingy" : "Embedding model only");
        actionDiv.appendChild(sp);
      }
      card.append(topDiv, metaDiv, actionDiv);
      instGrid.appendChild(card);
    });

    state.recommendedModels.forEach((rm) => {
      const isInstalled = installedNames.has(rm.name) || installedNames.has(`${rm.name}:latest`);
      const card = document.createElement("div");
      card.className = "model-card";
      const note = state.uiLang === "sk" ? rm.note_sk : rm.note_en;
      const topDiv = document.createElement("div");
      topDiv.className = "model-card-top";
      const nameDiv = document.createElement("div");
      nameDiv.className = "model-name";
      nameDiv.textContent = rm.name;
      const badgeEl = document.createElement("span");
      badgeEl.className = `badge ${isInstalled ? "badge-ok" : "badge-info"}`;
      badgeEl.textContent = isInstalled ? t("installed") : rm.size_label;
      topDiv.append(nameDiv, badgeEl);

      const noteDiv = document.createElement("div");
      noteDiv.className = "small muted";
      noteDiv.textContent = note;

      const actDiv = document.createElement("div");
      const btn = document.createElement("button");
      // An OpenAI-compatible endpoint cannot pull weights — it only recommends a model to
      // pull into local Ollama. Gate the button so users aren't offered a no-op pull.
      const openaiBackend = state.backend === "openai";
      btn.className = `btn ${isInstalled ? "btn-secondary" : "btn-primary"} btn-xs pull-btn`;
      btn.disabled = isInstalled;
      btn.textContent = isInstalled ? t("installed") : t("download_model");
      if (!isInstalled) {
        btn.addEventListener("click", () => {
          if (openaiBackend) {
            showToast(t("openai_pull_unavailable"), true);
            return;
          }
          pullRecommendedModel(rm.name);
        });
      }
      actDiv.appendChild(btn);
      card.append(topDiv, noteDiv, actDiv);
      recGrid.appendChild(card);
    });
  }

  async function pullRecommendedModel(name) {
    const box = $("pull-progress-box");
    const msg = $("pull-progress-msg");
    const pct = $("pull-progress-pct");
    const bar = $("pull-progress-bar");
    box.classList.remove("hidden");
    msg.textContent = state.uiLang === "sk" ? `Sťahujem ${name}...` : `Downloading ${name}...`;
    pct.textContent = "0%";
    bar.style.width = "3%";

    try {
      const resp = await fetch("/api/models/pull", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ name }),
      });
      const reader = resp.body.getReader();
      const dec = new TextDecoder("utf-8");
      let buf = "";
      while (true) {
        const { done, value } = await reader.read();
        if (done) break;
        buf += dec.decode(value, { stream: true });
        const parts = buf.split("\n\n");
        buf = parts.pop() || "";
        for (const p of parts) {
          const line = p.split("\n").find((l) => l.startsWith("data: "));
          if (!line) continue;
          const ev = JSON.parse(line.slice(6));
          if (ev.error) throw new Error(ev.error);
          msg.textContent = `${name}: ${ev.status || ""}`;
          if (ev.percent != null) {
            pct.textContent = `${ev.percent}%`;
            bar.style.width = `${ev.percent}%`;
          }
          if (ev.done) {
            pct.textContent = "100%";
            bar.style.width = "100%";
            showToast(
              state.uiLang === "sk"
                ? `Model ${name} je stiahnutý a pripravený offline!`
                : `Model ${name} downloaded and ready offline!`
            );
            await refreshModels();
          }
        }
      }
    } catch (err) {
      showBanner(
        state.uiLang === "sk"
          ? `Sťahovanie modelu zlyhalo: ${err.message}`
          : `Model download failed: ${err.message}`
      );
    }
  }

  async function refreshModels() {
    const r = await fetch("/api/models");
    const d = await r.json();
    if (d.models) {
      state.models = d.models;
      populateModelPicker();
      renderModels();
      updateDocSummary();
    }
  }

  function switchTab(tabName) {
    document.querySelectorAll(".nav-tab").forEach((b) => {
      const active = b.dataset.tab === tabName;
      b.classList.toggle("active", active);
      b.setAttribute("aria-selected", active ? "true" : "false");
    });
    document.querySelectorAll(".tab-panel").forEach((p) => {
      p.classList.toggle("hidden", p.id !== `tab-${tabName}`);
      p.classList.toggle("active", p.id === `tab-${tabName}`);
    });
    if (tabName === "history") loadHistory();
    if (tabName === "glossary") loadGlossary();
    if (tabName === "models") {
      renderModels();
      loadSttModels();
      loadTtsVoices();
    }
    if (tabName === "documents") updateDocSummary();
  }

  // ---- Wire Events ----
  document.querySelectorAll(".nav-tab").forEach((btn) => {
    btn.addEventListener("click", () => switchTab(btn.dataset.tab));
  });

  $("theme-btn").addEventListener("click", () => {
    const idx = THEME_ORDER.indexOf(state.theme);
    const next = THEME_ORDER[(idx + 1) % THEME_ORDER.length];
    applyTheme(next, true);
  });

  $("settings-btn").addEventListener("click", () => {
    updateSettingsReadinessUI();
    refreshOllamaHostFields();
    $("settings-modal").classList.remove("hidden");
  });
  $("settings-close-btn").addEventListener("click", () => $("settings-modal").classList.add("hidden"));
  $("settings-modal").addEventListener("click", (e) => {
    if (e.target === $("settings-modal")) $("settings-modal").classList.add("hidden");
  });

  document.querySelectorAll("[data-pick-theme]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const picked = btn.getAttribute("data-pick-theme");
      const inOnboard = !!btn.closest("#theme-onboarding-modal");
      applyTheme(picked, !inOnboard);
    });
  });

  $("theme-onboard-confirm-btn").addEventListener("click", () => {
    applyTheme(state.theme, true);
    $("theme-onboarding-modal").classList.add("hidden");
  });

  $("network-lockdown-cb").addEventListener("change", async (e) => {
    const enabled = !!e.target.checked;
    try {
      const r = await fetch("/api/settings", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ network_lockdown: enabled }),
      });
      if (r.ok) {
        const d = await r.json();
        state.networkLockdown = !!d.network_lockdown;
        updateSettingsReadinessUI();
        if (state.networkLockdown) {
          $("offline-badge-text").textContent = t("network_lock_active");
          showToast(t("network_lock_active"));
        } else {
          bootstrap();
        }
      }
    } catch (_) {}
  });

  $("double-copy-hotkey-cb").addEventListener("change", async (e) => {
    const enabled = !!e.target.checked;
    try {
      const r = await fetch("/api/settings", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ double_copy_hotkey: enabled }),
      });
      if (r.ok) {
        const d = await r.json();
        state.doubleCopyHotkey = !!d.double_copy_hotkey;
        updateSettingsReadinessUI();
        showToast(state.doubleCopyHotkey ? t("hotkey_enabled_toast") : t("hotkey_disabled_toast"));
      }
    } catch (_) {}
  });

  $("update-check-cb").addEventListener("change", async (e) => {
    const enabled = !!e.target.checked;
    try {
      const r = await fetch("/api/settings", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ update_check: enabled }),
      });
      if (r.ok) {
        const d = await r.json();
        state.updateCheck = !!d.update_check;
        updateSettingsReadinessUI();
        showToast(state.updateCheck ? t("update_check_enabled_toast") : t("update_check_disabled_toast"));
        if (state.updateCheck) {
          checkForUpdate(true);
        } else {
          state.updateInfo = null;
          renderUpdateBanner();
        }
      }
    } catch (_) {}
  });

  $("update-banner-close").addEventListener("click", () => {
    $("update-banner").classList.add("hidden");
  });

  // ---- Self-hosted Ollama host & auth-proxy API key ----
  let ollamaKeyDirty = false;
  function refreshOllamaHostFields() {
    fetch("/api/settings")
      .then((r) => r.json())
      .then((d) => {
        const hostInput = $("ollama-host-input");
        const keyInput = $("ollama-apikey-input");
        const keyHint = $("ollama-apikey-hint");
        const remoteCb = $("allow-remote-ollama-cb");
        if (hostInput) hostInput.value = d.ollama_host || "";
        if (remoteCb) remoteCb.checked = !!d.allow_remote_ollama;
        // Never prefill the secret; show presence badge instead.
        if (keyInput) keyInput.value = "";
        ollamaKeyDirty = false;
        if (keyHint) {
          keyHint.textContent = d.ollama_has_api_key
            ? t("ollama_apikey_saved")
            : t("ollama_apikey_hint");
        }
        // Sync persisted server backend + OpenAI fields without mutating before Save.
        state.backend = d.backend || "ollama";
        const baseInput = $("openai-base-input");
        const modelInput = $("openai-model-input");
        const openaiKeyInput = $("openai-apikey-input");
        const openaiKeyHint = $("openai-apikey-hint");
        if (baseInput) baseInput.value = d.openai_base_url || "";
        if (modelInput) modelInput.value = d.openai_model || "";
        if (openaiKeyInput) openaiKeyInput.value = "";
        openaiKeyDirty = false;
        if (openaiKeyHint) {
          openaiKeyHint.textContent = d.openai_has_api_key
            ? t("ollama_apikey_saved")
            : t("openai_apikey_hint");
        }
        applyBackendUI(state.backend);
      })
      .catch(() => {});
  }

  // ---- Backend selection: Ollama vs OpenAI-compatible API ----
  let openaiKeyDirty = false;
  function applyBackendUI(selectedBackend) {
    const mode = selectedBackend || state.backend || "ollama";
    const isOllama = mode !== "openai";
    const openaiCard = $("openai-card");
    const ollamaCard = $("ollama-card");
    if (openaiCard) openaiCard.style.display = isOllama ? "none" : "";
    if (ollamaCard) ollamaCard.style.display = isOllama ? "" : "none";
    const ollamaRadio = $("backend-ollama");
    const openaiRadio = $("backend-openai");
    if (ollamaRadio) ollamaRadio.checked = isOllama;
    if (openaiRadio) openaiRadio.checked = !isOllama;
  }

  if ($("backend-ollama")) {
    $("backend-ollama").addEventListener("change", () => {
      applyBackendUI("ollama");
    });
  }
  if ($("backend-openai")) {
    $("backend-openai").addEventListener("change", () => {
      applyBackendUI("openai");
    });
  }
  if ($("openai-apikey-input")) {
    $("openai-apikey-input").addEventListener("input", () => {
      openaiKeyDirty = true;
    });
  }
  if ($("save-openai-btn")) {
    $("save-openai-btn").addEventListener("click", async () => {
      const base = ($("openai-base-input").value || "").trim().replace(/\/+$/, "");
      const model = ($("openai-model-input").value || "").trim();
      const body = {
        backend: "openai",
        openai_base_url: base,
        openai_model: model,
      };
      // Only send the key when edited (blank when untouched = preserve current key).
      if (openaiKeyDirty) body.openai_api_key = ($("openai-apikey-input").value || "").trim();
      try {
        const r = await fetch("/api/settings", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(body),
        });
        const d = await r.json().catch(() => ({}));
        if (r.ok) {
          state.backend = "openai";
          showToast(t("openai_saved"));
          refreshOllamaHostFields();
          bootstrap();
        } else {
          showToast(d.error || t("openai_save_error"), true);
        }
      } catch (_) {
        showToast(t("openai_save_error"), true);
      }
    });
  }

  if ($("ollama-apikey-input")) {
    $("ollama-apikey-input").addEventListener("input", () => {
      ollamaKeyDirty = true;
    });
  }

  if ($("save-ollama-host-btn")) {
    $("save-ollama-host-btn").addEventListener("click", async () => {
      const host = ($("ollama-host-input").value || "").trim().replace(/\/+$/, "");
      const allowRemote = !!$("allow-remote-ollama-cb").checked;
      const body = { backend: "ollama", ollama_host: host, allow_remote_ollama: allowRemote };
      // Only send api_key when edited (blank when untouched = preserve current key).
      if (ollamaKeyDirty) body.api_key = ($("ollama-apikey-input").value || "").trim();
      try {
        const r = await fetch("/api/settings", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(body),
        });
        const d = await r.json().catch(() => ({}));
        if (r.ok) {
          state.backend = "ollama";
          const msg = allowRemote && d.ollama_remote ? t("ollama_remote_saved") : t("ollama_host_saved");
          showToast(msg);
          refreshOllamaHostFields();
          bootstrap();
        } else {
          showToast(d.error || t("ollama_host_error"), true);
        }
      } catch (_) {
        showToast(t("ollama_host_error"), true);
      }
    });
  }

  if ($("vulgar-mode-cb")) {
    $("vulgar-mode-cb").addEventListener("change", async (e) => {
      const enabled = !!e.target.checked;
      try {
        const r = await fetch("/api/settings", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ vulgar_mode: enabled }),
        });
        if (r.ok) {
          const d = await r.json();
          state.vulgarMode = !!d.vulgar_mode;
          state.vulgarModelInstalled = !!d.vulgar_model_installed;
          if (!state.vulgarMode && ($("target-lang").value || "").startsWith("vulgar-")) {
            $("target-lang").value = "en";
          }
          populateLanguages();
          updateSettingsReadinessUI();
          showToast(state.vulgarMode ? t("vulgar_enabled_toast") : t("vulgar_disabled_toast"));
        }
      } catch (_) {}
    });
  }

  if ($("vulgar-install-btn")) {
    $("vulgar-install-btn").addEventListener("click", async () => {
      if (state.vulgarInstalling) return;
      state.vulgarInstalling = true;
      updateSettingsReadinessUI();
      const stEl = $("vulgar-model-status");
      stEl.style.color = "";
      stEl.textContent = "Downloading custom Vulgar 4B GGUF (~1.96 GB)...";
      try {
        const res = await fetch("/api/vulgar/install", { method: "POST" });
        if (!res.ok) {
          const err = await res.json().catch(() => ({}));
          throw new Error(err.error || `HTTP ${res.status}`);
        }
        const reader = res.body.getReader();
        const dec = new TextDecoder();
        let buf = "";
        while (true) {
          const { done, value } = await reader.read();
          if (done) break;
          buf += dec.decode(value, { stream: true });
          const lines = buf.split("\n");
          buf = lines.pop() || "";
          for (const line of lines) {
            if (!line.startsWith("data: ")) continue;
            const ev = JSON.parse(line.slice(6));
            if (ev.error) throw new Error(ev.error);
            if (ev.status) stEl.textContent = `${ev.status} (${ev.percent || 0}%)`;
            if (ev.done) {
              state.vulgarModelInstalled = true;
              showToast(t("vulgar_installed_ok"));
              bootstrap();
            }
          }
        }
      } catch (err) {
        stEl.style.color = "var(--danger)";
        stEl.textContent = `Error: ${err.message}`;
      } finally {
        state.vulgarInstalling = false;
        updateSettingsReadinessUI();
      }
    });
  }

  $("ui-lang-btn").addEventListener("click", () => {
    state.uiLang = state.uiLang === "sk" ? "en" : "sk";
    localStorage.setItem("ll_ui_lang", state.uiLang);
    applyI18n();
  });

  $("model-select").addEventListener("change", (e) => {
    state.selectedModel = e.target.value;
    localStorage.setItem("ll_model", state.selectedModel);
    renderModels();
    updateDocSummary();
  });

  $("source-lang").addEventListener("change", () => {
    localStorage.setItem("ll_src_lang", $("source-lang").value);
    runDetect();
    updateDocSummary();
    scheduleRealtimeTranslate(150);
  });

  $("target-lang").addEventListener("change", () => {
    localStorage.setItem("ll_tgt_lang", $("target-lang").value);
    updateDocSummary();
    scheduleRealtimeTranslate(150);
  });

  $("tone-select").addEventListener("change", () => {
    localStorage.setItem("ll_tone", $("tone-select").value);
    updateDocSummary();
    scheduleRealtimeTranslate(150);
  });

  $("preserve-code-cb").addEventListener("change", () => {
    scheduleRealtimeTranslate(150);
  });

  const realtimeCb = $("realtime-translate-cb");
  if (realtimeCb) {
    realtimeCb.checked = state.realtimeTranslate;
    realtimeCb.addEventListener("change", () => {
      state.realtimeTranslate = realtimeCb.checked;
      localStorage.setItem("ll_realtime_translate", state.realtimeTranslate ? "1" : "0");
      clearTimeout(state.realtimeTimer);
      showToast(t(state.realtimeTranslate ? "realtime_enabled_toast" : "realtime_disabled_toast"));
      if (state.realtimeTranslate) {
        scheduleRealtimeTranslate(150);
      }
    });
  }

  $("swap-btn").addEventListener("click", () => {
    const srcSel = $("source-lang");
    const tgtSel = $("target-lang");
    const effectiveSrc = srcSel.value === "auto" ? state.detectedLang || "sk" : srcSel.value;
    const prevTgt = tgtSel.value;
    srcSel.value = prevTgt;
    tgtSel.value = effectiveSrc;
    localStorage.setItem("ll_src_lang", srcSel.value);
    localStorage.setItem("ll_tgt_lang", tgtSel.value);
    $("detected-badge").classList.add("hidden");

    const curSrcText = $("source-text").value.trim();
    const lastTranslatedSrc = (state.lastResult && state.lastResult.source_text) ? state.lastResult.source_text.trim() : "";
    if (state.lastResult && state.lastResult.translated_text && curSrcText === lastTranslatedSrc) {
      $("source-text").value = state.lastResult.translated_text;
      $("target-output").textContent = "";
      state.lastResult = null;
      updateCounts();
    } else if (state.lastResult) {
      $("target-output").textContent = "";
      state.lastResult = null;
    }
    updateDocSummary();
    scheduleRealtimeTranslate(150);
  });

  $("toggle-context-btn").addEventListener("click", () => {
    $("context-drawer").classList.toggle("hidden");
  });

  $("context-note-input").addEventListener("input", () => {
    updateContextDot();
    scheduleRealtimeTranslate(750);
  });
  $("clear-context-btn").addEventListener("click", () => {
    $("context-note-input").value = "";
    updateContextDot();
    scheduleRealtimeTranslate(200);
  });

  $("save-preset-btn").addEventListener("click", async () => {
    const note = $("context-note-input").value.trim();
    if (!note) {
      showToast(state.uiLang === "sk" ? "Najprv zadajte text kontextu." : "Enter context guidance first.");
      return;
    }
    const name = window.prompt(
      state.uiLang === "sk" ? "Názov nového kontextového profilu:" : "Name for the new context preset:"
    );
    if (!name || !name.trim()) return;
    await fetch("/api/presets", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ name: name.trim(), tone: $("tone-select").value, context_note: note }),
    });
    const r = await fetch("/api/presets");
    const d = await r.json();
    state.presets = d.presets || [];
    renderPresets();
    showToast(state.uiLang === "sk" ? "Kontextový profil uložený" : "Context preset saved");
  });

  $("source-text").addEventListener("input", () => {
    updateCounts();
    clearTimeout(state.detectTimer);
    state.detectTimer = setTimeout(runDetect, 260);
    scheduleRealtimeTranslate(650);
  });

  $("translate-btn").addEventListener("click", () => translateNow({ fromRealtime: false }));
  $("stop-btn").addEventListener("click", () => {
    clearTimeout(state.realtimeTimer);
    if (state.abortCtrl) state.abortCtrl.abort();
  });

  $("clear-btn").addEventListener("click", () => {
    clearTimeout(state.realtimeTimer);
    if (state.abortCtrl) {
      state.translateSeq += 1;
      state.abortCtrl.abort();
    }
    state.lastTranslatedSig = "";
    $("source-text").value = "";
    $("target-output").innerHTML = `<span class="placeholder-text">${t("output_placeholder")}</span>`;
    $("detected-badge").classList.add("hidden");
    $("alternatives-panel").classList.add("hidden");
    $("alternatives-btn").classList.add("hidden");
    $("fav-btn").classList.add("hidden");
    $("translation-telemetry").innerHTML = `<span class="muted">${t("ready_status")}</span>`;
    state.lastResult = null;
    clearSourcePhoto();
    updateCounts();
  });

  $("paste-btn").addEventListener("click", async () => {
    try {
      const txt = await navigator.clipboard.readText();
      $("source-text").value = txt;
      updateCounts();
      runDetect();
      scheduleRealtimeTranslate(150);
    } catch (_) {
      showToast(
        state.uiLang === "sk"
          ? "Povoľte prístup ku schránke alebo použite Ctrl+V"
          : "Allow clipboard access or press Ctrl+V"
      );
    }
  });

  // ---- Offline Neural TTS (Sherpa-ONNX + OS Offline + Browser Fallback) ----

  function stopTtsPlayback() {
    if (state.activeAudio) {
      try { state.activeAudio.pause(); } catch (_) {}
      state.activeAudio = null;
    }
    if (state.activeAudioUrl) {
      try { URL.revokeObjectURL(state.activeAudioUrl); } catch (_) {}
      state.activeAudioUrl = null;
    }
    if ("speechSynthesis" in window) {
      try { window.speechSynthesis.cancel(); } catch (_) {}
    }
    state.speakingBtnId = null;
    const tgtBtn = $("speak-target-btn");
    if (tgtBtn) {
      tgtBtn.textContent = `🔊 ${t("speak_btn")}`;
    }
    const srcBtn = $("speak-source-btn");
    if (srcBtn) {
      srcBtn.textContent = "🔊";
    }
  }

  async function speakText(text, langCode, btnId) {
    const cleaned = (text || "").trim();
    if (!cleaned) return;
    if (state.speakingBtnId === btnId) {
      stopTtsPlayback();
      return;
    }
    stopTtsPlayback();
    state.speakingBtnId = btnId;
    const btn = $(btnId);
    if (btn) btn.textContent = btnId === "speak-target-btn" ? `⏹ ${t("stop_audio")}` : "⏹";

    const effLang = langCode === "auto" ? (state.detectedLang || "en") : langCode;
    try {
      const resp = await fetch("/api/tts/speak", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ text: cleaned, lang: effLang, speed: 1.0 }),
      });
      if (resp.ok) {
        const eng = resp.headers.get("X-TTS-Engine") || "Offline TTS";
        const blob = await resp.blob();
        if (state.speakingBtnId !== btnId) return;
        const url = URL.createObjectURL(blob);
        state.activeAudioUrl = url;
        const audio = new Audio(url);
        state.activeAudio = audio;
        showToast(`🔊 ${eng}`);
        audio.addEventListener("ended", stopTtsPlayback);
        audio.addEventListener("error", stopTtsPlayback);
        await audio.play();
        return;
      }
      const errData = await resp.json().catch(() => ({}));
      if (errData.fallback_browser && "speechSynthesis" in window) {
        const utt = new SpeechSynthesisUtterance(cleaned);
        const langObj = state.languages.find((l) => l.code === effLang);
        utt.lang = langObj ? langObj.bcp47 : effLang;
        utt.onend = stopTtsPlayback;
        utt.onerror = stopTtsPlayback;
        window.speechSynthesis.speak(utt);
        return;
      }
      throw new Error(errData.error || `HTTP ${resp.status}`);
    } catch (err) {
      stopTtsPlayback();
      showToast(`TTS: ${err.message}`);
    }
  }

  async function loadTtsVoices() {
    try {
      const r = await fetch("/api/tts/voices");
      if (!r.ok) return;
      const d = await r.json();
      state.ttsVoices = d.voices || [];
      state.ttsSherpaAvailable = !!d.sherpa_available;
      state.ttsOsFallback = d.os_fallback || null;
      const note = $("tts-runtime-note");
      if (note) {
        if (state.ttsSherpaAvailable) {
          note.textContent = state.uiLang === "sk"
            ? "Sherpa-ONNX aktívny ✓ (Kokoro-82M + Piper VITS + Coqui/MMS). Stiahnuté hlasy fungujú 100 % offline."
            : "Sherpa-ONNX active ✓ (Kokoro-82M + Piper VITS + Coqui/MMS). Downloaded voices run 100% offline.";
        } else {
          const fb = state.ttsOsFallback ? ` (${state.ttsOsFallback})` : "";
          note.textContent = state.uiLang === "sk"
            ? `Aktívny lokálny OS offline hlas${fb}. Pre štúdiové neurónové hlasy Kokoro-82M / Piper nainštalujte: pip install "sherpa-onnx<2.0"`
            : `Using local OS offline speech${fb}. For studio Kokoro-82M / Piper neural voices install: pip install "sherpa-onnx<2.0"`;
        }
      }
      renderTtsVoices();
    } catch (_) {}
  }

  function renderTtsVoices() {
    const grid = $("tts-voices-grid");
    if (!grid) return;
    const q = (($("tts-voice-search") && $("tts-voice-search").value) || "").trim().toLowerCase();
    grid.textContent = "";
    const list = state.ttsVoices
      .filter((v) => !q || v.title.toLowerCase().includes(q) || v.engine_badge.toLowerCase().includes(q) || v.languages.some((l) => l.toLowerCase().includes(q)))
      .slice(0, q ? 50 : 12);

    list.forEach((v) => {
      const card = document.createElement("div");
      card.className = "model-card";
      const h = document.createElement("div");
      h.className = "model-card-head";
      const title = document.createElement("strong");
      title.textContent = v.title;
      const size = document.createElement("span");
      size.className = "muted small";
      size.textContent = v.size_label;
      h.appendChild(title);
      h.appendChild(size);

      const meta = document.createElement("div");
      meta.className = "muted small";
      meta.textContent = `${v.engine_badge} • ${v.languages.join(", ")}`;

      const actions = document.createElement("div");
      actions.className = "row-actions";
      actions.style.marginTop = "0.5rem";

      if (v.installed) {
        const badge = document.createElement("span");
        badge.className = "info-chip";
        badge.textContent = `✓ ${t("installed")}`;
        const delBtn = document.createElement("button");
        delBtn.type = "button";
        delBtn.className = "btn btn-ghost btn-xs";
        delBtn.textContent = t("clear");
        delBtn.addEventListener("click", async () => {
          await fetch(`/api/tts/voices/${encodeURIComponent(v.id)}`, { method: "DELETE" });
          await loadTtsVoices();
        });
        actions.appendChild(badge);
        actions.appendChild(delBtn);
      } else {
        const dlBtn = document.createElement("button");
        dlBtn.type = "button";
        dlBtn.className = "btn btn-secondary btn-xs";
        dlBtn.textContent = `⬇ ${v.size_label}`;
        dlBtn.addEventListener("click", () => downloadTtsVoice(v.id));
        actions.appendChild(dlBtn);
      }

      card.appendChild(h);
      card.appendChild(meta);
      card.appendChild(actions);
      grid.appendChild(card);
    });
  }

  async function downloadTtsVoice(voiceId) {
    const box = $("tts-pull-progress-box");
    const msg = $("tts-pull-progress-msg");
    const pct = $("tts-pull-progress-pct");
    const bar = $("tts-pull-progress-bar");
    box.classList.remove("hidden");
    msg.textContent = `Downloading ${voiceId}...`;
    pct.textContent = "0%";
    bar.style.width = "2%";
    try {
      const resp = await fetch("/api/tts/voices/download", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ voice_id: voiceId }),
      });
      const reader = resp.body.getReader();
      const dec = new TextDecoder();
      let buf = "";
      while (true) {
        const { value, done } = await reader.read();
        if (done) break;
        buf += dec.decode(value, { stream: true });
        const parts = buf.split("\n\n");
        buf = parts.pop() || "";
        for (const p of parts) {
          const line = p.split("\n").find((l) => l.startsWith("data: "));
          if (!line) continue;
          const ev = JSON.parse(line.slice(6));
          if (ev.error) throw new Error(ev.error);
          if (ev.status) msg.textContent = ev.status;
          if (ev.percent != null) {
            pct.textContent = `${ev.percent}%`;
            bar.style.width = `${ev.percent}%`;
          }
          if (ev.done) {
            showToast(`🔊 ${voiceId} ready offline!`);
            box.classList.add("hidden");
            await loadTtsVoices();
          }
        }
      }
    } catch (err) {
      box.classList.add("hidden");
      showToast(`TTS download failed: ${err.message}`);
    }
  }

  $("speak-source-btn").addEventListener("click", () => {
    speakText($("source-text").value, $("source-lang").value, "speak-source-btn");
  });

  $("speak-target-btn").addEventListener("click", () => {
    const txt = (state.lastResult && state.lastResult.translated_text) || $("target-output").textContent;
    speakText(txt, $("target-lang").value, "speak-target-btn");
  });

  if ($("tts-voice-search")) {
    $("tts-voice-search").addEventListener("input", renderTtsVoices);
  }

  // ---- Offline Neural ASR (Sherpa-ONNX Parakeet-TDT & Whisper) + Live Offline Interpreter ----

  function encodeWavPcm16(chunks, inputSampleRate) {
    let totalLen = 0;
    for (const c of chunks) totalLen += c.length;
    const merged = new Float32Array(totalLen);
    let offset = 0;
    for (const c of chunks) {
      merged.set(c, offset);
      offset += c.length;
    }

    let samples = merged;
    const targetRate = 16000;
    if (inputSampleRate !== targetRate && merged.length > 1) {
      const outLen = Math.max(1, Math.round((merged.length * targetRate) / inputSampleRate));
      samples = new Float32Array(outLen);
      const ratio = (merged.length - 1) / Math.max(1, outLen - 1);
      for (let i = 0; i < outLen; i++) {
        const pos = i * ratio;
        const idx = Math.floor(pos);
        const frac = pos - idx;
        const a = merged[idx] || 0;
        const b = merged[Math.min(idx + 1, merged.length - 1)] || a;
        samples[i] = a + (b - a) * frac;
      }
    }

    const dataSize = samples.length * 2;
    const buffer = new ArrayBuffer(44 + dataSize);
    const view = new DataView(buffer);
    const writeStr = (off, s) => {
      for (let i = 0; i < s.length; i++) view.setUint8(off + i, s.charCodeAt(i));
    };
    writeStr(0, "RIFF");
    view.setUint32(4, 36 + dataSize, true);
    writeStr(8, "WAVE");
    writeStr(12, "fmt ");
    view.setUint32(16, 16, true);
    view.setUint16(20, 1, true);
    view.setUint16(22, 1, true);
    view.setUint32(24, targetRate, true);
    view.setUint32(28, targetRate * 2, true);
    view.setUint16(32, 2, true);
    view.setUint16(34, 16, true);
    writeStr(36, "data");
    view.setUint32(40, dataSize, true);
    let pos = 44;
    for (let i = 0; i < samples.length; i++) {
      const s = Math.max(-1, Math.min(1, samples[i]));
      view.setInt16(pos, s < 0 ? s * 32768 : s * 32767, true);
      pos += 2;
    }
    return new Blob([buffer], { type: "audio/wav" });
  }

  async function loadSttModels() {
    try {
      const r = await fetch("/api/stt/models");
      if (!r.ok) return;
      const d = await r.json();
      state.sttModels = d.models || [];
      state.sttSherpaAvailable = !!d.sherpa_available;
      state.sttInstalledCount = d.installed_count || 0;
      state.sttSpokenLanguages = d.spoken_languages || ["sk", "en"];
      state.sttTinyLidInstalled = !!d.tinylid_installed;
      state.sttTinyAsrReadiness = d.tinyasr_readiness || null;
      const note = $("stt-runtime-note");
      if (note) {
        if (state.sttSherpaAvailable) {
          note.textContent = state.uiLang === "sk"
            ? "Offline ASR aktívny ✓ (Telegram TinyASR Multi-Pack + Parakeet-TDT 0.6B v3 + Whisper). Stiahnuté modely fungujú 100 % offline."
            : "Offline ASR active ✓ (Telegram TinyASR Multi-Pack + Parakeet-TDT 0.6B v3 + Whisper). Downloaded models run 100% offline.";
        } else {
          note.textContent = state.uiLang === "sk"
            ? 'Pre 100 % offline rozpoznávanie hlasu (Parakeet-TDT / Whisper) nainštalujte: pip install "sherpa-onnx<2.0"'
            : 'For 100% offline speech recognition (Parakeet-TDT / Whisper) install: pip install "sherpa-onnx<2.0"';
        }
      }
      renderTinyAsrMultiPackBox();
      renderSttModels();
    } catch (_) {}
  }

  function renderTinyAsrMultiPackBox() {
    const box = $("tinyasr-multipack-box");
    if (!box) return;
    const r = state.sttTinyAsrReadiness;
    const langs = state.sttSpokenLanguages || ["sk", "en"];
    if (!r && !state.sttModels.some((m) => m.kind === "tinyasr" && m.installed)) {
      box.classList.add("hidden");
      return;
    }
    box.classList.remove("hidden");
    box.textContent = "";
    const head = document.createElement("div");
    head.style.display = "flex";
    head.style.justifyContent = "space-between";
    head.style.alignItems = "center";
    head.style.gap = "0.5rem";
    const title = document.createElement("strong");
    title.textContent = r ? `⚡ ${r.status_display}` : "⚡ TinyASR Multi-Pack";
    const statusBadge = document.createElement("span");
    statusBadge.className = `badge ${!r || r.is_ready ? "badge-ok" : "badge-warn"}`;
    statusBadge.textContent =
      r && r.requires_lid && !r.lid_installed
        ? (state.uiLang === "sk" ? "Chýba TinyLID (3,9 MB)" : "TinyLID needed (3.9 MB)")
        : (state.uiLang === "sk" ? "Pripravené ✓" : "Ready ✓");
    head.append(title, statusBadge);
    box.appendChild(head);

    const sub = document.createElement("div");
    sub.className = "muted small";
    sub.style.marginTop = "0.35rem";
    sub.textContent = (state.uiLang === "sk" ? "Jazyky, ktorými hovorím (#1 predvolený): " : "Languages I speak (#1 fallback): ") + langs.map((l) => l.toUpperCase()).join(", ");
    box.appendChild(sub);

    const row = document.createElement("div");
    row.style.display = "flex";
    row.style.flexWrap = "wrap";
    row.style.gap = "0.35rem";
    row.style.marginTop = "0.5rem";
    const candidates = ["sk", "en", "cs", "de", "pl", "es", "fr", "it", "pt", "ru", "uk", "hu", "nl", "vi"];
    candidates.forEach((code) => {
      const idx = langs.indexOf(code);
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = `btn btn-xs ${idx >= 0 ? "btn-primary" : "btn-ghost"}`;
      btn.textContent = idx === 0 ? `${code.toUpperCase()} #1` : (idx > 0 ? `${idx + 1}. ${code.toUpperCase()}` : `+ ${code.toUpperCase()}`);
      btn.addEventListener("click", async () => {
        let next = langs.slice();
        if (idx >= 0) {
          if (next.length <= 2) return;
          next.splice(idx, 1);
        } else {
          if (next.length >= 8) return;
          next.push(code);
        }
        const resp = await fetch("/api/stt/spoken-languages", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ languages: next }),
        });
        if (resp.ok) {
          const upd = await resp.json();
          state.sttSpokenLanguages = upd.spoken_languages || next;
          state.sttTinyLidInstalled = !!upd.tinylid_installed;
          state.sttTinyAsrReadiness = upd.tinyasr_readiness || null;
          renderTinyAsrMultiPackBox();
        }
      });
      row.appendChild(btn);
    });
    box.appendChild(row);

    if (r && r.requires_lid && !r.lid_installed) {
      const dlBtn = document.createElement("button");
      dlBtn.type = "button";
      dlBtn.className = "btn btn-sm btn-primary";
      dlBtn.style.marginTop = "0.6rem";
      dlBtn.textContent = state.uiLang === "sk" ? "Stiahnuť TinyLID detektor (3,9 MB)" : "Download TinyLID Detector (3.9 MB)";
      dlBtn.addEventListener("click", downloadTinyLidDesktop);
      box.appendChild(dlBtn);
    }
  }

  async function downloadTinyLidDesktop() {
    const box = $("stt-pull-progress-box");
    const msg = $("stt-pull-progress-msg");
    const pct = $("stt-pull-progress-pct");
    const bar = $("stt-pull-progress-bar");
    if (box) box.classList.remove("hidden");
    try {
      const resp = await fetch("/api/stt/tinylid/download", { method: "POST" });
      if (!resp.ok) {
        const err = await resp.json().catch(() => ({}));
        throw new Error(err.error || `HTTP ${resp.status}`);
      }
      const reader = resp.body.getReader();
      const dec = new TextDecoder();
      let buf = "";
      while (true) {
        const { done, value } = await reader.read();
        if (done) break;
        buf += dec.decode(value, { stream: true });
        const parts = buf.split("\n\n");
        buf = parts.pop() || "";
        for (const p of parts) {
          const line = p.trim();
          if (!line.startsWith("data: ")) continue;
          const ev = JSON.parse(line.slice(6));
          if (ev.error) throw new Error(ev.error);
          if (msg && ev.status) msg.textContent = ev.status;
          if (pct && typeof ev.percent === "number") pct.textContent = `${ev.percent}%`;
          if (bar && typeof ev.percent === "number") bar.style.width = `${ev.percent}%`;
        }
      }
      await loadSttModels();
    } catch (e) {
      showToast(e.message || "TinyLID download failed", true);
    } finally {
      if (box) setTimeout(() => box.classList.add("hidden"), 1200);
    }
  }

  function renderSttModels() {
    const grid = $("stt-models-grid");
    if (!grid) return;
    grid.textContent = "";
    state.sttModels.forEach((m) => {
      const card = document.createElement("div");
      card.className = `model-card ${m.installed ? "active-model" : ""}`;
      const top = document.createElement("div");
      top.className = "model-card-top";
      const title = document.createElement("strong");
      title.textContent = m.title;
      const badge = document.createElement("span");
      badge.className = `badge ${m.installed ? "badge-ok" : "badge-info"}`;
      badge.textContent = m.installed ? t("installed") : m.size_label;
      top.append(title, badge);

      const desc = document.createElement("div");
      desc.className = "muted small";
      desc.textContent = m.description;

      const actions = document.createElement("div");
      actions.className = "row-actions";
      if (m.installed) {
        const chip = document.createElement("span");
        chip.className = "info-chip";
        chip.textContent = `✓ ${m.engine_badge}`;
        const delBtn = document.createElement("button");
        delBtn.type = "button";
        delBtn.className = "btn btn-ghost btn-xs";
        delBtn.textContent = t("clear");
        delBtn.addEventListener("click", async () => {
          await fetch(`/api/stt/models/${encodeURIComponent(m.id)}`, { method: "DELETE" });
          await loadSttModels();
        });
        actions.append(chip, delBtn);
      } else {
        const dlBtn = document.createElement("button");
        dlBtn.type = "button";
        dlBtn.className = "btn btn-primary btn-xs";
        dlBtn.textContent = `⬇ ${m.size_label}`;
        dlBtn.addEventListener("click", () => downloadSttModel(m.id));
        actions.append(dlBtn);
      }
      card.append(top, desc, actions);
      grid.appendChild(card);
    });
  }

  async function downloadSttModel(modelId) {
    const box = $("stt-pull-progress-box");
    const msg = $("stt-pull-progress-msg");
    const pct = $("stt-pull-progress-pct");
    const bar = $("stt-pull-progress-bar");
    box.classList.remove("hidden");
    msg.textContent = `Downloading ${modelId}...`;
    pct.textContent = "0%";
    bar.style.width = "2%";
    try {
      const resp = await fetch("/api/stt/models/download", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ model_id: modelId }),
      });
      const reader = resp.body.getReader();
      const dec = new TextDecoder();
      let buf = "";
      while (true) {
        const { value, done } = await reader.read();
        if (done) break;
        buf += dec.decode(value, { stream: true });
        const parts = buf.split("\n\n");
        buf = parts.pop() || "";
        for (const p of parts) {
          const line = p.split("\n").find((l) => l.startsWith("data: "));
          if (!line) continue;
          const ev = JSON.parse(line.slice(6));
          if (ev.error) throw new Error(ev.error);
          if (ev.status) msg.textContent = ev.status;
          if (ev.percent != null) {
            pct.textContent = `${ev.percent}%`;
            bar.style.width = `${ev.percent}%`;
          }
          if (ev.done) {
            showToast(`🎤 ${modelId} ready offline!`);
            box.classList.add("hidden");
            await loadSttModels();
          }
        }
      }
    } catch (err) {
      box.classList.add("hidden");
      showToast(`ASR download failed: ${err.message}`);
    }
  }

  async function transcribeAudioBlob(wavBlob, langHint) {
    const resp = await fetch(`/api/stt/transcribe?lang=${encodeURIComponent(langHint || "auto")}`, {
      method: "POST",
      headers: { "Content-Type": "audio/wav" },
      body: wavBlob,
    });
    const data = await resp.json().catch(() => ({}));
    if (!resp.ok) {
      const err = new Error(data.error || `HTTP ${resp.status}`);
      err.fallbackBrowser = !!data.fallback_browser;
      err.code = data.code || "";
      throw err;
    }
    return data;
  }

  async function ensureOfflineSttReady() {
    await loadSttModels();
    if (state.sttSherpaAvailable && state.sttInstalledCount > 0) return true;
    const msg = !state.sttSherpaAvailable
      ? (state.uiLang === "sk"
          ? 'Pre 100 % offline diktovanie nainštalujte: pip install "sherpa-onnx<2.0"'
          : 'For 100% offline dictation install: pip install "sherpa-onnx<2.0"')
      : (state.uiLang === "sk"
          ? "Stiahnite si Parakeet-TDT 0.6B alebo Whisper v záložke Modely pre 100 % offline hlas."
          : "Download Parakeet-TDT 0.6B or Whisper in Models tab for 100% offline speech recognition.");
    showToast(msg);
    if (state.sttSherpaAvailable && state.sttInstalledCount === 0) {
      switchTab("models");
    }
    return false;
  }

  async function startAudioCapture(onSegment, onRms, singleShot) {
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
      throw new Error(state.uiLang === "sk" ? "Mikrofón nie je dostupný v tomto prehliadači." : "Microphone is not available in this browser.");
    }
    const stream = await navigator.mediaDevices.getUserMedia({
      audio: { echoCancellation: true, noiseSuppression: true, autoGainControl: true, channelCount: 1 },
    });
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    const ctx = new AudioCtx();
    const src = ctx.createMediaStreamSource(stream);
    const proc = ctx.createScriptProcessor(4096, 1, 1);
    const sampleRate = ctx.sampleRate;

    let chunks = [];
    let speechStarted = false;
    let silentMs = 0;
    let activeMs = 0;
    let stopped = false;

    const flush = () => {
      if (chunks.length === 0) return;
      const toSend = chunks;
      chunks = [];
      speechStarted = false;
      silentMs = 0;
      activeMs = 0;
      const blob = encodeWavPcm16(toSend, sampleRate);
      onSegment(blob);
    };

    proc.onaudioprocess = (ev) => {
      if (stopped) return;
      const input = ev.inputBuffer.getChannelData(0);
      if (state.ttsPlayingForLiveMute) {
        if (onRms) onRms(0);
        return;
      }
      let sum = 0;
      for (let i = 0; i < input.length; i++) sum += input[i] * input[i];
      const rms = Math.sqrt(sum / input.length);
      if (onRms) onRms(Math.min(1, rms * 10));

      const frameMs = (input.length / sampleRate) * 1000;
      const threshold = 0.016;
      if (rms >= threshold) {
        speechStarted = true;
        silentMs = 0;
        chunks.push(new Float32Array(input));
        activeMs += frameMs;
        if (activeMs >= 15000) flush();
      } else if (speechStarted) {
        chunks.push(new Float32Array(input));
        silentMs += frameMs;
        activeMs += frameMs;
        const maxSilence = singleShot ? 1400 : 1050;
        if (silentMs >= maxSilence) {
          flush();
          if (singleShot) stop();
        }
      }
    };

    src.connect(proc);
    proc.connect(ctx.destination);

    const stop = (flushRemaining = false) => {
      if (stopped) return;
      stopped = true;
      if (flushRemaining && chunks.length > 0) flush();
      try { proc.disconnect(); } catch (_) {}
      try { src.disconnect(); } catch (_) {}
      try { stream.getTracks().forEach((tr) => tr.stop()); } catch (_) {}
      try { ctx.close(); } catch (_) {}
      if (onRms) onRms(0);
    };
    return { stop };
  }

  function stopDictate(flushRemaining = true) {
    if (state.dictateSession) {
      const s = state.dictateSession;
      state.dictateSession = null;
      s.stop(flushRemaining);
    }
    state.isDictating = false;
    const btn = $("dictate-btn");
    if (btn) {
      btn.textContent = "🎤";
      btn.classList.remove("btn-recording");
    }
  }

  async function toggleDictate() {
    if (state.isLiveActive) stopLiveInterpreter();
    if (state.isDictating) {
      stopDictate(true);
      return;
    }
    const ready = await ensureOfflineSttReady();
    if (!ready) return;

    const btn = $("dictate-btn");
    state.isDictating = true;
    btn.textContent = "⏹";
    btn.classList.add("btn-recording");
    showToast(state.uiLang === "sk" ? "🎤 Počúvam (hovorte)..." : "🎤 Listening (speak now)...");

    try {
      state.dictateSession = await startAudioCapture(
        async (wavBlob) => {
          stopDictate(false);
          showToast(state.uiLang === "sk" ? "Prepisujem lokálne..." : "Transcribing locally...");
          try {
            const res = await transcribeAudioBlob(wavBlob, $("source-lang").value);
            if (res.text && res.text.trim()) {
              $("source-text").value = res.text.trim();
              updateCounts();
              runDetect();
              showToast(`🎤 ${res.engine} (${res.duration_ms} ms)`);
              translateNow();
            } else {
              showToast(state.uiLang === "sk" ? "Nerozpoznaná reč — skúste znova." : "No speech recognized — try again.");
            }
          } catch (err) {
            showToast(`ASR: ${err.message}`);
          }
        },
        null,
        true
      );
    } catch (err) {
      stopDictate(false);
      showToast(err.message);
    }
  }

  function renderLiveTurns() {
    const list = $("live-turns-list");
    if (!list) return;
    list.textContent = "";
    state.liveTurns.forEach((turn) => {
      const card = document.createElement("div");
      card.className = "live-turn";

      const head = document.createElement("div");
      head.className = "live-turn-head";
      const meta = document.createElement("span");
      meta.textContent = `${turn.fromLang.toUpperCase()} → ${turn.toLang.toUpperCase()} • ${turn.engine}`;
      const acts = document.createElement("div");
      acts.className = "row-actions";

      const spkBtn = document.createElement("button");
      spkBtn.type = "button";
      spkBtn.className = "btn btn-ghost btn-xs";
      spkBtn.textContent = "🔊";
      spkBtn.addEventListener("click", () => speakLiveAudio(turn.translatedText, turn.toLang));

      const cpyBtn = document.createElement("button");
      cpyBtn.type = "button";
      cpyBtn.className = "btn btn-ghost btn-xs";
      cpyBtn.textContent = "📋";
      cpyBtn.addEventListener("click", async () => {
        try {
          suppressSelfCopy(turn.translatedText);
          await navigator.clipboard.writeText(turn.translatedText);
          showToast(t("copied"));
        } catch (_) {}
      });
      acts.append(spkBtn, cpyBtn);
      head.append(meta, acts);

      const srcEl = document.createElement("div");
      srcEl.className = "live-turn-src";
      srcEl.textContent = turn.sourceText;

      const tgtEl = document.createElement("div");
      tgtEl.className = "live-turn-tgt";
      tgtEl.textContent = turn.translatedText || "...";

      card.append(head, srcEl, tgtEl);
      list.appendChild(card);
    });
  }

  async function speakLiveAudio(text, langCode) {
    if (!text || !text.trim()) return;
    state.ttsPlayingForLiveMute = true;
    try {
      const resp = await fetch("/api/tts/speak", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ text: text.trim(), lang: langCode, speed: 1.0 }),
      });
      if (resp.ok) {
        const blob = await resp.blob();
        const url = URL.createObjectURL(blob);
        await new Promise((resolve) => {
          const audio = new Audio(url);
          audio.onended = () => { URL.revokeObjectURL(url); resolve(); };
          audio.onerror = () => { URL.revokeObjectURL(url); resolve(); };
          audio.play().catch(() => { URL.revokeObjectURL(url); resolve(); });
        });
      }
    } catch (_) {
    } finally {
      setTimeout(() => { state.ttsPlayingForLiveMute = false; }, 250);
    }
  }

  function stopLiveInterpreter() {
    if (state.liveSession) {
      const s = state.liveSession;
      state.liveSession = null;
      s.stop(false);
    }
    state.isLiveActive = false;
    state.ttsPlayingForLiveMute = false;
    $("live-drawer").classList.add("hidden");
    const btn = $("live-toggle-btn");
    if (btn) btn.classList.remove("btn-recording");
  }

  async function startLiveInterpreter() {
    if (state.isDictating) stopDictate(false);
    const ready = await ensureOfflineSttReady();
    if (!ready) return;

    state.isLiveActive = true;
    $("live-drawer").classList.remove("hidden");
    $("live-toggle-btn").classList.add("btn-recording");
    $("live-status-text").textContent = state.uiLang === "sk" ? "Počúvam 100 % offline..." : "Listening 100% offline...";

    try {
      state.liveSession = await startAudioCapture(
        async (wavBlob) => {
          if (!state.isLiveActive) return;
          $("live-status-text").textContent = state.uiLang === "sk" ? "Prepisujem & prekladám..." : "Transcribing & translating...";
          try {
            const stt = await transcribeAudioBlob(wavBlob, $("source-lang").value);
            const spoken = (stt.text || "").trim();
            if (!spoken || !state.isLiveActive) {
              $("live-status-text").textContent = state.uiLang === "sk" ? "Počúvam 100 % offline..." : "Listening 100% offline...";
              return;
            }
            const uiSrc = $("source-lang").value;
            const uiTgt = $("target-lang").value;
            const twoWay = $("live-twoway-cb").checked;
            const detected = (stt.detected_lang || "").split("-")[0].toLowerCase();
            let fromLang = uiSrc === "auto" ? (detected || "auto") : uiSrc;
            let toLang = uiTgt;
            if (twoWay && detected && detected === uiTgt.split("-")[0].toLowerCase()) {
              fromLang = uiTgt;
              toLang = uiSrc === "auto" ? (uiTgt === "en" ? "sk" : "en") : uiSrc;
            }

            const turn = {
              sourceText: spoken,
              translatedText: "...",
              fromLang: fromLang === "auto" ? (detected || "auto") : fromLang,
              toLang,
              engine: stt.engine || "Offline ASR",
            };
            state.liveTurns.unshift(turn);
            if (state.liveTurns.length > 20) state.liveTurns.pop();
            renderLiveTurns();

            const trResp = await fetch("/api/translate", {
              method: "POST",
              headers: { "Content-Type": "application/json" },
              body: JSON.stringify({
                text: spoken,
                source_lang: fromLang,
                target_lang: toLang,
                model: state.selectedModel || null,
                tone: $("tone-select").value,
                context_note: $("context-note-input").value.trim(),
                preserve_code: $("preserve-code-cb").checked,
                use_saved_glossary: true,
                use_cache: true,
                save_history: true,
              }),
            });
            const trData = await trResp.json();
            if (!trResp.ok) throw new Error(trData.error || "Translation failed");

            turn.translatedText = trData.translated_text || "";
            if (trData.source_lang) turn.fromLang = trData.source_lang;
            renderLiveTurns();

            $("source-text").value = spoken;
            $("target-output").textContent = turn.translatedText;
            state.lastResult = trData;
            updateCounts();

            if ($("live-autospeak-cb").checked && turn.translatedText) {
              $("live-status-text").textContent = state.uiLang === "sk" ? "🔊 Čítam preklad..." : "🔊 Speaking translation...";
              await speakLiveAudio(turn.translatedText, toLang);
            }
            if (state.isLiveActive) {
              $("live-status-text").textContent = state.uiLang === "sk" ? "Počúvam 100 % offline..." : "Listening 100% offline...";
            }
          } catch (err) {
            if (state.isLiveActive) {
              $("live-status-text").textContent = `${state.uiLang === "sk" ? "Chyba" : "Error"}: ${err.message}`;
            }
          }
        },
        (rms) => {
          const fill = $("live-rms-fill");
          if (fill) fill.style.width = `${Math.round(rms * 100)}%`;
        },
        false
      );
    } catch (err) {
      stopLiveInterpreter();
      showToast(err.message);
    }
  }

  $("dictate-btn").addEventListener("click", toggleDictate);
  $("live-toggle-btn").addEventListener("click", () => {
    if (state.isLiveActive) stopLiveInterpreter();
    else startLiveInterpreter();
  });
  $("live-stop-btn").addEventListener("click", stopLiveInterpreter);

  $("copy-btn").addEventListener("click", async () => {
    const txt = (state.lastResult && state.lastResult.translated_text) || $("target-output").textContent;
    if (!txt.trim()) return;
    try {
      suppressSelfCopy(txt);
      await navigator.clipboard.writeText(txt);
      showToast(t("copied"));
    } catch (_) {}
  });

  $("fav-btn").addEventListener("click", async () => {
    if (!state.lastResult || !state.lastResult.history_id) return;
    const r = await fetch(`/api/history/${state.lastResult.history_id}/favorite`, { method: "POST" });
    const d = await r.json();
    const btn = $("fav-btn");
    btn.textContent = d.favorite ? "★" : "☆";
    btn.classList.toggle("fav-active", !!d.favorite);
  });

  $("alternatives-btn").addEventListener("click", loadAlternatives);
  $("close-alternatives-btn").addEventListener("click", () => $("alternatives-panel").classList.add("hidden"));

  // Documents events
  const dz = $("dropzone");
  $("pick-file-btn").addEventListener("click", (e) => {
    e.stopPropagation();
    $("doc-file-input").click();
  });
  dz.addEventListener("click", () => $("doc-file-input").click());
  $("doc-file-input").addEventListener("change", (e) => setSelectedDoc(e.target.files[0]));
  dz.addEventListener("dragover", (e) => {
    e.preventDefault();
    dz.classList.add("dragover");
  });
  dz.addEventListener("dragleave", () => dz.classList.remove("dragover"));
  dz.addEventListener("drop", (e) => {
    e.preventDefault();
    dz.classList.remove("dragover");
    if (e.dataTransfer.files.length) setSelectedDoc(e.dataTransfer.files[0]);
  });
  $("start-doc-btn").addEventListener("click", startDocumentTranslation);
  if ($("read-doc-btn")) $("read-doc-btn").addEventListener("click", startReadSelectedDocument);
  if ($("doc-listen-result-btn")) $("doc-listen-result-btn").addEventListener("click", startReadTranslatedDocument);
  if ($("reader-play-btn")) $("reader-play-btn").addEventListener("click", toggleReaderPlayPause);
  if ($("reader-prev-btn")) {
    $("reader-prev-btn").addEventListener("click", () => {
      if (!state.reader.sections.length) return;
      const prevIdx = Math.max(0, state.reader.index - 1);
      stopReaderPlayback();
      state.reader.index = prevIdx;
      playReaderFromCurrent();
    });
  }
  if ($("reader-next-btn")) {
    $("reader-next-btn").addEventListener("click", () => {
      if (!state.reader.sections.length) return;
      const nextIdx = Math.min(state.reader.sections.length - 1, state.reader.index + 1);
      stopReaderPlayback();
      state.reader.index = nextIdx;
      playReaderFromCurrent();
    });
  }
  if ($("reader-stop-btn")) {
    $("reader-stop-btn").addEventListener("click", () => stopReaderPlayback({ resetIndex: true }));
  }
  if ($("reader-close-btn")) {
    $("reader-close-btn").addEventListener("click", () => {
      stopReaderPlayback({ resetIndex: true });
      $("doc-reader-wrap").classList.add("hidden");
    });
  }
  if ($("reader-lang")) {
    $("reader-lang").addEventListener("change", () => {
      const wasPlaying = state.reader.playing && !state.reader.paused;
      const curIdx = state.reader.index;
      stopReaderPlayback();
      state.reader.lang = $("reader-lang").value;
      state.reader.voiceId = "";
      if ($("reader-voice")) $("reader-voice").value = "";
      state.reader.index = curIdx;
      if (wasPlaying) playReaderFromCurrent();
      else updateReaderUi();
    });
  }
  if ($("reader-voice")) {
    $("reader-voice").addEventListener("change", () => {
      const wasPlaying = state.reader.playing && !state.reader.paused;
      const curIdx = state.reader.index;
      stopReaderPlayback();
      state.reader.voiceId = $("reader-voice").value || "";
      state.reader.index = curIdx;
      if (wasPlaying) playReaderFromCurrent();
      else updateReaderUi();
    });
  }
  if ($("reader-speed")) {
    $("reader-speed").addEventListener("change", () => {
      const wasPlaying = state.reader.playing && !state.reader.paused;
      const curIdx = state.reader.index;
      stopReaderPlayback();
      state.reader.speed = parseFloat($("reader-speed").value) || 1.0;
      state.reader.index = curIdx;
      if (wasPlaying) playReaderFromCurrent();
      else updateReaderUi();
    });
  }
  if ($("reader-export-btn")) $("reader-export-btn").addEventListener("click", exportReaderAudioWav);

  // Glossary events
  $("glossary-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const resp = await fetch("/api/glossary", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        source_lang: $("gloss-src-lang").value,
        target_lang: $("gloss-tgt-lang").value,
        source_term: $("gloss-src-term").value,
        target_term: $("gloss-tgt-term").value,
        note: $("gloss-note").value,
      }),
    });
    if (resp.ok) {
      $("gloss-src-term").value = "";
      $("gloss-tgt-term").value = "";
      $("gloss-note").value = "";
      loadGlossary();
      showToast(state.uiLang === "sk" ? "Pojem pridaný do glosára" : "Term added to glossary");
    }
  });
  $("glossary-import-toggle").addEventListener("click", () => {
    $("glossary-import-box").classList.toggle("hidden");
  });
  $("glossary-import-submit").addEventListener("click", async () => {
    const csv = $("glossary-csv-input").value;
    if (!csv.trim()) return;
    const r = await fetch("/api/glossary/import", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        csv,
        source_lang: $("gloss-src-lang").value,
        target_lang: $("gloss-tgt-lang").value,
      }),
    });
    const d = await r.json();
    $("glossary-csv-input").value = "";
    $("glossary-import-box").classList.add("hidden");
    loadGlossary();
    showToast(
      state.uiLang === "sk"
        ? `Importovaných pojmov: ${d.imported || 0}`
        : `Imported terms: ${d.imported || 0}`
    );
  });

  // History events
  $("history-search").addEventListener("input", loadHistory);
  $("history-fav-only").addEventListener("change", loadHistory);
  $("clear-history-btn").addEventListener("click", async () => {
    await fetch("/api/history/clear", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ keep_favorites: true }),
    });
    loadHistory();
    showToast(
      state.uiLang === "sk"
        ? "História vyčistená (obľúbené ponechané)"
        : "History cleared (favorites kept)"
    );
  });
  $("clear-cache-btn").addEventListener("click", async () => {
    await fetch("/api/cache/clear", { method: "POST" });
    loadHistory();
    showToast(state.uiLang === "sk" ? "Pamäť prekladov vyčistená" : "Translation Memory cleared");
  });
  document.querySelectorAll("[data-doc-view]").forEach((b) => {
    b.addEventListener("click", () => setDocView(b.getAttribute("data-doc-view")));
  });
  const docCopyBtn = $("doc-copy-btn");
  if (docCopyBtn) {
    docCopyBtn.addEventListener("click", async () => {
      // Copies what is shown: the source in the Original view, otherwise the translation.
      const job = state.docJob;
      const wantSource = !!job && state.docView === "source" && !!job.source_preview_text;
      const txt = (job ? (wantSource ? job.source_preview_text : job.preview_text) : $("doc-preview")?.textContent) || "";
      if (!txt) return;
      try {
        suppressSelfCopy(txt);
        await navigator.clipboard.writeText(txt);
        showToast(t(wantSource ? "copied_source" : "copied"));
      } catch (_) {
        showToast(state.uiLang === "sk" ? "Skopírovanie zlyhalo" : "Copy failed");
      }
    });
  }

  $("refresh-models-btn").addEventListener("click", refreshModels);

  // Donate modal (100% offline addresses + offline SVG QRs)
  const DONATE_COINS = {
    ln: {
      label: "⚡ Bitcoin Lightning (AlbyHub)",
      address: "liberationtravel@getalby.com",
      uri: "lightning:LNURL1DP68GURN8GHJ7EM9W3SKCCNE9E3K7MF09EMK2MRV944KUMMHDCHKCMN4WFK8QTMVD93X2UNPW35K7MN5WFSHVETV05X2E7",
      qr: "/static/qr/ln.svg",
    },
    xmr: {
      label: "Monero (XMR)",
      address: "85jbhNcDuhhC9YXUFFbcEaN38Gv42T4xwCoMPqxbhZC1jJBtVPcsAxXb1BTk7ZzZKdefHGF18BEdGiy1Z11uTv7G77YKjK5",
      uri: "monero:85jbhNcDuhhC9YXUFFbcEaN38Gv42T4xwCoMPqxbhZC1jJBtVPcsAxXb1BTk7ZzZKdefHGF18BEdGiy1Z11uTv7G77YKjK5",
      qr: "/static/qr/xmr.svg",
    },
    zec: {
      label: "Zcash Shielded (ZEC)",
      address: "u1q5xmxesfqkkfxlg7vg4hywk6zvzuqlfnmwcve45a4h6a087g83x5c6uesg2dl25gvzeexqnun6t0flvph37wpry8ywjqqm7339j029nuyyvz8tdcdhdvcy2jyzaw4uyvy75ul9l0lhg00x4s9dvhm29l0kwttd0ge0f5f2urrg63hjtf",
      uri: "zcash:u1q5xmxesfqkkfxlg7vg4hywk6zvzuqlfnmwcve45a4h6a087g83x5c6uesg2dl25gvzeexqnun6t0flvph37wpry8ywjqqm7339j029nuyyvz8tdcdhdvcy2jyzaw4uyvy75ul9l0lhg00x4s9dvhm29l0kwttd0ge0f5f2urrg63hjtf",
      qr: "/static/qr/zec.svg",
    },
  };
  let activeDonateCoin = "ln";
  function selectDonateCoin(coin) {
    activeDonateCoin = coin;
    const cfg = DONATE_COINS[coin];
    $("donate-coin-label").textContent = cfg.label;
    $("donate-address-box").textContent = cfg.address;
    $("donate-qr-img").src = cfg.qr;
    $("donate-wallet-link").href = cfg.uri;
    document.querySelectorAll(".donate-tab").forEach((b) => {
      b.classList.toggle("active", b.dataset.coin === coin);
    });
  }
  $("donate-btn").addEventListener("click", () => {
    selectDonateCoin(activeDonateCoin);
    $("donate-modal").classList.remove("hidden");
  });
  $("donate-close-btn").addEventListener("click", () => $("donate-modal").classList.add("hidden"));
  $("donate-modal").addEventListener("click", (e) => {
    if (e.target === $("donate-modal")) $("donate-modal").classList.add("hidden");
  });
  document.querySelectorAll(".donate-tab").forEach((b) => {
    b.addEventListener("click", () => selectDonateCoin(b.dataset.coin));
  });
  $("donate-copy-btn").addEventListener("click", async () => {
    try {
      suppressSelfCopy(DONATE_COINS[activeDonateCoin].address);
      await navigator.clipboard.writeText(DONATE_COINS[activeDonateCoin].address);
      showToast(state.uiLang === "sk" ? "Adresa skopírovaná ✓" : "Address copied ✓");
    } catch (_) {}
  });

  // Prevent Ctrl+C inside our own translator window from self-triggering the Ctrl+C+C popup.
  document.addEventListener("copy", () => {
    if (!state.doubleCopyHotkey) return;
    const sel = window.getSelection ? String(window.getSelection()) : "";
    const active = document.activeElement;
    let copied = sel;
    if (!copied && active && (active.tagName === "TEXTAREA" || active.tagName === "INPUT")) {
      try {
        copied = active.value.slice(active.selectionStart || 0, active.selectionEnd || 0);
      } catch (_) {}
    }
    if (copied && copied.trim()) suppressSelfCopy(copied);
  });

  // Keyboard shortcuts
  document.addEventListener("keydown", (e) => {
    if ((e.ctrlKey || e.metaKey) && e.key === "Enter") {
      e.preventDefault();
      translateNow();
    } else if ((e.ctrlKey || e.metaKey) && e.shiftKey && e.key.toLowerCase() === "s") {
      e.preventDefault();
      $("swap-btn").click();
    }
  });

  // Desktop auto-shutdown lifecycle heartbeat (only active when launched via desktop_launcher)
  let lifecycleStarted = false;
  function startDesktopLifecycleHeartbeat() {
    if (lifecycleStarted) return;
    lifecycleStarted = true;
    const clientId = `${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
    const sendPing = () => {
      fetch("/api/lifecycle/ping", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ client_id: clientId }),
        keepalive: true,
      }).catch(() => {});
    };
    const sendBye = () => {
      const payload = JSON.stringify({ client_id: clientId });
      if (navigator.sendBeacon) {
        navigator.sendBeacon("/api/lifecycle/bye", new Blob([payload], { type: "application/json" }));
      } else {
        fetch("/api/lifecycle/bye", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: payload,
          keepalive: true,
        }).catch(() => {});
      }
    };
    sendPing();
    setInterval(sendPing, 10000);
    document.addEventListener("visibilitychange", () => {
      if (!document.hidden) sendPing();
    });
    window.addEventListener("focus", sendPing);
    window.addEventListener("pagehide", sendBye);
    window.addEventListener("beforeunload", sendBye);
  }

  // ---- Direct Photo Scan / Upload / Paste -> 100% Offline OCR -> Auto-Detect -> Translate ----

  function clearSourcePhoto() {
    if (state.sourcePhotoUrl) {
      try { URL.revokeObjectURL(state.sourcePhotoUrl); } catch (_) {}
      state.sourcePhotoUrl = null;
    }
    const bar = $("source-photo-bar");
    const thumb = $("source-photo-thumb");
    const status = $("source-photo-status");
    const input = $("photo-file-input");
    if (thumb) thumb.removeAttribute("src");
    if (status) status.textContent = "";
    if (bar) bar.classList.add("hidden");
    if (input) input.value = "";
  }

  function stopCameraStream() {
    if (state.cameraStream) {
      try {
        state.cameraStream.getTracks().forEach((tr) => tr.stop());
      } catch (_) {}
      state.cameraStream = null;
    }
    const video = $("camera-video");
    if (video) video.srcObject = null;
  }

  function closeCameraModal() {
    stopCameraStream();
    const modal = $("camera-modal");
    if (modal) modal.classList.add("hidden");
  }

  async function openCameraModal() {
    const modal = $("camera-modal");
    const video = $("camera-video");
    const errEl = $("camera-error");
    const capBtn = $("camera-capture-btn");
    if (!modal || !video) return;

    stopCameraStream();
    if (errEl) {
      errEl.textContent = "";
      errEl.classList.add("hidden");
    }
    if (capBtn) capBtn.disabled = true;
    modal.classList.remove("hidden");

    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
      if (errEl) {
        errEl.textContent = t("camera_unavailable");
        errEl.classList.remove("hidden");
      }
      return;
    }

    try {
      const stream = await navigator.mediaDevices.getUserMedia({
        video: { facingMode: { ideal: "environment" }, width: { ideal: 1920 }, height: { ideal: 1080 } },
        audio: false,
      });
      state.cameraStream = stream;
      video.srcObject = stream;
      await video.play().catch(() => {});
      if (capBtn) capBtn.disabled = false;
    } catch (err) {
      if (errEl) {
        errEl.textContent = `${t("camera_unavailable")} (${err && err.message ? err.message : "camera"})`;
        errEl.classList.remove("hidden");
      }
    }
  }

  async function processPhotoInput(fileOrBlob, filename = "photo.jpg") {
    if (!fileOrBlob || state.isScanningPhoto) return;
    state.isScanningPhoto = true;

    if (state.sourcePhotoUrl) {
      try { URL.revokeObjectURL(state.sourcePhotoUrl); } catch (_) {}
    }
    state.sourcePhotoUrl = URL.createObjectURL(fileOrBlob);

    const bar = $("source-photo-bar");
    const thumb = $("source-photo-thumb");
    const status = $("source-photo-status");
    const title = $("source-photo-title");
    if (thumb) thumb.src = state.sourcePhotoUrl;
    if (title) title.textContent = t("photo_input_label");
    if (status) status.textContent = t("photo_ocr_running");
    if (bar) bar.classList.remove("hidden");
    $("translation-telemetry").textContent = t("photo_ocr_running");

    const fd = new FormData();
    fd.append("file", fileOrBlob, filename || "photo.jpg");
    fd.append("source_lang", $("source-lang").value);
    fd.append("target_lang", $("target-lang").value);

    try {
      const resp = await fetch("/api/ocr/image", { method: "POST", body: fd });
      const data = await resp.json().catch(() => ({}));
      if (!resp.ok) {
        throw new Error(data.error || `HTTP ${resp.status}`);
      }
      const extracted = (data.text || "").trim();
      if (!extracted) {
        throw new Error(t("photo_ocr_empty"));
      }

      $("source-text").value = extracted;
      updateCounts();

      const detCode = data.detected_lang || "";
      const detName = state.uiLang === "sk" ? (data.detected_name_sk || detCode) : (data.detected_name_en || detCode);
      const confPct = Math.round((data.confidence || 0) * 100);

      if ($("source-lang").value === "auto" && detCode) {
        state.detectedLang = detCode;
        const badge = $("detected-badge");
        if (badge) {
          badge.textContent = confPct > 0 ? `${detName} (${confPct}%)` : detName;
          badge.classList.remove("hidden");
        }
        // Smart target auto-switch if detected photo language matches current target
        if ($("target-lang").value === detCode) {
          $("target-lang").value = detCode === "sk" ? "en" : "sk";
          updateDocSummary();
        }
      }

      const metaParts = [];
      if (detName) metaParts.push(confPct > 0 ? `${detName} (${confPct}%)` : detName);
      if (data.tess_langs) metaParts.push(`OCR: ${data.tess_langs}`);
      if (data.duration_ms) metaParts.push(`${data.duration_ms} ms`);
      if (status) status.textContent = metaParts.join(" • ");

      await translateNow({ fromRealtime: false });
    } catch (err) {
      const msg = (err && err.message) || t("photo_ocr_empty");
      if (status) status.textContent = `⚠️ ${msg}`;
      $("translation-telemetry").textContent = `⚠️ ${msg}`;
      showToast(msg);
    } finally {
      state.isScanningPhoto = false;
    }
  }

  function captureCameraFrame() {
    const video = $("camera-video");
    const canvas = $("camera-canvas");
    if (!video || !canvas || !video.videoWidth || !video.videoHeight) return;
    canvas.width = video.videoWidth;
    canvas.height = video.videoHeight;
    const ctx = canvas.getContext("2d");
    ctx.drawImage(video, 0, 0, canvas.width, canvas.height);
    canvas.toBlob(
      (blob) => {
        closeCameraModal();
        if (blob) {
          processPhotoInput(blob, "camera-scan.jpg");
        }
      },
      "image/jpeg",
      0.92
    );
  }

  const photoUploadBtn = $("photo-upload-btn");
  const photoFileInput = $("photo-file-input");
  const photoCameraBtn = $("photo-camera-btn");
  const photoClearBtn = $("source-photo-clear-btn");
  const cameraCloseBtn = $("camera-close-btn");
  const cameraCaptureBtn = $("camera-capture-btn");
  const cameraUploadFallbackBtn = $("camera-upload-fallback-btn");
  const cameraModal = $("camera-modal");
  const sourcePane = $("source-pane");

  if (photoUploadBtn && photoFileInput) {
    photoUploadBtn.addEventListener("click", () => photoFileInput.click());
    photoFileInput.addEventListener("change", () => {
      const f = photoFileInput.files && photoFileInput.files[0];
      if (f) processPhotoInput(f, f.name);
      photoFileInput.value = "";
    });
  }
  if (photoCameraBtn) photoCameraBtn.addEventListener("click", openCameraModal);
  if (photoClearBtn) photoClearBtn.addEventListener("click", clearSourcePhoto);
  if (cameraCloseBtn) cameraCloseBtn.addEventListener("click", closeCameraModal);
  if (cameraCaptureBtn) cameraCaptureBtn.addEventListener("click", captureCameraFrame);
  if (cameraUploadFallbackBtn && photoFileInput) {
    cameraUploadFallbackBtn.addEventListener("click", () => {
      closeCameraModal();
      photoFileInput.click();
    });
  }
  if (cameraModal) {
    cameraModal.addEventListener("click", (ev) => {
      if (ev.target === cameraModal) closeCameraModal();
    });
  }
  document.addEventListener("keydown", (ev) => {
    if (ev.key === "Escape" && cameraModal && !cameraModal.classList.contains("hidden")) {
      closeCameraModal();
    }
  });

  // Allow pasting a screenshot (Ctrl+V) or dropping a photo directly onto the Source Pane
  $("source-text").addEventListener("paste", (ev) => {
    const items = ev.clipboardData && ev.clipboardData.items;
    if (!items) return;
    for (let i = 0; i < items.length; i++) {
      const it = items[i];
      if (it.kind === "file" && it.type && it.type.startsWith("image/")) {
        const file = it.getAsFile();
        if (file) {
          ev.preventDefault();
          processPhotoInput(file, file.name || "clipboard-image.png");
          return;
        }
      }
    }
  });

  if (sourcePane) {
    sourcePane.addEventListener("dragover", (ev) => {
      if (ev.dataTransfer && Array.from(ev.dataTransfer.types || []).includes("Files")) {
        ev.preventDefault();
        sourcePane.classList.add("photo-dragover");
      }
    });
    sourcePane.addEventListener("dragleave", () => sourcePane.classList.remove("photo-dragover"));
    sourcePane.addEventListener("drop", (ev) => {
      sourcePane.classList.remove("photo-dragover");
      const file = ev.dataTransfer && ev.dataTransfer.files && ev.dataTransfer.files[0];
      if (file && ((file.type && file.type.startsWith("image/")) || /\.(png|jpe?g|webp|bmp|tiff?)$/i.test(file.name))) {
        ev.preventDefault();
        processPhotoInput(file, file.name);
      }
    });
  }

  // Quick-Translate Popup Mode (?quick=1&text=...) used by Ctrl+C+C & OS Highlight shortcuts
  const urlParams = new URLSearchParams(window.location.search);
  const isQuickPopup = urlParams.get("quick") === "1";
  const incomingQuickText = urlParams.get("text") || "";
  if (isQuickPopup) {
    document.body.classList.add("quick-mode");
  }

  // Init
  applyTheme(state.theme, false);
  applyI18n();
  if (state.needsThemeOnboarding && !isQuickPopup) {
    $("theme-onboarding-modal").classList.remove("hidden");
  }
  bootstrap().then(() => {
    if (incomingQuickText.trim()) {
      $("source-text").value = incomingQuickText.trim();
      updateCounts();
      runDetect();
      translateNow();
    }
  });
})();
