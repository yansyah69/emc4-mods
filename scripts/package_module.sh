#!/usr/bin/env bash
set -euo pipefail

APK_PATH="${1:-app/build/outputs/apk/release/app-release.apk}"
VERSION_TAG="${2:-v1.0.0-stage1}"

if [ ! -f "$APK_PATH" ]; then
  echo "Error: APK not found at $APK_PATH" >&2
  exit 1
fi

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
DIST_DIR="$ROOT_DIR/dist"
STAGE_DIR="$(mktemp -d)"

cleanup() {
  rm -rf "$STAGE_DIR"
}
trap cleanup EXIT

mkdir -p "$DIST_DIR"

zip_dir() {
  local src_dir="$1"
  local out_zip="$2"
  rm -f "$out_zip"
  if command -v zip >/dev/null 2>&1; then
    (cd "$src_dir" && zip -r9q "$out_zip" .)
  else
    python3 - "$src_dir" "$out_zip" <<'PYEOF'
import os, sys, zipfile
src, out = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as zf:
    for root, _, files in os.walk(src):
        for fn in sorted(files):
            full = os.path.join(root, fn)
            rel = os.path.relpath(full, src)
            zf.write(full, rel)
PYEOF
  fi
}

# 1) Build KernelSU / Magisk flashable module zip
KSU_STAGE="$STAGE_DIR/ksu"
cp -a "$ROOT_DIR/module" "$KSU_STAGE"
mkdir -p "$KSU_STAGE/system/system_ext/priv-app/Emc4Mods"
cp "$APK_PATH" "$KSU_STAGE/system/system_ext/priv-app/Emc4Mods/Emc4Mods.apk"
chmod 0755 "$KSU_STAGE/bin/emc4modsd" "$KSU_STAGE/service.sh" "$KSU_STAGE/customize.sh"
chmod 0644 "$KSU_STAGE/system/system_ext/priv-app/Emc4Mods/Emc4Mods.apk"
chmod 0644 "$KSU_STAGE/system/system_ext/etc/permissions/privapp-permissions-emc4mods.xml"

KSU_ZIP="$DIST_DIR/Emc4Mods-${VERSION_TAG}.zip"
zip_dir "$KSU_STAGE" "$KSU_ZIP"
(cd "$DIST_DIR" && sha256sum "$(basename "$KSU_ZIP")" > "$(basename "$KSU_ZIP").sha256")

# 2) Build Inside-ROM ready zip (identical system_ext/ structure + init rc)
ROM_STAGE="$STAGE_DIR/insiderom"
mkdir -p \
  "$ROM_STAGE/system_ext/priv-app/Emc4Mods" \
  "$ROM_STAGE/system_ext/etc/permissions" \
  "$ROM_STAGE/system_ext/etc/init" \
  "$ROM_STAGE/system_ext/bin"

cp "$APK_PATH" "$ROM_STAGE/system_ext/priv-app/Emc4Mods/Emc4Mods.apk"
cp "$ROOT_DIR/module/system/system_ext/etc/permissions/privapp-permissions-emc4mods.xml" \
  "$ROM_STAGE/system_ext/etc/permissions/privapp-permissions-emc4mods.xml"
cp "$ROOT_DIR/module/bin/emc4modsd" "$ROM_STAGE/system_ext/bin/emc4modsd"
chmod 0755 "$ROM_STAGE/system_ext/bin/emc4modsd"

cat <<'EOF' > "$ROM_STAGE/system_ext/etc/init/init.emc4mods.rc"
on property:sys.boot_completed=1
    mkdir /data/adb/emc4_mods 0755 root root
    start emc4modsd

service emc4modsd /system_ext/bin/emc4modsd
    class late_start
    user root
    group root
    seclabel u:r:su:s0
    disabled
EOF

cat <<'EOF' > "$ROM_STAGE/README-InsideROM.txt"
Emc-4 Mods — Inside-ROM Package
===============================
Copy the contents of system_ext/ into your unpacked ROM's system_ext/ partition:
- system_ext/priv-app/Emc4Mods/Emc4Mods.apk (0644)
- system_ext/etc/permissions/privapp-permissions-emc4mods.xml (0644)
- system_ext/bin/emc4modsd (0755)
- system_ext/etc/init/init.emc4mods.rc (0644)

No framework.jar or services.jar patching required — stock HyperOS 4 ODEX stays 100% intact.
EOF

ROM_ZIP="$DIST_DIR/Emc4Mods-InsideROM-${VERSION_TAG}.zip"
zip_dir "$ROM_STAGE" "$ROM_ZIP"
(cd "$DIST_DIR" && sha256sum "$(basename "$ROM_ZIP")" > "$(basename "$ROM_ZIP").sha256")

echo "Packaged:"
ls -lh "$KSU_ZIP" "$KSU_ZIP.sha256" "$ROM_ZIP" "$ROM_ZIP.sha256"
