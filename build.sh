#!/bin/bash
# Build OriginManager release APK (Jetpack Compose + Glasmio Liquid Glass, pruned SF Symbols)
set -euo pipefail
cd "$(dirname "$0")"

KS=keystore/originmanager.jks
if [ ! -f "$KS" ]; then
  mkdir -p keystore
  head -c 24 /dev/urandom | base64 | tr -d '/+=' > keystore/password.txt
  keytool -genkeypair -keystore "$KS" -alias originmanager -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$(cat keystore/password.txt)" -keypass "$(cat keystore/password.txt)" \
    -dname "CN=OriginManager" >/dev/null 2>&1
fi

EXTRA_ARGS=()
# Trên Ubuntu ARM64 chroot, /usr/bin/aapt2 (2.19-debian) không đọc được android-37.2/android.jar:
# dùng aapt2 chính chủ AGP 9.5.1 qua qemu-x86_64 nếu máy hỗ trợ.
if [ "$(uname -m)" = "aarch64" ] && [ -x /usr/bin/qemu-x86_64 ] && [ -d /usr/x86_64-linux-gnu ]; then
  AAPT_DIR=".gradle/aapt2-qemu"
  AAPT_BIN="$AAPT_DIR/aapt2.x86_64"
  AAPT_WRAP="$AAPT_DIR/aapt2"
  if [ ! -x "$AAPT_BIN" ]; then
    mkdir -p "$AAPT_DIR"
    curl -fsSL "https://dl.google.com/dl/android/maven2/com/android/tools/build/aapt2/9.5.1-16666295/aapt2-9.5.1-16666295-linux.jar" -o "$AAPT_DIR/aapt2.jar"
    unzip -qo "$AAPT_DIR/aapt2.jar" aapt2 -d "$AAPT_DIR"
    mv "$AAPT_DIR/aapt2" "$AAPT_BIN"
    chmod +x "$AAPT_BIN"
    rm -f "$AAPT_DIR/aapt2.jar"
  fi
  cat > "$AAPT_WRAP" <<EOF
#!/bin/sh
exec /usr/bin/qemu-x86_64 -L /usr/x86_64-linux-gnu "$(pwd)/$AAPT_BIN" "\$@"
EOF
  chmod +x "$AAPT_WRAP"
  EXTRA_ARGS+=("-Pandroid.aapt2FromMavenOverride=$(pwd)/$AAPT_WRAP")
fi

./gradlew :app:assembleRelease --no-daemon --max-workers=2 "${EXTRA_ARGS[@]}"

VER_NAME=$(grep -m1 'versionName =' app/build.gradle.kts | sed 's/.*"\(.*\)".*/\1/')
RAW_APK="app/build/outputs/apk/release/app-release.apk"
TMP_ALIGNED="app/build/outputs/apk/release/app-pruned-aligned.apk"
SDK=${ANDROID_HOME:-/opt/antigem/android-sdk}
BT="$SDK/build-tools/36.0.0"

python3 scripts/prune_sfcompose.py "$RAW_APK" "$TMP_ALIGNED" app/src/main
mkdir -p dist
"$BT/apksigner" sign --ks "$KS" --ks-pass file:keystore/password.txt \
  --v4-signing-enabled false --out "dist/OriginManager-v$VER_NAME.apk" "$TMP_ALIGNED"
rm -f "$TMP_ALIGNED"

"$BT/apksigner" verify --verbose "dist/OriginManager-v$VER_NAME.apk"
ls -lh "dist/OriginManager-v$VER_NAME.apk"
