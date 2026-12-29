#!/system/bin/sh
# EMC4 Backup — high-speed ARM64 root backup/restore engine.
# Usage:
#   emc4backup.sh probe
#   emc4backup.sh backup  <pkg> <dest_dir> <mode> <flags>
#   emc4backup.sh restore <pkg> <src_dir> <flags>
#   emc4backup.sh delete  <archive_dir>
#
# flags is a comma-separated list: apk,cache,obb,ext,media
# mode is: turbo | kilat
#
# Test hook: EMC4_FS_ROOT=/tmp/fake makes the engine operate on a fake tree
# and skips Android-only commands.

set -eu

ENGINE_VERSION="1.0.5"
SELF_PKG="id.yans.emc4backup"
FS_ROOT="${EMC4_FS_ROOT:-}"
PATH="/system/bin:/system/xbin:/vendor/bin:/product/bin:${PATH:-}"
export PATH

if [ -n "$FS_ROOT" ]; then
  DATA_CE="$FS_ROOT/data/user/0"
  DATA_DE="$FS_ROOT/data/user_de/0"
  MEDIA_ROOT="$FS_ROOT/data/media/0"
  APP_ROOT="$FS_ROOT/data/app"
else
  DATA_CE="/data/user/0"
  DATA_DE="/data/user_de/0"
  MEDIA_ROOT="/data/media/0"
  APP_ROOT="/data/app"
fi

log() { printf '%s\n' "$*"; }
progress() { printf 'PROGRESS %s %s %s %s\n' "$1" "$2" "$3" "$4"; }
fail() { printf 'FAIL %s %s\n' "$1" "$2"; exit 1; }

is_safe_pkg() {
  local _pkg
  _pkg="$1"
  [ -n "$_pkg" ] || return 1
  [ "$_pkg" != "$SELF_PKG" ] || return 1
  case "$_pkg" in
    *[!A-Za-z0-9._]* ) return 1 ;;
  esac
  case "$_pkg" in
    .*|*..*|*. ) return 1 ;;
  esac
  return 0
}

is_safe_path() {
  local _path
  _path="$1"
  [ -n "$_path" ] || return 1
  case "$_path" in
    /*) ;;
    *) return 1 ;;
  esac
  case "$_path" in
    *..*|*" "*|*"'"*|*'"'*|*';'*|*'|'*|*'&'*|*'$'*|*'`'*) return 1 ;;
  esac
  return 0
}

has_flag() {
  local _flags _needle
  _flags="$1"
  _needle="$2"
  case ",$_flags," in
    *,"$_needle",*) return 0 ;;
  esac
  return 1
}

cmd_exists() {
  command -v "$1" >/dev/null 2>&1
}

android_mode() {
  [ -z "$FS_ROOT" ]
}

force_stop() {
  local _pkg
  _pkg="$1"
  if android_mode; then
    am force-stop "$_pkg" >/dev/null 2>&1 || true
    # Give the process a brief moment to flush SharedPreferences / SQLite WAL.
    sleep 0.15 2>/dev/null || sleep 1
  fi
}

is_numeric_uid() {
  case "$1" in
    ''|*[!0-9]*) return 1 ;;
  esac
  return 0
}

uid_from_packages_list() {
  local _pkg _list
  _pkg="$1"
  for _list in /data/system/packages.list /data/system/packages.list.bak; do
    [ -r "$_list" ] || continue
    awk -v pkg="$_pkg" '$1 == pkg && $2 ~ /^[0-9]+$/ { print $2; exit }' "$_list" 2>/dev/null
    return 0
  done
}

uid_from_pm() {
  local _pkg
  _pkg="$1"
  pm list packages -U 2>/dev/null | awk -v pkg="$_pkg" '
    $1 == "package:" pkg {
      for (i = 2; i <= NF; i++) {
        if ($i ~ /^uid:[0-9]+/) {
          sub(/^uid:/, "", $i)
          split($i, parts, ",")
          print parts[1]
          exit
        }
      }
    }
  '
}

uid_from_dumpsys() {
  local _pkg _dump _uid
  _pkg="$1"
  _dump="$(dumpsys package "$_pkg" 2>/dev/null || true)"
  _uid="$(printf '%s\n' "$_dump" | sed -n 's/.*userId=\([0-9][0-9]*\).*/\1/p' | head -n 1)"
  if ! is_numeric_uid "$_uid"; then
    _uid="$(printf '%s\n' "$_dump" | sed -n 's/.*appId=\([0-9][0-9]*\).*/\1/p' | head -n 1)"
  fi
  if ! is_numeric_uid "$_uid"; then
    _uid="$(printf '%s\n' "$_dump" | sed -n 's/.*uid=\([0-9][0-9]*\).*/\1/p' | head -n 1)"
  fi
  printf '%s' "$_uid"
}

