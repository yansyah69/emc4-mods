#!/system/bin/sh
# shellcheck shell=sh
# Emc-4 Mods v2.2.0-settings control script for POCO F7 (onyx / SM8735)
# Inside-ROM: launched by native ELF /system_ext/bin/emc4modsd (SELinux domain emc4modsd)
# KSU fallback: /data/adb/emc4_mods

if [ -n "${EMC4_DATA_DIR:-}" ]; then
  DATA_DIR="$EMC4_DATA_DIR"
  RUN_MODE="rootless"
elif [ -d "/data/system/emc4_mods" ] || [ -f "/system_ext/etc/init/init.emc4mods.rc" ]; then
  DATA_DIR="/data/system/emc4_mods"
  RUN_MODE="rootless"
else
  DATA_DIR="/data/adb/emc4_mods"
  RUN_MODE="ksu"
fi

CONFIG_FILE="$DATA_DIR/config.json"
STATUS_FILE="$DATA_DIR/status.json"
CMD_QUEUE="$DATA_DIR/cmd.queue"
PID_FILE="$DATA_DIR/daemon.pid"
KEYBOX_FILE="$DATA_DIR/keybox.xml"

BATT_DIR="/sys/class/power_supply/battery"
QCOM_BATT_DIR="/sys/class/qcom-battery"
XM_CHG_DIR="/sys/class/xm_power/charger"
THERMAL_DIR="/sys/class/thermal/thermal_message"
DRM_FPS_NODE="/sys/class/drm/sde-crtc-0/measured_fps"

# State tracking to avoid redundant sysfs writes
LAST_THERMAL=""
LAST_THERMAL_SRC="global"
LAST_UNLOCK_120=""
LAST_DIMMING=""
LAST_CHG_APPLIED="stock"
BYPASS_ACTIVE="0"
ORIG_MAX_BRIGHTNESS=""
ORIG_CCC_MAX=""

mkdir -p "$DATA_DIR"
chmod 0755 "$DATA_DIR" 2>/dev/null || true
chcon u:object_r:emc4_data_file:s0 "$DATA_DIR" 2>/dev/null || true
printf '%s\n' "$$" > "$PID_FILE"
chmod 0644 "$PID_FILE" 2>/dev/null || true

HOOKS_PROP="$DATA_DIR/hooks.prop"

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
  "disable_flag_secure_apps": [],
  "hide_privacy_dot": false,
  "device_spoof_enabled": false,
  "device_spoof_brand": "",
  "device_spoof_manufacturer": "",
  "device_spoof_model": "",
  "device_spoof_device": "",
  "device_spoof_fingerprint": "",
  "device_spoof_target_apps": [],
  "strong_integrity_enabled": false,
  "fuse_hide_enabled": false,
  "hma_enabled": false,
  "hyperisland_glow": false,
  "hyperisland_media": false,
  "hyperisland_charging": false,
  "media_progress_style": false
}
EOF
  chmod 0644 "$CONFIG_FILE" 2>/dev/null || true
fi

log_msg() {
  printf '[%s] [%s] %s\n' "$(date '+%Y-%m-%d %H:%M:%S' 2>/dev/null || echo 'boot')" "$RUN_MODE" "$1"
}

write_node() {
  NODE_PATH="$1"
  NODE_VAL="$2"
  if [ -w "$NODE_PATH" ]; then
    printf '%s' "$NODE_VAL" > "$NODE_PATH" 2>/dev/null || true
  fi
}

read_node() {
  NODE_PATH="$1"
  if [ -r "$NODE_PATH" ]; then
    tr -d '\r\n' < "$NODE_PATH" 2>/dev/null
  fi
}

json_escape() {
  printf '%s' "$1" | sed 's/\\/\\\\/g;s/"/\\"/g'
}

# Capture safe stock defaults at daemon startup
ORIG_MAX_BRIGHTNESS="$(read_node "$THERMAL_DIR/thermal_max_brightness")"
ORIG_CCC_MAX="$(read_node "$BATT_DIR/constant_charge_current_max")"

