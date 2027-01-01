#!/bin/bash
set -e
cd ~/workspace/game-apk
export JAVA_HOME=$PWD/toolchain/jdk
export PATH=$JAVA_HOME/bin:$PATH
BT=$PWD/toolchain/bt/android-14
JAR=$PWD/toolchain/plat/android-34/android.jar
rm -rf build6 && mkdir -p build6/classes build6/dex
$BT/aapt2 compile --dir app6/res -o build6/res.zip
$BT/aapt2 link -o build6/base.apk -I $JAR --manifest app6/AndroidManifest.xml -A app6/assets build6/res.zip --min-sdk-version 24 --target-sdk-version 34
javac -encoding UTF-8 --release 8 -cp $JAR -d build6/classes app6/src/com/mario/teleprompter/MainActivity.java
$BT/d8 --lib $JAR --min-api 24 --output build6/dex build6/classes/com/mario/teleprompter/*.class
cd build6 && zip -q base.apk -j dex/classes.dex && cd ..
$BT/zipalign -f 4 build6/base.apk build6/aligned.apk
$BT/apksigner sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android --out Teleprompter-v1.1.3.apk build6/aligned.apk
$BT/apksigner verify Teleprompter-v1.1.3.apk && echo "SIGN OK"
$BT/aapt2 dump badging Teleprompter-v1.1.3.apk | head -4
unzip -p Teleprompter-v1.1.3.apk assets/index.html | grep -c "appVersion"
ls -la Teleprompter-v1.1.3.apk
