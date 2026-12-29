#!/system/bin/sh
# shellcheck shell=sh

MODPATH="${MODPATH:-/data/adb/modules/emc4_mods}"

print_line() {
  if command -v ui_print >/dev/null 2>&1; then
    ui_print "$1"
  else
    printf '%s\n' "$1"
  fi
}

print_line "========================================"
print_line "       Emc-4 Mods v2.1.0-phaseBC        "
print_line "   POCO F7 (onyx) · HyperOS 4 Native    "
print_line "========================================"
print_line "- Memasang Emc4Mods.apk (system_ext/priv-app)"
print_line "- Menyiapkan daemon emc4modsd + libemc4native.so"

mkdir -p /data/adb/emc4_mods

if command -v set_perm_recursive >/dev/null 2>&1; then
  set_perm_recursive "$MODPATH" 0 0 0755 0644
  set_perm "$MODPATH/bin/emc4modsd" 0 0 0755
  set_perm "$MODPATH/bin/emc4modsd.sh" 0 0 0755
  set_perm "$MODPATH/bin/emc4modsd.bin" 0 0 0755
  set_perm "$MODPATH/service.sh" 0 0 0755
else
  chmod 0755 "$MODPATH/bin/emc4modsd" "$MODPATH/bin/emc4modsd.sh" "$MODPATH/bin/emc4modsd.bin" "$MODPATH/service.sh" 2>/dev/null || true
  chmod 0644 "$MODPATH/system/system_ext/priv-app/Emc4Mods/Emc4Mods.apk" 2>/dev/null || true
  chmod 0644 "$MODPATH/system/system_ext/etc/permissions/privapp-permissions-emc4mods.xml" 2>/dev/null || true
fi

print_line "- Selesai! Reboot perangkat untuk mengaktifkan Emc-4 Mods Phase B/C."
