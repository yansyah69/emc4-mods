# Emc-4 Mods — Phase B/C (v2.1.0-phaseBC)

Rootless native HyperOS 4 control suite for **POCO F7 (`onyx` / SM8735)**.

## What's New in Phase B/C (`v2.1.0-phaseBC`)

1. **Daemon path + native entry**: `/system_ext/bin/emc4modsd` is an ARM64 ELF so init `seclabel u:r:emc4modsd:s0` works. The control loop stays in `emc4modsd.sh`.
2. **SELinux**: `coredomain`, `emc4_data_file` writes, sysfs rules, init transitions. Permissive domain removed. Append lines for `system_ext_file_contexts` (`/system_ext/...`) and `system_ext_fs_config` (`system_ext/...`).
3. **CorePatch** in `services.jar` / `framework.jar` so re-signed Settings and MiuiSystemUI can install. The supplied APKs already fail v3 digest checks.
4. **Settings homepage**: `res/xml/settings_headers.xml` header `Emc-4 Mods` with a real id, launching `id.yans.emc4mods.MainActivity`.
5. **Native hook engine**: `libemc4native.so` + `emc4.Emc4Bootstrap` loaded from `Instrumentation.callApplicationOnCreate` / `SystemServer`. Features: HMA, device spoof (Java + `__system_property_get`), FLAG_SECURE, FuseHide best-effort, keybox slot, Privacy Dot, HyperIsland toggles.
6. **Compact Carbon-Cyan-Amber UI** kept; Phase B/C toggles live in the existing tabs.

## Install

Inside-ROM DNA steps (Indonesian/English): [`rom/DNA_INSTALL_GUIDE.txt`](rom/DNA_INSTALL_GUIDE.txt).

Strong Integrity is **not** claimed without a real `keybox.xml`. MediaProvider FUSE filtering is a follow-up.

## Build

```bash
./scripts/build_native.sh
gradle :app:assembleRelease
./scripts/package_module.sh app/build/outputs/apk/release/app-release.apk v2.1.0-phaseBC
```
