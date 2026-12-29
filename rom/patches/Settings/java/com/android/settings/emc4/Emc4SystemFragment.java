package com.android.settings.emc4;

public class Emc4SystemFragment extends Emc4PreferenceFragment {
    @Override
    protected String xmlName() {
        return "emc4_mods_system";
    }

    @Override
    protected void bindPreferences() {
        bindSwitch("corepatch_enabled");
        bindSwitch("disable_flag_secure");
        bindEdit("disable_flag_secure_apps");
        bindSwitch("hide_privacy_dot");
        bindSwitch("hyperisland_glow");
        bindSwitch("hyperisland_media");
        bindSwitch("hyperisland_charging");
        bindSwitch("media_progress_style");
        bindList("monet_color");
        bindList("monet_style");
        bindClick("emc4_apply_monet");
    }
}
