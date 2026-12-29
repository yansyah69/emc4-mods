#pragma once

#include <stddef.h>

#ifdef __cplusplus
extern "C" {
#endif

#define EMC4_MAX_LIST 64
#define EMC4_MAX_STR 192

typedef struct {
    int corepatch_enabled;
    int disable_flag_secure;
    int hide_privacy_dot;
    int device_spoof_enabled;
    int strong_integrity_enabled;
    int fuse_hide_enabled;
    int hma_enabled;
    int hyperisland_glow;
    int hyperisland_media;
    int hyperisland_charging;
    int media_progress_style;
    char spoof_brand[EMC4_MAX_STR];
    char spoof_manufacturer[EMC4_MAX_STR];
    char spoof_model[EMC4_MAX_STR];
    char spoof_device[EMC4_MAX_STR];
    char spoof_fingerprint[EMC4_MAX_STR];
    char hma_targets[EMC4_MAX_LIST][EMC4_MAX_STR];
    int hma_target_count;
    char hide_apps[EMC4_MAX_LIST][EMC4_MAX_STR];
    int hide_app_count;
    char fuse_paths[EMC4_MAX_LIST][EMC4_MAX_STR];
    int fuse_path_count;
    char fuse_targets[EMC4_MAX_LIST][EMC4_MAX_STR];
    int fuse_target_count;
    char spoof_targets[EMC4_MAX_LIST][EMC4_MAX_STR];
    int spoof_target_count;
    char flag_secure_apps[EMC4_MAX_LIST][EMC4_MAX_STR];
    int flag_secure_app_count;
} Emc4Config;

void emc4_config_reload(void);
const Emc4Config *emc4_config_get(void);
int emc4_list_contains(const char list[][EMC4_MAX_STR], int count, const char *value);
int emc4_pkg_targeted(const char *pkg);
const char *emc4_data_dir(void);
int emc4_keybox_present(void);

#ifdef __cplusplus
}
#endif
