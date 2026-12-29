# Emc-4 Mods — Settings-embedded UI (v2.2.0-settings)

Rootless native HyperOS 4 control suite for **POCO F7 (`onyx` / SM8735)**.

## What's New (`v2.2.0-settings`)

1. **No separate application.** DNA install does not ship `Emc4Mods.apk`, a launcher icon, or priv-app `id.yans.emc4mods`.
2. **UI lives in Settings.apk.** HyperOS homepage header `Emc-4 Mods` opens `com.android.settings.emc4.Emc4ModsDashboardFragment` and nested preference pages.
3. **Config IPC unchanged:** Settings (`android.uid.system` / `system_app`) writes `/data/system/emc4_mods/config.json`; `emc4modsd` and `libemc4native.so` read it.
4. Daemon stays at `/system_ext/bin/emc4modsd` (native ELF + `.sh`). CorePatch, framework/services bootstrap, SystemUI gates, and enforcing SELinux remain.
5. The Kotlin/Compose tree is a prototype only and is not part of the Inside-ROM zip.

## Install

Inside-ROM DNA steps (Indonesian/English): [`rom/DNA_INSTALL_GUIDE.txt`](rom/DNA_INSTALL_GUIDE.txt).

Strong Integrity is **not** claimed without a real `keybox.xml`. MediaProvider FUSE filtering is a follow-up.

## Build

```bash
./scripts/build_native.sh
./scripts/build_settings_smali.sh
./scripts/package_module.sh v2.2.0-settings
```
