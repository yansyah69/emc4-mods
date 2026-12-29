MiuiSystemUI.apk
----------------
- MiuiPrivacyFlaresDotController.show(...) early-return + hide() jika
  hide_privacy_dot aktif
- DynamicIslandController / StatusBarIslandControllerImpl / media island
  membaca persist.sys.emc4.island_* yang ditulis emc4modsd dari config.json

Patch framework.jar dulu supaya Lemc4/Emc4Bootstrap tersedia di classpath.
