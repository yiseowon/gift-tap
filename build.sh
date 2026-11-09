#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
: "${JAVA_HOME:?Set JAVA_HOME to a JDK 17 installation}"
: "${ANDROID_JAR:?Set ANDROID_JAR to platforms/android-35/android.jar}"
: "${BUILD_TOOLS:?Set BUILD_TOOLS to Android build tools 35.0.0}"
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"
mkdir -p build/classes build/test build/dex
javac --release 8 -cp "$ANDROID_JAR" -d build/classes src/app/gifttapper/*.java
javac --release 8 -cp build/classes -d build/test tests/*.java
java -cp build/classes:build/test app.gifttapper.CycleTest
"$BUILD_TOOLS/aapt2" compile --dir res -o build/resources.zip
"$BUILD_TOOLS/aapt2" link -I "$ANDROID_JAR" --manifest AndroidManifest.xml -o build/resources.apk build/resources.zip
"$BUILD_TOOLS/d8" --lib "$ANDROID_JAR" --min-api 30 --output build/dex build/classes/app/gifttapper/*.class
cp build/resources.apk build/unsigned.apk
(cd build/dex && zip -q ../unsigned.apk classes.dex)
"$BUILD_TOOLS/zipalign" -f 4 build/unsigned.apk build/aligned.apk
if [[ ! -f build/signing.p12 ]]; then
    keytool -genkeypair -keystore build/signing.p12 -storetype PKCS12 -storepass android \
        -alias local-debug -dname "CN=Gift Tap Debug" -keyalg RSA -keysize 2048 -validity 10000
fi
"$BUILD_TOOLS/apksigner" sign --ks build/signing.p12 --ks-pass pass:android --out build/GiftTap.apk build/aligned.apk
"$BUILD_TOOLS/apksigner" verify --verbose build/GiftTap.apk
