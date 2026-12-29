#!/usr/bin/env bash
# Compile Settings-embedded Emc-4 fragments to smali for DNA injection.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
SRC_DIR="$ROOT_DIR/rom/patches/Settings/java"
OUT_SMALI="$ROOT_DIR/rom/patches/Settings/smali"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/tmp/android-sdk}}"
ANDROID_JAR="${ANDROID_JAR:-$SDK/platforms/android-35/android.jar}"
D8="${D8:-$SDK/build-tools/35.0.0/d8}"
AAPT="${AAPT:-$SDK/build-tools/35.0.0/aapt}"
APKTOOL_JAR="${APKTOOL_JAR:-/tmp/apktool.jar}"

if [ ! -f "$ANDROID_JAR" ]; then
  echo "ERROR: android.jar not found at $ANDROID_JAR" >&2
  exit 1
fi

find "$SRC_DIR" -name '*.java' > "$WORK/sources.txt"
mkdir -p "$WORK/classes"
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$ANDROID_JAR" -d "$WORK/classes" @"$WORK/sources.txt"
mapfile -t CLASS_FILES < <(find "$WORK/classes" -name '*.class')
"$D8" --min-api 33 --output "$WORK" "${CLASS_FILES[@]}"

cat > "$WORK/AndroidManifest.xml" <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="com.android.settings.emc4.stub">
    <uses-sdk android:minSdkVersion="33" android:targetSdkVersion="35" />
    <application android:hasCode="true" />
</manifest>
EOF
"$AAPT" package -f -M "$WORK/AndroidManifest.xml" -I "$ANDROID_JAR" -F "$WORK/stub.apk"
(cd "$WORK" && zip -q stub.apk classes.dex)

if [ -f "$APKTOOL_JAR" ]; then
  java -jar "$APKTOOL_JAR" d -f -o "$WORK/decoded" "$WORK/stub.apk" >/dev/null
elif command -v apktool >/dev/null 2>&1; then
  apktool d -f -o "$WORK/decoded" "$WORK/stub.apk" >/dev/null
else
  echo "ERROR: apktool is required to emit smali" >&2
  exit 1
fi

rm -rf "$OUT_SMALI"
mkdir -p "$OUT_SMALI"
cp -a "$WORK/decoded/smali/." "$OUT_SMALI/"
find "$OUT_SMALI" -name '*.smali' | sort
echo "Settings smali written to $OUT_SMALI"
