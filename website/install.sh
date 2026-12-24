#!/usr/bin/env bash
# Perfect Offline Translator — 1-Line Linux Installer (Zero Root Required)
# Usage: curl -fsSL https://offlinetranslator.app/install.sh | bash
# Source: https://github.com/wilderko/perfect-offline-translator
set -euo pipefail

REPO="wilderko/perfect-offline-translator"
BIN_DIR="${HOME}/.local/bin"
APP_DIR="${HOME}/.local/share/applications"
ICON_DIR="${HOME}/.local/share/icons/hicolor/scalable/apps"
DATA_DIR="${XDG_DATA_HOME:-${HOME}/.local/share}/perfect-offline-translator"

mkdir -p "${BIN_DIR}" "${APP_DIR}" "${ICON_DIR}" "${DATA_DIR}"

echo "=== Installing Perfect Offline Translator for Linux ==="

ARCH="$(uname -m)"
if [ "${ARCH}" = "x86_64" ] || [ "${ARCH}" = "amd64" ]; then
  BIN_URL="https://github.com/${REPO}/releases/latest/download/perfect-offline-translator-linux-x64"
  TARGET_BIN="${BIN_DIR}/perfect-offline-translator"
  TMP_BIN="${TARGET_BIN}.tmp.$$"

  echo "Downloading standalone Linux x64 binary (no Python or pip required)..."
  curl -fL --progress-bar "${BIN_URL}" -o "${TMP_BIN}"
  chmod +x "${TMP_BIN}"

  echo "Running self-check..."
  "${TMP_BIN}" --smoke-test
  mv -f "${TMP_BIN}" "${TARGET_BIN}"
  ln -sf "${TARGET_BIN}" "${BIN_DIR}/offlinetranslator"
else
  echo "Detected ${ARCH} Linux — installing isolated Python environment in ${DATA_DIR}..."
  command -v python3 >/dev/null 2>&1 || {
    echo "Error: python3 is required on ${ARCH}. Install Python 3.10+ and re-run." >&2
    exit 1
  }
  TAG="$(curl -fsSL "https://api.github.com/repos/${REPO}/releases/latest" | python3 -c 'import json,sys; print(json.load(sys.stdin)["tag_name"])')"
  ARCHIVE_URL="https://github.com/${REPO}/releases/download/${TAG}/perfect-offline-translator-${TAG}-linux.tar.gz"
  TMP_TAR="$(mktemp)"
  trap 'rm -f "${TMP_TAR}"' EXIT
  curl -fL --progress-bar "${ARCHIVE_URL}" -o "${TMP_TAR}"
  rm -rf "${DATA_DIR}/app"
  mkdir -p "${DATA_DIR}/app"
  tar -xzf "${TMP_TAR}" --strip-components=1 -C "${DATA_DIR}/app"
  if [ ! -x "${DATA_DIR}/venv/bin/python" ]; then
    python3 -m venv "${DATA_DIR}/venv"
  fi
  "${DATA_DIR}/venv/bin/pip" install --quiet --upgrade pip
  "${DATA_DIR}/venv/bin/pip" install --quiet -r "${DATA_DIR}/app/requirements.txt"

  cat > "${BIN_DIR}/perfect-offline-translator" <<EOF
#!/usr/bin/env bash
set -euo pipefail
export OFFLINETRANSLATOR_DATA_DIR="${DATA_DIR}"
export PYTHONPATH="${DATA_DIR}/app\${PYTHONPATH:+:\$PYTHONPATH}"
exec "${DATA_DIR}/venv/bin/python" -m offlinetranslator.desktop_launcher "\$@"
EOF
  chmod +x "${BIN_DIR}/perfect-offline-translator"
  ln -sf "${BIN_DIR}/perfect-offline-translator" "${BIN_DIR}/offlinetranslator"
fi

# Install app icon
ICON_PATH="${ICON_DIR}/offlinetranslator.svg"
curl -fsSL "https://raw.githubusercontent.com/${REPO}/main/linux/offlinetranslator.svg" -o "${ICON_PATH}" 2>/dev/null || true

# Detect the Chromium-based browser that desktop_launcher will open in --app mode
# so Wayland/X11 docks (COSMIC, GNOME, KDE) match the running window to our icon & pin cleanly.
detect_startup_wm_class() {
  local cand
  for cand in chromium chromium-browser google-chrome brave-browser microsoft-edge vivaldi; do
    if command -v "${cand}" >/dev/null 2>&1; then
      case "${cand}" in
        chromium|chromium-browser) echo "chromium-127.0.0.1__-Default"; return ;;
        google-chrome)             echo "chrome-127.0.0.1__-Default"; return ;;
        brave-browser)             echo "brave-127.0.0.1__-Default"; return ;;
        microsoft-edge)            echo "msedge-127.0.0.1__-Default"; return ;;
        vivaldi)                   echo "vivaldi-127.0.0.1__-Default"; return ;;
      esac
    fi
  done
  echo "app.offlinetranslator.Desktop"
}

