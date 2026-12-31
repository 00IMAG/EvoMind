set -eu
if [ ! -f out/dex/classes.dex ];then bash prepare.sh;fi
bash assemble.sh
"$TOOLS/apksigner" sign --ks "$KEY" --ks-pass env:PASS --out out/EvoMind.apk out/aligned.apk
"$TOOLS/apksigner" verify --verbose --print-certs out/EvoMind.apk
