#!/data/data/com.termux/files/usr/bin/sh
# update-orion.sh - installiert die native Stellar-Orion-APK aus dem Download-Zip.
#
# Aufruf:
#   update-orion.sh                      -> ~/storage/downloads/stellar-orion-native-apk.zip
#   update-orion.sh <pfad/zum.zip>       -> beliebige Zip-Datei
#   CLEAN=1 update-orion.sh              -> VORHER alte App komplett deinstallieren
#                                          (inkl. Spielstaende), danach zum Installieren
#                                          erneut ohne CLEAN ausfuehren.
#
# Hinweis: Android verlangt aus Sicherheitsgruenden eine Bestaetigung auf dem
# Bildschirm (Deinstallation und/oder Installation). Ohne Root nicht abstellbar.

set -eu

ZIP_NAME="stellar-orion-native-apk.zip"
PKG="com.stellarorion.strategy"
APK_PATH="$HOME/apps/orion/orion-latest.apk"

# --- Zip ermitteln ----------------------------------------------------------
if [ "$#" -ge 1 ]; then
    ZIP="$1"
else
    ZIP=""
    for DIR in "$HOME/storage/downloads" "$HOME/downloads"; do
        if [ -f "$DIR/$ZIP_NAME" ]; then ZIP="$DIR/$ZIP_NAME"; break; fi
    done
fi

if [ -z "$ZIP" ] || [ ! -f "$ZIP" ]; then
    echo "FEHLER: $ZIP_NAME nicht gefunden."
    echo "Erwartet:  ~/storage/downloads/$ZIP_NAME"
    echo "Oder Pfad als Argument:  update-orion.sh <pfad.zip>"
    exit 1
fi

# --- Werkzeuge pruefen --------------------------------------------------------
command -v unzip >/dev/null 2>&1       || { echo "FEHLER: unzip fehlt: pkg install unzip"; exit 1; }
command -v termux-open >/dev/null 2>&1 || { echo "FEHLER: termux-tools fehlt: pkg install termux-tools"; exit 1; }

# --- Zip validieren -------------------------------------------------------------
unzip -t "$ZIP" >/dev/null 2>&1 || { echo "FEHLER: Zip ist beschaedigt: $ZIP"; exit 1; }
echo "==> Zip: $ZIP"

# --- APK aus dem Zip extrahieren ---------------------------------------------------
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
unzip -q -o "$ZIP" -d "$TMP"

APK=""
set -- "$TMP"/*.apk "$TMP"/*/*.apk "$TMP"/*/*/*.apk
for f in "$@"; do
    if [ -f "$f" ]; then APK="$f"; break; fi
done
[ -n "$APK" ] || { echo "FEHLER: Im Zip liegt keine .apk-Datei."; exit 1; }

mkdir -p "$HOME/apps/orion"
cp "$APK" "$APK_PATH"
echo "==> APK bereitgestellt: $APK_PATH"
echo "==> App-Paket: $PKG"

# --- Optional: alte App inkl. Daten entfernen ---------------------------------------
if [ "${CLEAN:-0}" = "1" ]; then
    echo "==> Oeffne Deinstallation (auf dem Geraet bestaetigen)..."
    am start -a android.intent.action.DELETE -d "package:$PKG" >/dev/null 2>&1 || true
    echo ""
    echo "==> Nach der bestaetigten Deinstallation erneut ausfuehren (ohne CLEAN=1),"
    echo "    um die neue Version zu installieren."
    exit 0
fi

# --- Installation: Android ersetzt die alte Version automatisch ---------------------
echo "==> Starte Android-Installer (auf dem Geraet 'Installieren' bestaetigen)..."
termux-open --content-type application/vnd.android.package-archive "$APK_PATH"

# Fallback: Kopie in den gemeinsamen Download-Ordner (installierbar per Dateimanager)
if [ -d "$HOME/storage/downloads" ]; then
    cp "$APK_PATH" "$HOME/storage/downloads/orion-latest.apk"
    echo "    Manuelle Alternative: Downloads/orion-latest.apk im Dateimanager antippen."
fi

echo "==> WICHTIG: Oeffnet sich KEIN Installer, fehlt Termux die Berechtigung"
echo "    'Unbekannte Apps installieren':"
echo "    Einstellungen -> Apps -> Termux -> Unbekannte Apps installieren -> erlauben,"
echo "    danach dieses Script erneut ausfuehren."
echo "==> Nach der Installation pruefen:  pm list packages com.stellarorion"
echo "==> FERTIG."
