#!/bin/bash
set -eu
export PATH="$SDK/android-15:$PATH"
jar="$SDK/android-35/android.jar"
bash native.sh
mkdir -p out/classes
java -jar "$SDK/ecj.jar" -proc:none -1.8 -bootclasspath "$jar:$SDK/android-15/core-lambda-stubs.jar" -d out/classes Main.java Brain.java Updates.java
d8 --min-api 26 --lib "$jar" --output out $(find out/classes -name '*.class')
aapt package -f -M AndroidManifest.xml -S res -I "$jar" -F out/base.apk
cd out
zip -q base.apk classes.dex lib/arm64-v8a/libseed.so
zipalign -f 4 base.apk aligned.apk
apksigner sign --ks "$KEY" --ks-pass env:PASS --out Seed.apk aligned.apk
apksigner verify --verbose Seed.apk