restore_normal_charging() {
  # Fail-open: always restore all known Xiaomi/Qualcomm charging gates
  write_node "$XM_CHG_DIR/input_suspend" "0"
  write_node "$XM_CHG_DIR/charging_enabled" "1"
  write_node "$XM_CHG_DIR/night_charging" "0"
  write_node "$QCOM_BATT_DIR/input_suspend" "0"
  write_node "$BATT_DIR/input_suspend" "0"
  write_node "$BATT_DIR/charging_enabled" "1"
  write_node "$BATT_DIR/charge_control_limit" "0"
  if [ -n "$ORIG_CCC_MAX" ]; then
    write_node "$BATT_DIR/constant_charge_current" "$ORIG_CCC_MAX"
  fi
  BYPASS_ACTIVE="0"
}

enable_bypass_charging() {
  if [ -w "$XM_CHG_DIR/input_suspend" ]; then
    write_node "$XM_CHG_DIR/input_suspend" "1"
  elif [ -w "$XM_CHG_DIR/charging_enabled" ]; then
    write_node "$XM_CHG_DIR/charging_enabled" "0"
  elif [ -w "$XM_CHG_DIR/night_charging" ]; then
    write_node "$XM_CHG_DIR/night_charging" "1"
  elif [ -w "$QCOM_BATT_DIR/input_suspend" ]; then
    write_node "$QCOM_BATT_DIR/input_suspend" "1"
  elif [ -w "$BATT_DIR/input_suspend" ]; then
    write_node "$BATT_DIR/input_suspend" "1"
  elif [ -w "$BATT_DIR/charging_enabled" ]; then
    write_node "$BATT_DIR/charging_enabled" "0"
  else
    write_node "$BATT_DIR/constant_charge_current" "0"
    CHG_MAX_LIM="$(read_node "$BATT_DIR/charge_control_limit_max")"
    if [ -n "$CHG_MAX_LIM" ]; then
      write_node "$BATT_DIR/charge_control_limit" "$CHG_MAX_LIM"
    fi
  fi
  BYPASS_ACTIVE="1"
}

cleanup() {
  log_msg "emc4modsd stopping — restoring normal charging (fail-open)"
  restore_normal_charging
  rm -f "$PID_FILE"
  exit 0
}

trap cleanup INT TERM EXIT

json_bool() {
  KEY="$1"
  DEF="$2"
  VAL="$(grep -m1 "\"$KEY\"" "$CONFIG_FILE" 2>/dev/null | sed 's/.*:[[:space:]]*//;s/[",[:space:]]//g')"
  case "$VAL" in
    true|false) printf '%s' "$VAL" ;;
    *) printf '%s' "$DEF" ;;
  esac
}

json_str() {
  KEY="$1"
  DEF="$2"
  VAL="$(grep -m1 "\"$KEY\"" "$CONFIG_FILE" 2>/dev/null | sed 's/.*:[[:space:]]*"//;s/".*//')"
  if [ -n "$VAL" ]; then
    printf '%s' "$VAL"
  else
    printf '%s' "$DEF"
  fi
}

json_int() {
  KEY="$1"
  DEF="$2"
  VAL="$(grep -m1 "\"$KEY\"" "$CONFIG_FILE" 2>/dev/null | sed 's/[^0-9]//g')"
  if [ -n "$VAL" ]; then
    printf '%s' "$VAL"
  else
    printf '%s' "$DEF"
  fi
}

has_per_app_thermal() {
  awk '
    /"per_app_thermal"/ { inside=1; next }
    inside && /\}/ { exit }
    inside && /"[a-zA-Z0-9_.]+"[[:space:]]*:[[:space:]]*"[a-z]+"/ { found=1; exit }
    END { exit (found ? 0 : 1) }
  ' "$CONFIG_FILE" 2>/dev/null
}

