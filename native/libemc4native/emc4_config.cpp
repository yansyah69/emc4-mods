#include "emc4_config.h"

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <unistd.h>

static Emc4Config g_cfg;
static char g_data_dir[256] = "/data/system/emc4_mods";
static int g_loaded = 0;

static int file_exists(const char *path) {
    struct stat st;
    return path && stat(path, &st) == 0;
}

const char *emc4_data_dir(void) {
    if (file_exists("/data/system/emc4_mods/config.json") ||
        file_exists("/data/system/emc4_mods")) {
        strncpy(g_data_dir, "/data/system/emc4_mods", sizeof(g_data_dir) - 1);
    } else if (file_exists("/data/adb/emc4_mods")) {
        strncpy(g_data_dir, "/data/adb/emc4_mods", sizeof(g_data_dir) - 1);
    }
    return g_data_dir;
}

int emc4_keybox_present(void) {
    char path[320];
    snprintf(path, sizeof(path), "%s/keybox.xml", emc4_data_dir());
    return file_exists(path);
}

int emc4_list_contains(const char list[][EMC4_MAX_STR], int count, const char *value) {
    int i;
    if (!value || !value[0]) {
        return 0;
    }
    for (i = 0; i < count; i++) {
        if (strcmp(list[i], value) == 0) {
            return 1;
        }
    }
    return 0;
}

int emc4_pkg_targeted(const char *pkg) {
    const Emc4Config *c = emc4_config_get();
    if (!pkg) {
        return 0;
    }
    if (c->hma_enabled && emc4_list_contains(c->hma_targets, c->hma_target_count, pkg)) {
        return 1;
    }
    if (c->fuse_hide_enabled && emc4_list_contains(c->fuse_targets, c->fuse_target_count, pkg)) {
        return 1;
    }
    if (c->device_spoof_enabled &&
        emc4_list_contains(c->spoof_targets, c->spoof_target_count, pkg)) {
        return 1;
    }
    if (c->strong_integrity_enabled) {
        return 1;
    }
    return 0;
}

static void trim(char *s) {
    char *e;
    while (*s == ' ' || *s == '\t' || *s == '\r' || *s == '\n') {
        memmove(s, s + 1, strlen(s));
    }
    e = s + strlen(s);
    while (e > s && (e[-1] == ' ' || e[-1] == '\t' || e[-1] == '\r' || e[-1] == '\n' || e[-1] == ',')) {
        *--e = '\0';
    }
}

static int parse_bool_token(const char *v, int def) {
    if (!v) {
        return def;
    }
    if (strcmp(v, "true") == 0 || strcmp(v, "1") == 0) {
        return 1;
    }
    if (strcmp(v, "false") == 0 || strcmp(v, "0") == 0) {
        return 0;
    }
    return def;
}

static void copy_str(char *dst, size_t n, const char *src) {
    if (!src) {
        dst[0] = '\0';
        return;
    }
    strncpy(dst, src, n - 1);
    dst[n - 1] = '\0';
}

static int json_bool(const char *json, const char *key, int def) {
    char pat[96];
    const char *p;
    snprintf(pat, sizeof(pat), "\"%s\"", key);
    p = strstr(json, pat);
    if (!p) {
        return def;
    }
    p = strchr(p + strlen(pat), ':');
    if (!p) {
        return def;
    }
    p++;
    while (*p == ' ' || *p == '\t') {
        p++;
    }
    if (strncmp(p, "true", 4) == 0) {
        return 1;
    }
    if (strncmp(p, "false", 5) == 0) {
        return 0;
    }
    return def;
}

static void json_str(const char *json, const char *key, char *out, size_t n) {
    char pat[96];
    const char *p;
    const char *end;
    size_t len;
    out[0] = '\0';
    snprintf(pat, sizeof(pat), "\"%s\"", key);
    p = strstr(json, pat);
    if (!p) {
        return;
    }
    p = strchr(p + strlen(pat), ':');
    if (!p) {
        return;
    }
    p = strchr(p, '"');
    if (!p) {
        return;
    }
    p++;
    end = strchr(p, '"');
    if (!end) {
        return;
    }
    len = (size_t)(end - p);
    if (len >= n) {
        len = n - 1;
    }
    memcpy(out, p, len);
    out[len] = '\0';
}

