Emc-4 Mods Phase B/C — DNA patch kit
=====================================

Urutan wajib / Required order:
1. Patch framework.jar  (bootstrap Lemc4/Emc4Bootstrap + CorePatch verifier)
2. Patch services.jar   (CorePatch compareSignatures/verifySignatures, FLAG_SECURE, SystemServer)
3. Patch Settings.apk   (header Emc-4 Mods + fragment UI tertanam, tanpa APK terpisah)
4. Patch MiuiSystemUI.apk (Privacy Dot + HyperIsland)
5. Jalankan cleanup_odex.sh

CorePatch wajib karena Settings.apk dan MiuiSystemUI.apk sudah gagal verifikasi
tanda tangan v3 sebelum diedit. Setelah CorePatch, APK sistem yang di-resign
atau diubah tetap bisa dipasang.

Jangan klaim Strong Integrity tanpa keybox.xml yang valid.
MediaProvider/FUSE daemon belum di-patch; FuseHide Fase B bersifat best-effort
di sisi aplikasi (path listing). Patch MediaProvider adalah follow-up.

Perintah:
  bash rom/patches/apply_dna_patches.sh /path/to/dna_unpack