get_per_app_thermal() {
  TARGET_PKG="$1"
  [ -z "$TARGET_PKG" ] && return 1
  awk -v pkg="$TARGET_PKG" '
    /"per_app_thermal"/ { inside=1; next }
    inside && /\}/ { exit }
    inside {
      key = "\"" pkg "\""
      if (index($0, key) > 0) {
        line = $0
        sub(/.*:[[:space:]]*"/, "", line)
        sub(/".*/, "", line)
        print line
        exit
      }
    }
  ' "$CONFIG_FILE" 2>/dev/null
}

pkg_in_bypass_targets() {
  TARGET_PKG="$1"
  [ -z "$TARGET_PKG" ] && return 1
  awk '
    /"bypass_target_games"/ { inside=1 }
    inside { print }
    inside && /\]/ { exit }
  ' "$CONFIG_FILE" 2>/dev/null | grep -Fq "\"$TARGET_PKG\""
}

is_charger_online() {
  USB_ON="$(read_node /sys/class/power_supply/usb/online)"
  AC_ON="$(read_node /sys/class/power_supply/ac/online)"
  BATT_STAT="$(read_node "$BATT_DIR/status")"
  if [ "$USB_ON" = "1" ] || [ "$AC_ON" = "1" ]; then
    return 0
  fi
  case "$BATT_STAT" in
    Charging|Full) return 0 ;;
  esac
  return 1
}

is_screen_awake() {
  WAKE="$(dumpsys power 2>/dev/null | grep -m1 'mWakefulness=' | sed 's/.*mWakefulness=//;s/[[:space:]].*//')"
  [ "$WAKE" = "Awake" ]
}

get_foreground_pkg() {
  LINE="$(dumpsys activity activities 2>/dev/null | grep -m1 -E 'topResumedActivity=|mResumedActivity:')"
  if [ -z "$LINE" ]; then
    LINE="$(dumpsys window 2>/dev/null | grep -m1 'mCurrentFocus=')"
  fi
  printf '%s\n' "$LINE" | sed -n 's/.*[[:space:]]\([a-zA-Z0-9_.]*\)\/[^[:space:]]*.*/\1/p' | head -n1
}

apply_thermal_profile() {
  PROF="$1"
  SRC="$2"
  [ "$PROF" = "$LAST_THERMAL" ] && [ "$SRC" = "$LAST_THERMAL_SRC" ] && return
  case "$PROF" in
    balanced)
      write_node "$THERMAL_DIR/sconfig" "11"
      write_node "$THERMAL_DIR/balance_mode" "1"
      ;;
    gaming)
      write_node "$THERMAL_DIR/sconfig" "10"
      write_node "$THERMAL_DIR/balance_mode" "0"
      ;;
    extreme)
      write_node "$THERMAL_DIR/sconfig" "20"
      write_node "$THERMAL_DIR/balance_mode" "0"
      ;;
    *)
      PROF="stock"
      write_node "$THERMAL_DIR/sconfig" "0"
      write_node "$THERMAL_DIR/balance_mode" "0"
      ;;
  esac
  LAST_THERMAL="$PROF"
  LAST_THERMAL_SRC="$SRC"
  log_msg "Thermal profile applied: $PROF ($SRC)"
}

apply_thermal_dimming() {
  DIM_OFF="$1"
  if [ "$DIM_OFF" = "true" ]; then
    if [ -n "$ORIG_MAX_BRIGHTNESS" ] && [ "$ORIG_MAX_BRIGHTNESS" -gt 0 ] 2>/dev/null; then
      write_node "$THERMAL_DIR/thermal_max_brightness" "$ORIG_MAX_BRIGHTNESS"
    else
      write_node "$THERMAL_DIR/thermal_max_brightness" "0"
    fi
  fi
  if [ "$DIM_OFF" != "$LAST_DIMMING" ]; then
    LAST_DIMMING="$DIM_OFF"
    log_msg "Disable thermal dimming: $DIM_OFF"
  fi
}

