#!/bin/bash
set -e
SDK=/home/user/android-sdk
BT=$SDK/build-tools/34.0.0
PLATFORM=$SDK/platforms/android-34/android.jar
OUT=build
rm -rf $OUT && mkdir -p $OUT/compiled $OUT/gen $OUT/classes $OUT/dex

echo "== 1. aapt2 compile =="
$BT/aapt2 compile --dir res -o $OUT/compiled/res.zip

echo "== 2. aapt2 link =="
$BT/aapt2 link -o $OUT/app-unsigned.apk \
  -I $PLATFORM \
  --manifest AndroidManifest.xml \
  -A assets \
  --java $OUT/gen \
  --min-sdk-version 21 --target-sdk-version 34 \
  --version-code 4 --version-name 1.3 \
  $OUT/compiled/res.zip

echo "== 3. javac =="
javac -source 8 -target 8 -Xlint:-options -bootclasspath $PLATFORM -d $OUT/classes \
  $(find src $OUT/gen -name '*.java') 2>&1 | grep -v 'bootstrap class path' || true

echo "== 4. d8 =="
$BT/d8 --release --min-api 21 --lib $PLATFORM --output $OUT/dex $(find $OUT/classes -name '*.class')

echo "== 5. add dex =="
cp $OUT/app-unsigned.apk $OUT/app-with-dex.apk
(cd $OUT/dex && zip -q -X ../app-with-dex.apk classes.dex)

echo "== 6. zipalign =="
$BT/zipalign -f -p 4 $OUT/app-with-dex.apk $OUT/app-aligned.apk

echo "== 7. keystore =="
if [ ! -f cici-release.keystore ]; then
  keytool -genkeypair -v -keystore cici-release.keystore -alias cici \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass cici2024 -keypass cici2024 \
    -dname "CN=Cici, OU=Dola Demo, O=Cici, L=Zhengzhou, S=Henan, C=CN" >/dev/null 2>&1
fi

echo "== 8. apksigner =="
$BT/apksigner sign --ks cici-release.keystore --ks-key-alias cici \
  --ks-pass pass:cici2024 --key-pass pass:cici2024 \
  --out $OUT/Cici-v1.3.apk $OUT/app-aligned.apk
$BT/apksigner verify --print-certs $OUT/Cici-v1.3.apk | head -5
ls -lh $OUT/Cici-v1.3.apk
