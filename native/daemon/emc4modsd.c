/*
 * Emc-4 Mods native init entry.
 * Init execs this ELF so the emc4modsd_exec → emc4modsd domain transition
 * and seclabel u:r:emc4modsd:s0 apply. The process then execs the POSIX
 * control script with /system/bin/sh while remaining in emc4modsd
 * (execute_no_trans on shell_exec).
 */
#include <errno.h>
#include <limits.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

static int readable(const char *path) {
    return path && path[0] && access(path, R_OK) == 0;
}

static int try_script(const char *path) {
    if (!readable(path)) {
        return 0;
    }
    execl("/system/bin/sh", "emc4modsd", path, (char *)NULL);
    fprintf(stderr, "emc4modsd: execl %s failed: %s\n", path, strerror(errno));
    return 1;
}

int main(int argc, char **argv) {
    char self[PATH_MAX];
    char sibling[PATH_MAX];
    ssize_t n;
    const char *env_script;
    (void)argc;
    (void)argv;

    env_script = getenv("EMC4_SCRIPT");
    if (try_script(env_script)) {
        return 127;
    }

    n = readlink("/proc/self/exe", self, sizeof(self) - 1);
    if (n > 0) {
        char *slash;
        self[n] = '\0';
        slash = strrchr(self, '/');
        if (slash) {
            *slash = '\0';
            if (snprintf(sibling, sizeof(sibling), "%s/emc4modsd.sh", self) < (int)sizeof(sibling)) {
                if (try_script(sibling)) {
                    return 127;
                }
            }
        }
    }

    if (try_script("/system_ext/bin/emc4modsd.sh")) {
        return 127;
    }
    if (try_script("/data/adb/modules/emc4_mods/bin/emc4modsd.sh")) {
        return 127;
    }

    fprintf(stderr, "emc4modsd: control script not found\n");
    return 127;
}
