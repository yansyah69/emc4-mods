.class public Lemc4/Emc4Bootstrap;
.super Ljava/lang/Object;
.source "Emc4Bootstrap.java"


# Direct methods
.method public static install(Landroid/app/Application;)V
    .locals 3

    if-eqz p0, :done

    invoke-static {}, Lemc4/Emc4Bootstrap;->loadNative()V

    invoke-virtual {p0}, Landroid/app/Application;->getPackageName()Ljava/lang/String;
    move-result-object v0

    :try_start
    invoke-static {v0}, Lemc4/Emc4Bootstrap;->nativeInit(Ljava/lang/String;)V
    :try_end
    .catch Ljava/lang/Throwable; {:try_start .. :try_end} :catch_native

    invoke-static {}, Lemc4/Emc4Bootstrap;->applyBuildSpoof()V
    goto :done

    :catch_native
    move-exception v1

    :done
    return-void
.end method

.method public static installSystemServer()V
    .locals 1

    invoke-static {}, Lemc4/Emc4Bootstrap;->loadNative()V

    const-string v0, "system_server"

    :try_start
    invoke-static {v0}, Lemc4/Emc4Bootstrap;->nativeInit(Ljava/lang/String;)V
    :try_end
    .catch Ljava/lang/Throwable; {:try_start .. :try_end} :done

    :done
    return-void
.end method

.method private static loadNative()V
    .locals 3

    const-string v0, "/system_ext/lib64/libemc4native.so"

    new-instance v1, Ljava/io/File;
    invoke-direct {v1, v0}, Ljava/io/File;-><init>(Ljava/lang/String;)V
    invoke-virtual {v1}, Ljava/io/File;->exists()Z
    move-result v2
    if-eqz v2, :try_lib

    :try_path
    invoke-static {v0}, Ljava/lang/System;->load(Ljava/lang/String;)V
    :try_path_end
    .catch Ljava/lang/Throwable; {:try_path .. :try_path_end} :try_lib
    return-void

    :try_lib
    const-string v0, "emc4native"
    :try_name
    invoke-static {v0}, Ljava/lang/System;->loadLibrary(Ljava/lang/String;)V
    :try_name_end
    .catch Ljava/lang/Throwable; {:try_name .. :try_name_end} :done

    :done
    return-void
.end method

.method private static applyBuildSpoof()V
    .locals 3

    const-string v0, "ro.product.brand"
    sget-object v1, Landroid/os/Build;->BRAND:Ljava/lang/String;
    invoke-static {v0, v1}, Lemc4/Emc4Bootstrap;->spoofProp(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    move-result-object v2
    sput-object v2, Landroid/os/Build;->BRAND:Ljava/lang/String;

    const-string v0, "ro.product.manufacturer"
    sget-object v1, Landroid/os/Build;->MANUFACTURER:Ljava/lang/String;
    invoke-static {v0, v1}, Lemc4/Emc4Bootstrap;->spoofProp(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    move-result-object v2
    sput-object v2, Landroid/os/Build;->MANUFACTURER:Ljava/lang/String;

    const-string v0, "ro.product.model"
    sget-object v1, Landroid/os/Build;->MODEL:Ljava/lang/String;
    invoke-static {v0, v1}, Lemc4/Emc4Bootstrap;->spoofProp(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    move-result-object v2
    sput-object v2, Landroid/os/Build;->MODEL:Ljava/lang/String;

    const-string v0, "ro.product.device"
    sget-object v1, Landroid/os/Build;->DEVICE:Ljava/lang/String;
    invoke-static {v0, v1}, Lemc4/Emc4Bootstrap;->spoofProp(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    move-result-object v2
    sput-object v2, Landroid/os/Build;->DEVICE:Ljava/lang/String;

    const-string v0, "ro.build.fingerprint"
    sget-object v1, Landroid/os/Build;->FINGERPRINT:Ljava/lang/String;
    invoke-static {v0, v1}, Lemc4/Emc4Bootstrap;->spoofProp(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    move-result-object v2
    sput-object v2, Landroid/os/Build;->FINGERPRINT:Ljava/lang/String;

    return-void
.end method

.method public static spoofProp(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    .locals 1

    :try_start
    invoke-static {p0, p1}, Lemc4/Emc4Bootstrap;->nativeSpoofProp(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    move-result-object v0
    :try_end
    .catch Ljava/lang/Throwable; {:try_start .. :try_end} :fallback
    return-object v0

    :fallback
    return-object p1
.end method

.method public static shouldHidePackage(Ljava/lang/String;Ljava/lang/String;)Z
    .locals 1

    :try_start
    invoke-static {p0, p1}, Lemc4/Emc4Bootstrap;->nativeShouldHidePackage(Ljava/lang/String;Ljava/lang/String;)Z
    move-result v0
    :try_end
    .catch Ljava/lang/Throwable; {:try_start .. :try_end} :no
    return v0

    :no
    const/4 v0, 0x0
    return v0
.end method

.method public static isFlagSecureDisabled(Ljava/lang/String;)Z
    .locals 1

    :try_start
    invoke-static {p0}, Lemc4/Emc4Bootstrap;->nativeFlagSecureDisabled(Ljava/lang/String;)Z
    move-result v0
    :try_end
    .catch Ljava/lang/Throwable; {:try_start .. :try_end} :prop
    return v0

    :prop
    const-string v0, "persist.sys.emc4.flag_secure"
    const-string v1, "false"
    invoke-static {v0, v1}, Landroid/os/SystemProperties;->get(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    move-result-object v0
    const-string v1, "true"
    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
    move-result v0
    return v0
.end method

.method public static hidePrivacyDot()Z
    .locals 2

    :try_start
    invoke-static {}, Lemc4/Emc4Bootstrap;->nativeHidePrivacyDot()Z
    move-result v0
    :try_end
    .catch Ljava/lang/Throwable; {:try_start .. :try_end} :prop
    return v0

    :prop
    const-string v0, "persist.sys.emc4.hide_privacy_dot"
    const-string v1, "false"
    invoke-static {v0, v1}, Landroid/os/SystemProperties;->get(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    move-result-object v0
    const-string v1, "true"
    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
    move-result v0
    return v0
.end method

.method public static shouldHidePath(Ljava/lang/String;)Z
    .locals 2

    invoke-static {}, Landroid/app/ActivityThread;->currentPackageName()Ljava/lang/String;
    move-result-object v0

    :try_start
    invoke-static {v0, p0}, Lemc4/Emc4Bootstrap;->nativeShouldHidePath(Ljava/lang/String;Ljava/lang/String;)Z
    move-result v1
    :try_end
    .catch Ljava/lang/Throwable; {:try_start .. :try_end} :no
    return v1

    :no
    const/4 v1, 0x0
    return v1
.end method

.method private static native nativeInit(Ljava/lang/String;)V
.end method

.method private static native nativeSpoofProp(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
.end method

.method private static native nativeShouldHidePackage(Ljava/lang/String;Ljava/lang/String;)Z
.end method

.method private static native nativeFlagSecureDisabled(Ljava/lang/String;)Z
.end method

.method private static native nativeHidePrivacyDot()Z
.end method

.method private static native nativeShouldHidePath(Ljava/lang/String;Ljava/lang/String;)Z
.end method