apply_unlock_120fps() {
  UNLOCK="$1"
  [ "$UNLOCK" = "$LAST_UNLOCK_120" ] && return
  if [ "$UNLOCK" = "true" ]; then
    settings put system user_refresh_rate 120 >/dev/null 2>&1 || true
    settings put system min_refresh_rate 120.0 >/dev/null 2>&1 || true
    settings put system peak_refresh_rate 120.0 >/dev/null 2>&1 || true
    settings put secure miui_refresh_rate 120 >/dev/null 2>&1 || true
  else
    settings delete system min_refresh_rate >/dev/null 2>&1 || true
    settings delete system peak_refresh_rate >/dev/null 2>&1 || true
  fi
  LAST_UNLOCK_120="$UNLOCK"
  log_msg "Unlock 120 FPS: $UNLOCK"
}

apply_charging_limit() {
  CHG_EN="$1"
  WATTS="$2"

  # Do not override active bypass charging
  [ "$BYPASS_ACTIVE" = "1" ] && return

  if [ "$CHG_EN" != "true" ] || [ "$WATTS" -ge 90 ]; then
    if [ "$LAST_CHG_APPLIED" != "stock" ]; then
      write_node "$BATT_DIR/charge_control_limit" "0"
      if [ -n "$ORIG_CCC_MAX" ]; then
        write_node "$BATT_DIR/constant_charge_current" "$ORIG_CCC_MAX"
      fi
      LAST_CHG_APPLIED="stock"
      log_msg "Charging Control restored to stock (90W max)"
    fi
    return
  fi

  [ "$WATTS" -lt 10 ] && WATTS=10

  VOLT_UV="$(read_node "$BATT_DIR/voltage_now")"
  if [ -n "$VOLT_UV" ] && [ "$VOLT_UV" -gt 1000000 ] 2>/dev/null; then
    VOLT_MV=$((VOLT_UV / 1000))
  elif [ -n "$VOLT_UV" ] && [ "$VOLT_UV" -gt 2500 ] 2>/dev/null; then
    VOLT_MV="$VOLT_UV"
  else
    VOLT_MV=4200
  fi

  TARGET_UA=$(( (WATTS * 1000000000) / VOLT_MV ))
  [ "$TARGET_UA" -lt 500000 ] && TARGET_UA=500000
  if [ -n "$ORIG_CCC_MAX" ] && [ "$ORIG_CCC_MAX" -gt 0 ] 2>/dev/null; then
    [ "$TARGET_UA" -gt "$ORIG_CCC_MAX" ] && TARGET_UA="$ORIG_CCC_MAX"
  fi

  write_node "$BATT_DIR/constant_charge_current" "$TARGET_UA"

  INPUT_UA=$(( (WATTS * 1000000) / 9 ))
  [ "$INPUT_UA" -lt 500000 ] && INPUT_UA=500000
  write_node "$BATT_DIR/input_current_limit" "$INPUT_UA"

  if [ "$LAST_CHG_APPLIED" != "${WATTS}W" ]; then
    LAST_CHG_APPLIED="${WATTS}W"
    log_msg "Charging Control limit applied: ${WATTS}W (target=${TARGET_UA}uA @ ${VOLT_MV}mV)"
  fi
}

process_cmd_queue() {
  [ ! -s "$CMD_QUEUE" ] && return
  PROC_FILE="$DATA_DIR/cmd.queue.proc"
  mv "$CMD_QUEUE" "$PROC_FILE" 2>/dev/null || return
  while IFS= read -r LINE || [ -n "$LINE" ]; do
    case "$LINE" in
      MONET:*)
        PAYLOAD="${LINE#MONET:}"
        if [ -n "$PAYLOAD" ]; then
          settings put secure theme_customization_overlay_packages "$PAYLOAD" >/dev/null 2>&1 || true
          log_msg "Applied Monet theme via rootless cmd.queue"
        fi
        ;;
      REFRESH_120:on)
        LAST_UNLOCK_120=""
        apply_unlock_120fps "true"
        ;;
      REFRESH_120:off)
        LAST_UNLOCK_120=""
        apply_unlock_120fps "false"
        ;;
    esac
  done < "$PROC_FILE"
  rm -f "$PROC_FILE"
}

