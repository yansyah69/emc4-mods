#!/usr/bin/env bash
# After framework.jar / services.jar edits, drop stale compiled artifacts.
set -euo pipefail
UNPACK="${1:-}"
if [ -z "$UNPACK" ] || [ ! -d "$UNPACK" ]; then
  echo "Usage: $0 <dna_unpack_root>" >&2
  exit 1
fi

remove_if() {
  local p="$1"
  if [ -e "$p" ]; then
    echo "removing $p"
    rm -rf "$p"
  fi
}

while IFS= read -r -d '' f; do
  dir="$(dirname "$f")"
  base="$(basename "$f")"
  remove_if "$dir/${base}.fsv_meta"
  remove_if "$dir/${base}.prof"
  remove_if "$dir/${base}.bprof"
done < <(find "$UNPACK" \( -name framework.jar -o -name services.jar -o -name Settings.apk -o -name MiuiSystemUI.apk \) -print0)

# Boot image leftovers for framework
find "$UNPACK" -type d -name arm64 | while read -r d; do
  remove_if "$d/boot-framework.art"
  remove_if "$d/boot-framework.oat"
  remove_if "$d/boot-framework.vdex"
  remove_if "$d/boot-framework.art.fsv_meta"
  remove_if "$d/boot-framework.oat.fsv_meta"
  remove_if "$d/boot-framework.vdex.fsv_meta"
done

echo "ODEX / fs-verity cleanup done"
