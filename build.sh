#!/usr/bin/env bash
# 无需 Gradle 的构建脚本：aapt2 + javac + d8 + zipalign + apksigner。
set -e
cd "$(dirname "$0")"

# Local secrets live outside the repository. Never put passwords or keystore
# paths in this file. Optional: ~/.config/qingyu/signing.env
if [ -f "$HOME/.config/qingyu/signing.env" ]; then
  set -a
  # shellcheck disable=SC1090
  . "$HOME/.config/qingyu/signing.env"
  set +a
fi

# 4.0.0: X-ASR/SenseVoice/FireRedPunc/ct-punc/MacBERT are distributed as
# downloadable model packs (tools/build_model_packs.py). Only base assets go
# into the APK; the native runtimes and small models stay embedded.
VERSION=4.21.0
OUT=dist/mohai-ime-${VERSION}.apk
SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
BT="${QINGYU_BUILD_TOOLS:-$SDK_ROOT/build-tools/34.0.0}"
AJAR="${QINGYU_ANDROID_JAR:-$SDK_ROOT/platforms/android-34/android.jar}"

if [ "$(uname -m)" = "x86_64" ]; then
  q() { "$@"; }
else
  QEMU="${QINGYU_QEMU:-/usr/bin/qemu-x86_64-static}"
  XROOT="${QINGYU_XROOT:?Set QINGYU_XROOT to the x86_64 sysroot when using QEMU}"
  export LD_LIBRARY_PATH="$XROOT/usr/lib/x86_64-linux-gnu:$XROOT/lib/x86_64-linux-gnu"
  q() { "$QEMU" -L "$XROOT" "$@"; }
fi

for required in \
    app/src/main/assets/ime-lm-4m.onnx \
    app/src/main/assets/ime-lm-8m.ort \
    app/src/main/assets/ime-lm-8m-model.json \
    app/src/main/assets/ime-lm-8m-vocab.json \
    app/src/main/assets/dict/classical-quotes.txt \
    app/src/main/assets/ochwpro.onnx \
    app/src/main/assets/mbv2_aug.int8.ncnn.bin \
    app/src/main/assets/lid/lid176.int8.onnx; do
  if [ ! -f "$required" ]; then
    echo "Missing required base asset: $required" >&2
    echo "See README.md for extracting model weights from the last full release APK." >&2
    exit 1
  fi
done

SIGN=1
if [ "${QINGYU_UNSIGNED:-0}" = "1" ]; then
  SIGN=0
  OUT="dist/mohai-ime-${VERSION}-unsigned.apk"
else
  KEYSTORE="${QINGYU_KEYSTORE:-$HOME/.config/qingyu/qingyu-release.keystore}"
  KEY_ALIAS="${QINGYU_KEY_ALIAS:-qingyu}"
  if [ -z "${QINGYU_KEYSTORE_PASS:-}" ]; then
    echo "Set QINGYU_KEYSTORE_PASS (and optionally QINGYU_KEY_PASS) in" >&2
    echo "~/.config/qingyu/signing.env or the environment." >&2
    exit 1
  fi
  KEY_PASS="${QINGYU_KEY_PASS:-$QINGYU_KEYSTORE_PASS}"
  export QINGYU_KEY_PASS="$KEY_PASS"
  if [ ! -f "$KEYSTORE" ]; then
    echo "Signing keystore not found: $KEYSTORE" >&2
    echo "Create/choose one outside the repository and set QINGYU_KEYSTORE." >&2
    exit 1
  fi
fi

