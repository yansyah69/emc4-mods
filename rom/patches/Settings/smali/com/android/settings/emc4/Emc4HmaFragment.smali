.class public Lcom/android/settings/emc4/Emc4HmaFragment;
.super Lcom/android/settings/emc4/Emc4PreferenceFragment;
.source "Emc4HmaFragment.java"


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
    const-string v0, "hma_enabled"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4HmaFragment;->bindSwitch(Ljava/lang/String;)V

    .line 12
    const-string v0, "hma_target_apps"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4HmaFragment;->bindEdit(Ljava/lang/String;)V

    .line 13
    const-string v0, "fuse_hide_enabled"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4HmaFragment;->bindSwitch(Ljava/lang/String;)V

    .line 14
    const-string v0, "hidden_storage_paths"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4HmaFragment;->bindEdit(Ljava/lang/String;)V

    .line 15
    const-string v0, "hidden_storage_target_apps"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4HmaFragment;->bindEdit(Ljava/lang/String;)V

    .line 16
    return-void
.end method

.method protected xmlName()Ljava/lang/String;
    .locals 1

    .line 6
    const-string v0, "emc4_mods_hma"

    return-object v0
.end method
