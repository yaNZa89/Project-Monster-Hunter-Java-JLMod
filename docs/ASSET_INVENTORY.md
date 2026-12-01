# Asset inventory

## Exact source package in this repository

| File | Size | Notes |
|---|---:|---|
| `mhi_9_ID.jam` | 350 bytes | DoJa descriptor |
| `mhi_9_ID.jar` | 856,321 bytes | Original game package |
| `mhi_9_ID.sp` | 56,320 bytes | Supplemental package; custom/opaque format, not a ZIP |

Descriptor facts:
- Title: Monster Hunter i for SH
- AppClass: `main`
- Version: 1.0.0
- Profile: DoJa-5.0
- Target: SH904i
- Draw area: 240x320
- Copyright string: (C)CAPCOM

## JAR entry inventory

The current JAR contains 17 ZIP entries. All are DEFLATE-compressed.

| Entry | Uncompressed bytes |
|---|---:|
| a.class | 1,585 |
| b.class | 303,639 |
| c.class | 5,037 |
| d.class | 47,364 |
| main.class | 1,206 |
| enemy.dat | 45,278 |
| exceldata.dat | 63,523 |
| hitdata.dat | 5,548 |
| idata.dat | 73,137 |
| map.dat | 67,319 |
| mons.dat | 9,613 |
| pal.dat | 3,044 |
| SH903i.dat | 64,124 |
| sozai.dat | 5,415 |
| sset.dat | 9,283 |
| syokibugu | 51,836 |
| tdata.dat | 420,602 |

The classes and data files above are the current repository variant. The exact class and resource contents still need to be decoded and inspected before porting.

## Supplemental SP file

The current 56,320-byte SP file is not a ZIP archive. A byte-level check found 46,464 non-zero bytes, so it is not an empty placeholder. Its internal structure remains to be identified. Preserve the original bytes and investigate its header, offsets, and relationship to the JAR resources before attempting conversion.

## Important variant warning

A different earlier working copy was recorded as `mhi_9.jar` (854,515 bytes), `mhi_9.jam` (337 bytes), and `mhi_9.sp` (56,320 bytes). The current repository contains the `mhi_9_ID` variant with a larger JAR and different descriptor length. Do not assume the earlier extraction inventory or hashes apply to this copy. Re-run all inventory, extraction, and parser validation against the exact files in this repository before using prior results.

## Extraction and validation still required

- Extract every JAR entry and record SHA-256 and CRC values.
- Disassemble the five classes and map all DoJa API references.
- Identify resource container/index structures inside tdata.dat and other data files.
- Reverse-engineer the SP package and determine how it is loaded by the original game.
- Identify model, animation, texture, terrain, collision, audio, and gameplay data formats.
- Build fixtures and parser tests for each format.
- Keep copyrighted extracted data out of public Git history unless redistribution permission is confirmed.

## Local-only layout

Place extracted proprietary files under `private-assets/extracted/`. This directory is gitignored. Do not commit original game binaries or derived copyrighted assets publicly without authorization.

## Inspection helper

Run `python3 tools/inspect_package.py mhi_9_ID.jar mhi_9_ID.sp` locally for a repeatable read-only inventory and ZIP CRC check.
