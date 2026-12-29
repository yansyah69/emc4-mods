Settings.apk — homepage HyperOS 4
---------------------------------
Homepage memakai MiuiSettings -> SettingsFragment -> res/xml/settings_headers.xml
BUKAN top_level_settings / IA_SETTINGS.

Patch:
- Tambah id emc4_mods_entry (header tanpa android:id atau id=-1 dibuang)
- Header title "Emc-4 Mods"
- Intent eksplisit id.yans.emc4mods / id.yans.emc4mods.MainActivity
- GROUP5 di HeaderUtils bersifat opsional; groupId 0 tetap tampil

resources.arsc Settings harus tetap uncompressed + 4-byte aligned saat repack.
