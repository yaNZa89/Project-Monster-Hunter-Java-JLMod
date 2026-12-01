#!/usr/bin/env python3
"""List class descriptors from classes*.dex entries in an APK without third-party packages."""
from __future__ import annotations

import struct
import sys
import zipfile
from pathlib import Path


def uleb(data: bytes, offset: int) -> tuple[int, int]:
    value = shift = 0
    while True:
        byte = data[offset]
        offset += 1
        value |= (byte & 0x7F) << shift
        if byte < 0x80:
            return value, offset
        shift += 7
        if shift > 35:
            raise ValueError("invalid ULEB128")


def dex_strings(data: bytes) -> list[str]:
    string_count, string_off = struct.unpack_from("<II", data, 56)
    offsets = [struct.unpack_from("<I", data, string_off + i * 4)[0]
               for i in range(string_count)]
    result = []
    for off in offsets:
        _, pos = uleb(data, off)  # UTF-16 length; descriptors are ASCII.
        end = data.find(b"\0", pos)
        if end < 0:
            raise ValueError("unterminated DEX string")
        result.append(data[pos:end].decode("utf-8", errors="replace"))
    return result


def classes_from_dex(data: bytes) -> list[str]:
    if len(data) < 112 or not data.startswith(b"dex\n"):
        raise ValueError("not a DEX file")
    strings = dex_strings(data)
    type_count, type_off = struct.unpack_from("<II", data, 64)
    type_strings = [struct.unpack_from("<I", data, type_off + i * 4)[0]
                    for i in range(type_count)]
    class_count, class_off = struct.unpack_from("<II", data, 96)
    found = []
    for i in range(class_count):
        class_idx = struct.unpack_from("<I", data, class_off + i * 32)[0]
        descriptor_idx = type_strings[class_idx]
        found.append(strings[descriptor_idx])
    return found


def main() -> int:
    if len(sys.argv) != 3:
        print("usage: dex_inventory.py INPUT.apk OUTPUT.txt", file=sys.stderr)
        return 2
    apk, output = Path(sys.argv[1]), Path(sys.argv[2])
    all_classes: set[str] = set()
    with zipfile.ZipFile(apk) as archive:
        dex_names = sorted(
            n for n in archive.namelist()
            if n == "classes.dex" or (
                n.startswith("classes") and n.endswith(".dex")
                and n[7:-4].isdigit()
            )
        )
        for name in dex_names:
            all_classes.update(classes_from_dex(archive.read(name)))
    output.write_text("".join(name + "\n" for name in sorted(all_classes)),
                      encoding="utf-8")
    print(f"DEX files: {len(dex_names)}")
    print(f"Defined classes: {len(all_classes)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
