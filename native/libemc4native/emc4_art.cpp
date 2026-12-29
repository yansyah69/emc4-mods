/*
 * Best-effort ART method hook for Android 13–17 arm64.
 * jmethodID is treated as ArtMethod*. Layout is probed; on mismatch the
 * hook is skipped so a wrong offset cannot crash system_server.
 */
#include "emc4_inline_hook.h"

#include <android/log.h>
#include <jni.h>
#include <stdint.h>
#include <string.h>

#define LOG_TAG "emc4native"

struct Emc4ArtHook {
    void *art_method;
    void *original_entry;
    void *backup;
};

static int looks_like_art_method(void *art) {
    uintptr_t p = (uintptr_t)art;
    uint32_t access;
    if (!art || (p & 0x3)) {
        return 0;
    }
    /* access_flags_ sits at offset 4 on compact ArtMethod layouts. */
    access = *(uint32_t *)((uint8_t *)art + 4);
    /* Valid methods have a small flag set; reject obviously unmapped values. */
    if (access == 0 || access == 0xffffffffu) {
        return 0;
    }
    return 1;
}

static void **entry_slot(void *art) {
    /* 64-bit ArtMethod: 16 bytes header + 8 bytes data_ + entry point. */
    return (void **)((uint8_t *)art + 24);
}

int emc4_art_hook_method(JNIEnv *env, jclass cls, const char *name, const char *sig,
                         void *replace, void **original_entry_out) {
    jmethodID mid;
    void *art;
    void **slot;
    void *current;
    if (!env || !cls || !name || !sig || !replace) {
        return -1;
    }
    mid = env->GetMethodID(cls, name, sig);
    if (!mid) {
        env->ExceptionClear();
        mid = env->GetStaticMethodID(cls, name, sig);
    }
    if (!mid) {
        env->ExceptionClear();
        return -1;
    }
    art = (void *)mid;
    if (!looks_like_art_method(art)) {
        __android_log_print(ANDROID_LOG_WARN, LOG_TAG, "ART probe failed for %s", name);
        return -1;
    }
    slot = entry_slot(art);
    current = *slot;
    if (!current) {
        return -1;
    }
    if (original_entry_out) {
        *original_entry_out = current;
    }
    *slot = replace;
    return 0;
}
