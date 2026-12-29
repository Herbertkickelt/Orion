#!/data/data/com.termux/files/usr/bin/sh
# update-orion.sh - installiert die native Stellar-Orion-APK.
#
# Aufruf:
#   update-orion.sh                      -> ~/storage/downloads/stellar-orion-native-apk.zip
#   update-orion.sh <pfad/zum.zip>       -> beliebige Zip-Datei
#   update-orion.sh <pfad/zur.apk>       -> bereits entpackte APK-Datei
#   update-orion.sh --ci                 -> APK direkt aus dem letzten erfolgreichen
#                                          GitHub-Actions-Build laden (braucht `gh`
#                                          mit Anmeldung: gh auth login)
#   CLEAN=1 update-orion.sh              -> VORHER alte App komplett deinstallieren
#                                          (inkl. Spielstaende), danach zum Installieren
#                                          erneut ohne CLEAN ausfuehren.
#
# Hinweis: Android verlangt aus Sicherheitsgruenden eine Bestaetigung auf dem
# Bildschirm (Deinstallation und/oder Installation). Ohne Root nicht abstellbar.

set -eu

ZIP_NAME="stellar-orion-native-apk.zip"
ARTIFACT="stellar-orion-native-apk"
WORKFLOW="build.yml"
REPO="Herbertkickelt/Orion"
PKG="com.stellarorion.strategy"
APK_PATH="$HOME/apps/orion/orion-latest.apk"

command -v termux-open >/dev/null 2>&1 || { echo "FEHLER: termux-tools fehlt: pkg install termux-tools"; exit 1; }

TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

# --- Quelle ermitteln ------------------------------------------------------------
APK=""
if [ "$#" -ge 1 ] && [ "$1" = "--ci" ]; then
    command -v gh >/dev/null 2>&1 || { echo "FEHLER: gh fehlt: pkg install gh"; exit 1; }
    # Roadmap 7.4: Signierung nur bei Tag/Dispatch — bevorzugt signierte Runs
    # (workflow_dispatch / Tag-Push), bevor ein beliebiger Main-Build probiert wird.
    RUN=""
    for EVENT in workflow_dispatch push; do
        RUN=$(gh run list --repo "$REPO" --workflow "$WORKFLOW" --event "$EVENT" --status success \
              --limit 1 --json databaseId,headSha -q '.[0] | "\(.databaseId) \(.headSha)"' 2>/dev/null) || RUN=""
        [ -n "$RUN" ] && break
    done
    [ -n "$RUN" ] || { echo "FEHLER: kein erfolgreicher Build abrufbar (gh auth login?)."; exit 1; }
    RUN_ID=${RUN% *}
    RUN_SHA=${RUN#* }
    echo "==> Build: Run $RUN_ID (Commit $(echo "$RUN_SHA" | cut -c1-7))"
    gh run download --repo "$REPO" "$RUN_ID" --name "$ARTIFACT" --dir "$TMP" \
        || { echo "FEHLER: Artifact $ARTIFACT konnte nicht geladen werden. Ab Roadmap 7.4 wird die APK nur noch bei Tag-Push oder manuellem Dispatch signiert: gh workflow run build.yml"; exit 1; }
elif [ "$#" -ge 1 ]; then
    SRC="$1"
    if [ ! -f "$SRC" ]; then echo "FEHLER: $SRC nicht gefunden."; exit 1; fi
    case "$SRC" in
        *.apk) cp "$SRC" "$TMP/orion.apk" ;;
        *)
            command -v unzip >/dev/null 2>&1 || { echo "FEHLER: unzip fehlt: pkg install unzip"; exit 1; }
            unzip -t "$SRC" >/dev/null 2>&1 || { echo "FEHLER: Zip ist beschaedigt: $SRC"; exit 1; }
            echo "==> Zip: $SRC"
            unzip -q -o "$SRC" -d "$TMP"
            ;;
    esac
else
    ZIP=""
    for DIR in "$HOME/storage/downloads" "$HOME/downloads"; do
        if [ -f "$DIR/$ZIP_NAME" ]; then ZIP="$DIR/$ZIP_NAME"; break; fi
    done
    if [ -z "$ZIP" ]; then
        echo "FEHLER: $ZIP_NAME nicht gefunden."
        echo "Erwartet:  ~/storage/downloads/$ZIP_NAME"
        echo "Oder:      update-orion.sh <pfad.zip|pfad.apk> | update-orion.sh --ci"
        exit 1
    fi
    command -v unzip >/dev/null 2>&1 || { echo "FEHLER: unzip fehlt: pkg install unzip"; exit 1; }
    unzip -t "$ZIP" >/dev/null 2>&1 || { echo "FEHLER: Zip ist beschaedigt: $ZIP"; exit 1; }
    echo "==> Zip: $ZIP"
    unzip -q -o "$ZIP" -d "$TMP"
fi

# --- APK aus den geladenen Dateien waehlen --------------------------------------------
set -- "$TMP"/*.apk "$TMP"/*/*.apk "$TMP"/*/*/*.apk
for f in "$@"; do
    if [ -f "$f" ]; then APK="$f"; break; fi
done
[ -n "$APK" ] || { echo "FEHLER: Keine .apk-Datei gefunden."; exit 1; }

mkdir -p "$HOME/apps/orion"
cp "$APK" "$APK_PATH"
echo "==> APK bereitgestellt: $APK_PATH ($(du -h "$APK_PATH" | cut -f1))"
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
termux-open --content-type application/vnd.android.package-archive "$APK_PATH" || true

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
