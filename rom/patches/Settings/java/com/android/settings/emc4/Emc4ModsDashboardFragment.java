package com.android.settings.emc4;

public class Emc4ModsDashboardFragment extends Emc4PreferenceFragment {
    @Override
    protected String xmlName() {
        return "emc4_mods_dashboard";
    }

    @Override
    protected void bindPreferences() {
        bindClick("emc4_status");
    }
}
