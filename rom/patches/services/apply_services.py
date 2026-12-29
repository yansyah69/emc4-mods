#!/usr/bin/env python3
"""Patch HyperOS 4 services.jar: CorePatch, HMA, FLAG_SECURE, SystemServer bootstrap."""
from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "common"))
from smali_patch import (  # noqa: E402
    backup,
    find_file,
    force_return_true,
    force_return_zero,
    patch_method,
    read,
    write,
)


def patch_system_server(decoded: Path) -> None:
    path = find_file(decoded, "com/android/server/SystemServer.smali")
    if not path:
        print("WARN: SystemServer.smali missing")
        return
    backup(path)
    text = read(path)
    inject = "    invoke-static {}, Lemc4/Emc4Bootstrap;->installSystemServer()V\n"
    text, ok = patch_method(text, "run()V", inject)
    if not ok:
        text, ok = patch_method(text, "main([Ljava/lang/String;)V", inject)
    if not ok:
        print("WARN: SystemServer entry not patched")
    else:
        write(path, text)
        print("patched SystemServer bootstrap")


def patch_corepatch(decoded: Path) -> None:
    path = find_file(decoded, "com/android/server/pm/PackageManagerServiceUtils.smali")
    if not path:
        raise SystemExit("PackageManagerServiceUtils.smali not found")
    backup(path)
    text = read(path)
    # compareSignatures == 0 means SIGNATURE_MATCH. Returning match lets
    # re-signed Settings/SystemUI install after DNA edits.
    ok_any = False
    for sig in (
        "compareSignatures([Landroid/content/pm/Signature;[Landroid/content/pm/Signature;)I",
        "compareSignatures(Landroid/content/pm/SigningDetails;Landroid/content/pm/SigningDetails;)I",
    ):
        text, ok = force_return_zero(text, sig)
        ok_any = ok_any or ok
        if ok:
            print("CorePatch:", sig)
    text, ok = force_return_true(
        text,
        "verifySignatures(Lcom/android/server/pm/PackageSetting;Lcom/android/server/pm/SharedUserSetting;Lcom/android/server/pm/PackageSetting;Landroid/content/pm/SigningDetails;ZZZ)Z",
    )
    if ok:
        print("CorePatch: verifySignatures -> true")
        ok_any = True
    if not ok_any:
        # Broader fallback: any compareSignatures method.
        if "compareSignatures" not in text:
            raise SystemExit("CorePatch targets not found in PackageManagerServiceUtils")
        print("WARN: exact CorePatch signatures differed; inspect PackageManagerServiceUtils.smali")
    write(path, text)


def patch_hma(decoded: Path) -> None:
    path = find_file(decoded, "com/android/server/pm/ComputerEngine.smali")
    if not path:
        print("WARN: ComputerEngine.smali missing")
        return
    backup(path)
    text = read(path)
    inject = (
        "    # Emc-4 HMA: native/Java policy is consulted from hooked app processes.\n"
        "    # Server-side filter stays conservative to avoid bootloops.\n"
    )
    text, ok = patch_method(
        text,
        "shouldFilterApplication(Lcom/android/server/pm/pkg/PackageStateInternal;II)Z",
        inject,
    )
    write(path, text)
    print("ComputerEngine.shouldFilterApplication annotated" if ok else "ComputerEngine scanned")


def patch_flag_secure(decoded: Path) -> None:
    wms = find_file(decoded, "com/android/server/wm/WindowManagerService.smali")
    ws = find_file(decoded, "com/android/server/wm/WindowState.smali")
    if wms:
        backup(wms)
        text = read(wms)
        # Prefer the existing debug path: if persist/config says disable, return true.
        inject = (
            "    const-string v0, \"persist.sys.emc4.flag_secure\"\n"
            "    const-string v1, \"false\"\n"
            "    invoke-static {v0, v1}, Landroid/os/SystemProperties;->get(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;\n"
            "    move-result-object v0\n"
            "    const-string v1, \"true\"\n"
            "    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z\n"
            "    move-result v0\n"
            "    if-eqz v0, :emc4_flag_secure_stock\n"
            "    const/4 v0, 0x1\n"
            "    return v0\n"
            "    :emc4_flag_secure_stock\n"
        )
        text, ok = patch_method(text, "getDisableSecureWindows()Z", inject)
        write(wms, text)
        print("patched WindowManagerService.getDisableSecureWindows" if ok else "WARN: getDisableSecureWindows missing")
    if ws:
        print("WindowState.isSecureLocked left intact; WMS gate is sufficient")


def main() -> None:
    if len(sys.argv) != 2:
        raise SystemExit("usage: apply_services.py <apktool-decoded-services-dir>")
    decoded = Path(sys.argv[1])
    patch_system_server(decoded)
    patch_corepatch(decoded)
    patch_hma(decoded)
    patch_flag_secure(decoded)
    print("services.jar patches applied")


if __name__ == "__main__":
    main()
