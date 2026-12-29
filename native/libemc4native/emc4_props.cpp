#include "emc4_config.h"
#include "emc4_inline_hook.h"

#include <android/log.h>
#include <string.h>
#include <sys/system_properties.h>

#define LOG_TAG "emc4native"

typedef int (*prop_get_fn)(const char *, char *);
static prop_get_fn g_orig_prop_get = NULL;
static char g_pkg[EMC4_MAX_STR] = {0};

void emc4_set_package(const char *pkg) {
    if (!pkg) {
        g_pkg[0] = '\0';
        return;
    }
    strncpy(g_pkg, pkg, sizeof(g_pkg) - 1);
    g_pkg[sizeof(g_pkg) - 1] = '\0';
}

static int spoof_active(void) {
    const Emc4Config *c = emc4_config_get();
    if (!c->device_spoof_enabled) {
        return 0;
    }
    if (c->spoof_target_count == 0) {
        return 1;
    }
    return emc4_list_contains(c->spoof_targets, c->spoof_target_count, g_pkg);
}

static int copy_prop(char *dst, const char *src) {
    size_t n = strlen(src);
    if (n > PROP_VALUE_MAX - 1) {
        n = PROP_VALUE_MAX - 1;
    }
    memcpy(dst, src, n);
    dst[n] = '\0';
    return (int)n;
}

static int hooked_prop_get(const char *name, char *value) {
    const Emc4Config *c;
    int n;
    if (!g_orig_prop_get) {
        return 0;
    }
    n = g_orig_prop_get(name, value);
    if (!name || !value || !spoof_active()) {
        return n;
    }
    c = emc4_config_get();
    if (c->spoof_brand[0] &&
        (strcmp(name, "ro.product.brand") == 0 || strcmp(name, "ro.product.vendor.brand") == 0)) {
        return copy_prop(value, c->spoof_brand);
    }
    if (c->spoof_manufacturer[0] &&
        (strcmp(name, "ro.product.manufacturer") == 0 ||
         strcmp(name, "ro.product.vendor.manufacturer") == 0)) {
        return copy_prop(value, c->spoof_manufacturer);
    }
    if (c->spoof_model[0] &&
        (strcmp(name, "ro.product.model") == 0 || strcmp(name, "ro.product.vendor.model") == 0)) {
        return copy_prop(value, c->spoof_model);
    }
    if (c->spoof_device[0] &&
        (strcmp(name, "ro.product.device") == 0 || strcmp(name, "ro.product.name") == 0 ||
         strcmp(name, "ro.build.product") == 0)) {
        return copy_prop(value, c->spoof_device);
    }
    if (c->spoof_fingerprint[0] &&
        (strcmp(name, "ro.build.fingerprint") == 0 ||
         strcmp(name, "ro.vendor.build.fingerprint") == 0 ||
         strcmp(name, "ro.system.build.fingerprint") == 0)) {
        return copy_prop(value, c->spoof_fingerprint);
    }
    return n;
}

void emc4_install_property_hooks(void) {
    void *sym = emc4_resolve("libc.so", "__system_property_get");
    if (!sym) {
        __android_log_print(ANDROID_LOG_WARN, LOG_TAG, "property_get symbol missing");
        return;
    }
    if (emc4_hook_arm64(sym, (void *)hooked_prop_get, (void **)&g_orig_prop_get) != 0) {
        __android_log_print(ANDROID_LOG_WARN, LOG_TAG, "property hook failed");
        g_orig_prop_get = (prop_get_fn)sym;
    }
}
