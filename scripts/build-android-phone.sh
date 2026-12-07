#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
ANDROID_NDK_HOME="${ANDROID_NDK_HOME:-$ANDROID_HOME/ndk/27.3.13750724}"
: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK directory}"
TC="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin"
OUT="$ROOT/phone/android/app/src/main/jniLibs"
mkdir -p "$OUT/arm64-v8a" "$OUT/armeabi-v7a"

CGO_ENABLED=1 GOOS=android GOARCH=arm64 CC="$TC/aarch64-linux-android23-clang" \
  go build -trimpath -buildmode=c-shared -ldflags '-s -w -extldflags=-Wl,-z,max-page-size=16384' \
  -o "$OUT/arm64-v8a/libmydouyin_phone_core.so" "$ROOT/cmd/phonecore"
CGO_ENABLED=1 GOOS=android GOARCH=arm GOARM=7 CC="$TC/armv7a-linux-androideabi23-clang" \
  go build -trimpath -buildmode=c-shared -ldflags '-s -w -extldflags=-Wl,-z,max-page-size=16384' \
  -o "$OUT/armeabi-v7a/libmydouyin_phone_core.so" "$ROOT/cmd/phonecore"

gradle -p "$ROOT/phone/android" assembleDebug