write_status_json() {
  FG_NOW="$1"

  VOLT_RAW="$(read_node "$BATT_DIR/voltage_now")"
  if [ -n "$VOLT_RAW" ] && [ "$VOLT_RAW" -gt 1000000 ] 2>/dev/null; then
    VOLT_MV=$((VOLT_RAW / 1000))
  elif [ -n "$VOLT_RAW" ] && [ "$VOLT_RAW" -gt 0 ] 2>/dev/null; then
    VOLT_MV="$VOLT_RAW"
  else
    VOLT_MV=0
  fi

  CURR_RAW="$(read_node "$BATT_DIR/current_now")"
  CURR_MA=0
  if [ -n "$CURR_RAW" ]; then
    case "$CURR_RAW" in
      -*) ABS_CURR="${CURR_RAW#-}" ;;
      *) ABS_CURR="$CURR_RAW" ;;
    esac
    if [ "$ABS_CURR" -gt 30000 ] 2>/dev/null; then
      CURR_MA=$((CURR_RAW / 1000))
    else
      CURR_MA="$CURR_RAW"
    fi
  fi

  WATTS_STR="$(awk -v v="$VOLT_MV" -v c="$CURR_MA" 'BEGIN {
    a = c < 0 ? -c : c
    printf "%.1f", (v * a) / 1000000.0
  }')"

  BATT_CAP="$(read_node "$BATT_DIR/capacity")"
  [ -z "$BATT_CAP" ] && BATT_CAP=0

  BATT_STATUS="$(read_node "$BATT_DIR/status")"
  [ -z "$BATT_STATUS" ] && BATT_STATUS="Unknown"

  BATT_TEMP_RAW="$(read_node "$BATT_DIR/temp")"
  BATT_TEMP_C="$(awk -v t="${BATT_TEMP_RAW:-0}" 'BEGIN { printf "%.1f", t / 10.0 }')"

  BOARD_TEMP_RAW="$(read_node "$THERMAL_DIR/board_sensor_temp")"
  if [ -n "$BOARD_TEMP_RAW" ] && [ "$BOARD_TEMP_RAW" -gt 1000 ] 2>/dev/null; then
    BOARD_TEMP_C="$(awk -v t="$BOARD_TEMP_RAW" 'BEGIN { printf "%.1f", t / 1000.0 }')"
  elif [ -n "$BOARD_TEMP_RAW" ] && [ "$BOARD_TEMP_RAW" -gt 0 ] 2>/dev/null; then
    BOARD_TEMP_C="$(awk -v t="$BOARD_TEMP_RAW" 'BEGIN { printf "%.1f", t + 0.0 }')"
  else
    BOARD_TEMP_C="$BATT_TEMP_C"
  fi

  QC_TYPE="$(read_node "$QCOM_BATT_DIR/quick_charge_type")"
  [ -z "$QC_TYPE" ] && QC_TYPE="$(read_node "$XM_CHG_DIR/quick_charge_type")"
  [ -z "$QC_TYPE" ] && QC_TYPE="Standard"

  PMAX_RAW="$(read_node "$QCOM_BATT_DIR/power_max")"
  [ -z "$PMAX_RAW" ] && PMAX_RAW="$(read_node "$XM_CHG_DIR/power_max")"
  if [ -n "$PMAX_RAW" ] && [ "$PMAX_RAW" -gt 1000 ] 2>/dev/null; then
    PMAX_W=$((PMAX_RAW / 1000))
  elif [ -n "$PMAX_RAW" ] && [ "$PMAX_RAW" -gt 0 ] 2>/dev/null; then
    PMAX_W="$PMAX_RAW"
  else
    PMAX_W=90
  fi

  DRM_RAW="$(read_node "$DRM_FPS_NODE")"
  DRM_FPS="$(printf '%s' "$DRM_RAW" | awk '
    {
      if (match($0, /fps:[[:space:]]*[0-9]+/)) {
        s = substr($0, RSTART, RLENGTH)
        sub(/fps:[[:space:]]*/, "", s)
        print int(s + 0)
      } else if ($1 ~ /^[0-9]+/) {
        print int($1 + 0)
      } else {
        print -1
      }
    }
  ')"
  [ -z "$DRM_FPS" ] && DRM_FPS=-1

  SELINUX_NOW="$(getenforce 2>/dev/null || echo 'Unknown')"
  VBOOT_NOW="$(getprop ro.boot.verifiedbootstate 2>/dev/null || echo 'unknown')"
  if [ -s "$KEYBOX_FILE" ]; then
    KB_PRESENT="true"
  else
    KB_PRESENT="false"
  fi

  if [ "$BYPASS_ACTIVE" = "1" ]; then
    BYPASS_JSON="true"
  else
    BYPASS_JSON="false"
  fi

  if [ "$LAST_UNLOCK_120" = "true" ]; then
    UNLOCK_JSON="true"
  else
    UNLOCK_JSON="false"
  fi

  NOW_EPOCH="$(date '+%s' 2>/dev/null || echo 0)"
  TMP_STATUS="$STATUS_FILE.tmp"

  cat <<EOF > "$TMP_STATUS"
{
  "daemon_pid": $$,
  "mode": "$(json_escape "$RUN_MODE")",
  "timestamp": $NOW_EPOCH,
  "batt_temp_c": $BATT_TEMP_C,
  "board_temp_c": $BOARD_TEMP_C,
  "batt_voltage_mv": $VOLT_MV,
  "batt_current_ma": $CURR_MA,
  "batt_watts": $WATTS_STR,
  "batt_capacity": $BATT_CAP,
  "batt_status": "$(json_escape "$BATT_STATUS")",
  "quick_charge_type": "$(json_escape "$QC_TYPE")",
  "power_max_w": $PMAX_W,
  "drm_fps": $DRM_FPS,
  "foreground_pkg": "$(json_escape "$FG_NOW")",
  "active_thermal": "$(json_escape "${LAST_THERMAL:-stock}")",
  "active_thermal_source": "$(json_escape "$LAST_THERMAL_SRC")",
  "bypass_active": $BYPASS_JSON,
  "unlock_120_active": $UNLOCK_JSON,
  "charging_limit_applied": "$(json_escape "$LAST_CHG_APPLIED")",
  "selinux": "$(json_escape "$SELINUX_NOW")",
  "verified_boot": "$(json_escape "$VBOOT_NOW")",
  "keybox_present": $KB_PRESENT
}
EOF
  chmod 0644 "$TMP_STATUS" 2>/dev/null || true
  mv "$TMP_STATUS" "$STATUS_FILE" 2>/dev/null || true
}


