#!/bin/bash
# Build OriginManager.apk không cần Gradle: aapt2 → javac → d8 → apksigner
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-/opt/antigem/android-sdk}
BT=$SDK/build-tools/36.0.0
JAR=$SDK/platforms/android-36/android.jar
RES_JAR=$SDK/platforms/android-28/android.jar   # aapt2 2.19 (Debian) không đọc được bảng tài nguyên API 36
VER_CODE=6
VER_NAME=1.5
OUT=build
rm -rf "$OUT"; mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
"$BT/aapt2" link -I "$RES_JAR" --manifest AndroidManifest.xml -o "$OUT/unsigned.apk" "$OUT/res.zip" \
  --java "$OUT/gen" --min-sdk-version 30 --target-sdk-version 36 \
  --version-code $VER_CODE --version-name $VER_NAME --auto-add-overlay

javac -source 11 -target 11 -nowarn -Xlint:-options -encoding UTF-8 -classpath "$JAR" -d "$OUT/classes" \
  $(find src "$OUT/gen" -name '*.java')
"$BT/d8" --release --min-api 30 --lib "$JAR" --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')

cp "$OUT/unsigned.apk" "$OUT/app.apk"
(cd "$OUT/dex" && zip -q -X ../app.apk classes.dex)

KS=keystore/originmanager.jks
if [ ! -f "$KS" ]; then
  mkdir -p keystore
  head -c 24 /dev/urandom | base64 | tr -d '/+=' > keystore/password.txt
  keytool -genkeypair -keystore "$KS" -alias originmanager -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$(cat keystore/password.txt)" -keypass "$(cat keystore/password.txt)" \
    -dname "CN=OriginManager" >/dev/null 2>&1
fi
mkdir -p dist
"$BT/apksigner" sign --ks "$KS" --ks-pass file:keystore/password.txt \
  --out "dist/OriginManager-v$VER_NAME.apk" "$OUT/app.apk"
"$BT/apksigner" verify --print-certs "dist/OriginManager-v$VER_NAME.apk" | head -2
ls -la "dist/OriginManager-v$VER_NAME.apk"
