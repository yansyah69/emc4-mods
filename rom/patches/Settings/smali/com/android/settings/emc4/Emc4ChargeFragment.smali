.class public Lcom/android/settings/emc4/Emc4ChargeFragment;
.super Lcom/android/settings/emc4/Emc4PreferenceFragment;
.source "Emc4ChargeFragment.java"


# direct methods
.method public constructor <init>()V
    .locals 0

    .line 3
    invoke-direct {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;-><init>()V

    return-void
.end method


# virtual methods
.method protected bindPreferences()V
    .locals 1

    .line 11
    const-string v0, "charging_control_enabled"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4ChargeFragment;->bindSwitch(Ljava/lang/String;)V

    .line 12
    const-string v0, "charging_watt_limit"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4ChargeFragment;->bindEdit(Ljava/lang/String;)V

    .line 13
    const-string v0, "bypass_charging_enabled"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4ChargeFragment;->bindSwitch(Ljava/lang/String;)V

    .line 14
    const-string v0, "bypass_target_games"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4ChargeFragment;->bindEdit(Ljava/lang/String;)V

    .line 15
    const-string v0, "thermal_profile"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4ChargeFragment;->bindList(Ljava/lang/String;)V

    .line 16
    const-string v0, "unlock_120fps"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4ChargeFragment;->bindSwitch(Ljava/lang/String;)V

    .line 17
    const-string v0, "disable_thermal_dimming"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4ChargeFragment;->bindSwitch(Ljava/lang/String;)V

    .line 18
    const-string v0, "emc4_refresh_120_on"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4ChargeFragment;->bindClick(Ljava/lang/String;)V

    .line 19
    return-void
.end method

.method protected xmlName()Ljava/lang/String;
    .locals 1

    .line 6
    const-string v0, "emc4_mods_charge"

    return-object v0
.end method
