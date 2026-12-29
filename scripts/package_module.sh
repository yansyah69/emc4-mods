#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
VERSION_TAG="${1:-v2.3.0-nish-integrity}"
# Optional prototype APK path (dev only). Inside-ROM never ships a separate app.
APK_PATH="${2:-}"
DIST_DIR="$ROOT_DIR/dist"

NATIVE_BIN="$ROOT_DIR/rom/system_ext/bin/emc4modsd"
NATIVE_LIB="$ROOT_DIR/rom/system_ext/lib64/libemc4native.so"
if [ ! -x "$NATIVE_BIN" ] || [ ! -f "$NATIVE_LIB" ]; then
  echo "Native artifacts missing — building"
  bash "$ROOT_DIR/scripts/build_native.sh"
fi

if [ ! -f "$ROOT_DIR/rom/patches/Settings/smali/com/android/settings/emc4/Emc4ModsDashboardFragment.smali" ]; then
  echo "ERROR: Settings smali missing. Run scripts/build_settings_smali.sh" >&2
  exit 1
fi

for req in   "$ROOT_DIR/rom/system/bin/resetprop"   "$ROOT_DIR/rom/system/bin/pif_init_props.sh"   "$ROOT_DIR/rom/system/etc/init/pif_init_props.rc"   "$ROOT_DIR/rom/system/lib64/libpif_propvirt.so"   "$ROOT_DIR/rom/patches/framework/fw_classes.dex"   "$ROOT_DIR/rom/patches/services/srv_classes.dex"   "$ROOT_DIR/rom/patches/common/nish_dex.py"; do
  if [ ! -f "$req" ]; then
    echo "ERROR: NishTools integrity payload missing: $req" >&2
    exit 1
  fi
done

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

# Optional KSU fallback: daemon + native lib only. UI lives in Settings.apk.
KSU_STAGE="$WORK_DIR/ksu_module"
mkdir -p "$KSU_STAGE/system/system_ext/lib64" "$KSU_STAGE/bin"

cp "$ROOT_DIR/module/module.prop" "$KSU_STAGE/module.prop"
sed -i "s/^version=.*/version=$VERSION_TAG/" "$KSU_STAGE/module.prop"
sed -i "s/^versionCode=.*/versionCode=230/" "$KSU_STAGE/module.prop"
cp "$ROOT_DIR/module/customize.sh" "$KSU_STAGE/customize.sh"
cp "$ROOT_DIR/module/service.sh" "$KSU_STAGE/service.sh"
cp "$ROOT_DIR/module/bin/emc4modsd" "$KSU_STAGE/bin/emc4modsd"
cp "$ROOT_DIR/module/bin/emc4modsd.sh" "$KSU_STAGE/bin/emc4modsd.sh"
cp "$NATIVE_BIN" "$KSU_STAGE/bin/emc4modsd.bin"
cp "$NATIVE_LIB" "$KSU_STAGE/system/system_ext/lib64/libemc4native.so"

chmod 0755 "$KSU_STAGE/customize.sh" "$KSU_STAGE/service.sh"   "$KSU_STAGE/bin/emc4modsd" "$KSU_STAGE/bin/emc4modsd.sh" "$KSU_STAGE/bin/emc4modsd.bin"
chmod 0644 "$KSU_STAGE/module.prop" "$KSU_STAGE/system/system_ext/lib64/libemc4native.so"

KSU_ZIP="$DIST_DIR/Emc4Mods-${VERSION_TAG}.zip"
zip_dir "$KSU_STAGE" "$KSU_ZIP"
(cd "$DIST_DIR" && sha256sum "$(basename "$KSU_ZIP")" > "$(basename "$KSU_ZIP").sha256")

# Inside-ROM DNA archive — no separate Emc4Mods.apk or PifManager.apk
ROM_STAGE="$WORK_DIR/inside_rom"
mkdir -p "$ROM_STAGE/system_ext/etc/init"   "$ROM_STAGE/system_ext/bin"   "$ROM_STAGE/system_ext/lib64"   "$ROM_STAGE/system/etc/init"   "$ROM_STAGE/system/bin"   "$ROM_STAGE/system/lib64"   "$ROM_STAGE/selinux"   "$ROM_STAGE/patches"

