.class public Lcom/android/settings/emc4/Emc4ModsDashboardFragment;
.super Lcom/android/settings/emc4/Emc4PreferenceFragment;
.source "Emc4ModsDashboardFragment.java"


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
    const-string v0, "emc4_status"

    invoke-virtual {p0, v0}, Lcom/android/settings/emc4/Emc4ModsDashboardFragment;->bindClick(Ljava/lang/String;)V

    .line 12
    return-void
.end method

.method protected xmlName()Ljava/lang/String;
    .locals 1

    .line 6
    const-string v0, "emc4_mods_dashboard"

    return-object v0
.end method
