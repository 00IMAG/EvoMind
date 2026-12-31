set -eu
bash native.sh
mkdir -p out/classes
cp lab.html out/assets/lab.html
java -jar "$ECJ" -proc:none -nowarn -1.8 -bootclasspath "$ANDROID_JAR:$TOOLS/core-lambda-stubs.jar" -cp "$(echo out/deps/*.jar|tr ' ' ':')" -d out/classes Main.java Brain.java Updates.java Gemma.java Focus.java
java -cp "$R8" com.android.tools.r8.D8 --min-api 26 --lib "$ANDROID_JAR" --classpath out/deps/litertlm-android.jar --output out $(find out/classes -name '*.class')
cp out/dex/classes.dex out/classes2.dex
for f in out/deps/kotlin*.jar; do unzip -oq "$f" '*.kotlin_builtins' -d out || true;done
"$TOOLS/aapt" package -f -M AndroidManifest.xml -S res -A out/assets -I "$ANDROID_JAR" -F out/base.apk
cd out
zip -qr base.apk classes*.dex lib META-INF/services kotlin
"$TOOLS/zipalign" -f 4 base.apk aligned.apk
