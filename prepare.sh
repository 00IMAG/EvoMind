set -eu
mkdir -p out/lib/arm64-v8a out/assets/licenses out/deps out/dex
for file in "$LIBS"/litert*.aar;do
 n=$(basename "$file" .aar)
 unzip -p "$file" classes.jar > out/deps/$n.jar
 unzip -oqj "$file" 'jni/arm64-v8a/*.so' -d out/lib/arm64-v8a
 unzip -p "$file" LICENSE >out/assets/licenses/$n.txt || true
 unzip -p "$file" THIRD_PARTY_NOTICE.txt >out/assets/licenses/$n-notices.txt || true
done
cp "$LIBS"/{annotations,gson,kotlin*}.jar out/deps/
for file in out/deps/kotlin*.jar; do unzip -oq "$file" 'META-INF/services/*' -d out || true;done
java -Xmx2200m -cp "$R8" com.android.tools.r8.D8 --min-api 26 --lib "$ANDROID_JAR" --output out/dex out/deps/*.jar