rm -rf build/classes build/dex build/stage build/assets-lite build/gen build/base.apk build/aligned.apk build/res.zip build/sources.txt
mkdir -p build/classes build/dex build/stage dist
mkdir -p build/assets-lite
mkdir -p build/gen
for item in app/src/main/assets/*; do
  case "$(basename "$item")" in
    xasr|firered|punc|sensevoice|csc) continue ;;
  esac
  cp -a "$item" build/assets-lite/
done

echo '[0/7] verify ONNX Runtime symbol hashes'
python3 tools/fix_ort_symbol_hashes.py --check

echo '[1/7] aapt2 compile'
q "$BT/aapt2" compile --dir app/src/main/res -o build/res.zip

echo '[2/7] aapt2 link'
q "$BT/aapt2" link -o build/base.apk -I "$AJAR" \
  --manifest app/src/main/AndroidManifest.xml \
  -A build/assets-lite -0 zip -R build/res.zip --auto-add-overlay \
  --java build/gen

echo '[3/7] javac'
find app/src/main/java build/gen -name '*.java' | sort > build/sources.txt
javac -source 8 -target 8 -encoding UTF-8 -classpath "$AJAR:app/libs/sherpa-onnx-2.0.4.jar:app/libs/kotlin-stdlib-1.9.24.jar:app/libs/vosk-android-0.3.75.jar:app/libs/jna-5.13.0.jar:app/libs/onnxruntime-android-1.28.0.jar:app/libs/tinyasr-android-0.1.1.jar" \
  -d build/classes @build/sources.txt > build/javac.log 2>&1 || { cat build/javac.log; exit 1; }
grep -vE 'bootstrap class path|source value 8|target value 8' build/javac.log || true

echo '[4/7] d8'
"$BT/d8" --lib "$AJAR" --min-api 24 --output build/dex \
  $(find build/classes -name '*.class') \
  app/libs/sherpa-onnx-2.0.4.jar app/libs/kotlin-stdlib-1.9.24.jar \
  app/libs/vosk-android-0.3.75.jar app/libs/jna-5.13.0.jar \
  app/libs/onnxruntime-android-1.28.0.jar app/libs/tinyasr-android-0.1.1.jar
cd build/dex && zip -q ../base.apk classes.dex && cd ../..

echo '[5/7] add arm64 native library'
mkdir -p build/stage/lib/arm64-v8a
cp app/src/main/lib/arm64-v8a/libhccr_jni.so build/stage/lib/arm64-v8a/
cp app/src/main/lib/arm64-v8a/libonnxruntime.so build/stage/lib/arm64-v8a/
cp app/src/main/lib/arm64-v8a/libonnxruntime_official.so build/stage/lib/arm64-v8a/
cp app/src/main/lib/arm64-v8a/libsherpa-onnx-c-api.so build/stage/lib/arm64-v8a/
cp app/src/main/lib/arm64-v8a/libsherpa-onnx-cxx-api.so build/stage/lib/arm64-v8a/
cp app/src/main/lib/arm64-v8a/libsherpa-onnx-jni.so build/stage/lib/arm64-v8a/
cp app/src/main/lib/arm64-v8a/libvosk.so build/stage/lib/arm64-v8a/
cp app/src/main/lib/arm64-v8a/libjnidispatch.so build/stage/lib/arm64-v8a/
cp app/src/main/lib/arm64-v8a/libonnxruntime4j_jni.so build/stage/lib/arm64-v8a/
cp app/src/main/lib/arm64-v8a/libtinyasr.so build/stage/lib/arm64-v8a/
cp app/src/main/lib/arm64-v8a/libtinyasr_jni.so build/stage/lib/arm64-v8a/
cd build/stage && zip -q -r ../base.apk lib && cd ../..

echo '[6/7] zipalign'
q "$BT/zipalign" -f 4 build/base.apk build/aligned.apk

if [ "$SIGN" = "1" ]; then
  echo '[7/7] signing'
  "$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" \
    --ks-pass env:QINGYU_KEYSTORE_PASS --key-pass env:QINGYU_KEY_PASS \
    --out "$OUT" build/aligned.apk
  echo '[verify]'
  "$BT/apksigner" verify --print-certs "$OUT" | head -5
else
  echo '[7/7] unsigned (signing skipped by QINGYU_UNSIGNED=1)'
  cp build/aligned.apk "$OUT"
fi
ls -lh "$OUT"
