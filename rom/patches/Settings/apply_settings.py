#!/usr/bin/env python3
"""Embed Emc-4 Mods UI into HyperOS Settings.apk (homepage + fragments)."""
from __future__ import annotations

import re
import shutil
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent

HEADER = """    <header android:id="@id/emc4_mods_entry" android:icon="@drawable/ic_other_advanced_settings" android:title="Emc-4 Mods" android:fragment="com.android.settings.emc4.Emc4ModsDashboardFragment" />
"""


def ensure_id(decoded: Path) -> None:
    ids = decoded / "res" / "values" / "ids.xml"
    public = decoded / "res" / "values" / "public.xml"
    if ids.exists():
        text = ids.read_text(encoding="utf-8")
        if "emc4_mods_entry" not in text:
            text = text.replace("</resources>", '    <id name="emc4_mods_entry" />\n</resources>')
            ids.write_text(text, encoding="utf-8")
    else:
        ids.parent.mkdir(parents=True, exist_ok=True)
        ids.write_text(
            '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <id name="emc4_mods_entry" />\n</resources>\n',
            encoding="utf-8",
        )
    if public.exists():
        text = public.read_text(encoding="utf-8")
        if "emc4_mods_entry" not in text:
            text = text.replace(
                "</resources>",
                '    <public type="id" name="emc4_mods_entry" id="0x7f0b1e4c" />\n</resources>',
            )
            public.write_text(text, encoding="utf-8")


def patch_headers(decoded: Path) -> None:
    xml = decoded / "res" / "xml" / "settings_headers.xml"
    if not xml.exists():
        raise SystemExit("res/xml/settings_headers.xml not found — this is the HyperOS homepage source")
    text = xml.read_text(encoding="utf-8")
    # Drop any previous intent-to-external-app header.
    text = re.sub(
        r"\s*<header[^>]*id\.yans\.emc4mods[\s\S]*?</header>",
        "",
        text,
    )
    text = re.sub(
        r'\s*<header[^>]*android:id="@id/emc4_mods_entry"[\s\S]*?(?:/>|</header>)',
        "",
        text,
    )
    if "com.android.settings.emc4.Emc4ModsDashboardFragment" in text:
        xml.write_text(text, encoding="utf-8")
        print("Settings header already points at in-package fragment")
        return
    if "</preference-headers>" not in text:
        raise SystemExit("settings_headers.xml is not a preference-headers document")
    idx = text.rfind("<header />")
    if idx == -1:
        text = text.replace("</preference-headers>", HEADER + "</preference-headers>")
    else:
        text = text[:idx] + HEADER + text[idx:]
    xml.write_text(text, encoding="utf-8")
    print("inserted Emc-4 Mods homepage header (in-Settings fragment)")


def copy_tree(src: Path, dst: Path) -> None:
    if not src.exists():
        raise SystemExit(f"missing patch payload: {src}")
    for path in src.rglob("*"):
        if path.is_dir():
            continue
        rel = path.relative_to(src)
        target = dst / rel
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(path, target)


def inject_payload(decoded: Path) -> None:
    copy_tree(HERE / "res", decoded / "res")
    smali_src = HERE / "smali"
    if not any(smali_src.rglob("*.smali")):
        raise SystemExit("Settings smali missing — run scripts/build_settings_smali.sh")
    # Prefer an existing smali_classesN slot so multidex Settings keeps working.
    dest_root = decoded / "smali"
    if not dest_root.exists():
        candidates = sorted(decoded.glob("smali_classes*"))
        dest_root = candidates[-1] if candidates else decoded / "smali"
    copy_tree(smali_src, dest_root)
    print(f"injected Settings fragments into {dest_root}")


def patch_header_utils(decoded: Path) -> None:
    matches = list(decoded.rglob("HeaderUtils.smali"))
    if not matches:
        print("WARN: HeaderUtils.smali not found; header still launches, groupId may be 0")
        return
    print("HeaderUtils present; groupId 0 still renders if GROUP5 is not edited")


def main() -> None:
    if len(sys.argv) != 2:
        raise SystemExit("usage: apply_settings.py <apktool-decoded-Settings-dir>")
    decoded = Path(sys.argv[1])
    ensure_id(decoded)
    inject_payload(decoded)
    patch_headers(decoded)
    patch_header_utils(decoded)
    print("Settings-embedded Emc-4 Mods UI applied")


if __name__ == "__main__":
    main()
