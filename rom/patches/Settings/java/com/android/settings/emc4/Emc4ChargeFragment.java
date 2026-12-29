package com.android.settings.emc4;

public class Emc4ChargeFragment extends Emc4PreferenceFragment {
    @Override
    protected String xmlName() {
        return "emc4_mods_charge";
    }

    @Override
    protected void bindPreferences() {
        bindSwitch("charging_control_enabled");
        bindEdit("charging_watt_limit");
        bindSwitch("bypass_charging_enabled");
        bindEdit("bypass_target_games");
        bindList("thermal_profile");
        bindSwitch("unlock_120fps");
        bindSwitch("disable_thermal_dimming");
        bindClick("emc4_refresh_120_on");
    }
}
