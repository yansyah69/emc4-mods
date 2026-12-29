package com.android.settings.emc4;

import android.os.Bundle;
import android.preference.EditTextPreference;
import android.preference.ListPreference;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.preference.SwitchPreference;
import android.widget.Toast;

/**
 * Base fragment hosted by HyperOS Settings homepage via header.fragment.
 * Uses framework PreferenceFragment so no Settings-private superclass is required.
 */
public abstract class Emc4PreferenceFragment extends PreferenceFragment
        implements Preference.OnPreferenceChangeListener, Preference.OnPreferenceClickListener {

    protected abstract String xmlName();

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int xmlId = xmlId(xmlName());
        if (xmlId != 0) {
            addPreferencesFromResource(xmlId);
        }
        bindPreferences();
        refreshSummaries();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshSummaries();
    }

    protected int xmlId(String name) {
        if (getActivity() == null) {
            return 0;
        }
        return getActivity().getResources()
                .getIdentifier(name, "xml", getActivity().getPackageName());
    }

    protected Preference pref(String key) {
        return findPreference(key);
    }

    protected void bindSwitch(String key) {
        Preference p = pref(key);
        if (p != null) {
            p.setOnPreferenceChangeListener(this);
            if (p instanceof SwitchPreference) {
                ((SwitchPreference) p).setChecked(Emc4ConfigStore.getBool(key, defaultBool(key)));
            }
        }
    }

    protected void bindList(String key) {
        Preference p = pref(key);
        if (p instanceof ListPreference) {
            p.setOnPreferenceChangeListener(this);
            ((ListPreference) p).setValue(Emc4ConfigStore.getString(key, defaultString(key)));
        }
    }

    protected void bindEdit(String key) {
        Preference p = pref(key);
        if (p instanceof EditTextPreference) {
            p.setOnPreferenceChangeListener(this);
            ((EditTextPreference) p).setText(currentEditValue(key));
        }
    }

    protected void bindClick(String key) {
        Preference p = pref(key);
        if (p != null) {
            p.setOnPreferenceClickListener(this);
        }
    }

    protected boolean defaultBool(String key) {
        return "corepatch_enabled".equals(key);
    }

    protected String defaultString(String key) {
        if ("thermal_profile".equals(key)) {
            return "stock";
        }
        if ("charging_watt_limit".equals(key)) {
            return "90";
        }
        if ("monet_color".equals(key)) {
            return "auto";
        }
        if ("monet_style".equals(key)) {
            return "tonal";
        }
        return "";
    }

    protected String currentEditValue(String key) {
        if (key.endsWith("_apps") || key.endsWith("_paths") || key.endsWith("_games")) {
            return Emc4ConfigStore.getListCsv(key);
        }
        if ("charging_watt_limit".equals(key)) {
            return String.valueOf(Emc4ConfigStore.getInt(key, 90));
        }
        return Emc4ConfigStore.getString(key, defaultString(key));
    }

    protected abstract void bindPreferences();

    protected void refreshSummaries() {
        Preference status = pref("emc4_status");
        if (status != null) {
            status.setSummary(Emc4ConfigStore.statusSummary());
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        String key = preference.getKey();
        if (key == null) {
            return false;
        }
        if (newValue instanceof Boolean) {
            Emc4ConfigStore.putBool(key, (Boolean) newValue);
        } else if ("charging_watt_limit".equals(key)) {
            int watts = 90;
            try {
                watts = Integer.parseInt(String.valueOf(newValue).trim());
            } catch (Exception ignored) {
            }
            if (watts < 10) {
                watts = 10;
            }
            if (watts > 90) {
                watts = 90;
            }
            Emc4ConfigStore.putInt(key, watts);
            Emc4ConfigStore.putBool("charging_control_enabled", watts < 90);
        } else if (key.endsWith("_apps") || key.endsWith("_paths") || key.endsWith("_games")) {
            Emc4ConfigStore.putListCsv(key, String.valueOf(newValue));
        } else {
            Emc4ConfigStore.putString(key, String.valueOf(newValue));
        }
        refreshSummaries();
        return true;
    }

    @Override
    public boolean onPreferenceClick(Preference preference) {
        String key = preference.getKey();
        if ("emc4_status".equals(key)) {
            refreshSummaries();
            return true;
        }
        if ("emc4_apply_monet".equals(key)) {
            String color = Emc4ConfigStore.getString("monet_color", "auto");
            String style = Emc4ConfigStore.getString("monet_style", "tonal");
            boolean ok = Emc4ConfigStore.enqueue("MONET:" + color + ":" + style);
            toast(ok ? "Perintah Monet dikirim ke daemon" : "Gagal menulis cmd.queue");
            return true;
        }
        if ("emc4_refresh_120_on".equals(key)) {
            Emc4ConfigStore.putBool("unlock_120fps", true);
            Emc4ConfigStore.enqueue("REFRESH_120:on");
            toast("Unlock 120 FPS ON");
            return true;
        }
        return false;
    }

    protected void toast(String msg) {
        if (getActivity() != null) {
            Toast.makeText(getActivity(), msg, Toast.LENGTH_SHORT).show();
        }
    }
}