uid_from_dir() {
  local _path _uid
  _path="$1"
  [ -d "$_path" ] || return 0
  _uid="$(stat -c '%u' "$_path" 2>/dev/null || true)"
  if ! is_numeric_uid "$_uid"; then
    _uid="$(ls -ldn "$_path" 2>/dev/null | awk '{print $3; exit}')"
  fi
  printf '%s' "$_uid"
}

pkg_uid() {
  local _pkg _uid
  _pkg="$1"
  _uid=""
  if android_mode; then
    _uid="$(uid_from_packages_list "$_pkg")"
    if ! is_numeric_uid "$_uid"; then
      _uid="$(uid_from_pm "$_pkg")"
    fi
    if ! is_numeric_uid "$_uid"; then
      _uid="$(uid_from_dumpsys "$_pkg")"
    fi
  fi
  if ! is_numeric_uid "$_uid"; then
    _uid="$(uid_from_dir "$DATA_CE/$_pkg")"
  fi
  if ! is_numeric_uid "$_uid"; then
    _uid="$(uid_from_dir "$DATA_DE/$_pkg")"
  fi
  if is_numeric_uid "$_uid"; then
    printf '%s' "$_uid"
  fi
}

dir_kb() {
  local _path
  _path="$1"
  if [ -d "$_path" ]; then
    du -sk "$_path" 2>/dev/null | awk '{print $1}'
  else
    printf '0'
  fi
}

free_kb() {
  local _path
  _path="$1"
  df -k "$_path" 2>/dev/null | awk 'NR==2 {print $4}'
}

detect_compressor() {
  local _mode
  _mode="$1"
  if [ "$_mode" = "kilat" ]; then
    printf 'none'
    return
  fi
  if cmd_exists zstd; then
    printf 'zstd'
  elif cmd_exists lz4; then
    printf 'lz4'
  elif cmd_exists gzip; then
    printf 'gzip'
  else
    printf 'none'
  fi
}

archive_ext() {
  case "$1" in
    zstd) printf 'tar.zst' ;;
    lz4) printf 'tar.lz4' ;;
    gzip) printf 'tar.gz' ;;
    *) printf 'tar' ;;
  esac
}

tar_create() {
  local _src_parent _name _dest_file _compressor _exclude_cache _tmp
  _src_parent="$1"
  _name="$2"
  _dest_file="$3"
  _compressor="$4"
  _exclude_cache="$5"

  if [ ! -e "$_src_parent/$_name" ]; then
    return 2
  fi

  _tmp="$_dest_file.partial"
  rm -f "$_tmp"

  _tar_out() {
    if [ "$_exclude_cache" = "1" ]; then
      tar -C "$_src_parent" --numeric-owner -cf - --exclude="$_name/cache" --exclude="$_name/code_cache" "$_name"
    else
      tar -C "$_src_parent" --numeric-owner -cf - "$_name"
    fi
  }

  case "$_compressor" in
    zstd) _tar_out | zstd -1 -T0 -q -o "$_tmp" ;;
    lz4) _tar_out | lz4 -1 -q - "$_tmp" ;;
    gzip) _tar_out | gzip -1 > "$_tmp" ;;
    *) _tar_out > "$_tmp" ;;
  esac

  mv -f "$_tmp" "$_dest_file"
}

tar_extract() {
  local _archive _dest_parent _compressor
  _archive="$1"
  _dest_parent="$2"
  _compressor="$3"

  [ -f "$_archive" ] || return 2
  mkdir -p "$_dest_parent"

  case "$_compressor" in
    zstd) zstd -d -q -c "$_archive" | tar -C "$_dest_parent" --numeric-owner -xf - ;;
    lz4) lz4 -d -q -c "$_archive" | tar -C "$_dest_parent" --numeric-owner -xf - ;;
    gzip) gzip -dc "$_archive" | tar -C "$_dest_parent" --numeric-owner -xf - ;;
    *) tar -C "$_dest_parent" --numeric-owner -xf "$_archive" ;;
  esac
}

