#!/usr/bin/env bash
set -euo pipefail
# Use Muse's original local project/toolchain by default when present.
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BASE="${TELE_BUILD_ROOT:-$HOME/workspace/game-apk}"
if [ -d "$BASE/app6" ]; then DEFAULT_PROJECT="$BASE/app6"; else DEFAULT_PROJECT="$HERE"; fi
PROJECT="${TELE_PROJECT_DIR:-$DEFAULT_PROJECT}"
export JAVA_HOME="${JAVA_HOME:-$BASE/toolchain/jdk}"
export PATH="$JAVA_HOME/bin:$PATH"
BT="${BUILD_TOOLS_DIR:-$BASE/toolchain/bt/android-14}"
JAR="${ANDROID_JAR:-$BASE/toolchain/plat/android-34/android.jar}"
KEYSTORE="${KEYSTORE:-$BASE/debug.keystore}"
KS_PASS="${KS_PASS:-android}"
KEY_PASS="${KEY_PASS:-$KS_PASS}"
export KS_PASS KEY_PASS
VERSION="$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' "$PROJECT/AndroidManifest.xml")"
[ -n "$VERSION" ] || { echo 'Missing versionName' >&2; exit 1; }
for file in assets/fonts/kai.woff2 assets/fonts/song.woff2 assets/fonts/yuan.woff2 res/mipmap-xxxhdpi/ic_launcher.png; do
    [ -s "$PROJECT/$file" ] || { echo "Missing original asset: $PROJECT/$file" >&2; exit 1; }
done
[ -f "$KEYSTORE" ] || { echo 'Missing original signing key; do not generate a replacement if updating existing installations.' >&2; exit 1; }
OUT="${TELE_OUTPUT_DIR:-$BASE}"
mkdir -p "$OUT"
OUT="$(cd "$OUT" && pwd)"
BUILD="$(mktemp -d "$OUT/tele-build.XXXXXX")"
trap 'rm -rf "$BUILD"' EXIT
mkdir -p "$BUILD/classes" "$BUILD/dex"
"$BT/aapt2" compile --dir "$PROJECT/res" -o "$BUILD/res.zip"
"$BT/aapt2" link -o "$BUILD/base.apk" -I "$JAR" --manifest "$PROJECT/AndroidManifest.xml" -A "$PROJECT/assets" "$BUILD/res.zip" --min-sdk-version 24 --target-sdk-version 34
javac -encoding UTF-8 --release 8 -cp "$JAR" -d "$BUILD/classes" "$PROJECT/src/com/mario/teleprompter/MainActivity.java"
"$BT/d8" --lib "$JAR" --min-api 24 --output "$BUILD/dex" "$BUILD/classes/com/mario/teleprompter/"*.class
(cd "$BUILD" && zip -q base.apk -j dex/classes.dex)
"$BT/zipalign" -f 4 "$BUILD/base.apk" "$BUILD/aligned.apk"
APK="$OUT/Teleprompter-v$VERSION.APK"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass env:KS_PASS --key-pass env:KEY_PASS --out "$APK" "$BUILD/aligned.apk"
"$BT/apksigner" verify "$APK"
"$BT/aapt2" dump badging "$APK" | sed -n '1,4p'
echo "APK: $APK"