STARTUP_WM_CLASS="$(detect_startup_wm_class)"

# Install desktop menu entry
cat > "${APP_DIR}/app.offlinetranslator.desktop" <<EOF
[Desktop Entry]
Type=Application
Name=Perfect Offline Translator
GenericName=Offline Context-Aware Translator
Comment=100% offline neural translator comparable to DeepL (zero cloud)
Exec=${BIN_DIR}/perfect-offline-translator
Icon=offlinetranslator
Terminal=false
Categories=Office;Education;Languages;Utility;
Keywords=translate;translator;offline;deepl;ai;ollama;perfect;offlinetranslator;
StartupWMClass=${STARTUP_WM_CLASS}
EOF

if command -v update-desktop-database >/dev/null 2>&1; then
  update-desktop-database "${APP_DIR}" 2>/dev/null || true
fi

# Locate existing Ollama binary (including user-local installs not yet on PATH)
find_ollama_bin() {
  if command -v ollama >/dev/null 2>&1; then
    command -v ollama
    return 0
  fi
  local p
  for p in \
    "${HOME}/.local/bin/ollama" \
    "${HOME}/.local/lib/ollama/bin/ollama" \
    "/usr/local/bin/ollama" \
    "/usr/bin/ollama" \
    "/opt/ollama/bin/ollama" \
    "/snap/bin/ollama"; do
    if [ -x "${p}" ]; then
      echo "${p}"
      return 0
    fi
  done
  return 1
}

install_ollama_user_local() {
  local oarch=""
  case "${ARCH}" in
    x86_64|amd64)   oarch="amd64" ;;
    aarch64|arm64)  oarch="arm64" ;;
    *)              return 1 ;;
  esac
  if ! command -v zstd >/dev/null 2>&1; then
    return 1
  fi
  local url="https://ollama.com/download/ollama-linux-${oarch}.tar.zst"
  local tmp_zst
  tmp_zst="$(mktemp "${DATA_DIR}/ollama-XXXXXX.tar.zst")"
  echo "Installing local Ollama (rootless, into ~/.local)..."
  if curl -fL --progress-bar "${url}" -o "${tmp_zst}" && zstd -dc "${tmp_zst}" | tar -xf - -C "${HOME}/.local"; then
    rm -f "${tmp_zst}"
    if [ -x "${HOME}/.local/bin/ollama" ]; then
      return 0
    fi
  fi
  rm -f "${tmp_zst}"
  return 1
}

OLLAMA_BIN="$(find_ollama_bin || true)"

if [ -z "${OLLAMA_BIN}" ] && [ "${SKIP_OLLAMA_INSTALL:-0}" != "1" ]; then
  echo ""
  echo "Local Ollama runtime not found — installing it so offline AI models work out of the box..."
  if install_ollama_user_local; then
    OLLAMA_BIN="$(find_ollama_bin || true)"
    echo "✓ Installed local Ollama to ${OLLAMA_BIN}"
  elif [ "$(id -u)" -eq 0 ] || (command -v sudo >/dev/null 2>&1 && sudo -n true 2>/dev/null); then
    echo "Falling back to official Ollama system installer..."
    curl -fsSL https://ollama.com/install.sh | sh || true
    OLLAMA_BIN="$(find_ollama_bin || true)"
  fi
fi

if [ -n "${OLLAMA_BIN}" ]; then
  if ! curl -sf http://127.0.0.1:11434/api/version >/dev/null 2>&1; then
    echo "Starting local Ollama server (127.0.0.1:11434)..."
    nohup "${OLLAMA_BIN}" serve >/dev/null 2>&1 &
    for _ in 1 2 3 4 5 6 7 8 9 10; do
      if curl -sf http://127.0.0.1:11434/api/version >/dev/null 2>&1; then
        break
      fi
      sleep 1
    done
  fi
  if [ "${SKIP_OLLAMA_PULL:-0}" != "1" ] && curl -sf http://127.0.0.1:11434/api/version >/dev/null 2>&1; then
    if ! "${OLLAMA_BIN}" list 2>/dev/null | grep -qi "translategemma"; then
      echo ""
      echo "Local Ollama ready. Pulling recommended offline model translategemma:4b (one-time)..."
      "${OLLAMA_BIN}" pull translategemma:4b || true
    fi
  fi
else
  echo ""
  echo "Note: Local Ollama could not be installed automatically (install zstd or run with sudo):"
  echo "  curl -fsSL https://ollama.com/install.sh | sh && ollama pull translategemma:4b"
fi

echo ""
echo "✓ Perfect Offline Translator installed successfully!"
echo "  - Launch from your application menu: Perfect Offline Translator"
echo "  - Or run from terminal: ${BIN_DIR}/perfect-offline-translator"
if [[ ":${PATH}:" != *":${BIN_DIR}:"* ]]; then
  echo "  - Tip: add ~/.local/bin to your PATH: export PATH=\"\$HOME/.local/bin:\$PATH\""
fi
echo "  - Website: https://offlinetranslator.app"