static void json_str_array(const char *json, const char *key, char list[][EMC4_MAX_STR], int *count) {
    char pat[96];
    const char *p;
    const char *end;
    *count = 0;
    snprintf(pat, sizeof(pat), "\"%s\"", key);
    p = strstr(json, pat);
    if (!p) {
        return;
    }
    p = strchr(p, '[');
    if (!p) {
        return;
    }
    end = strchr(p, ']');
    if (!end) {
        return;
    }
    p++;
    while (p < end && *count < EMC4_MAX_LIST) {
        const char *q1 = strchr(p, '"');
        const char *q2;
        size_t len;
        if (!q1 || q1 >= end) {
            break;
        }
        q2 = strchr(q1 + 1, '"');
        if (!q2 || q2 > end) {
            break;
        }
        len = (size_t)(q2 - (q1 + 1));
        if (len >= EMC4_MAX_STR) {
            len = EMC4_MAX_STR - 1;
        }
        memcpy(list[*count], q1 + 1, len);
        list[*count][len] = '\0';
        (*count)++;
        p = q2 + 1;
    }
}

static void load_hooks_prop(const char *path) {
    FILE *fp = fopen(path, "r");
    char line[384];
    if (!fp) {
        return;
    }
    while (fgets(line, sizeof(line), fp)) {
        char *eq = strchr(line, '=');
        char *key;
        char *val;
        if (!eq) {
            continue;
        }
        *eq = '\0';
        key = line;
        val = eq + 1;
        trim(key);
        trim(val);
        if (strcmp(key, "corepatch_enabled") == 0) g_cfg.corepatch_enabled = parse_bool_token(val, 1);
        else if (strcmp(key, "disable_flag_secure") == 0) g_cfg.disable_flag_secure = parse_bool_token(val, 0);
        else if (strcmp(key, "hide_privacy_dot") == 0) g_cfg.hide_privacy_dot = parse_bool_token(val, 0);
        else if (strcmp(key, "device_spoof_enabled") == 0) g_cfg.device_spoof_enabled = parse_bool_token(val, 0);
        else if (strcmp(key, "strong_integrity_enabled") == 0) g_cfg.strong_integrity_enabled = parse_bool_token(val, 0);
        else if (strcmp(key, "fuse_hide_enabled") == 0) g_cfg.fuse_hide_enabled = parse_bool_token(val, 0);
        else if (strcmp(key, "hma_enabled") == 0) g_cfg.hma_enabled = parse_bool_token(val, 0);
        else if (strcmp(key, "hyperisland_glow") == 0) g_cfg.hyperisland_glow = parse_bool_token(val, 0);
        else if (strcmp(key, "hyperisland_media") == 0) g_cfg.hyperisland_media = parse_bool_token(val, 0);
        else if (strcmp(key, "hyperisland_charging") == 0) g_cfg.hyperisland_charging = parse_bool_token(val, 0);
        else if (strcmp(key, "media_progress_style") == 0) g_cfg.media_progress_style = parse_bool_token(val, 0);
        else if (strcmp(key, "device_spoof_brand") == 0) copy_str(g_cfg.spoof_brand, sizeof(g_cfg.spoof_brand), val);
        else if (strcmp(key, "device_spoof_manufacturer") == 0) copy_str(g_cfg.spoof_manufacturer, sizeof(g_cfg.spoof_manufacturer), val);
        else if (strcmp(key, "device_spoof_model") == 0) copy_str(g_cfg.spoof_model, sizeof(g_cfg.spoof_model), val);
        else if (strcmp(key, "device_spoof_device") == 0) copy_str(g_cfg.spoof_device, sizeof(g_cfg.spoof_device), val);
        else if (strcmp(key, "device_spoof_fingerprint") == 0) copy_str(g_cfg.spoof_fingerprint, sizeof(g_cfg.spoof_fingerprint), val);
    }
    fclose(fp);
}

