services.jar
------------
- SystemServer.run/main memanggil Emc4Bootstrap.installSystemServer
- CorePatch: compareSignatures -> SIGNATURE_MATCH (0), verifySignatures -> true
- WindowManagerService.getDisableSecureWindows membaca persist.sys.emc4.flag_secure
  (toggle global; daftar per-app ada di config.json untuk hook native)
- ComputerEngine.shouldFilterApplication tidak di-rewrite agresif agar tidak bootloop;
  HMA diterapkan di proses aplikasi target lewat bootstrap + native policy

Setelah rebuild: hapus services.jar.prof dan services.jar.fsv_meta
