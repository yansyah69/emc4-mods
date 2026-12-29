package com.android.settings.emc4;

import android.preference.EditTextPreference;
import android.preference.Preference;

import java.io.File;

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
        bindClick("emc4_clear_keybox");
        bindClick("emc4_sync_pif_prop");

        Preference kbImport = pref("emc4_import_keybox_path");
        if (kbImport instanceof EditTextPreference) {
            EditTextPreference et = (EditTextPreference) kbImport;
            et.setText("/sdcard/Download/keybox.xml");
            et.setOnPreferenceChangeListener(this);
        }

        Preference pifEdit = pref("emc4_pif_prop_editor");
        if (pifEdit instanceof EditTextPreference) {
            EditTextPreference et = (EditTextPreference) pifEdit;
            et.setText(Emc4ConfigStore.readPifProp());
            et.setOnPreferenceChangeListener(this);
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        String key = preference.getKey();
        if ("emc4_import_keybox_path".equals(key)) {
            String path = String.valueOf(newValue).trim();
            boolean ok = Emc4ConfigStore.importKeyboxFromPath(path);
            toast(ok
                    ? "keybox.xml berhasil diimpor ke /data/system/pif/keybox.xml"
                    : "Gagal impor keybox.xml (cek path & isi XML)");
            refreshSummaries();
            return false;
        }
        if ("emc4_pif_prop_editor".equals(key)) {
            String content = String.valueOf(newValue);
            boolean ok = Emc4ConfigStore.writePifProp(content);
            toast(ok
                    ? "pif.prop disimpan ke /data/system/pif/pif.prop"
                    : "Gagal menyimpan /data/system/pif/pif.prop");
            refreshSummaries();
            return true;
        }
        return super.onPreferenceChange(preference, newValue);
    }

    @Override
    public boolean onPreferenceClick(Preference preference) {
        String key = preference.getKey();
        if ("emc4_clear_keybox".equals(key)) {
            boolean ok = Emc4ConfigStore.clearKeybox();
            toast(ok ? "keybox.xml dihapus" : "Tidak ada keybox.xml untuk dihapus");
            refreshSummaries();
            return true;
        }
        if ("emc4_sync_pif_prop".equals(key)) {
            boolean ok = Emc4ConfigStore.syncSpoofToPifProp();
            toast(ok
                    ? "Device spoof disinkronkan ke /data/system/pif/pif.prop"
                    : "Gagal menulis /data/system/pif/pif.prop");
            refreshSummaries();
            return true;
        }
        return super.onPreferenceClick(preference);
    }

    @Override
    protected void refreshSummaries() {
        super.refreshSummaries();
        Preference slot = pref("emc4_keybox_slot");
        if (slot != null) {
            boolean pifPresent = new File(Emc4ConfigStore.PIF_KEYBOX).isFile();
            boolean legacyPresent = new File(Emc4ConfigStore.KEYBOX).isFile();
            if (pifPresent) {
                slot.setSummary("keybox.xml aktif di /data/system/pif/keybox.xml (mode 0600)");
            } else if (legacyPresent) {
                slot.setSummary("keybox.xml ada di /data/system/emc4_mods — impor ulang ke /data/system/pif");
            } else {
                slot.setSummary("Kosong — Strong Integrity butuh keybox.xml asli (KeyboxGenerator hanya imitasi)");
            }
        }
        Preference pifStatus = pref("emc4_pif_prop_status");
        if (pifStatus != null) {
            pifStatus.setSummary(Emc4ConfigStore.pifPropSummary());
        }
        Preference pifEdit = pref("emc4_pif_prop_editor");
        if (pifEdit instanceof EditTextPreference) {
            ((EditTextPreference) pifEdit).setText(Emc4ConfigStore.readPifProp());
        }
    }
}
