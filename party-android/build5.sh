#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")"

SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
BT="${BUILD_TOOLS_DIR:-$SDK/build-tools/34.0.0}"
JAR="${ANDROID_JAR:-$SDK/platforms/android-34/android.jar}"
KEYSTORE="${KEYSTORE:-$HOME/.android/debug.keystore}"
KEY_ALIAS="${KEY_ALIAS:-androiddebugkey}"
KS_PASS="${KS_PASS:-android}"
KEY_PASS="${KEY_PASS:-$KS_PASS}"

for tool in javac keytool zip; do
    command -v "$tool" >/dev/null || { echo "Missing tool: $tool" >&2; exit 1; }
done
for tool in aapt2 d8 zipalign apksigner; do
    [ -x "$BT/$tool" ] || { echo "Missing Android Build Tools: $BT/$tool" >&2; exit 1; }
done
[ -f "$JAR" ] || { echo "Missing Android SDK Platform 34: $JAR" >&2; exit 1; }

# A new debug key cannot update an APK signed with a different key.
if [ ! -f "$KEYSTORE" ]; then
    if [ "$KEYSTORE" != "$HOME/.android/debug.keystore" ]; then
        echo "Keystore not found: $KEYSTORE" >&2; exit 1
    fi
    mkdir -p "$(dirname "$KEYSTORE")"
    keytool -genkeypair -keystore "$KEYSTORE" -storepass "$KS_PASS" -keypass "$KEY_PASS" \
        -alias "$KEY_ALIAS" -dname "CN=Android Debug,O=Android,C=US" -keyalg RSA -keysize 2048 -validity 10000
fi

rm -rf build5
mkdir -p build5/classes build5/dex
"$BT/aapt2" compile --dir res -o build5/res.zip
"$BT/aapt2" link -o build5/base.apk -I "$JAR" --manifest AndroidManifest.xml -A assets build5/res.zip
javac --release 8 -cp "$JAR" -d build5/classes src/com/mario/party/MainActivity.java
"$BT/d8" --lib "$JAR" --min-api 24 --output build5/dex build5/classes/com/mario/party/*.class
(cd build5 && zip -q base.apk -j dex/classes.dex)
"$BT/zipalign" -f 4 build5/base.apk build5/aligned.apk
export KS_PASS KEY_PASS
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" --ks-pass env:KS_PASS --key-pass env:KEY_PASS --out PartyGame.apk build5/aligned.apk
"$BT/apksigner" verify PartyGame.apk
echo "APK ready: $PWD/PartyGame.apk"
