#!/usr/bin/env bash
# Apply Emc-4 Mods v2.3.0-nish-integrity DNA patches to an unpacked HyperOS 4 tree.
# Includes NishTools rootless integrity hooks + uncompressed DEX payloads.
# Usage:
#   ./apply_dna_patches.sh /path/to/dna_unpack
set -euo pipefail

UNPACK="${1:-}"
if [ -z "$UNPACK" ] || [ ! -d "$UNPACK" ]; then
  echo "Usage: $0 <dna_unpack_root>" >&2
  exit 1
fi

HERE="$(cd "$(dirname "$0")" && pwd)"
WORKDIR="$(mktemp -d)"
trap 'rm -rf "$WORKDIR"' EXIT

find_apktool() {
  if command -v apktool >/dev/null 2>&1; then
    echo "apktool"
    return
  fi
  if [ -f "$HERE/apktool.jar" ]; then
    echo "java -jar $HERE/apktool.jar"
    return
  fi
  echo "ERROR: apktool is required" >&2
  exit 1
}

APKTOOL="$(find_apktool)"

find_one() {
  local name="$1"
  find "$UNPACK" -name "$name" | head -n1
}

decode_and_patch() {
  local src="$1"
  local py="$2"
  local decoded
  decoded="$WORKDIR/$(basename "$src").decoded"
  echo "==> Decoding $src"
  # shellcheck disable=SC2086
  $APKTOOL d -f -o "$decoded" "$src"
  python3 "$py" "$decoded"
  echo "==> Rebuilding $src"
  # shellcheck disable=SC2086
  $APKTOOL b -o "$src.emc4" "$decoded"
  mv "$src.emc4" "$src"
}

FRAMEWORK="$(find_one framework.jar || true)"
SERVICES="$(find_one services.jar || true)"
SETTINGS="$(find_one Settings.apk || true)"
SYSTEMUI="$(find_one MiuiSystemUI.apk || true)"

[ -n "$FRAMEWORK" ] || { echo "framework.jar not found under $UNPACK" >&2; exit 1; }
[ -n "$SERVICES" ] || { echo "services.jar not found under $UNPACK" >&2; exit 1; }

decode_and_patch "$FRAMEWORK" "$HERE/framework/apply_framework.py"
python3 "$HERE/common/nish_dex.py" "$FRAMEWORK" "$HERE/framework/fw_classes.dex" "Lcom/android/internal/pif/PropImitationHooks;"

decode_and_patch "$SERVICES" "$HERE/services/apply_services.py"
python3 "$HERE/common/nish_dex.py" "$SERVICES" "$HERE/services/srv_classes.dex" "Lcom/android/server/pif/PifSystemService;"

if [ -n "$SETTINGS" ]; then
  decode_and_patch "$SETTINGS" "$HERE/Settings/apply_settings.py"
else
  echo "WARN: Settings.apk not found; skip homepage header"
fi

if [ -n "$SYSTEMUI" ]; then
  decode_and_patch "$SYSTEMUI" "$HERE/SystemUI/apply_systemui.py"
else
  echo "WARN: MiuiSystemUI.apk not found; skip privacy/island patches"
fi

"$HERE/cleanup_odex.sh" "$UNPACK"
echo "DNA patches complete (v2.3.0-nish-integrity). UI is inside Settings.apk — no separate Emc-4 Mods or PifManager APK."
echo "Re-sign is not required when CorePatch is active."
echo "Remove leftover *.fsv_meta next to replaced jars/apks if DNA did not do so."
