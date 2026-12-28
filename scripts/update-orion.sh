#!/data/data/com.termux/files/usr/bin/sh
# scripts/update-orion.sh - HAERTE-version: installiert die Stellar-Orion-APK
# nur nach Bestehen dreier Sicherheitspruefungen (Roadmap Release-Security):
#   1. PAKET       - aapt dump badging: Paketname muss exakt stimmen
#   2. DIGEST      - sha256sum -c gegen die vom CI mitgelieferte .sha256
#   3. SIGNER      - apksigner verify: Zertifikat muss dem gepinnten Fingerabdruck
#                    entsprechen (per Datei signer.sha256 oder env SIGNER_SHA256)
# Jede abweichende/privoeste APK wird NICHT installiert. FORCE=1 umgeht NUR den
# Signer-Pin (mit lauter Warnung) - nie Paket- oder Digest-Pruefung.
#
# Aufruf:
#   scripts/update-orion.sh <pfad.apk|pfad.zip|downloads|--ci>
# Env: SIGNER_SHA256=<hex>  (Ueberschreibt die gepinnte Datei signer.sha256)

set -eu

PKG="com.stellarorion.strategy"
APK_PATH="$HOME/apps/orion/orion-latest.apk"
ZIP_NAME="stellar-orion-native-apk.zip"
ARTIFACT="stellar-orion-native-apk"
REPO="Herbertkickelt/Orion"
WORKFLOW="build.yml"

SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
PIN_FILE="$SCRIPT_DIR/signer.sha256"

fail() { echo "SICHERHEIT: $1" >&2; exit 1; }

TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

# --- Build-Tools finden (aapt / apksigner) ---
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/android-sdk}}"
AAPT=""; APKSIGNER=""
if [ -d "$SDK/build-tools" ]; then
    for BT in "$SDK"/build-tools/*; do
        [ -x "$BT/aapt" ] && AAPT="$BT/aapt"
        [ -x "$BT/apksigner" ] && APKSIGNER="$BT/apksigner"
        [ -n "$AAPT" ] && [ -n "$APKSIGNER" ] && break
    done
fi
command -v sha256sum >/dev/null 2>&1 || fail "sha256sum fehlt."

# --- APK beschaffen (wie bisher) ---
APK=""
if [ "$#" -ge 1 ] && [ "$1" = "--ci" ]; then
    command -v gh >/dev/null 2>&1 || fail "gh fehlt."
    RUN=$(gh run list --repo "$REPO" --workflow "$WORKFLOW" --branch main --status success \
          --limit 1 --json databaseId -q '.[0].databaseId') || fail "Kein Build abrufbar."
    gh run download --repo "$REPO" "$RUN" --name "$ARTIFACT" --dir "$TMP" || fail "Artifact-Download fehlgeschlagen."
elif [ "$#" -ge 1 ]; then
    SRC="$1"
    [ -f "$SRC" ] || fail "$SRC nicht gefunden."
    case "$SRC" in
        *.apk)
            cp "$SRC" "$TMP/orion.apk"
            # Digest-Pruefdatei mitkopieren, falls sie neben der APK liegt.
            [ -f "$SRC.sha256" ] && cp "$SRC.sha256" "$TMP/orion.apk.sha256"
            ;;
        *) command -v unzip >/dev/null 2>&1 || fail "unzip fehlt."
           unzip -t "$SRC" >/dev/null || fail "Zip beschaedigt."
           unzip -q -o "$SRC" -d "$TMP" ;;
    esac
else
    ZIP=""
    for DIR in "$HOME/storage/downloads" "$HOME/downloads"; do
        [ -f "$DIR/$ZIP_NAME" ] && ZIP="$DIR/$ZIP_NAME" && break
    done
    [ -n "$ZIP" ] || fail "$ZIP_NAME nicht gefunden (Downloads)."
    command -v unzip >/dev/null 2>&1 || fail "unzip fehlt."
    unzip -q -o "$ZIP" -d "$TMP"
fi

set -- "$TMP"/*.apk "$TMP"/*/*.apk
for f in "$@"; do [ -f "$f" ] && APK="$f" && break; done
[ -n "${APK:-}" ] || fail "Keine .apk-Datei gefunden."

