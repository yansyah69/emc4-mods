#!/system/bin/sh
# shellcheck shell=sh

MODDIR="${0%/*}"
DATA_DIR="/data/adb/emc4_mods"
CONFIG_FILE="$DATA_DIR/config.json"
PID_FILE="$DATA_DIR/daemon.pid"
LOG_FILE="$DATA_DIR/daemon.log"

# Wait for Android boot completion
BOOT_WAIT=0
while [ "$(getprop sys.boot_completed 2>/dev/null)" != "1" ]; do
  sleep 2
  BOOT_WAIT=$((BOOT_WAIT + 2))
  [ "$BOOT_WAIT" -ge 180 ] && break
done

sleep 5

mkdir -p "$DATA_DIR"
chmod 0755 "$DATA_DIR"

if [ ! -f "$CONFIG_FILE" ]; then
  cat <<'EOF' > "$CONFIG_FILE"
{
  "charging_control_enabled": false,
  "charging_watt_limit": 90,
  "bypass_charging_enabled": false,
  "bypass_target_games": [],
  "thermal_profile": "stock",
  "per_app_thermal": {},
  "unlock_120fps": false,
  "disable_thermal_dimming": false,
  "fps_overlay_mode": "off",
  "monet_color": "auto",
  "monet_style": "tonal",
  "hidden_storage_paths": [],
  "hidden_storage_target_apps": [],
  "hma_target_apps": [],
  "corepatch_enabled": true,
  "disable_flag_secure": false,
  "hide_privacy_dot": false,
  "device_spoof_enabled": false,
  "strong_integrity_enabled": false,
  "fuse_hide_enabled": false,
  "hma_enabled": false
}
EOF
  chmod 0644 "$CONFIG_FILE"
fi

appops set id.yans.emc4mods SYSTEM_ALERT_WINDOW allow >/dev/null 2>&1 || true
pm grant id.yans.emc4mods android.permission.POST_NOTIFICATIONS >/dev/null 2>&1 || true

if [ -f "$PID_FILE" ]; then
  OLD_PID="$(cat "$PID_FILE" 2>/dev/null)"
  if [ -n "$OLD_PID" ] && kill -0 "$OLD_PID" 2>/dev/null; then
    kill "$OLD_PID" 2>/dev/null || true
    sleep 1
  fi
fi

if [ -x "$MODDIR/bin/emc4modsd.bin" ]; then
  EMC4_DATA_DIR="$DATA_DIR" EMC4_SCRIPT="$MODDIR/bin/emc4modsd.sh" \
    "$MODDIR/bin/emc4modsd.bin" >> "$LOG_FILE" 2>&1 &
elif [ -x "$MODDIR/bin/emc4modsd" ]; then
  EMC4_DATA_DIR="$DATA_DIR" "$MODDIR/bin/emc4modsd" >> "$LOG_FILE" 2>&1 &
fi
