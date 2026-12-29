#include "emc4_inline_hook.h"

#include <dlfcn.h>
#include <stdint.h>
#include <string.h>
#include <sys/mman.h>
#include <unistd.h>

#if defined(__aarch64__)

static int protect(void *addr, size_t len, int prot) {
    long pagesz = sysconf(_SC_PAGESIZE);
    uintptr_t start = (uintptr_t)addr & ~(uintptr_t)(pagesz - 1);
    uintptr_t end = ((uintptr_t)addr + len + pagesz - 1) & ~(uintptr_t)(pagesz - 1);
    return mprotect((void *)start, end - start, prot);
}

/*
 * Trampoline layout (64 bytes):
 *   original 16 bytes
 *   ldr x16, #8
 *   br x16
 *   .quad resume_address
 */
int emc4_hook_arm64(void *target, void *replace, void **original_out) {
    uint32_t *src;
    uint8_t *tramp;
    uint32_t patch[4];
    uintptr_t resume;
    if (!target || !replace) {
        return -1;
    }
    src = (uint32_t *)target;
    tramp = (uint8_t *)mmap(NULL, 64, PROT_READ | PROT_WRITE | PROT_EXEC,
                            MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
    if (tramp == MAP_FAILED) {
        return -1;
    }
    memcpy(tramp, target, 16);
    tramp[16] = 0x50;
    tramp[17] = 0x00;
    tramp[18] = 0x00;
    tramp[19] = 0x58; /* ldr x16, #8 */
    tramp[20] = 0x00;
    tramp[21] = 0x02;
    tramp[22] = 0x1f;
    tramp[23] = 0xd6; /* br x16 */
    resume = (uintptr_t)target + 16;
    memcpy(tramp + 24, &resume, 8);

    /* Absolute jump to replace: ldr x16, #8; br x16; .quad replace */
    patch[0] = 0x58000050;
    patch[1] = 0xd61f0200;
    if (protect(target, 16, PROT_READ | PROT_WRITE | PROT_EXEC) != 0) {
        munmap(tramp, 64);
        return -1;
    }
    memcpy(src, patch, 8);
    memcpy((uint8_t *)target + 8, &replace, 8);
    __builtin___clear_cache((char *)target, (char *)target + 16);
    protect(target, 16, PROT_READ | PROT_EXEC);
    if (original_out) {
        *original_out = tramp;
    }
    return 0;
}

#else

int emc4_hook_arm64(void *target, void *replace, void **original_out) {
    (void)target;
    (void)replace;
    (void)original_out;
    return -1;
}

#endif

void *emc4_resolve(const char *lib, const char *sym) {
    void *handle = dlopen(lib, RTLD_NOW);
    if (!handle) {
        handle = dlopen(lib, RTLD_NOLOAD);
    }
    if (!handle) {
        return dlsym(RTLD_DEFAULT, sym);
    }
    return dlsym(handle, sym);
}
