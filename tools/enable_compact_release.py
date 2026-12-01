#!/usr/bin/env python3
"""Make the minified emulator release installable with the standard debug key."""
from pathlib import Path
import sys

path = Path(sys.argv[1])
source = path.read_text(encoding="utf-8")
old = '''        release {
            isMinifyEnabled = true
            isShrinkResources = true
        }'''
new = '''        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // CI has no private release keystore; keep this test build installable.
            signingConfig = signingConfigs.getByName("debug")
        }'''
if new not in source:
    if old not in source:
        raise SystemExit("release build configuration anchor not found")
    source = source.replace(old, new, 1)
    path.write_text(source, encoding="utf-8")
print("Compact emulator release configured")
