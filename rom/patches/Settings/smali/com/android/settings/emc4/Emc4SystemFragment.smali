.class public Lcom/android/settings/emc4/Emc4SystemFragment;
.super Lcom/android/settings/emc4/Emc4PreferenceFragment;
.source "Emc4SystemFragment.java"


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
    const-string v0, "corepatch_enabled"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4SystemFragment;->bindSwitch(Ljava/lang/String;)V

    .line 12
    const-string v0, "disable_flag_secure"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4SystemFragment;->bindSwitch(Ljava/lang/String;)V

    .line 13
    const-string v0, "disable_flag_secure_apps"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4SystemFragment;->bindEdit(Ljava/lang/String;)V

    .line 14
    const-string v0, "hide_privacy_dot"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4SystemFragment;->bindSwitch(Ljava/lang/String;)V

    .line 15
    const-string v0, "hyperisland_glow"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4SystemFragment;->bindSwitch(Ljava/lang/String;)V

    .line 16
    const-string v0, "hyperisland_media"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4SystemFragment;->bindSwitch(Ljava/lang/String;)V

    .line 17
    const-string v0, "hyperisland_charging"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4SystemFragment;->bindSwitch(Ljava/lang/String;)V

    .line 18
    const-string v0, "media_progress_style"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4SystemFragment;->bindSwitch(Ljava/lang/String;)V

    .line 19
    const-string v0, "monet_color"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4SystemFragment;->bindList(Ljava/lang/String;)V

    .line 20
    const-string v0, "monet_style"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4SystemFragment;->bindList(Ljava/lang/String;)V

    .line 21
    const-string v0, "emc4_apply_monet"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4SystemFragment;->bindClick(Ljava/lang/String;)V

    .line 22
    return-void
.end method

.method protected xmlName()Ljava/lang/String;
    .locals 1

    .line 6
    const-string v0, "emc4_mods_system"

    return-object v0
.end method
