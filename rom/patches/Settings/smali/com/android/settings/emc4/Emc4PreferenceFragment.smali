.class public abstract Lcom/android/settings/emc4/Emc4PreferenceFragment;
.super Landroid/preference/PreferenceFragment;
.source "Emc4PreferenceFragment.java"

# interfaces
.implements Landroid/preference/Preference$OnPreferenceChangeListener;
.implements Landroid/preference/Preference$OnPreferenceClickListener;


# direct methods
.method public constructor <init>()V
    .locals 0

    .line 15
    invoke-direct {p0}, Landroid/preference/PreferenceFragment;-><init>()V

    return-void
.end method


# virtual methods
.method protected bindClick(Ljava/lang/String;)V
    .locals 0

    .line 76
    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->pref(Ljava/lang/String;)Landroid/preference/Preference;

    move-result-object p1

    .line 77
    if-eqz p1, :cond_0

    .line 78
    invoke-virtual {p1, p0}, Landroid/preference/Preference;->setOnPreferenceClickListener(Landroid/preference/Preference$OnPreferenceClickListener;)V

    .line 80
    :cond_0
    return-void
.end method

.method protected bindEdit(Ljava/lang/String;)V
    .locals 2

    .line 68
    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->pref(Ljava/lang/String;)Landroid/preference/Preference;

    move-result-object v0

    .line 69
    instance-of v1, v0, Landroid/preference/EditTextPreference;

    if-eqz v1, :cond_0

    .line 70
    invoke-virtual {v0, p0}, Landroid/preference/Preference;->setOnPreferenceChangeListener(Landroid/preference/Preference$OnPreferenceChangeListener;)V

    .line 71
    check-cast v0, Landroid/preference/EditTextPreference;

    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->currentEditValue(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Landroid/preference/EditTextPreference;->setText(Ljava/lang/String;)V

    .line 73
    :cond_0
    return-void
.end method

.method protected bindList(Ljava/lang/String;)V
    .locals 2

    .line 60
    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->pref(Ljava/lang/String;)Landroid/preference/Preference;

    move-result-object v0

    .line 61
    instance-of v1, v0, Landroid/preference/ListPreference;

    if-eqz v1, :cond_0

    .line 62
    invoke-virtual {v0, p0}, Landroid/preference/Preference;->setOnPreferenceChangeListener(Landroid/preference/Preference$OnPreferenceChangeListener;)V

    .line 63
    check-cast v0, Landroid/preference/ListPreference;

    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->defaultString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    invoke-static {p1, v1}, Lcom/android/settings/emc4/Emc4ConfigStore;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Landroid/preference/ListPreference;->setValue(Ljava/lang/String;)V

    .line 65
    :cond_0
    return-void
.end method

.method protected abstract bindPreferences()V
.end method

.method protected bindSwitch(Ljava/lang/String;)V
    .locals 2

    .line 50
    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->pref(Ljava/lang/String;)Landroid/preference/Preference;

    move-result-object v0

    .line 51
    if-eqz v0, :cond_0

    .line 52
    invoke-virtual {v0, p0}, Landroid/preference/Preference;->setOnPreferenceChangeListener(Landroid/preference/Preference$OnPreferenceChangeListener;)V

    .line 53
    instance-of v1, v0, Landroid/preference/SwitchPreference;

    if-eqz v1, :cond_0

    .line 54
    check-cast v0, Landroid/preference/SwitchPreference;

    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->defaultBool(Ljava/lang/String;)Z

    move-result v1

    invoke-static {p1, v1}, Lcom/android/settings/emc4/Emc4ConfigStore;->getBool(Ljava/lang/String;Z)Z

    move-result p1

    invoke-virtual {v0, p1}, Landroid/preference/SwitchPreference;->setChecked(Z)V

    .line 57
    :cond_0
    return-void
.end method

.method protected currentEditValue(Ljava/lang/String;)Ljava/lang/String;
    .locals 1

    .line 103
    const-string v0, "_apps"

    invoke-virtual {p1, v0}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_2

    const-string v0, "_paths"

    invoke-virtual {p1, v0}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_2

    const-string v0, "_games"

    invoke-virtual {p1, v0}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    goto :goto_0

    .line 106
    :cond_0
    const-string v0, "charging_watt_limit"

    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_1

    .line 107
    const/16 v0, 0x5a

    invoke-static {p1, v0}, Lcom/android/settings/emc4/Emc4ConfigStore;->getInt(Ljava/lang/String;I)I

    move-result p1

    invoke-static {p1}, Ljava/lang/String;->valueOf(I)Ljava/lang/String;

    move-result-object p1

    return-object p1

    .line 109
    :cond_1
    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->defaultString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-static {p1, v0}, Lcom/android/settings/emc4/Emc4ConfigStore;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    return-object p1

    .line 104
    :cond_2
    :goto_0
    invoke-static {p1}, Lcom/android/settings/emc4/Emc4ConfigStore;->getListCsv(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    return-object p1
.end method

.method protected defaultBool(Ljava/lang/String;)Z
    .locals 1

    .line 83
    const-string v0, "corepatch_enabled"

    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    return p1
.end method

.method protected defaultString(Ljava/lang/String;)Ljava/lang/String;
    .locals 1

    .line 87
    const-string v0, "thermal_profile"

    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_0

    .line 88
    const-string p1, "stock"

    return-object p1

    .line 90
    :cond_0
    const-string v0, "charging_watt_limit"

    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_1

    .line 91
    const-string p1, "90"

    return-object p1

    .line 93
    :cond_1
    const-string v0, "monet_color"

    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_2

    .line 94
    const-string p1, "auto"

    return-object p1

    .line 96
    :cond_2
    const-string v0, "monet_style"

    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_3

    .line 97
    const-string p1, "tonal"

    return-object p1

    .line 99
    :cond_3
    const-string p1, ""

    return-object p1
.end method

.method public onCreate(Landroid/os/Bundle;)V
    .locals 0

    .line 22
    invoke-super {p0, p1}, Landroid/preference/PreferenceFragment;->onCreate(Landroid/os/Bundle;)V

    .line 23
    invoke-virtual {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->xmlName()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->xmlId(Ljava/lang/String;)I

    move-result p1

    .line 24
    if-eqz p1, :cond_0

    .line 25
    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->addPreferencesFromResource(I)V

    .line 27
    :cond_0
    invoke-virtual {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->bindPreferences()V

    .line 28
    invoke-virtual {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->refreshSummaries()V

    .line 29
    return-void
.end method

.method public onPreferenceChange(Landroid/preference/Preference;Ljava/lang/Object;)Z
    .locals 4

    .line 123
    invoke-virtual {p1}, Landroid/preference/Preference;->getKey()Ljava/lang/String;

    move-result-object p1

    .line 124
    const/4 v0, 0x0

    if-nez p1, :cond_0

    .line 125
    return v0

    .line 127
    :cond_0
    instance-of v1, p2, Ljava/lang/Boolean;

    const/4 v2, 0x1

    if-eqz v1, :cond_1

    .line 128
    check-cast p2, Ljava/lang/Boolean;

    invoke-virtual {p2}, Ljava/lang/Boolean;->booleanValue()Z

    move-result p2

    invoke-static {p1, p2}, Lcom/android/settings/emc4/Emc4ConfigStore;->putBool(Ljava/lang/String;Z)V

    goto :goto_2

    .line 129
    :cond_1
    const-string v1, "charging_watt_limit"

    invoke-virtual {v1, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_5

    .line 130
    nop

    .line 132
    const/16 v1, 0x5a

    :try_start_0
    invoke-static {p2}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p2

    invoke-static {p2}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result p2
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 134
    goto :goto_0

    .line 133
    :catch_0
    move-exception p2

    move p2, v1

    .line 135
    :goto_0
    const/16 v3, 0xa

    if-ge p2, v3, :cond_2

    .line 136
    move p2, v3

    .line 138
    :cond_2
    if-le p2, v1, :cond_3

    .line 139
    move p2, v1

    .line 141
    :cond_3
    invoke-static {p1, p2}, Lcom/android/settings/emc4/Emc4ConfigStore;->putInt(Ljava/lang/String;I)V

    .line 142
    if-ge p2, v1, :cond_4

    move v0, v2

    :cond_4
    const-string p1, "charging_control_enabled"

    invoke-static {p1, v0}, Lcom/android/settings/emc4/Emc4ConfigStore;->putBool(Ljava/lang/String;Z)V

    .line 143
    goto :goto_2

    :cond_5
    const-string v0, "_apps"

    invoke-virtual {p1, v0}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_7

    const-string v0, "_paths"

    invoke-virtual {p1, v0}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_7

    const-string v0, "_games"

    invoke-virtual {p1, v0}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_6

    goto :goto_1

    .line 146
    :cond_6
    invoke-static {p2}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p2

    invoke-static {p1, p2}, Lcom/android/settings/emc4/Emc4ConfigStore;->putString(Ljava/lang/String;Ljava/lang/String;)V

    goto :goto_2

    .line 144
    :cond_7
    :goto_1
    invoke-static {p2}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p2

    invoke-static {p1, p2}, Lcom/android/settings/emc4/Emc4ConfigStore;->putListCsv(Ljava/lang/String;Ljava/lang/String;)V

    .line 148
    :goto_2
    invoke-virtual {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->refreshSummaries()V

    .line 149
    return v2
.end method

.method public onPreferenceClick(Landroid/preference/Preference;)Z
    .locals 4

    .line 154
    invoke-virtual {p1}, Landroid/preference/Preference;->getKey()Ljava/lang/String;

    move-result-object p1

    .line 155
    const-string v0, "emc4_status"

    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    const/4 v1, 0x1

    if-eqz v0, :cond_0

    .line 156
    invoke-virtual {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->refreshSummaries()V

    .line 157
    return v1

    .line 159
    :cond_0
    const-string v0, "emc4_apply_monet"

    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_2

    .line 160
    const-string p1, "monet_color"

    const-string v0, "auto"

    invoke-static {p1, v0}, Lcom/android/settings/emc4/Emc4ConfigStore;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    .line 161
    const-string v0, "monet_style"

    const-string v2, "tonal"

    invoke-static {v0, v2}, Lcom/android/settings/emc4/Emc4ConfigStore;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    .line 162
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "MONET:"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string v2, ":"

    invoke-virtual {p1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Lcom/android/settings/emc4/Emc4ConfigStore;->enqueue(Ljava/lang/String;)Z

    move-result p1

    .line 163
    if-eqz p1, :cond_1

    const-string p1, "Perintah Monet dikirim ke daemon"

    goto :goto_0

    :cond_1
    const-string p1, "Gagal menulis cmd.queue"

    :goto_0
    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->toast(Ljava/lang/String;)V

    .line 164
    return v1

    .line 166
    :cond_2
    const-string v0, "emc4_refresh_120_on"

    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_3

    .line 167
    const-string p1, "unlock_120fps"

    invoke-static {p1, v1}, Lcom/android/settings/emc4/Emc4ConfigStore;->putBool(Ljava/lang/String;Z)V

    .line 168
    const-string p1, "REFRESH_120:on"

    invoke-static {p1}, Lcom/android/settings/emc4/Emc4ConfigStore;->enqueue(Ljava/lang/String;)Z

    .line 169
    const-string p1, "Unlock 120 FPS ON"

    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->toast(Ljava/lang/String;)V

    .line 170
    return v1

    .line 172
    :cond_3
    const/4 p1, 0x0

    return p1
.end method

.method public onResume()V
    .locals 0

    .line 33
    invoke-super {p0}, Landroid/preference/PreferenceFragment;->onResume()V

    .line 34
    invoke-virtual {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->refreshSummaries()V

    .line 35
    return-void
.end method

.method protected pref(Ljava/lang/String;)Landroid/preference/Preference;
    .locals 0

    .line 46
    invoke-virtual {p0, p1}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->findPreference(Ljava/lang/CharSequence;)Landroid/preference/Preference;

    move-result-object p1

    return-object p1
.end method

.method protected refreshSummaries()V
    .locals 2

    .line 115
    const-string v0, "emc4_status"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->pref(Ljava/lang/String;)Landroid/preference/Preference;

    move-result-object v0

    .line 116
    if-eqz v0, :cond_0

    .line 117
    invoke-static {}, Lcom/android/settings/emc4/Emc4ConfigStore;->statusSummary()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Landroid/preference/Preference;->setSummary(Ljava/lang/CharSequence;)V

    .line 119
    :cond_0
    return-void
.end method

.method protected toast(Ljava/lang/String;)V
    .locals 2

    .line 176
    invoke-virtual {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->getActivity()Landroid/app/Activity;

    move-result-object v0

    if-eqz v0, :cond_0

    .line 177
    invoke-virtual {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->getActivity()Landroid/app/Activity;

    move-result-object v0

    const/4 v1, 0x0

    invoke-static {v0, p1, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p1

    invoke-virtual {p1}, Landroid/widget/Toast;->show()V

    .line 179
    :cond_0
    return-void
.end method

.method protected xmlId(Ljava/lang/String;)I
    .locals 3

    .line 38
    invoke-virtual {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->getActivity()Landroid/app/Activity;

    move-result-object v0

    if-nez v0, :cond_0

    .line 39
    const/4 p1, 0x0

    return p1

    .line 41
    :cond_0
    invoke-virtual {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->getActivity()Landroid/app/Activity;

    move-result-object v0

    invoke-virtual {v0}, Landroid/app/Activity;->getResources()Landroid/content/res/Resources;

    move-result-object v0

    .line 42
    invoke-virtual {p0}, Lcom/android/settings/emc4/Emc4PreferenceFragment;->getActivity()Landroid/app/Activity;

    move-result-object v1

    invoke-virtual {v1}, Landroid/app/Activity;->getPackageName()Ljava/lang/String;

    move-result-object v1

    const-string v2, "xml"

    invoke-virtual {v0, p1, v2, v1}, Landroid/content/res/Resources;->getIdentifier(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result p1

    .line 41
    return p1
.end method

.method protected abstract xmlName()Ljava/lang/String;
.end method
