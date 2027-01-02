#!/bin/bash
set -e
cd ~/workspace/game-apk
export JAVA_HOME=$PWD/toolchain/jdk
export PATH=$JAVA_HOME/bin:$PATH
BT=$PWD/toolchain/bt/android-14
JAR=$PWD/toolchain/plat/android-34/android.jar
rm -rf build8 && mkdir -p build8/classes build8/dex build8/gen
$BT/aapt2 compile --dir app8/res -o build8/res.zip
$BT/aapt2 link -o build8/base.apk -I $JAR --manifest app8/AndroidManifest.xml build8/res.zip --min-sdk-version 24 --target-sdk-version 34 --version-code 6 --version-name 1.0.5 --java build8/gen
javac -encoding UTF-8 --release 8 -cp $JAR -d build8/classes app8/src/com/mario/slidealbum/MainActivity.java build8/gen/com/mario/slidealbum/R.java
$BT/d8 --lib $JAR --min-api 24 --output build8/dex build8/classes/com/mario/slidealbum/*.class
cd build8 && zip -q base.apk -j dex/classes.dex && cd ..
$BT/zipalign -f 4 build8/base.apk build8/aligned.apk
mkdir -p ~/workspace/your_files/slide-album
$BT/apksigner sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android --out ~/workspace/your_files/slide-album/SlideAlbum-v1.0.5.apk build8/aligned.apk
$BT/apksigner verify ~/workspace/your_files/slide-album/SlideAlbum-v1.0.5.apk && echo "SIGN OK"
$BT/aapt2 dump badging ~/workspace/your_files/slide-album/SlideAlbum-v1.0.5.apk | head -8
$BT/aapt2 dump permissions ~/workspace/your_files/slide-album/SlideAlbum-v1.0.5.apk
ls -la ~/workspace/your_files/slide-album/SlideAlbum-v1.0.5.apk
