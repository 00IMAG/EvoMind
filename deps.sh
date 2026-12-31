set -e
fetch(){
 local m=https://repo.maven.apache.org/maven2
 if [[ "$1" == com/google/ai/* ]];then m=https://dl.google.com/dl/android/maven2;fi
 curl -fLsS --retry 2 "$m/$1/$2/$3/$2-$3.$4" -o "$2.$4"
}
fetch com/google/ai/edge/litertlm litertlm-android 0.21.0 aar &
for n in litert-ynnpack litert-gpu;do fetch com/google/ai/edge/litert $n 2.5.0 aar & fetch com/google/ai/edge/litert $n 2.5.0 pom & done
fetch com/google/code/gson gson 2.14.0 jar &
for n in kotlin-reflect kotlin-stdlib;do fetch org/jetbrains/kotlin $n 2.4.0 jar & done
for n in kotlinx-coroutines-android kotlinx-coroutines-core-jvm;do fetch org/jetbrains/kotlinx $n 1.11.0 jar & done
fetch org/jetbrains annotations 23.0.0 jar &
fetch com/google/ai/edge/litert litert-api 2.5.0 aar &
wait
