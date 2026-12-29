framework.jar
-------------
- Tambah emc4/Emc4Bootstrap.smali
- Instrumentation.callApplicationOnCreate memanggil Emc4Bootstrap.install
  (jalur Xiaomi InstrumentationStub ada, tetapi implementasi stub tidak ada di
  framework.jar; bootstrap minimal ini lebih aman daripada rewrite setiap jar)
- SystemProperties.get dibungkus spoofProp (native __system_property_get juga
  di-hook oleh libemc4native.so karena native_get melewati hook Java murni)
- CorePatch: abaikan pesan digest v3 jika string itu ada

Setelah rebuild: hapus boot-framework.{art,oat,vdex} dan framework.jar.fsv_meta
