.class public Lcom/android/settings/emc4/Emc4IntegrityFragment;
.super Lcom/android/settings/emc4/Emc4PreferenceFragment;
.source "Emc4IntegrityFragment.java"


# direct methods
.method public constructor <init>()V
    .locals 0

    .line 8
    invoke-direct {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;-><init>()V

    return-void
.end method


# virtual methods
.method protected bindPreferences()V
    .locals 2

    .line 16
    const-string v0, "strong_integrity_enabled"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindSwitch(Ljava/lang/String;)V

    .line 17
    const-string v0, "device_spoof_enabled"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindSwitch(Ljava/lang/String;)V

    .line 18
    const-string v0, "device_spoof_brand"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindEdit(Ljava/lang/String;)V

    .line 19
    const-string v0, "device_spoof_manufacturer"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindEdit(Ljava/lang/String;)V

    .line 20
    const-string v0, "device_spoof_model"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindEdit(Ljava/lang/String;)V

    .line 21
    const-string v0, "device_spoof_device"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindEdit(Ljava/lang/String;)V

    .line 22
    const-string v0, "device_spoof_fingerprint"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindEdit(Ljava/lang/String;)V

    .line 23
    const-string v0, "device_spoof_target_apps"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindEdit(Ljava/lang/String;)V

    .line 24
    const-string v0, "emc4_clear_keybox"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindClick(Ljava/lang/String;)V

    .line 25
    const-string v0, "emc4_sync_pif_prop"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->bindClick(Ljava/lang/String;)V

    .line 27
    const-string v0, "emc4_import_keybox_path"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->pref(Ljava/lang/String;)Landroid/preference/Preference;

    move-result-object v0

    .line 28
    instance-of v1, v0, Landroid/preference/EditTextPreference;

    if-eqz v1, :cond_0

    .line 29
    check-cast v0, Landroid/preference/EditTextPreference;

    .line 30
    const-string v1, "/sdcard/Download/keybox.xml"

    invoke-virtual {v0, v1}, Landroid/preference/EditTextPreference;->setText(Ljava/lang/String;)V

    .line 31
    invoke-virtual {v0, p0}, Landroid/preference/EditTextPreference;->setOnPreferenceChangeListener(Landroid/preference/Preference$OnPreferenceChangeListener;)V

    .line 34
    :cond_0
    const-string v0, "emc4_pif_prop_editor"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->pref(Ljava/lang/String;)Landroid/preference/Preference;

    move-result-object v0

    .line 35
    instance-of v1, v0, Landroid/preference/EditTextPreference;

    if-eqz v1, :cond_1

    .line 36
    check-cast v0, Landroid/preference/EditTextPreference;

    .line 37
    invoke-static {}, Lcom/android/settings/emc4/Emc4ConfigStore;->readPifProp()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Landroid/preference/EditTextPreference;->setText(Ljava/lang/String;)V

    .line 38
    invoke-virtual {v0, p0}, Landroid/preference/EditTextPreference;->setOnPreferenceChangeListener(Landroid/preference/Preference$OnPreferenceChangeListener;)V

    .line 40
    :cond_1
    return-void
.end method

.method public onPreferenceChange(Landroid/preference/Preference;Ljava/lang/Object;)Z
    .locals 2

    .line 44
    invoke-virtual {p1}, Landroid/preference/Preference;->getKey()Ljava/lang/String;

    move-result-object v0

    .line 45
    const-string v1, "emc4_import_keybox_path"

    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_1

    .line 46
    invoke-static {p2}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p1

    .line 47
    invoke-static {p1}, Lcom/android/settings/emc4/Emc4ConfigStore;->importKeyboxFromPath(Ljava/lang/String;)Z

    move-result p1

    .line 48
    if-eqz p1, :cond_0

    .line 49
    const-string p1, "keybox.xml berhasil diimpor ke /data/system/pif/keybox.xml"

    goto :goto_0

    .line 50
    :cond_0
    const-string p1, "Gagal impor keybox.xml (cek path & isi XML)"

    .line 48
    :goto_0
    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->toast(Ljava/lang/String;)V

    .line 51
    invoke-virtual {p0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->refreshSummaries()V

    .line 52
    const/4 p1, 0x0

    return p1

    .line 54
    :cond_1
    const-string v1, "emc4_pif_prop_editor"

    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_3

    .line 55
    invoke-static {p2}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    .line 56
    invoke-static {p1}, Lcom/android/settings/emc4/Emc4ConfigStore;->writePifProp(Ljava/lang/String;)Z

    move-result p1

    .line 57
    if-eqz p1, :cond_2

    .line 58
    const-string p1, "pif.prop disimpan ke /data/system/pif/pif.prop"

    goto :goto_1

    .line 59
    :cond_2
    const-string p1, "Gagal menyimpan /data/system/pif/pif.prop"

    .line 57
    :goto_1
    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->toast(Ljava/lang/String;)V

    .line 60
    invoke-virtual {p0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->refreshSummaries()V

    .line 61
    const/4 p1, 0x1

    return p1

    .line 63
    :cond_3
    invoke-super {p0, p1, p2}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->onPreferenceChange(Landroid/preference/Preference;Ljava/lang/Object;)Z

    move-result p1

    return p1
.end method

.method public onPreferenceClick(Landroid/preference/Preference;)Z
    .locals 3

    .line 68
    invoke-virtual {p1}, Landroid/preference/Preference;->getKey()Ljava/lang/String;

    move-result-object v0

    .line 69
    const-string v1, "emc4_clear_keybox"

    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    const/4 v2, 0x1

    if-eqz v1, :cond_1

    .line 70
    invoke-static {}, Lcom/android/settings/emc4/Emc4ConfigStore;->clearKeybox()Z

    move-result p1

    .line 71
    if-eqz p1, :cond_0

    const-string p1, "keybox.xml dihapus"

    goto :goto_0

    :cond_0
    const-string p1, "Tidak ada keybox.xml untuk dihapus"

    :goto_0
    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->toast(Ljava/lang/String;)V

    .line 72
    invoke-virtual {p0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->refreshSummaries()V

    .line 73
    return v2

    .line 75
    :cond_1
    const-string v1, "emc4_sync_pif_prop"

    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_3

    .line 76
    invoke-static {}, Lcom/android/settings/emc4/Emc4ConfigStore;->syncSpoofToPifProp()Z

    move-result p1

    .line 77
    if-eqz p1, :cond_2

    .line 78
    const-string p1, "Device spoof disinkronkan ke /data/system/pif/pif.prop"

    goto :goto_1

    .line 79
    :cond_2
    const-string p1, "Gagal menulis /data/system/pif/pif.prop"

    .line 77
    :goto_1
    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->toast(Ljava/lang/String;)V

    .line 80
    invoke-virtual {p0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->refreshSummaries()V

    .line 81
    return v2

    .line 83
    :cond_3
    invoke-super {p0, p1}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->onPreferenceClick(Landroid/preference/Preference;)Z

    move-result p1

    return p1
.end method

.method protected refreshSummaries()V
    .locals 4

    .line 88
    invoke-super {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->refreshSummaries()V

    .line 89
    const-string v0, "emc4_keybox_slot"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->pref(Ljava/lang/String;)Landroid/preference/Preference;

    move-result-object v0

    .line 90
    if-eqz v0, :cond_2

    .line 91
    new-instance v1, Ljava/io/File;

    const-string v2, "/data/system/pif/keybox.xml"

    invoke-direct {v1, v2}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1}, Ljava/io/File;->isFile()Z

    move-result v1

    .line 92
    new-instance v2, Ljava/io/File;

    const-string v3, "/data/system/emc4_mods/keybox.xml"

    invoke-direct {v2, v3}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2}, Ljava/io/File;->isFile()Z

    move-result v2

    .line 93
    if-eqz v1, :cond_0

    .line 94
    const-string v1, "keybox.xml aktif di /data/system/pif/keybox.xml (mode 0600)"

    invoke-virtual {v0, v1}, Landroid/preference/Preference;->setSummary(Ljava/lang/CharSequence;)V

    goto :goto_0

    .line 95
    :cond_0
    if-eqz v2, :cond_1

    .line 96
    const-string v1, "keybox.xml ada di /data/system/emc4_mods \u2014 impor ulang ke /data/system/pif"

    invoke-virtual {v0, v1}, Landroid/preference/Preference;->setSummary(Ljava/lang/CharSequence;)V

    goto :goto_0

    .line 98
    :cond_1
    const-string v1, "Kosong \u2014 Strong Integrity butuh keybox.xml asli (KeyboxGenerator hanya imitasi)"

    invoke-virtual {v0, v1}, Landroid/preference/Preference;->setSummary(Ljava/lang/CharSequence;)V

    .line 101
    :cond_2
    :goto_0
    const-string v0, "emc4_pif_prop_status"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->pref(Ljava/lang/String;)Landroid/preference/Preference;

    move-result-object v0

    .line 102
    if-eqz v0, :cond_3

    .line 103
    invoke-static {}, Lcom/android/settings/emc4/Emc4ConfigStore;->pifPropSummary()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Landroid/preference/Preference;->setSummary(Ljava/lang/CharSequence;)V

    .line 105
    :cond_3
    const-string v0, "emc4_pif_prop_editor"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4IntegrityFragment;->pref(Ljava/lang/String;)Landroid/preference/Preference;

    move-result-object v0

    .line 106
    instance-of v1, v0, Landroid/preference/EditTextPreference;

    if-eqz v1, :cond_4

    .line 107
    check-cast v0, Landroid/preference/EditTextPreference;

    invoke-static {}, Lcom/android/settings/emc4/Emc4ConfigStore;->readPifProp()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Landroid/preference/EditTextPreference;->setText(Ljava/lang/String;)V

    .line 109
    :cond_4
    return-void
.end method

.method protected xmlName()Ljava/lang/String;
    .locals 1

    .line 11
    const-string v0, "emc4_mods_integrity"

    return-object v0
.end method
