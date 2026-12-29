package com.android.settings.emc4;

import android.preference.Preference;

public class Emc4IntegrityFragment extends Emc4PreferenceFragment {
    @Override
    protected String xmlName() {
        return "emc4_mods_integrity";
    }

    @Override
    protected void bindPreferences() {
        bindSwitch("strong_integrity_enabled");
        bindSwitch("device_spoof_enabled");
        bindEdit("device_spoof_brand");
        bindEdit("device_spoof_manufacturer");
        bindEdit("device_spoof_model");
        bindEdit("device_spoof_device");
        bindEdit("device_spoof_fingerprint");
        bindEdit("device_spoof_target_apps");
        bindClick("emc4_import_keybox");
    }

    @Override
    public boolean onPreferenceClick(Preference preference) {
        if ("emc4_import_keybox".equals(preference.getKey())) {
            toast("Salin keybox.xml ke /data/system/emc4_mods/keybox.xml. Strong Integrity butuh keybox valid.");
            return true;
        }
        return super.onPreferenceClick(preference);
    }

    @Override
    protected void refreshSummaries() {
        super.refreshSummaries();
        Preference slot = pref("emc4_keybox_slot");
        if (slot != null) {
            boolean present = Emc4ConfigStore.getBool("strong_integrity_enabled", false)
                    && new java.io.File(Emc4ConfigStore.KEYBOX).isFile();
            slot.setSummary(new java.io.File(Emc4ConfigStore.KEYBOX).isFile()
                    ? "keybox.xml terdeteksi"
                    : "Slot kosong — Strong Integrity tidak diklaim");
            if (present) {
                slot.setSummary("keybox.xml terdeteksi");
            }
        }
    }
}
