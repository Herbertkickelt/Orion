#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

PKG="com.stellarorion.strategy"
DL_DIR="/sdcard/Download"
[ -d "$DL_DIR" ] || DL_DIR="$HOME/storage/downloads"

echo "================================================="
echo " STELLAR ORION 4X - AUTO INSTALL & CONFLICT FIX"
echo "================================================="

# 1. Unzip GitHub Actions artifact if user downloaded ZIP
ZIP_FILE=$(find "$DL_DIR" -maxdepth 2 -iname "*stellar-orion*.zip" | sort -r | head -n 1 || true)
if [ -n "$ZIP_FILE" ]; then
  echo "[1] Entpacke heruntergeladenes ZIP: $ZIP_FILE"
  mkdir -p "$DL_DIR/stellar-orion-native-apk"
  if command -v unzip >/dev/null 2>&1; then
    unzip -o "$ZIP_FILE" -d "$DL_DIR/stellar-orion-native-apk" >/dev/null
  elif command -v busybox >/dev/null 2>&1; then
    busybox unzip -o "$ZIP_FILE" -d "$DL_DIR/stellar-orion-native-apk" >/dev/null
  else
    echo "HINWEIS: Bitte 'pkg install unzip' in Termux ausfuehren, um ZIPs automatisch zu entpacken."
  fi
fi

APK_PATH=$(find "$DL_DIR" -maxdepth 3 -iname "*stellar-orion*native*.apk" | sort -r | head -n 1 || true)
if [ -z "$APK_PATH" ]; then
  echo "FEHLER: Keine stellar-orion-4x-native.apk in $DL_DIR gefunden."
  exit 1
fi
APK_SIZE=$(wc -c < "$APK_PATH" | tr -d ' ')
echo "[2] Gefundene APK: $APK_PATH ($APK_SIZE Bytes)"

# 2. Choose privileged bridge: Local ADB or Shizuku rish
MODE=""
RISH_BIN=""
if command -v adb >/dev/null 2>&1 && adb devices 2>/dev/null | grep -q "device$"; then
  MODE="adb"
  echo "[3] Nutze lokale ADB-Verbindung."
else
  for CAND in "$HOME/shizuku_tmp/rish" "$HOME/rish" "$(command -v rish 2>/dev/null || true)"; do
    if [ -n "$CAND" ] && [ -x "$CAND" ]; then
      RISH_BIN="$CAND"
      MODE="rish"
      echo "[3] Nutze Shizuku Bridge: $RISH_BIN"
      break
    fi
  done
fi

if [ -n "$MODE" ]; then
  echo "[4] Entferne Alt-Pakete / Signatur-Konflikte vollstaendig..."
  if [ "$MODE" = "adb" ]; then
    adb shell pm uninstall "$PKG" >/dev/null 2>&1 || true
    adb shell pm uninstall --user 0 "$PKG" >/dev/null 2>&1 || true
    adb shell cmd package uninstall "$PKG" >/dev/null 2>&1 || true
    echo "[5] Installiere APK sauber via ADB..."
    adb install -r -d -g "$APK_PATH"
  else
    export RISH_APPLICATION_ID="com.termux"
    "$RISH_BIN" -c "pm uninstall $PKG >/dev/null 2>&1 || true; pm uninstall --user 0 $PKG >/dev/null 2>&1 || true; cmd package uninstall $PKG >/dev/null 2>&1 || true"
    echo "[5] Streame APK via Shizuku (umgeht Scoped-Storage/Fuse-Blockaden)..."
    "$RISH_BIN" -c "pm install -r -d -g -S $APK_SIZE" < "$APK_PATH"
  fi
  echo "[6] ERFOLG! $PKG ist jetzt installiert und startklar."
else
  echo "INFO: Weder lokales ADB noch Shizuku (rish) gefunden."
  echo "Fallback: Deinstalliere zuerst manuell jede alte Version von 'Stellar Orion 4X' in Einstellungen -> Apps,"
  echo "und tippe dann im Dateimanager direkt auf diese entpackte Datei:"
  echo " -> $APK_PATH"
fi
