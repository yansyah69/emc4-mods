package com.android.settings.emc4;

public class Emc4HmaFragment extends Emc4PreferenceFragment {
    @Override
    protected String xmlName() {
        return "emc4_mods_hma";
    }

    @Override
    protected void bindPreferences() {
        bindSwitch("hma_enabled");
        bindEdit("hma_target_apps");
        bindSwitch("fuse_hide_enabled");
        bindEdit("hidden_storage_paths");
        bindEdit("hidden_storage_target_apps");
    }
}
