# Emc-4 Mods — Phase A (v2.0.0-phaseA)

This repository also ships **EMC4 Backup** (`:backup`), a root ARM64 full-data backup/restore app with a MIUIX HyperOS UI. See the section below.

Rootless-ready native HyperOS 4 control suite for **POCO F7 (`onyx` / SM8735)** with 90W HyperCharge Turbo support.

## What's New in Phase A (`v2.0.0-phaseA`)

1. **Original Compact Carbon-Cyan-Amber UI**:
   - Distinct dark-carbon canvas (`#07090D`), crisp bordered cards (`#10151E` / `#1D2636`), Electric Cyan (`#06B6D4`) & Warm Amber (`#F59E0B`) accents, compact top bar with live mode + temp badges, and sleek docked bottom navigation bar.
   - Zero text-list collisions: every row enforces weighted text columns, `maxLines`, and `TextOverflow.Ellipsis`.
2. **100% Rootless Inside-ROM Architecture (DNA Ready)**:
   - `init.emc4mods.rc` launches `/system_ext/xbin/emc4modsd` as `root` on boot and exposes `/data/system/emc4_mods/` (`status.json`, `config.json`, `cmd.queue`) to `Emc4Mods` priv-app without `su`.
   - Automatic fallback to KernelSU/Magisk module mode (`/data/adb/emc4_mods/`) for rapid testing before ROM repack.
3. **Working Per-App Thermal Game Profile**:
   - Configure `Stock` / `Balanced` / `Gaming` / `Extreme` per installed app via searchable modal; `emc4modsd` automatically applies the app's thermal profile when foregrounded and restores the global profile on exit.
4. **90W HyperCharge Control, Bypass Charging, Unlock 120 FPS, Disable Thermal Dimming, Monet Color Engine (Rootless IPC), & FPS Monitor Overlay**.
5. **Phase B & C Ready**:
   - Keybox slot (`keybox.xml`), FuseHide storage paths/targets, and HMA target apps persisted cleanly in `config.json` for the upcoming native hook engine (`libemc4native.so`).

## EMC4 Backup (`:backup`, v1.0.2)

Aplikasi root ARM64 untuk cadangan dan pemulihan data aplikasi secara penuh, dengan UI MIUIX bergaya HyperOS.

- Backup/restore cepat: mode **Kilat** (tar tanpa kompresi) dan **Turbo** (zstd/lz4/gzip).
- Menyimpan data CE/DE, APK, Android/data, OBB, dan media agar sesi login aplikasi tetap ada setelah restore di perangkat yang sama.
- Notifikasi progres menampilkan aplikasi yang sedang diproses, lengkap dengan logo.
- Tab Log mencatat setiap backup, restore, dan error.
- Dialog konfirmasi restore memakai NavigationEventDispatcher Activity, jadi tidak force close saat dibuka.
- Aplikasi dihentikan dulu, lalu UID, izin runtime, dan konteks SELinux dikembalikan.
- Arsip lokal di `/data/media/0/EMC4Backup`. Tidak ada unggahan data.
- Setelah factory reset, aplikasi yang terikat Android Keystore tetap bisa meminta masuk ulang karena kunci perangkat ikut hilang.

Build: `gradle :backup:assembleRelease`
