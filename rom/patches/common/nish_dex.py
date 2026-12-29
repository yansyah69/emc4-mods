#!/usr/bin/env python3
"""Helpers for NishTools DEX payload injection and smali patching.

Attribution: adapted from NishTools (https://github.com/nischay12089/NishTools)
by nischay12089.
"""
from __future__ import annotations

import os
import re
import struct
import sys
import tempfile
import zipfile
from pathlib import Path


def dex_class_descriptors(dex_bytes: bytes) -> set[str]:
    """Return the set of class descriptors defined inside a single DEX file."""
    if len(dex_bytes) < 112 or dex_bytes[:4] != b"dex\n":
        return set()
    string_ids_size, string_ids_off = struct.unpack_from("<II", dex_bytes, 56)
    type_ids_size, type_ids_off = struct.unpack_from("<II", dex_bytes, 64)
    class_defs_size, class_defs_off = struct.unpack_from("<II", dex_bytes, 96)

    def read_uleb128(pos: int) -> tuple[int, int]:
        val = 0
        shift = 0
        while True:
            b = dex_bytes[pos]
            pos += 1
            val |= (b & 0x7F) << shift
            if (b & 0x80) == 0:
                return val, pos
            shift += 7

    def get_string(str_idx: int) -> str:
        str_off = struct.unpack_from("<I", dex_bytes, string_ids_off + str_idx * 4)[0]
        _, p = read_uleb128(str_off)
        end = dex_bytes.find(b"\x00", p)
        if end < 0:
            return ""
        return dex_bytes[p:end].decode("utf-8", errors="replace")

    out: set[str] = set()
    for i in range(class_defs_size):
        type_idx = struct.unpack_from("<I", dex_bytes, class_defs_off + i * 32)[0]
        if type_idx < type_ids_size:
            desc_str_idx = struct.unpack_from("<I", dex_bytes, type_ids_off + type_idx * 4)[0]
            if desc_str_idx < string_ids_size:
                out.add(get_string(desc_str_idx))
    return out


def bump_locals(block: str, min_locals: int) -> str:
    """Ensure a smali method block has at least min_locals."""
    m = re.search(r"(\.locals )(\d+)", block)
    if not m:
        raise RuntimeError("Could not find .locals directive in method block")
    cur = int(m.group(2))
    if cur >= min_locals:
        return block
    return block[: m.start(2)] + str(min_locals) + block[m.end(2) :]


def find_first_instruction_pos(block: str) -> int:
    """Return byte offset of the first Dalvik instruction in a smali method block."""
    pos = 0
    in_annotation = False
    for line in block.splitlines(keepends=True):
        stripped = line.strip()
        if pos == 0:
            pos += len(line)
            continue
        if in_annotation:
            pos += len(line)
            if stripped == ".end annotation":
                in_annotation = False
            continue
        if stripped.startswith(".annotation"):
            in_annotation = True
            pos += len(line)
            continue
        if not stripped or stripped.startswith(".") or stripped.startswith("#"):
            pos += len(line)
            continue
        return pos
    raise RuntimeError("No instruction found in method block")


def append_dex_to_jar(jar_path: Path, extra_dex_path: Path, marker_descriptor: str) -> str:
    """Append extra_dex_path uncompressed (ZIP_STORED) as next classesN.dex if absent."""
    if not jar_path.is_file():
        raise FileNotFoundError(f"JAR not found: {jar_path}")
    if not extra_dex_path.is_file():
        raise FileNotFoundError(f"Extra DEX not found: {extra_dex_path}")

    extra_bytes = extra_dex_path.read_bytes()
    with zipfile.ZipFile(jar_path, "r") as zin:
        dex_names = sorted(
            [n for n in zin.namelist() if re.fullmatch(r"classes\d*\.dex", n)],
            key=lambda s: (0 if s == "classes.dex" else int(s[7:-4])),
        )
        for dex_name in dex_names:
            if marker_descriptor in dex_class_descriptors(zin.read(dex_name)):
                print(f"[skip] {jar_path.name} already contains {marker_descriptor} in {dex_name}")
                return dex_name
        next_idx = len(dex_names) + 1
        next_dex = "classes.dex" if next_idx == 1 else f"classes{next_idx}.dex"

        fd, tmp_name = tempfile.mkstemp(prefix=".emc4_dex_", suffix=".jar", dir=str(jar_path.parent))
        os.close(fd)
        tmp_path = Path(tmp_name)
        try:
            with zipfile.ZipFile(tmp_path, "w") as zout:
                for info in zin.infolist():
                    data = zin.read(info.filename)
                    new_info = zipfile.ZipInfo(info.filename)
                    new_info.date_time = info.date_time
                    new_info.external_attr = info.external_attr
                    new_info.compress_type = (
                        zipfile.ZIP_STORED if info.filename.endswith(".dex") else info.compress_type
                    )
                    zout.writestr(new_info, data)
                extra_info = zipfile.ZipInfo(next_dex)
                extra_info.compress_type = zipfile.ZIP_STORED
                zout.writestr(extra_info, extra_bytes)
            os.replace(tmp_path, jar_path)
        except Exception:
            if tmp_path.exists():
                tmp_path.unlink()
            raise

    print(f"[appended] {extra_dex_path.name} -> {jar_path.name}:{next_dex} (ZIP_STORED)")
    return next_dex


def main() -> None:
    if len(sys.argv) != 4:
        raise SystemExit("usage: nish_dex.py <target.jar> <extra.dex> <marker_class_descriptor>")
    append_dex_to_jar(Path(sys.argv[1]), Path(sys.argv[2]), sys.argv[3])


if __name__ == "__main__":
    main()