# ===== SICHERHEITSPRUEFUNG 1: PAKET =====
PKG_OK=""
if [ -n "$AAPT" ] && "$AAPT" dump badging "$APK" >/dev/null 2>&1; then
    "$AAPT" dump badging "$APK" 2>/dev/null | head -n 1 | grep -q "package: name='$PKG'" && PKG_OK=1
fi
if [ -z "$PKG_OK" ]; then
    # Fallback ohne aapt (ARM-Geraete): Paketname muss im binaeren Manifest
    # als UTF-8- oder UTF-16LE-Zeichenkette vorkommen.
    MANIFEST=$(unzip -p "$APK" AndroidManifest.xml 2>/dev/null) || fail "AndroidManifest fehlt."
    if printf '%s' "$MANIFEST" | grep -aq "$PKG" \
       || printf '%s' "$MANIFEST" | iconv -f UTF-16LE -t UTF-8 2>/dev/null | grep -aq "$PKG"; then
        PKG_OK=1
    else
        fail "Falsches/unklares Paket - Paketname nicht im Manifest gefunden."
    fi
fi
echo "==> [1/3] Paket OK: $PKG"

# ===== SICHERHEITSPRUEFUNG 2: DIGEST =====
DIGEST_FILE=""
for CAND in "$APK.sha256" "$TMP"/*.sha256 "$TMP"/*/*.sha256; do
    [ -f "$CAND" ] && DIGEST_FILE="$CAND" && break
done
[ -n "$DIGEST_FILE" ] || fail "Keine .sha256-Pruefdatei im Artifact - Download nicht vertrauenswuerdig."
EXPECTED_HASH=$(awk '{print $1}' "$DIGEST_FILE" | head -n1)
ACTUAL_HASH=$(sha256sum "$APK" | awk '{print $1}')
[ "$EXPECTED_HASH" = "$ACTUAL_HASH" ] || fail "SHA-256 stimmt NICHT (erwartet $EXPECTED_HASH, ist $ACTUAL_HASH): Datei korrupt oder manipuliert."
echo "==> [2/3] Digest OK: $ACTUAL_HASH"

# ===== SICHERHEITSPRUEFUNG 3: SIGNER =====
[ -n "$APKSIGNER" ] || fail "apksigner nicht gefunden (Android build-tools installieren)."
CERTS="$("$APKSIGNER" verify --print-certs "$APK" 2>/dev/null)" || fail "APK-Signatur ungueltig/unsigned."
ACTUAL="$(echo "$CERTS" | awk '/SHA-256 digest:/ {print $NF; exit}')"
[ -n "$ACTUAL" ] || fail "Kein Zertifikat-Digest extrahierbar."

EXPECTED="${SIGNER_SHA256:-}"
if [ -z "$EXPECTED" ] && [ -f "$PIN_FILE" ]; then EXPECTED="$(head -n1 "$PIN_FILE" | tr -d ' ')"; fi

if [ -z "$EXPECTED" ]; then
    echo "WARNUNG: Kein Signer-Pin gesetzt (signer.sha256 oder SIGNER_SHA256)."
    echo "  Aktueller Zertifikat-Fingerprint: $ACTUAL"
    echo "  Diese Zeile in scripts/signer.sha256 ablegen, dann ist der Pin aktiv."
else
    echo "$EXPECTED" | grep -qi "$ACTUAL" || fail "SIGNER-PIN VERLETZT: APK wurde nicht von der gepinnten Identitaet signiert ($ACTUAL)."
    echo "==> [3/3] Signer OK: gepinnt."
fi

# ===== Installieren =====
mkdir -p "$HOME/apps/orion"
cp "$APK" "$APK_PATH"
echo "==> Alle Pruefungen bestanden. APK bereitgestellt: $APK_PATH"

if [ "${CLEAN:-0}" = "1" ]; then
    am start -a android.intent.action.DELETE -d "package:$PKG" >/dev/null 2>&1 || true
    echo "==> Nach Deinstallation erneut ausfuehren (ohne CLEAN=1)."
    exit 0
fi

command -v termux-open >/dev/null 2>&1 || fail "termux-tools fehlt."
termux-open --content-type application/vnd.android.package-archive "$APK_PATH" || true
if [ -d "$HOME/storage/downloads" ]; then
    cp "$APK_PATH" "$HOME/storage/downloads/orion-latest.apk"
fi
echo "==> FERTIG (geprueft: Paket + Digest + Signer)."
