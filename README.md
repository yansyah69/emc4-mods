# Emc-4 Mods

**Native HyperOS tweak & customization suite** untuk **POCO F7 (`onyx`, SM8735, HyperOS 4 / Android 17, 90W HyperCharge Turbo)** — dibangun 100% dari nol tanpa fork, tanpa patch `framework.jar` atau `services.jar`, sehingga ODEX bawaan sistem tetap utuh dan bebas jitter.

## Fitur Tahap 1

- **5-Tab OLED UI (`Emc-4 Mods`)**: tema OLED hitam pekat (`#000000`), kartu gelap membulat, bottom bar pil mengambang (`Home`, `Integrity`, `Modules`, `HMA`, `Games`), dan injeksi menu langsung ke Settings bawaan (`priv-app`).
- **Home**: status live daemon `Emc4Core`, pemakaian RAM & penyimpanan internal real-time, serta spesifikasi lengkap perangkat & kernel.
- **Integrity**: status live `tricky_store`, `pif.prop`, versi KernelSU, SELinux, Verified Boot, dan properti fingerprint aktif.
- **Modules**:
  - **Monet Color Engine**: 8 warna preset (`Auto`, `Blue`, `Sakura`, `Emerald`, `Purple`, `Orange`, `Crimson`, `Cyan`) & 5 gaya (`Tonal`, `Vibrant`, `Expressive`, `Pastel`, `Mono`).
  - **Charging Control (90W HyperCharge Turbo)**: batas daya `10W–90W` dengan pembacaan Watt real-time dan preset cepat `10W / 18W / 33W / 45W / 67W / 90W`.
  - **Roadmap Tahap 2**: pratinjau modul SystemUI/HyperIsland & privasi.
- **HMA**: daftar modul terpasang di `/data/adb/modules` serta pengelola daftar **Hidden Storage Paths** untuk persiapan Tahap 2.
- **Games**:
  - **Thermal Profile**: `Stock`, `Balanced`, `Gaming`, `Extreme` + suhu live `°C`.
  - **Unlock 120 FPS**: memaksa refresh rate 120 Hz.
  - **Disable Thermal Dimming**: mencegah layar meredup saat suhu naik.
  - **Bypass Charging**: otomatis aktif hanya saat game target di foreground dan charger tercolok, langsung kembali normal saat keluar game atau layar mati (fail-open).
  - **FPS Monitor Overlay**: mode `OFF`, `Compact (FPS)`, dan `Detailed (+°C & mA)` dengan pil mengambang yang bisa digeser.

## Format Distribusi

Setiap build GitHub Actions menghasilkan 2 paket siap pakai:
1. **`Emc4Mods-v1.0.0-stage1.zip`** — Modul KernelSU / Magisk (langsung flash tanpa unpack ROM).
2. **`Emc4Mods-InsideROM-v1.0.0-stage1.zip`** — Struktur `system_ext/` identik yang siap ditanam langsung ke ROM (Inside ROM).
