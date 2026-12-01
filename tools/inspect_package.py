#!/usr/bin/env python3
"""Read-only inventory for the Monster Hunter DoJa source package.

Usage:
  python3 tools/inspect_package.py mhi_9_ID.jar mhi_9_ID.sp

This does not extract, modify, or redistribute game assets.
"""
import hashlib
import sys
import zipfile
from pathlib import Path


def sha256(path):
    h = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def inspect(path):
    print("\n==", path, "==")
    print("bytes:", path.stat().st_size)
    print("sha256:", sha256(path))
    data = path.read_bytes()
    print("first 32 bytes:", data[:32].hex(" "))
    print("non-zero bytes:", sum(1 for b in data if b))
    if zipfile.is_zipfile(path):
        with zipfile.ZipFile(path) as archive:
            print("ZIP entries:", len(archive.infolist()))
            for item in archive.infolist():
                print(
                    f"{item.filename}\t{item.file_size}\t"
                    f"compressed={item.compress_size}\t"
                    f"crc32={item.CRC:08x}"
                )
            bad = archive.testzip()
            print("CRC test:", "PASS" if bad is None else "FAIL: " + bad)
    else:
        print("ZIP: no (opaque/custom package; further format analysis required)")


def main():
    if len(sys.argv) < 2:
        raise SystemExit("Supply one or more package paths.")
    for arg in sys.argv[1:]:
        path = Path(arg)
        if not path.is_file():
            raise SystemExit(f"File not found: {path}")
        inspect(path)


if __name__ == "__main__":
    main()
