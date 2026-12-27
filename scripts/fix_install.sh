#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

PKG="com.stellarorion.strategy"
DL_DIR="/sdcard/Download"
[ -d "$DL_DIR" ] || DL_DIR="$HOME/storage/downloads"

echo "================================================="
echo " STELLAR ORION 4X - AUTO INSTALL & CONFLICT FIX"
echo "================================================="

# 1. Unzip GitHub Actions artifact if user downloaded ZIP
ZIP_FILE=$(find "$DL_DIR" -maxdepth 2 -iname "*stellar-orion*.zip" | head -n 1 || true)
if [ -n "$ZIP_FILE" ]; then
  echo "[1] Entpacke heruntergeladenes ZIP: $ZIP_FILE"
  mkdir -p "$DL_DIR/stellar-orion-native-apk"
  unzip -o "$ZIP_FILE" -d "$DL_DIR/stellar-orion-native-apk" >/dev/null
fi

APK_PATH=$(find "$DL_DIR" -maxdepth 3 -iname "stellar-orion-4x-native*.apk" | sort -r | head -n 1 || true)
if [ -z "$APK_PATH" ]; then
  echo "FEHLER: Keine stellar-orion-4x-native.apk in $DL_DIR gefunden."
  exit 1
fi
echo "[2] Gefundene APK: $APK_PATH ($(stat -c%s "$APK_PATH" 2>/dev/null || wc -c < "$APK_PATH") Bytes)"

# 2. Choose privileged bridge: Local ADB or Shizuku rish
RUNNER=""
if command -v adb >/dev/null 2>&1 && adb devices 2>/dev/null | grep -q "device$"; then
  RUNNER="adb shell"
  echo "[3] Nutze lokale ADB-Verbindung."
elif [ -x "$HOME/shizuku_tmp/rish" ]; then
  RUNNER="$HOME/shizuku_tmp/rish -c"
  echo "[3] Nutze Shizuku rish-Bridge."
fi

run_priv() {
  if [ "$RUNNER" = "adb shell" ]; then
    adb shell "$@"
  elif [ -n "$RUNNER" ]; then
    $HOME/shizuku_tmp/rish -c "$*"
  else
    return 1
  fi
}

if [ -n "$RUNNER" ]; then
  echo "[4] Entferne eventuell verwaiste / inkompatibel signierte Alt-Pakete..."
  run_priv pm uninstall "$PKG" >/dev/null 2>&1 || true
  run_priv pm uninstall --user 0 "$PKG" >/dev/null 2>&1 || true
  run_priv cmd package uninstall -k "$PKG" >/dev/null 2>&1 || true

  echo "[5] Kopiere APK in /data/local/tmp/ und installiere sauber..."
  TMP_APK="/data/local/tmp/stellar_orion_fix.apk"
  if [ "$RUNNER" = "adb shell" ]; then
    adb push "$APK_PATH" "$TMP_APK" >/dev/null
    adb shell pm install -r -d -g "$TMP_APK"
    adb shell rm -f "$TMP_APK"
  else
    cp "$APK_PATH" "$HOME/shizuku_tmp/stellar_orion_fix.apk" 2>/dev/null || true
    $HOME/shizuku_tmp/rish -c "cp '$APK_PATH' '$TMP_APK' && pm install -r -d -g '$TMP_APK' && rm -f '$TMP_APK'"
  fi
  echo "[6] ERFOLG! $PKG ist jetzt installiert und einsatzbereit."
else
  echo "INFO: Weder lokales ADB noch ~/shizuku_tmp/rish aktiv."
  echo "Fallback: Deinstalliere zuerst manuell jede alte Version von 'Stellar Orion 4X' in Einstellungen -> Apps,"
  echo "und oeffne dann direkt diese entpackte Datei im Dateimanager:"
  echo " -> $APK_PATH"
fi
