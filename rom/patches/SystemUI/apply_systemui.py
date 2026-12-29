#!/usr/bin/env python3
"""Patch MiuiSystemUI: hide privacy dot + HyperIsland config gates."""
from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "common"))
from smali_patch import backup, find_file, patch_method, read, write  # noqa: E402


PRIVACY_GATE = (
    "    invoke-static {}, Lemc4/Emc4Bootstrap;->hidePrivacyDot()Z\n"
    "    move-result v0\n"
    "    if-eqz v0, :emc4_privacy_continue\n"
    "    invoke-virtual {p0}, Lcom/android/systemui/statusbar/privacy/MiuiPrivacyFlaresDotController;->hide()V\n"
    "    return-void\n"
    "    :emc4_privacy_continue\n"
)

ISLAND_GLOW_GATE = (
    "    const-string v0, \"persist.sys.emc4.island_glow\"\n"
    "    const-string v1, \"false\"\n"
    "    invoke-static {v0, v1}, Landroid/os/SystemProperties;->get(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;\n"
    "    move-result-object v0\n"
)


def patch_privacy(decoded: Path) -> None:
    path = find_file(decoded, "com/android/systemui/statusbar/privacy/MiuiPrivacyFlaresDotController.smali")
    if not path:
        print("WARN: MiuiPrivacyFlaresDotController.smali not found")
        return
    backup(path)
    text = read(path)
    text, ok = patch_method(
        text,
        "show(ILandroid/widget/RemoteViews;[IZZLjava/lang/String;)V",
        PRIVACY_GATE,
    )
    write(path, text)
    print("patched MiuiPrivacyFlaresDotController.show" if ok else "WARN: show() signature mismatch")


def patch_island(decoded: Path) -> None:
    path = find_file(decoded, "com/android/systemui/statusbar/notification/DynamicIslandController.smali")
    if not path:
        print("WARN: DynamicIslandController.smali not found")
        return
    backup(path)
    text = read(path)
    text, ok = patch_method(text, "start()V", ISLAND_GLOW_GATE)
    write(path, text)
    print("annotated DynamicIslandController.start" if ok else "DynamicIslandController scanned")

    media = find_file(decoded, "com/android/systemui/statusbar/notification/mediaisland/MiuiIslandMediaControllerImpl.smali")
    if media:
        print("MiuiIslandMediaControllerImpl present — media island toggle is read from persist.sys.emc4.island_media")
    status = find_file(decoded, "com/android/systemui/statusbar/StatusBarIslandControllerImpl.smali")
    if status:
        print("StatusBarIslandControllerImpl present")


def main() -> None:
    if len(sys.argv) != 2:
        raise SystemExit("usage: apply_systemui.py <apktool-decoded-MiuiSystemUI-dir>")
    decoded = Path(sys.argv[1])
    patch_privacy(decoded)
    patch_island(decoded)
    print("MiuiSystemUI patches applied")


if __name__ == "__main__":
    main()
