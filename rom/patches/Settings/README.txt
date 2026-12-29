Settings.apk — UI Emc-4 Mods tertanam
--------------------------------------
Tidak ada aplikasi terpisah. Tidak ada ikon launcher. Tidak ada priv-app
id.yans.emc4mods.

Homepage HyperOS:
  MiuiSettings → SettingsFragment → res/xml/settings_headers.xml

Header:
  android:id="@id/emc4_mods_entry"   (bukan -1)
  android:title="Emc-4 Mods"
  android:fragment="com.android.settings.emc4.Emc4ModsDashboardFragment"

Fragment menulis /data/system/emc4_mods/config.json.
Settings memakai sharedUserId android.uid.system (domain system_app).

Patch: python3 patches/Settings/apply_settings.py <decoded-Settings>
Atau: bash patches/apply_dna_patches.sh <dna_unpack>