cp "$ROOT_DIR/rom/system_ext/etc/init/init.emc4mods.rc"   "$ROM_STAGE/system_ext/etc/init/init.emc4mods.rc"
cp "$NATIVE_BIN" "$ROM_STAGE/system_ext/bin/emc4modsd"
cp "$ROOT_DIR/rom/system_ext/bin/emc4modsd.sh" "$ROM_STAGE/system_ext/bin/emc4modsd.sh"
cp "$NATIVE_LIB" "$ROM_STAGE/system_ext/lib64/libemc4native.so"

cp "$ROOT_DIR/rom/system/etc/init/pif_init_props.rc"   "$ROM_STAGE/system/etc/init/pif_init_props.rc"
cp "$ROOT_DIR/rom/system/bin/resetprop" "$ROM_STAGE/system/bin/resetprop"
cp "$ROOT_DIR/rom/system/bin/pif_init_props.sh" "$ROM_STAGE/system/bin/pif_init_props.sh"
cp "$ROOT_DIR/rom/system/lib64/libpif_propvirt.so" "$ROM_STAGE/system/lib64/libpif_propvirt.so"

cp "$ROOT_DIR/rom/selinux/emc4mods.cil" "$ROM_STAGE/selinux/emc4mods.cil"
cp "$ROOT_DIR/rom/selinux/system_ext_file_contexts.append" "$ROM_STAGE/selinux/system_ext_file_contexts.append"
cp "$ROOT_DIR/rom/selinux/system_ext_fs_config.append" "$ROM_STAGE/selinux/system_ext_fs_config.append"
cp "$ROOT_DIR/rom/selinux/system_file_contexts.append" "$ROM_STAGE/selinux/system_file_contexts.append"
cp "$ROOT_DIR/rom/selinux/system_fs_config.append" "$ROM_STAGE/selinux/system_fs_config.append"
cp "$ROOT_DIR/rom/selinux/plat_file_contexts.append" "$ROM_STAGE/selinux/plat_file_contexts.append"
cp "$ROOT_DIR/rom/DNA_INSTALL_GUIDE.txt" "$ROM_STAGE/DNA_INSTALL_GUIDE.txt"
cp -a "$ROOT_DIR/rom/patches/." "$ROM_STAGE/patches/"
find "$ROM_STAGE/patches" -type d -name '__pycache__' -prune -exec rm -rf {} +

chmod 0755 "$ROM_STAGE/system_ext/bin/emc4modsd" "$ROM_STAGE/system_ext/bin/emc4modsd.sh"   "$ROM_STAGE/system/bin/resetprop" "$ROM_STAGE/system/bin/pif_init_props.sh"   "$ROM_STAGE/patches/apply_dna_patches.sh" "$ROM_STAGE/patches/cleanup_odex.sh"
chmod 0644 "$ROM_STAGE/system_ext/etc/init/init.emc4mods.rc"   "$ROM_STAGE/system_ext/lib64/libemc4native.so"   "$ROM_STAGE/system/etc/init/pif_init_props.rc"   "$ROM_STAGE/system/lib64/libpif_propvirt.so"   "$ROM_STAGE/selinux/emc4mods.cil"   "$ROM_STAGE/DNA_INSTALL_GUIDE.txt"

ROM_ZIP="$DIST_DIR/Emc4Mods-InsideROM-${VERSION_TAG}.zip"
zip_dir "$ROM_STAGE" "$ROM_ZIP"
(cd "$DIST_DIR" && sha256sum "$(basename "$ROM_ZIP")" > "$(basename "$ROM_ZIP").sha256")

if [ -n "$APK_PATH" ] && [ -f "$APK_PATH" ]; then
  PROTO="$DIST_DIR/Emc4Mods-Prototype-DEV-ONLY-${VERSION_TAG}.apk"
  cp "$APK_PATH" "$PROTO"
  (cd "$DIST_DIR" && sha256sum "$(basename "$PROTO")" > "$(basename "$PROTO").sha256")
  echo "Optional prototype APK (NOT for DNA install): $PROTO"
fi

echo "Packaged:"
ls -lh "$DIST_DIR"
