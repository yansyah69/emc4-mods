#!/usr/bin/env python3
"""Add Emc-4 Mods header to HyperOS Settings homepage (settings_headers.xml)."""
from __future__ import annotations

import re
import sys
from pathlib import Path

HEADER = """    <header android:id="@id/emc4_mods_entry" android:icon="@drawable/ic_other_advanced_settings" android:title="Emc-4 Mods">
        <intent android:targetClass="id.yans.emc4mods.MainActivity" android:targetPackage="id.yans.emc4mods" />
    </header>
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
            # Allocate a high id in the 0x7f0bxxxx range if unused; apktool will
            # rewrite public.xml on rebuild if needed. Use a placeholder type id.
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
    if "id.yans.emc4mods" in text:
        print("Settings header already present")
        return
    if "</preference-headers>" not in text:
        raise SystemExit("settings_headers.xml is not a preference-headers document")
    # Insert before the last group separator if present, otherwise at the end.
    idx = text.rfind("<header />")
    if idx == -1:
        text = text.replace("</preference-headers>", HEADER + "</preference-headers>")
    else:
        text = text[:idx] + HEADER + text[idx:]
    xml.write_text(text, encoding="utf-8")
    print("inserted Emc-4 Mods header")


def patch_header_utils(decoded: Path) -> None:
    matches = list(decoded.rglob("HeaderUtils.smali"))
    if not matches:
        print("WARN: HeaderUtils.smali not found; header still launches, groupId may be 0")
        return
    path = matches[0]
    text = path.read_text(encoding="utf-8")
    if "emc4_mods_entry" in text:
        return
    # Optional: append to GROUP5 fill-array if the field exists.
    m = re.search(r"\.field[^\n]*GROUP5:\[I", text)
    if not m:
        print("GROUP5 not found; leaving HeaderUtils unchanged")
        return
    print("HeaderUtils GROUP5 present; add R.id.emc4_mods_entry manually if the row sits outside a card")
    path.write_text(text, encoding="utf-8")


def main() -> None:
    if len(sys.argv) != 2:
        raise SystemExit("usage: apply_settings.py <apktool-decoded-Settings-dir>")
    decoded = Path(sys.argv[1])
    ensure_id(decoded)
    patch_headers(decoded)
    patch_header_utils(decoded)
    print("Settings homepage patch applied")


if __name__ == "__main__":
    main()