write_hooks_prop() {
  HIDE_DOT="$(json_bool hide_privacy_dot false)"
  FLAG_SEC="$(json_bool disable_flag_secure false)"
  SPOOF_EN="$(json_bool device_spoof_enabled false)"
  STRONG_EN="$(json_bool strong_integrity_enabled false)"
  FUSE_EN="$(json_bool fuse_hide_enabled false)"
  HMA_EN="$(json_bool hma_enabled false)"
  CORE_EN="$(json_bool corepatch_enabled true)"
  ISLAND_GLOW="$(json_bool hyperisland_glow false)"
  ISLAND_MEDIA="$(json_bool hyperisland_media false)"
  ISLAND_CHG="$(json_bool hyperisland_charging false)"
  MEDIA_PROG="$(json_bool media_progress_style false)"
  SPOOF_BRAND="$(json_str device_spoof_brand "")"
  SPOOF_MANU="$(json_str device_spoof_manufacturer "")"
  SPOOF_MODEL="$(json_str device_spoof_model "")"
  SPOOF_DEVICE="$(json_str device_spoof_device "")"
  SPOOF_FP="$(json_str device_spoof_fingerprint "")"

  TMP_HOOKS="$HOOKS_PROP.tmp"
  cat <<EOF > "$TMP_HOOKS"
corepatch_enabled=$CORE_EN
disable_flag_secure=$FLAG_SEC
hide_privacy_dot=$HIDE_DOT
device_spoof_enabled=$SPOOF_EN
device_spoof_brand=$SPOOF_BRAND
device_spoof_manufacturer=$SPOOF_MANU
device_spoof_model=$SPOOF_MODEL
device_spoof_device=$SPOOF_DEVICE
device_spoof_fingerprint=$SPOOF_FP
strong_integrity_enabled=$STRONG_EN
fuse_hide_enabled=$FUSE_EN
hma_enabled=$HMA_EN
hyperisland_glow=$ISLAND_GLOW
hyperisland_media=$ISLAND_MEDIA
hyperisland_charging=$ISLAND_CHG
media_progress_style=$MEDIA_PROG
EOF
  chmod 0644 "$TMP_HOOKS" 2>/dev/null || true
  chcon u:object_r:emc4_data_file:s0 "$TMP_HOOKS" 2>/dev/null || true
  mv "$TMP_HOOKS" "$HOOKS_PROP" 2>/dev/null || true

  setprop persist.sys.emc4.hide_privacy_dot "$HIDE_DOT" >/dev/null 2>&1 || true
  setprop persist.sys.emc4.flag_secure "$FLAG_SEC" >/dev/null 2>&1 || true
  setprop persist.sys.emc4.island_glow "$ISLAND_GLOW" >/dev/null 2>&1 || true
  setprop persist.sys.emc4.island_media "$ISLAND_MEDIA" >/dev/null 2>&1 || true
  setprop persist.sys.emc4.island_charging "$ISLAND_CHG" >/dev/null 2>&1 || true
}

