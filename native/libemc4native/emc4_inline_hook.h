#pragma once

#include <stddef.h>

#ifdef __cplusplus
extern "C" {
#endif

/* ARM64 Dobby-style inline hook: patch 16 bytes, return trampoline to original. */
int emc4_hook_arm64(void *target, void *replace, void **original_out);
void *emc4_resolve(const char *lib, const char *sym);

#ifdef __cplusplus
}
#endif