static char *read_file(const char *path) {
    FILE *fp = fopen(path, "r");
    long sz;
    char *buf;
    if (!fp) {
        return NULL;
    }
    if (fseek(fp, 0, SEEK_END) != 0) {
        fclose(fp);
        return NULL;
    }
    sz = ftell(fp);
    if (sz < 0 || sz > 1024 * 1024) {
        fclose(fp);
        return NULL;
    }
    rewind(fp);
    buf = (char *)malloc((size_t)sz + 1);
    if (!buf) {
        fclose(fp);
        return NULL;
    }
    if (fread(buf, 1, (size_t)sz, fp) != (size_t)sz) {
        free(buf);
        fclose(fp);
        return NULL;
    }
    buf[sz] = '\0';
    fclose(fp);
    return buf;
}

void emc4_config_reload(void) {
    char json_path[320];
    char prop_path[320];
    char *json;
    memset(&g_cfg, 0, sizeof(g_cfg));
    g_cfg.corepatch_enabled = 1;
    snprintf(json_path, sizeof(json_path), "%s/config.json", emc4_data_dir());
    snprintf(prop_path, sizeof(prop_path), "%s/hooks.prop", emc4_data_dir());
    json = read_file(json_path);
    if (json) {
        g_cfg.corepatch_enabled = json_bool(json, "corepatch_enabled", 1);
        g_cfg.disable_flag_secure = json_bool(json, "disable_flag_secure", 0);
        g_cfg.hide_privacy_dot = json_bool(json, "hide_privacy_dot", 0);
        g_cfg.device_spoof_enabled = json_bool(json, "device_spoof_enabled", 0);
        g_cfg.strong_integrity_enabled = json_bool(json, "strong_integrity_enabled", 0);
        g_cfg.fuse_hide_enabled = json_bool(json, "fuse_hide_enabled", 0);
        g_cfg.hma_enabled = json_bool(json, "hma_enabled", 0);
        g_cfg.hyperisland_glow = json_bool(json, "hyperisland_glow", 0);
        g_cfg.hyperisland_media = json_bool(json, "hyperisland_media", 0);
        g_cfg.hyperisland_charging = json_bool(json, "hyperisland_charging", 0);
        g_cfg.media_progress_style = json_bool(json, "media_progress_style", 0);
        json_str(json, "device_spoof_brand", g_cfg.spoof_brand, sizeof(g_cfg.spoof_brand));
        json_str(json, "device_spoof_manufacturer", g_cfg.spoof_manufacturer, sizeof(g_cfg.spoof_manufacturer));
        json_str(json, "device_spoof_model", g_cfg.spoof_model, sizeof(g_cfg.spoof_model));
        json_str(json, "device_spoof_device", g_cfg.spoof_device, sizeof(g_cfg.spoof_device));
        json_str(json, "device_spoof_fingerprint", g_cfg.spoof_fingerprint, sizeof(g_cfg.spoof_fingerprint));
        json_str_array(json, "hma_target_apps", g_cfg.hma_targets, &g_cfg.hma_target_count);
        json_str_array(json, "hidden_storage_paths", g_cfg.fuse_paths, &g_cfg.fuse_path_count);
        json_str_array(json, "hidden_storage_target_apps", g_cfg.fuse_targets, &g_cfg.fuse_target_count);
        json_str_array(json, "device_spoof_target_apps", g_cfg.spoof_targets, &g_cfg.spoof_target_count);
        json_str_array(json, "disable_flag_secure_apps", g_cfg.flag_secure_apps, &g_cfg.flag_secure_app_count);
        /* Hidden packages for HMA callers: reuse a conservative built-in list plus user apps is not stored;
           callers hide Magisk/KSU/LSPosed package names by default when hma is enabled. */
        free(json);
    }
    load_hooks_prop(prop_path);
    g_loaded = 1;
}

const Emc4Config *emc4_config_get(void) {
    if (!g_loaded) {
        emc4_config_reload();
    }
    return &g_cfg;
}
