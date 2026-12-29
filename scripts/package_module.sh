#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
APK_PATH="${1:-$ROOT_DIR/app/build/outputs/apk/release/app-release.apk}"
VERSION_TAG="${2:-v2.0.0-phaseA}"
DIST_DIR="$ROOT_DIR/dist"

if [ ! -f "$APK_PATH" ]; then
  echo "ERROR: APK not found at $APK_PATH" >&2
  exit 1
fi

rm -rf "$DIST_DIR"
mkdir -p "$DIST_DIR"

WORK_DIR="$(mktemp -d)"
trap 'rm -rf "$WORK_DIR"' EXIT

zip_dir() {
  SRC_DIR="$1"
  OUT_ZIP="$2"
  if command -v zip >/dev/null 2>&1; then
    (cd "$SRC_DIR" && zip -qr "$OUT_ZIP" .)
  else
    python3 - "$SRC_DIR" "$OUT_ZIP" <<'PY'
import os, sys, zipfile
src, out = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as zf:
    for root, _, files in os.walk(src):
        for fn in sorted(files):
            full = os.path.join(root, fn)
            rel = os.path.relpath(full, src)
            zf.write(full, rel)
PY
  fi
}

# 1. KernelSU / Magisk flashable module zip (quick test mode)
KSU_STAGE="$WORK_DIR/ksu_module"
mkdir -p "$KSU_STAGE/system/system_ext/priv-app/Emc4Mods"   "$KSU_STAGE/system/system_ext/etc/permissions"   "$KSU_STAGE/bin"

cp "$ROOT_DIR/module/module.prop" "$KSU_STAGE/module.prop"
sed -i "s/^version=.*/version=$VERSION_TAG/" "$KSU_STAGE/module.prop"
cp "$ROOT_DIR/module/customize.sh" "$KSU_STAGE/customize.sh"
cp "$ROOT_DIR/module/service.sh" "$KSU_STAGE/service.sh"
cp "$ROOT_DIR/module/bin/emc4modsd" "$KSU_STAGE/bin/emc4modsd"
cp "$APK_PATH" "$KSU_STAGE/system/system_ext/priv-app/Emc4Mods/Emc4Mods.apk"
cp "$ROOT_DIR/module/system/system_ext/etc/permissions/privapp-permissions-emc4mods.xml"   "$KSU_STAGE/system/system_ext/etc/permissions/privapp-permissions-emc4mods.xml"

chmod 0755 "$KSU_STAGE/customize.sh" "$KSU_STAGE/service.sh" "$KSU_STAGE/bin/emc4modsd"
chmod 0644 "$KSU_STAGE/module.prop"   "$KSU_STAGE/system/system_ext/priv-app/Emc4Mods/Emc4Mods.apk"   "$KSU_STAGE/system/system_ext/etc/permissions/privapp-permissions-emc4mods.xml"

KSU_ZIP="$DIST_DIR/Emc4Mods-${VERSION_TAG}.zip"
zip_dir "$KSU_STAGE" "$KSU_ZIP"
(cd "$DIST_DIR" && sha256sum "$(basename "$KSU_ZIP")" > "$(basename "$KSU_ZIP").sha256")

# 2. Inside-ROM (100% Rootless / DNA) deployment archive
ROM_STAGE="$WORK_DIR/inside_rom"
mkdir -p "$ROM_STAGE/system_ext/priv-app/Emc4Mods"   "$ROM_STAGE/system_ext/etc/permissions"   "$ROM_STAGE/system_ext/etc/init"   "$ROM_STAGE/system_ext/xbin"   "$ROM_STAGE/selinux"

cp "$APK_PATH" "$ROM_STAGE/system_ext/priv-app/Emc4Mods/Emc4Mods.apk"
cp "$ROOT_DIR/rom/system_ext/etc/permissions/privapp-permissions-emc4mods.xml"   "$ROM_STAGE/system_ext/etc/permissions/privapp-permissions-emc4mods.xml"
cp "$ROOT_DIR/rom/system_ext/etc/init/init.emc4mods.rc"   "$ROM_STAGE/system_ext/etc/init/init.emc4mods.rc"
cp "$ROOT_DIR/module/bin/emc4modsd" "$ROM_STAGE/system_ext/xbin/emc4modsd"
cp "$ROOT_DIR/rom/selinux/emc4mods.cil" "$ROM_STAGE/selinux/emc4mods.cil"
cp "$ROOT_DIR/rom/DNA_INSTALL_GUIDE.txt" "$ROM_STAGE/DNA_INSTALL_GUIDE.txt"

chmod 0755 "$ROM_STAGE/system_ext/xbin/emc4modsd"
chmod 0644 "$ROM_STAGE/system_ext/priv-app/Emc4Mods/Emc4Mods.apk"   "$ROM_STAGE/system_ext/etc/permissions/privapp-permissions-emc4mods.xml"   "$ROM_STAGE/system_ext/etc/init/init.emc4mods.rc"   "$ROM_STAGE/selinux/emc4mods.cil"   "$ROM_STAGE/DNA_INSTALL_GUIDE.txt"

ROM_ZIP="$DIST_DIR/Emc4Mods-InsideROM-${VERSION_TAG}.zip"
zip_dir "$ROM_STAGE" "$ROM_ZIP"
(cd "$DIST_DIR" && sha256sum "$(basename "$ROM_ZIP")" > "$(basename "$ROM_ZIP").sha256")

echo "Packaged:"
ls -lh "$KSU_ZIP" "$KSU_ZIP.sha256" "$ROM_ZIP" "$ROM_ZIP.sha256"
