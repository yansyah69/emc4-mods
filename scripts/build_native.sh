#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
OUT_DIR="${1:-$ROOT_DIR/native/out}"
API="${EMC4_NATIVE_API:-33}"

mkdir -p "$OUT_DIR/arm64-v8a" "$ROOT_DIR/rom/system_ext/bin" "$ROOT_DIR/rom/system_ext/lib64"

find_ndk() {
  if [ -n "${ANDROID_NDK_HOME:-}" ] && [ -d "$ANDROID_NDK_HOME" ]; then
    printf '%s\n' "$ANDROID_NDK_HOME"
    return
  fi
  if [ -n "${ANDROID_NDK_ROOT:-}" ] && [ -d "$ANDROID_NDK_ROOT" ]; then
    printf '%s\n' "$ANDROID_NDK_ROOT"
    return
  fi
  local sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
  if [ -n "$sdk" ] && [ -d "$sdk/ndk" ]; then
    ls -1d "$sdk/ndk/"* 2>/dev/null | sort | tail -n1
    return
  fi
  return 1
}

NDK="$(find_ndk || true)"
if [ -z "$NDK" ]; then
  echo "ERROR: Android NDK not found. Set ANDROID_NDK_HOME or ANDROID_HOME." >&2
  exit 1
fi

PREBUILT="$(ls -1d "$NDK"/toolchains/llvm/prebuilt/* | head -n1)"
CLANG="$PREBUILT/bin/aarch64-linux-android${API}-clang"
CLANGXX="$PREBUILT/bin/aarch64-linux-android${API}-clang++"
if [ ! -x "$CLANG" ]; then
  echo "ERROR: NDK clang not found at $CLANG" >&2
  exit 1
fi

echo "Using NDK: $NDK"
"$CLANG" -O2 -fPIE -pie -Wall -Wextra -o "$OUT_DIR/arm64-v8a/emc4modsd" "$ROOT_DIR/native/daemon/emc4modsd.c"
"$CLANGXX" -shared -fPIC -O2 -Wall -std=c++17 \
  -I"$ROOT_DIR/native/libemc4native" \
  -o "$OUT_DIR/arm64-v8a/libemc4native.so" \
  "$ROOT_DIR/native/libemc4native/emc4_config.cpp" \
  "$ROOT_DIR/native/libemc4native/emc4_inline_hook.cpp" \
  "$ROOT_DIR/native/libemc4native/emc4_props.cpp" \
  "$ROOT_DIR/native/libemc4native/emc4_art.cpp" \
  "$ROOT_DIR/native/libemc4native/emc4_jni.cpp" \
  -llog -ldl

cp "$OUT_DIR/arm64-v8a/emc4modsd" "$ROOT_DIR/rom/system_ext/bin/emc4modsd"
cp "$OUT_DIR/arm64-v8a/libemc4native.so" "$ROOT_DIR/rom/system_ext/lib64/libemc4native.so"
chmod 0755 "$ROOT_DIR/rom/system_ext/bin/emc4modsd" "$OUT_DIR/arm64-v8a/emc4modsd"
chmod 0644 "$ROOT_DIR/rom/system_ext/lib64/libemc4native.so" "$OUT_DIR/arm64-v8a/libemc4native.so"

file "$OUT_DIR/arm64-v8a/emc4modsd" "$OUT_DIR/arm64-v8a/libemc4native.so"
echo "Native artifacts ready in $OUT_DIR/arm64-v8a"
