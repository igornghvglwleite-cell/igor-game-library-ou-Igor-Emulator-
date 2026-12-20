#!/bin/bash
# Compila o Igor Jarvis sem Gradle. A chave de assinatura fica fora do repositório.
set -euo pipefail
cd "$(dirname "$0")"

: "${JARVIS_KEYSTORE:?Defina JARVIS_KEYSTORE com o caminho da sua chave}"
: "${JARVIS_KEYSTORE_PASSWORD:?Defina JARVIS_KEYSTORE_PASSWORD}"
KEY_ALIAS="${JARVIS_KEY_ALIAS:-jarvis}"
SDK="${ANDROID_SDK:-$HOME/Android/Sdk}"
BT="$SDK/build-tools/36.0.0"
ANDROID_JAR="$SDK/platforms/android-36/android.jar"
OUT="build"
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  -A assets \
  --java "$OUT/gen" \
  --min-sdk-version 26 \
  --target-sdk-version 36 \
  "$OUT/res.zip"

find src "$OUT/gen" -name "*.java" > "$OUT/sources.txt"
javac -source 8 -target 8 -encoding UTF-8 \
  -bootclasspath "$ANDROID_JAR" \
  -d "$OUT/classes" \
  @"$OUT/sources.txt"

find "$OUT/classes" -name "*.class" > "$OUT/classes.txt"
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$OUT/dex" @"$OUT/classes.txt"

cp "$OUT/unsigned.apk" "$OUT/with-dex.apk"
(cd "$OUT/dex" && zip -q -X ../with-dex.apk classes.dex)
"$BT/zipalign" -f -p 4 "$OUT/with-dex.apk" "$OUT/aligned.apk"
"$BT/apksigner" sign \
  --ks "$JARVIS_KEYSTORE" \
  --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$JARVIS_KEYSTORE_PASSWORD" \
  --key-pass "pass:$JARVIS_KEYSTORE_PASSWORD" \
  --out "Igor-Jarvis.apk" \
  "$OUT/aligned.apk"
"$BT/apksigner" verify --verbose "Igor-Jarvis.apk"
echo BUILD_OK
