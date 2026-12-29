.class public Lcom/android/settings/emc4/Emc4IntegrityFragment;
.super Lcom/android/settings/emc4/Emc4PreferenceFragment;
.source "Emc4IntegrityFragment.java"


# direct methods
.method public constructor <init>()V
    .locals 0

    .line 5
    invoke-direct {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;-><init>()V

    return-void
.end method


# virtual methods
.method protected bindPreferences()V
    .locals 1

    .line 13
    const-string v0, "strong_integrity_enabled"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindSwitch(Ljava/lang/String;)V

    .line 14
    const-string v0, "device_spoof_enabled"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindSwitch(Ljava/lang/String;)V

    .line 15
    const-string v0, "device_spoof_brand"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindEdit(Ljava/lang/String;)V

    .line 16
    const-string v0, "device_spoof_manufacturer"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindEdit(Ljava/lang/String;)V

    .line 17
    const-string v0, "device_spoof_model"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindEdit(Ljava/lang/String;)V

    .line 18
    const-string v0, "device_spoof_device"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindEdit(Ljava/lang/String;)V

    .line 19
    const-string v0, "device_spoof_fingerprint"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindEdit(Ljava/lang/String;)V

    .line 20
    const-string v0, "device_spoof_target_apps"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindEdit(Ljava/lang/String;)V

    .line 21
    const-string v0, "emc4_import_keybox"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindClick(Ljava/lang/String;)V

    .line 22
    return-void
.end method

.method public onPreferenceClick(Landroid/preference/Preference;)Z
    .locals 2

    .line 26
    const-string v0, "emc4_import_keybox"

    invoke-virtual {p1}, Landroid/preference/Preference;->getKey()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_0

    .line 27
    const-string p1, "Salin keybox.xml ke /data/system/emc4_mods/keybox.xml. Strong Integrity butuh keybox valid."

    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->toast(Ljava/lang/String;)V

    .line 28
    const/4 p1, 0x1

    return p1

    .line 30
    :cond_0
    invoke-super {p0, p1}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->onPreferenceClick(Landroid/preference/Preference;)Z

    move-result p1

    return p1
.end method

.method protected refreshSummaries()V
    .locals 4

    .line 35
    invoke-super {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->refreshSummaries()V

    .line 36
    const-string v0, "emc4_keybox_slot"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->pref(Ljava/lang/String;)Landroid/preference/Preference;

    move-result-object v0

    .line 37
    if-eqz v0, :cond_2

    .line 38
    const-string v1, "strong_integrity_enabled"

    const/4 v2, 0x0

    invoke-static {v1, v2}, Lcom/android/settings/emc4/Emc4ConfigStore;->getBool(Ljava/lang/String;Z)Z

    move-result v1

    const-string v3, "/data/system/emc4_mods/keybox.xml"

    if-eqz v1, :cond_0

    new-instance v1, Ljava/io/File;

    invoke-direct {v1, v3}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    .line 39
    invoke-virtual {v1}, Ljava/io/File;->isFile()Z

    move-result v1

    if-eqz v1, :cond_0

    const/4 v2, 0x1

    goto :goto_0

    :cond_0
    nop

    .line 40
    :goto_0
    new-instance v1, Ljava/io/File;

    invoke-direct {v1, v3}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1}, Ljava/io/File;->isFile()Z

    move-result v1

    const-string v3, "keybox.xml terdeteksi"

    if-eqz v1, :cond_1

    .line 41
    move-object v1, v3

    goto :goto_1

    .line 42
    :cond_1
    const-string v1, "Slot kosong \u2014 Strong Integrity tidak diklaim"

    .line 40
    :goto_1
    invoke-virtual {v0, v1}, Landroid/preference/Preference;->setSummary(Ljava/lang/CharSequence;)V

    .line 43
    if-eqz v2, :cond_2

    .line 44
    invoke-virtual {v0, v3}, Landroid/preference/Preference;->setSummary(Ljava/lang/CharSequence;)V

    .line 47
    :cond_2
    return-void
.end method

.method protected xmlName()Ljava/lang/String;
    .locals 1

    .line 8
    const-string v0, "emc4_mods_integrity"

    return-object v0
.end method