detect_archive_compressor() {
  local _dir
  _dir="$1"
  if [ -f "$_dir/data_ce.tar.zst" ] || [ -f "$_dir/data_de.tar.zst" ]; then
    printf 'zstd'
  elif [ -f "$_dir/data_ce.tar.lz4" ] || [ -f "$_dir/data_de.tar.lz4" ]; then
    printf 'lz4'
  elif [ -f "$_dir/data_ce.tar.gz" ] || [ -f "$_dir/data_de.tar.gz" ]; then
    printf 'gzip'
  else
    printf 'none'
  fi
}

fix_ce_owner() {
  local _pkg _uid _target
  _pkg="$1"
  _uid="$2"
  _target="$DATA_CE/$_pkg"
  [ -d "$_target" ] || return 0
  chown -R "$_uid:$_uid" "$_target" 2>/dev/null || true
  chmod 771 "$_target" 2>/dev/null || true
  if android_mode; then
    restorecon -R -F "$_target" >/dev/null 2>&1 || true
  fi
}

fix_de_owner() {
  local _pkg _uid _target
  _pkg="$1"
  _uid="$2"
  _target="$DATA_DE/$_pkg"
  [ -d "$_target" ] || return 0
  chown -R "$_uid:$_uid" "$_target" 2>/dev/null || true
  chmod 771 "$_target" 2>/dev/null || true
  if android_mode; then
    restorecon -R -F "$_target" >/dev/null 2>&1 || true
  fi
}

fix_media_owner() {
  local _pkg _uid _kind _target
  _pkg="$1"
  _uid="$2"
  _kind="$3"
  _target="$MEDIA_ROOT/Android/$_kind/$_pkg"
  [ -d "$_target" ] || return 0
  chown -R "$_uid:$_uid" "$_target" 2>/dev/null || chown -R media_rw:media_rw "$_target" 2>/dev/null || true
  if android_mode; then
    restorecon -R -F "$_target" >/dev/null 2>&1 || true
  fi
}

package_installed() {
  local _pkg
  _pkg="$1"
  if pm path "$_pkg" >/dev/null 2>&1; then
    return 0
  fi
  pm list packages "$_pkg" 2>/dev/null | grep -qx "package:${_pkg}"
}

apk_count() {
  local _dir _apk _count
  _dir="$1"
  _count=0
  for _apk in "$_dir"/*.apk; do
    [ -f "$_apk" ] || continue
    _count=$((_count + 1))
  done
  printf '%s' "$_count"
}

copy_apks() {
  local _pkg _dest _apk _base _paths
  _pkg="$1"
  _dest="$2"
  mkdir -p "$_dest/apk"
  if android_mode; then
    _paths="$_dest/apk/.paths"
    pm path "$_pkg" 2>/dev/null | sed 's/^package://' > "$_paths" || true
    while IFS= read -r _apk; do
      [ -n "$_apk" ] || continue
      [ -f "$_apk" ] || continue
      _base="$(basename "$_apk")"
      cp -f "$_apk" "$_dest/apk/$_base" || return 1
    done < "$_paths"
    rm -f "$_paths"
  else
    if [ -d "$APP_ROOT/$_pkg" ]; then
      cp -f "$APP_ROOT/$_pkg/"*.apk "$_dest/apk/" 2>/dev/null || true
    fi
  fi
  [ "$(apk_count "$_dest/apk")" -gt 0 ]
}

install_output_ok() {
  local _out
  _out="$1"
  case "$_out" in
    *"Unknown command"*|*"Failure"*|*"INSTALL_FAILED"*|*"Error:"*|*"Exception"*)
      return 1
      ;;
  esac
  return 0
}

run_install_cmd() {
  local _out
  if _out="$("$@" 2>&1)" && install_output_ok "$_out"; then
    printf '%s' "$_out"
    return 0
  fi
  printf '%s' "$_out"
  return 1
}

parse_session_id() {
  printf '%s\n' "$1" | sed -n 's/.*\[\([0-9][0-9]*\)\].*/\1/p' | head -n 1
}

apk_split_name() {
  local _base
  _base="$(basename "$1")"
  printf '%s' "${_base%.apk}"
}

abandon_session() {
  local _session
  _session="$1"
  [ -n "$_session" ] || return 0
  cmd package install-abandon "$_session" >/dev/null 2>&1 || \
    pm install-abandon "$_session" >/dev/null 2>&1 || true
}

