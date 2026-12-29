#!/usr/bin/env python3
"""Minimal smali helpers for Emc-4 Mods DNA patches."""
from __future__ import annotations

import argparse
import re
import shutil
import sys
from pathlib import Path


def read(path: Path) -> str:
    return path.read_text(encoding="utf-8", errors="replace")


def write(path: Path, text: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def find_file(root: Path, suffix: str) -> Path | None:
    matches = list(root.rglob(suffix))
    return matches[0] if matches else None


def _needed_locals(inject: str) -> int:
    nums = [int(n) for n in re.findall(r"\bv(\d+)\b", inject)]
    return (max(nums) + 1) if nums else 0


def insert_after_locals(method_body: str, inject: str) -> str:
    m = re.search(r"^(\s*)\.(locals|registers)\s+(\d+)\s*\n", method_body, re.M)
    if inject.strip() in method_body:
        return method_body
    need = _needed_locals(inject)
    if not m:
        prefix = f"    .locals {max(need, 1)}\n"
        return prefix + inject + method_body
    kind = m.group(2)
    current = int(m.group(3))
    # .registers includes arguments; bump conservatively.
    bumped = max(current, need if kind == "locals" else current)
    if kind == "locals" and bumped < need:
        bumped = need
    new_decl = f"{m.group(1)}.{kind} {bumped}\n"
    body = method_body[: m.start()] + new_decl + method_body[m.end() :]
    idx = m.start() + len(new_decl)
    return body[:idx] + inject + body[idx:]


def patch_method(smali: str, method_sig: str, inject: str) -> tuple[str, bool]:
    pattern = re.compile(
        r"(\.method[^\n]*\s" + re.escape(method_sig) + r"\s*\n)(.*?)(\.end method)",
        re.S,
    )
    m = pattern.search(smali)
    if not m:
        return smali, False
    body = insert_after_locals(m.group(2), inject)
    return smali[: m.start()] + m.group(1) + body + m.group(3) + smali[m.end() :], True


def force_return_true(smali: str, method_sig: str) -> tuple[str, bool]:
    inject = "    const/4 v0, 0x1\n    return v0\n"
    pattern = re.compile(
        r"(\.method[^\n]*\s" + re.escape(method_sig) + r"\s*\n)(.*?)(\.end method)",
        re.S,
    )
    m = pattern.search(smali)
    if not m:
        return smali, False
    header = m.group(1)
    # Keep .locals if present, then early return.
    locals_m = re.search(r"^\s*\.(?:locals|registers)\s+\d+\s*$", m.group(2), re.M)
    locals_line = locals_m.group(0) + "\n" if locals_m else "    .locals 1\n"
    new_body = locals_line + "\n" + inject + "\n"
    return smali[: m.start()] + header + new_body + m.group(3) + smali[m.end() :], True


def force_return_void(smali: str, method_sig: str) -> tuple[str, bool]:
    pattern = re.compile(
        r"(\.method[^\n]*\s" + re.escape(method_sig) + r"\s*\n)(.*?)(\.end method)",
        re.S,
    )
    m = pattern.search(smali)
    if not m:
        return smali, False
    locals_m = re.search(r"^\s*\.(?:locals|registers)\s+\d+\s*$", m.group(2), re.M)
    locals_line = locals_m.group(0) + "\n" if locals_m else "    .locals 0\n"
    new_body = locals_line + "\n    return-void\n\n"
    return smali[: m.start()] + m.group(1) + new_body + m.group(3) + smali[m.end() :], True


def force_return_zero(smali: str, method_sig: str) -> tuple[str, bool]:
    pattern = re.compile(
        r"(\.method[^\n]*\s" + re.escape(method_sig) + r"\s*\n)(.*?)(\.end method)",
        re.S,
    )
    m = pattern.search(smali)
    if not m:
        return smali, False
    locals_m = re.search(r"^\s*\.(?:locals|registers)\s+\d+\s*$", m.group(2), re.M)
    locals_line = locals_m.group(0) + "\n" if locals_m else "    .locals 1\n"
    new_body = locals_line + "\n    const/4 v0, 0x0\n    return v0\n\n"
    return smali[: m.start()] + m.group(1) + new_body + m.group(3) + smali[m.end() :], True


def backup(path: Path) -> None:
    bak = path.with_suffix(path.suffix + ".emc4.bak")
    if not bak.exists():
        shutil.copy2(path, bak)
