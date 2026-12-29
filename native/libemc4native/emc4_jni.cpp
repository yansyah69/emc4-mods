#include "emc4_config.h"

#include <android/log.h>
#include <jni.h>
#include <stdio.h>
#include <string.h>

#define LOG_TAG "emc4native"

extern "C" void emc4_install_property_hooks(void);
extern "C" void emc4_set_package(const char *pkg);
extern "C" int emc4_art_hook_method(JNIEnv *, jclass, const char *, const char *, void *, void **);

static JavaVM *g_vm = NULL;
static int g_native_ready = 0;

static const char *kHiddenPackages[] = {
    "com.topjohnwu.magisk",
    "io.github.huskydg.magisk",
    "me.weishu.kernelsu",
    "com.rifsxd.ksunext",
    "org.lsposed.manager",
    "org.meowcat.edxposed.manager",
    "com.solohsu.android.edxp.manager",
    "io.github.a13e300.ksuwebui",
    "com.noshufou.android.su",
    "eu.chainfire.supersu",
    NULL};

static int should_hide_package(const char *caller, const char *target) {
    const Emc4Config *c = emc4_config_get();
    int i;
    if (!c->hma_enabled || !caller || !target) {
        return 0;
    }
    if (!emc4_list_contains(c->hma_targets, c->hma_target_count, caller)) {
        return 0;
    }
    if (strcmp(caller, target) == 0) {
        return 0;
    }
    for (i = 0; kHiddenPackages[i]; i++) {
        if (strcmp(kHiddenPackages[i], target) == 0) {
            return 1;
        }
    }
    if (strcmp(target, "id.yans.emc4mods") == 0) {
        return 1;
    }
    return 0;
}

static int path_hidden_for(const char *pkg, const char *path) {
    const Emc4Config *c = emc4_config_get();
    int i;
    if (!c->fuse_hide_enabled || !pkg || !path) {
        return 0;
    }
    if (c->fuse_target_count > 0 &&
        !emc4_list_contains(c->fuse_targets, c->fuse_target_count, pkg)) {
        return 0;
    }
    for (i = 0; i < c->fuse_path_count; i++) {
        size_t n = strlen(c->fuse_paths[i]);
        if (n && strncmp(path, c->fuse_paths[i], n) == 0) {
            return 1;
        }
        /* Also match /storage/emulated/0 suffix form. */
        if (strncmp(c->fuse_paths[i], "/sdcard/", 8) == 0) {
            char alt[EMC4_MAX_STR + 16];
            snprintf(alt, sizeof(alt), "/storage/emulated/0/%s", c->fuse_paths[i] + 8);
            n = strlen(alt);
            if (strncmp(path, alt, n) == 0) {
                return 1;
            }
        }
    }
    return 0;
}

extern "C" JNIEXPORT void JNICALL
Java_emc4_Emc4Bootstrap_nativeInit(JNIEnv *env, jclass, jstring jpkg) {
    const char *pkg = "";
    (void)env;
    emc4_config_reload();
    if (jpkg) {
        pkg = env->GetStringUTFChars(jpkg, NULL);
    }
    emc4_set_package(pkg ? pkg : "");
    if (!g_native_ready) {
        emc4_install_property_hooks();
        g_native_ready = 1;
    }
    if (jpkg && pkg) {
        env->ReleaseStringUTFChars(jpkg, pkg);
    }
    __android_log_print(ANDROID_LOG_INFO, LOG_TAG, "nativeInit pkg=%s", pkg ? pkg : "");
}

extern "C" JNIEXPORT jboolean JNICALL
Java_emc4_Emc4Bootstrap_nativeShouldHidePackage(JNIEnv *env, jclass, jstring jcaller, jstring jtarget) {
    const char *caller = jcaller ? env->GetStringUTFChars(jcaller, NULL) : "";
    const char *target = jtarget ? env->GetStringUTFChars(jtarget, NULL) : "";
    int hide = should_hide_package(caller, target);
    if (jcaller && caller) env->ReleaseStringUTFChars(jcaller, caller);
    if (jtarget && target) env->ReleaseStringUTFChars(jtarget, target);
    return hide ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_emc4_Emc4Bootstrap_nativeShouldHidePath(JNIEnv *env, jclass, jstring jpkg, jstring jpath) {
    const char *pkg = jpkg ? env->GetStringUTFChars(jpkg, NULL) : "";
    const char *path = jpath ? env->GetStringUTFChars(jpath, NULL) : "";
    int hide = path_hidden_for(pkg, path);
    if (jpkg && pkg) env->ReleaseStringUTFChars(jpkg, pkg);
    if (jpath && path) env->ReleaseStringUTFChars(jpath, path);
    return hide ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_emc4_Emc4Bootstrap_nativeFlagSecureDisabled(JNIEnv *env, jclass, jstring jpkg) {
    const Emc4Config *c = emc4_config_get();
    const char *pkg;
    int disabled = 0;
    if (!c->disable_flag_secure) {
        return JNI_FALSE;
    }
    if (c->flag_secure_app_count == 0) {
        return JNI_TRUE;
    }
    pkg = jpkg ? env->GetStringUTFChars(jpkg, NULL) : "";
    disabled = emc4_list_contains(c->flag_secure_apps, c->flag_secure_app_count, pkg);
    if (jpkg && pkg) env->ReleaseStringUTFChars(jpkg, pkg);
    return disabled ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_emc4_Emc4Bootstrap_nativeHidePrivacyDot(JNIEnv *, jclass) {
    return emc4_config_get()->hide_privacy_dot ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_emc4_Emc4Bootstrap_nativeKeyboxPresent(JNIEnv *, jclass) {
    return emc4_keybox_present() ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_emc4_Emc4Bootstrap_nativeSpoofProp(JNIEnv *env, jclass, jstring jkey, jstring jorig) {
    const Emc4Config *c = emc4_config_get();
    const char *key;
    const char *orig;
    const char *out = NULL;
    jstring result;
    if (!c->device_spoof_enabled) {
        return jorig;
    }
    key = jkey ? env->GetStringUTFChars(jkey, NULL) : "";
    orig = jorig ? env->GetStringUTFChars(jorig, NULL) : "";
    if (c->spoof_brand[0] && strstr(key, "brand")) out = c->spoof_brand;
    else if (c->spoof_manufacturer[0] && strstr(key, "manufacturer")) out = c->spoof_manufacturer;
    else if (c->spoof_model[0] && strstr(key, "model")) out = c->spoof_model;
    else if (c->spoof_device[0] && (strstr(key, "device") || strstr(key, "product"))) out = c->spoof_device;
    else if (c->spoof_fingerprint[0] && strstr(key, "fingerprint")) out = c->spoof_fingerprint;
    result = out ? env->NewStringUTF(out) : (jorig ? jorig : env->NewStringUTF(orig));
    if (jkey && key) env->ReleaseStringUTFChars(jkey, key);
    if (jorig && orig) env->ReleaseStringUTFChars(jorig, orig);
    return result;
}

extern "C" JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *) {
    g_vm = vm;
    emc4_config_reload();
    return JNI_VERSION_1_6;
}
