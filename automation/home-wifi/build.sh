#!/bin/sh
set -eu
cd "$(dirname "$0")"
sdk=${ANDROID_HOME:-"$HOME/Library/Android/sdk"}
tools="$sdk/build-tools/36.0.0"
platform="$sdk/platforms/android-36/android.jar"
mkdir -p build/classes
javac --release 17 -classpath "$platform" -d build/classes src/*.java
jar cf build/classes.jar -C build/classes .
"$tools/d8" --lib "$platform" --min-api 33 --output build build/classes.jar
"$tools/aapt2" link -I "$platform" --manifest AndroidManifest.xml -o build/base.apk
(cd build && zip -q base.apk classes.dex)
"$tools/zipalign" -f 4 build/base.apk build/aligned.apk
"$tools/apksigner" sign --ks "${RULE_KEYSTORE:?Set RULE_KEYSTORE}" \
    --ks-pass "file:${RULE_KEYSTORE_PASSWORD_FILE:?Set RULE_KEYSTORE_PASSWORD_FILE}" \
    --out build/home-wifi-rule.apk build/aligned.apk
"$tools/apksigner" verify build/home-wifi-rule.apk