install_via_session() {
  local _stage _apk _base _size _session _out _create
  _stage="$1"
  _session=""
  _create=""

  if _create="$(run_install_cmd cmd package install-create -r -d -g --user 0)"; then
    :
  elif _create="$(run_install_cmd cmd package install-create -r -d -g)"; then
    :
  elif _create="$(run_install_cmd pm install-create -r -d -g --user 0)"; then
    :
  elif _create="$(run_install_cmd pm install-create -r -d -g)"; then
    :
  elif _create="$(run_install_cmd cmd package install-create -r -g)"; then
    :
  elif _create="$(run_install_cmd pm install-create -r -g)"; then
    :
  else
    printf '%s\n' "$_create" >&2
    return 1
  fi

  _session="$(parse_session_id "$_create")"
  if [ -z "$_session" ]; then
    printf 'Sesi install tidak dibuat: %s\n' "$_create" >&2
    return 1
  fi

  for _apk in "$_stage"/*.apk; do
    [ -f "$_apk" ] || continue
    _base="$(apk_split_name "$_apk")"
    _size="$(wc -c < "$_apk" | tr -d ' \n')"
    if _out="$(run_install_cmd cmd package install-write -S "$_size" "$_session" "$_base" "$_apk")"; then
      continue
    fi
    if _out="$(run_install_cmd pm install-write -S "$_size" "$_session" "$_base" "$_apk")"; then
      continue
    fi
    printf '%s\n' "$_out" >&2
    abandon_session "$_session"
    return 1
  done

  if _out="$(run_install_cmd cmd package install-commit "$_session")"; then
    return 0
  fi
  if _out="$(run_install_cmd pm install-commit "$_session")"; then
    return 0
  fi
  printf '%s\n' "$_out" >&2
  abandon_session "$_session"
  return 1
}

install_staged_apks() {
  local _count _ordered _out
  _count="$1"
  _ordered="$2"

  if [ "$_count" -eq 1 ]; then
    if _out="$(run_install_cmd pm install -r -d -g --user 0 $_ordered)"; then
      return 0
    fi
    if _out="$(run_install_cmd cmd package install -r -d -g --user 0 $_ordered)"; then
      return 0
    fi
    if _out="$(run_install_cmd pm install -r -d -g $_ordered)"; then
      return 0
    fi
  else
    # Beberapa ROM, termasuk HyperOS tertentu, menolak `pm install-multiple`.
    if _out="$(run_install_cmd cmd package install-multiple -r -d -g --user 0 $_ordered)"; then
      return 0
    fi
    if _out="$(run_install_cmd cmd package install-multiple -r -d -g $_ordered)"; then
      return 0
    fi
    if _out="$(run_install_cmd pm install-multiple -r -d -g --user 0 $_ordered)"; then
      return 0
    fi
  fi

  install_via_session "$3"
}

install_apks() {
  local _pkg _src _apk_dir _stage _apk _base _count _ordered
  _pkg="$1"
  _src="$2"
  _apk_dir="$_src/apk"

  if ! android_mode; then
    mkdir -p "$APP_ROOT/$_pkg" "$DATA_CE/$_pkg"
    if [ -d "$_apk_dir" ]; then
      cp -f "$_apk_dir/"*.apk "$APP_ROOT/$_pkg/" 2>/dev/null || true
    fi
    return 0
  fi

  if package_installed "$_pkg"; then
    return 0
  fi

  _count="$(apk_count "$_apk_dir")"
  if [ "$_count" -le 0 ]; then
    printf 'APK cadangan tidak ada untuk %s\n' "$_pkg" >&2
    return 1
  fi

  # Package manager sering menolak APK yang dibaca langsung dari /data/media.
  _stage="/data/local/tmp/emc4backup_apk_${_pkg}"
  rm -rf "$_stage"
  mkdir -p "$_stage"
  _ordered=""
  if [ -f "$_apk_dir/base.apk" ]; then
    cp -f "$_apk_dir/base.apk" "$_stage/base.apk"
    _ordered="$_stage/base.apk"
  fi
  for _apk in "$_apk_dir"/*.apk; do
    [ -f "$_apk" ] || continue
    _base="$(basename "$_apk")"
    [ "$_base" = "base.apk" ] && continue
    cp -f "$_apk" "$_stage/$_base"
    _ordered="$_ordered $_stage/$_base"
  done
  chmod 0644 "$_stage/"*.apk 2>/dev/null || true

  if ! install_staged_apks "$_count" "$_ordered" "$_stage"; then
    rm -rf "$_stage"
    return 1
  fi
  rm -rf "$_stage"
  package_installed "$_pkg"
}

save_permissions() {
  local _pkg _dest
  _pkg="$1"
  _dest="$2"
  if android_mode; then
    dumpsys package "$_pkg" 2>/dev/null | awk '
      /runtime permissions:/ {inrt=1; next}
      inrt && /^[[:space:]]+[A-Za-z0-9._]+: granted=true/ {
        split($1, a, ":"); print a[1]
      }
      inrt && /^[^[:space:]]/ {inrt=0}
    ' > "$_dest/permissions.txt" || true
  else
    printf '' > "$_dest/permissions.txt"
  fi
}

restore_permissions() {
  local _pkg _src _perm
  _pkg="$1"
  _src="$2"
  [ -f "$_src/permissions.txt" ] || return 0
  android_mode || return 0
  while IFS= read -r _perm; do
    [ -n "$_perm" ] || continue
    pm grant "$_pkg" "$_perm" >/dev/null 2>&1 || true
  done < "$_src/permissions.txt"
}

write_meta() {
  local _pkg _dest _uid _compressor _flags _bytes _now
  _pkg="$1"
  _dest="$2"
  _uid="$3"
  _compressor="$4"
  _flags="$5"
  _bytes="$6"
  _now="$(date +%s)"
  cat > "$_dest/meta.json" <<EOF
{
  "engine": "$ENGINE_VERSION",
  "package": "$_pkg",
  "uid": "$_uid",
  "compressor": "$_compressor",
  "flags": "$_flags",
  "bytes": $_bytes,
  "created_at": $_now,
  "abi": "arm64-v8a"
}
EOF
}

probe() {
  local _abi _uid _tar_ok _compressor
  _abi="unknown"
  if cmd_exists uname; then
    _abi="$(uname -m 2>/dev/null || printf unknown)"
  fi
  _uid="$(id -u 2>/dev/null || printf '?')"
  _tar_ok="0"
  cmd_exists tar && _tar_ok="1"
  _compressor="$(detect_compressor turbo)"
  printf 'PROBE uid=%s abi=%s tar=%s compressor=%s engine=%s\n' \
    "$_uid" "$_abi" "$_tar_ok" "$_compressor" "$ENGINE_VERSION"
}

do_backup() {
  local _pkg _dest_root _mode _flags _compressor _ext _dest _partial _uid
  local _need_kb _avail_kb _exclude_cache _bytes
  _pkg="$1"
  _dest_root="$2"
  _mode="$3"
  _flags="$4"

  is_safe_pkg "$_pkg" || fail "$_pkg" "invalid_package"
  is_safe_path "$_dest_root" || fail "$_pkg" "invalid_path"

  _compressor="$(detect_compressor "$_mode")"
  _ext="$(archive_ext "$_compressor")"
  _dest="$_dest_root/$_pkg"
  _partial="$_dest_root/.partial_$_pkg"

  progress 0 100 "$_pkg" "prepare"
  rm -rf "$_partial"
  mkdir -p "$_partial"

  force_stop "$_pkg"
  _uid="$(pkg_uid "$_pkg")"
  [ -n "$_uid" ] || _uid="0"

  _need_kb=0
  _need_kb=$((_need_kb + $(dir_kb "$DATA_CE/$_pkg")))
  _need_kb=$((_need_kb + $(dir_kb "$DATA_DE/$_pkg")))
  if has_flag "$_flags" ext; then
    _need_kb=$((_need_kb + $(dir_kb "$MEDIA_ROOT/Android/data/$_pkg")))
  fi
  if has_flag "$_flags" obb; then
    _need_kb=$((_need_kb + $(dir_kb "$MEDIA_ROOT/Android/obb/$_pkg")))
  fi
  mkdir -p "$_dest_root"
  _avail_kb="$(free_kb "$_dest_root")"
  if [ -n "$_avail_kb" ] && [ "$_avail_kb" -lt $((_need_kb + 32768)) ]; then
    rm -rf "$_partial"
    fail "$_pkg" "no_space"
  fi

  progress 10 100 "$_pkg" "apk"
  if has_flag "$_flags" apk; then
    copy_apks "$_pkg" "$_partial" || fail "$_pkg" "apk_copy_failed"
  fi

  _exclude_cache=1
  has_flag "$_flags" cache && _exclude_cache=0

  progress 25 100 "$_pkg" "data_ce"
  tar_create "$DATA_CE" "$_pkg" "$_partial/data_ce.$_ext" "$_compressor" "$_exclude_cache" || true

  progress 50 100 "$_pkg" "data_de"
  tar_create "$DATA_DE" "$_pkg" "$_partial/data_de.$_ext" "$_compressor" "$_exclude_cache" || true

  if has_flag "$_flags" ext; then
    progress 65 100 "$_pkg" "external"
    tar_create "$MEDIA_ROOT/Android/data" "$_pkg" "$_partial/data_ext.$_ext" "$_compressor" 0 || true
  fi
  if has_flag "$_flags" obb; then
    progress 75 100 "$_pkg" "obb"
    tar_create "$MEDIA_ROOT/Android/obb" "$_pkg" "$_partial/obb.$_ext" "$_compressor" 0 || true
  fi
  if has_flag "$_flags" media; then
    progress 82 100 "$_pkg" "media"
    tar_create "$MEDIA_ROOT/Android/media" "$_pkg" "$_partial/media.$_ext" "$_compressor" 0 || true
  fi

  progress 90 100 "$_pkg" "meta"
  save_permissions "$_pkg" "$_partial"
  _bytes="$(du -sk "$_partial" 2>/dev/null | awk '{print $1 * 1024}')"
  [ -n "$_bytes" ] || _bytes=0
  write_meta "$_pkg" "$_partial" "$_uid" "$_compressor" "$_flags" "$_bytes"

  rm -rf "$_dest"
  mv "$_partial" "$_dest"
  progress 100 100 "$_pkg" "done"
  printf 'OK %s %s\n' "$_pkg" "$_bytes"
}

swap_restore_dir() {
  local _parent _pkg _live _bak
  _parent="$1"
  _pkg="$2"
  _live="$_parent/$_pkg"
  _bak="$_parent/.emc4bak_$_pkg"
  rm -rf "$_bak"
  if [ -d "$_live" ]; then
    mv "$_live" "$_bak"
  fi
}

rollback_dir() {
  local _parent _pkg _live _bak
  _parent="$1"
  _pkg="$2"
  _live="$_parent/$_pkg"
  _bak="$_parent/.emc4bak_$_pkg"
  rm -rf "$_live"
  if [ -d "$_bak" ]; then
    mv "$_bak" "$_live"
  fi
}

commit_dir() {
  local _parent _pkg
  _parent="$1"
  _pkg="$2"
  rm -rf "$_parent/.emc4bak_$_pkg"
}

do_restore() {
  local _pkg _src_root _flags _src _compressor _ext _i _uid
  _pkg="$1"
  _src_root="$2"
  _flags="$3"

  is_safe_pkg "$_pkg" || fail "$_pkg" "invalid_package"
  is_safe_path "$_src_root" || fail "$_pkg" "invalid_path"

  _src="$_src_root/$_pkg"
  [ -d "$_src" ] || fail "$_pkg" "missing_archive"
  [ -f "$_src/meta.json" ] || fail "$_pkg" "missing_meta"

  _compressor="$(detect_archive_compressor "$_src")"
  _ext="$(archive_ext "$_compressor")"

  progress 0 100 "$_pkg" "install"
  if ! install_apks "$_pkg" "$_src"; then
    fail "$_pkg" "install_failed"
  fi

  if android_mode; then
    _i=0
    while [ "$_i" -lt 20 ]; do
      [ -d "$DATA_CE/$_pkg" ] && break
      sleep 0.15 2>/dev/null || sleep 1
      _i=$((_i + 1))
    done
  else
    mkdir -p "$DATA_CE/$_pkg" "$DATA_DE/$_pkg"
  fi

  _uid="$(pkg_uid "$_pkg")"
  if ! is_numeric_uid "$_uid"; then
    fail "$_pkg" "uid_missing pm=$(pm path "$_pkg" >/dev/null 2>&1 && printf yes || printf no)"
  fi

  force_stop "$_pkg"

  progress 20 100 "$_pkg" "data_ce"
  if [ -f "$_src/data_ce.$_ext" ]; then
    swap_restore_dir "$DATA_CE" "$_pkg"
    if tar_extract "$_src/data_ce.$_ext" "$DATA_CE" "$_compressor"; then
      fix_ce_owner "$_pkg" "$_uid"
      commit_dir "$DATA_CE" "$_pkg"
    else
      rollback_dir "$DATA_CE" "$_pkg"
      fail "$_pkg" "restore_ce_failed"
    fi
  fi

  progress 50 100 "$_pkg" "data_de"
  if [ -f "$_src/data_de.$_ext" ]; then
    swap_restore_dir "$DATA_DE" "$_pkg"
    if tar_extract "$_src/data_de.$_ext" "$DATA_DE" "$_compressor"; then
      fix_de_owner "$_pkg" "$_uid"
      commit_dir "$DATA_DE" "$_pkg"
    else
      rollback_dir "$DATA_DE" "$_pkg"
      fail "$_pkg" "restore_de_failed"
    fi
  fi

  if has_flag "$_flags" ext && [ -f "$_src/data_ext.$_ext" ]; then
    progress 70 100 "$_pkg" "external"
    mkdir -p "$MEDIA_ROOT/Android/data"
    swap_restore_dir "$MEDIA_ROOT/Android/data" "$_pkg"
    if tar_extract "$_src/data_ext.$_ext" "$MEDIA_ROOT/Android/data" "$_compressor"; then
      fix_media_owner "$_pkg" "$_uid" data
      commit_dir "$MEDIA_ROOT/Android/data" "$_pkg"
    else
      rollback_dir "$MEDIA_ROOT/Android/data" "$_pkg"
      fail "$_pkg" "restore_ext_failed"
    fi
  fi

  if has_flag "$_flags" obb && [ -f "$_src/obb.$_ext" ]; then
    progress 80 100 "$_pkg" "obb"
    mkdir -p "$MEDIA_ROOT/Android/obb"
    swap_restore_dir "$MEDIA_ROOT/Android/obb" "$_pkg"
    if tar_extract "$_src/obb.$_ext" "$MEDIA_ROOT/Android/obb" "$_compressor"; then
      fix_media_owner "$_pkg" "$_uid" obb
      commit_dir "$MEDIA_ROOT/Android/obb" "$_pkg"
    else
      rollback_dir "$MEDIA_ROOT/Android/obb" "$_pkg"
      fail "$_pkg" "restore_obb_failed"
    fi
  fi

  if has_flag "$_flags" media && [ -f "$_src/media.$_ext" ]; then
    progress 88 100 "$_pkg" "media"
    mkdir -p "$MEDIA_ROOT/Android/media"
    swap_restore_dir "$MEDIA_ROOT/Android/media" "$_pkg"
    if tar_extract "$_src/media.$_ext" "$MEDIA_ROOT/Android/media" "$_compressor"; then
      fix_media_owner "$_pkg" "$_uid" media
      commit_dir "$MEDIA_ROOT/Android/media" "$_pkg"
    else
      rollback_dir "$MEDIA_ROOT/Android/media" "$_pkg"
      fail "$_pkg" "restore_media_failed"
    fi
  fi

  progress 95 100 "$_pkg" "permissions"
  restore_permissions "$_pkg" "$_src"
  force_stop "$_pkg"
  progress 100 100 "$_pkg" "done"
  printf 'OK %s restored\n' "$_pkg"
}

do_delete() {
  local _target
  _target="$1"
  is_safe_path "$_target" || fail "delete" "invalid_path"
  case "$_target" in
    */EMC4Backup|*/EMC4Backup/*) ;;
    *)
      [ -f "$_target/manifest.json" ] || [ -f "$_target/meta.json" ] || fail "delete" "unsafe_path"
      ;;
  esac
  rm -rf "$_target"
  printf 'OK delete\n'
}

cmd="${1:-}"
case "$cmd" in
  probe) probe ;;
  backup)
    [ "$#" -eq 5 ] || fail "backup" "usage"
    do_backup "$2" "$3" "$4" "$5"
    ;;
  restore)
    [ "$#" -eq 4 ] || fail "restore" "usage"
    do_restore "$2" "$3" "$4"
    ;;
  delete)
    [ "$#" -eq 2 ] || fail "delete" "usage"
    do_delete "$2"
    ;;
  *)
    printf 'FAIL engine usage\n'
    exit 1
    ;;
esac