log_msg "emc4modsd v2.2.0-settings started (PID $$, dir=$DATA_DIR)"

while true; do
  process_cmd_queue

  FG_PKG=""
  if [ -f "$CONFIG_FILE" ]; then
    THERMAL_PROF="$(json_str thermal_profile stock)"
    UNLOCK_120="$(json_bool unlock_120fps false)"
    DIM_OFF="$(json_bool disable_thermal_dimming false)"
    CHG_EN="$(json_bool charging_control_enabled false)"
    CHG_WATTS="$(json_int charging_watt_limit 90)"
    BYPASS_EN="$(json_bool bypass_charging_enabled false)"

    NEED_FG="0"
    if has_per_app_thermal; then
      NEED_FG="1"
    fi
    if [ "$BYPASS_EN" = "true" ]; then
      NEED_FG="1"
    fi

    if [ "$NEED_FG" = "1" ] && is_screen_awake; then
      FG_PKG="$(get_foreground_pkg)"
    fi

    EFFECTIVE_THERMAL="$THERMAL_PROF"
    THERMAL_SRC="global"
    if [ -n "$FG_PKG" ]; then
      APP_PROF="$(get_per_app_thermal "$FG_PKG")"
      if [ -n "$APP_PROF" ]; then
        EFFECTIVE_THERMAL="$APP_PROF"
        THERMAL_SRC="per_app"
      fi
    fi

    apply_thermal_profile "$EFFECTIVE_THERMAL" "$THERMAL_SRC"
    apply_unlock_120fps "$UNLOCK_120"
    apply_thermal_dimming "$DIM_OFF"

    if [ "$BYPASS_EN" = "true" ] && is_charger_online && [ -n "$FG_PKG" ]; then
      if pkg_in_bypass_targets "$FG_PKG"; then
        if [ "$BYPASS_ACTIVE" != "1" ]; then
          enable_bypass_charging
          log_msg "Bypass Charging ON for target game: $FG_PKG"
        fi
      else
        if [ "$BYPASS_ACTIVE" = "1" ]; then
          restore_normal_charging
          LAST_CHG_APPLIED=""
          log_msg "Bypass Charging OFF (left target game)"
        fi
      fi
    else
      if [ "$BYPASS_ACTIVE" = "1" ]; then
        restore_normal_charging
        LAST_CHG_APPLIED=""
        log_msg "Bypass Charging OFF (toggle off / unplugged / screen off)"
      fi
    fi

    apply_charging_limit "$CHG_EN" "$CHG_WATTS"
    write_hooks_prop
    chcon u:object_r:emc4_data_file:s0 "$CONFIG_FILE" "$STATUS_FILE" "$KEYBOX_FILE" "$HOOKS_PROP" 2>/dev/null || true
  fi

  write_status_json "$FG_PKG"
  sleep 2
done
