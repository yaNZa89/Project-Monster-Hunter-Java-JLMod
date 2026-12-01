# Asset inventory

## Package currently present in this repository

| File | Size | Notes |
|---|---:|---|
| mhi_9_ID.jam | 350 bytes | DoJa descriptor |
| mhi_9_ID.jar | 856,321 bytes | Original game package; size agrees with descriptor |
| mhi_9_ID.sp | 56,320 bytes | Supplemental package; size agrees with descriptor |

Descriptor facts:
- Title: Monster Hunter i for SH
- AppClass: main
- Version: 1.0.0
- Profile: DoJa-5.0
- Target: SH904i
- Draw area: 240x320
- Copyright string: (C)CAPCOM

## Important variant warning

A different earlier working copy was recorded as mhi_9.jar (854,515 bytes), mhi_9.jam (337 bytes), and mhi_9.sp (56,320 bytes). The current repository contains the mhi_9_ID variant with a larger JAR and different descriptor length. Do not assume the earlier extraction inventory or hashes apply to this copy. Re-run all inventory, extraction, and parser validation against the exact files in this repository before using prior results.

## Extraction and validation still required

- Enumerate every JAR entry and class.
- Identify resource containers and their index structures.
- Extract resources without modifying source files.
- Record SHA-256 and CRC values.
- Identify model, animation, texture, terrain, collision, audio, and gameplay data formats.
- Build fixtures and parser tests for each format.
- Keep copyrighted extracted data out of public Git history unless redistribution permission is confirmed.

## Local-only layout

Place extracted proprietary files under private-assets/extracted/. This directory is gitignored. Do not commit original game binaries or derived copyrighted assets publicly without authorization.
