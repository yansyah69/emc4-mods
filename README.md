# Emc-4 Mods — Settings-embedded UI + NishTools Integrity (v2.3.0-nish-integrity)

Rootless native HyperOS 4 control suite for **POCO F7 (`onyx` / SM8735)**.

## What's New (`v2.3.0-nish-integrity`)

1. **Integrated NishTools rootless integrity path** (attribution: [NishTools](https://github.com/nischay12089/NishTools) by `nischay12089`):
   - `framework.jar`: `PropImitationHooks` (`Instrumentation.newApplication`, `ApplicationPackageManager.hasSystemFeature`) + `KeyboxImitationHooks` (`KeyStore2`, `KeyStoreSecurityLevel`, `AndroidKeyStoreSpi`) + uncompressed `fw_classes.dex`.
   - `services.jar`: `ActivityManagerService.onTransact` (`0x50494601`) -> `PifSystemService.handleTransact` + uncompressed `srv_classes.dex`.
   - `/system`: `resetprop`, `pif_init_props.sh`, `pif_init_props.rc`, `libpif_propvirt.so`, and confined SELinux domain `pif_resetprop` + `pif_data_file`.
   - Boot property masking: `verifiedbootstate=green`, `vbmeta.device_state=locked`, `warranty_bit=0`, `remote_provisioning.enable_rkpd=true`, `persist.device_config.remote_key_provisioning_native.enable_rkpd=true`.
2. **Settings-embedded Integrity UI — NO separate APK.**
   - Neither `Emc4Mods.apk` nor `PifManager.apk` is shipped.
   - **Settings -> Emc-4 Mods -> Integrity & Spoof** imports `keybox.xml` into `/data/system/pif/keybox.xml` (mode `0600`) and manages `/data/system/pif/pif.prop`.
   - Emc-4 Mods daemon config remains at `/data/system/emc4_mods/config.json`.
3. **Honest Strong Integrity note:**
   - `MEETS_STRONG_INTEGRITY` **still requires a real, valid, unrevoked `keybox.xml`**.
   - `KeyboxGenerator` inside `srv_classes.dex` is software/imitation-only and cannot generate genuine Google RKP keys.

## Install

Inside-ROM DNA steps (Indonesian/English): [`rom/DNA_INSTALL_GUIDE.txt`](rom/DNA_INSTALL_GUIDE.txt).

## Build

```bash
./scripts/build_native.sh
./scripts/build_settings_smali.sh
./scripts/package_module.sh v2.3.0-nish-integrity
```
