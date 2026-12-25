#!/usr/bin/env bash
set -euo pipefail
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/.android/sdk}}"
BT="$SDK/build-tools/28.0.3"
JAR="$SDK/platforms/android-28/android.jar"
mkdir -p build/classes output
"$BT/aapt" package -f -M AndroidManifest.xml -S res -I "$JAR" -F build/unsigned.apk
find src -name '*.java' > build/sources.txt
javac -source 8 -target 8 -encoding UTF-8 -classpath "$JAR" -d build/classes @build/sources.txt
"$BT/dx" --dex --min-sdk-version=10 --output=build/classes.dex build/classes
(cd build && "$BT/aapt" add unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
keytool -genkeypair -noprompt -keystore build/debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Android Debug,O=AccessTerminal,C=UA'
"$BT/apksigner" sign --ks build/debug.keystore --ks-pass pass:android --key-pass pass:android --ks-key-alias androiddebugkey --min-sdk-version 10 --v1-signing-enabled true --v2-signing-enabled false --out output/AccessTerminal01.apk build/aligned.apk
"$BT/apksigner" verify --min-sdk-version 10 --verbose output/AccessTerminal01.apk
