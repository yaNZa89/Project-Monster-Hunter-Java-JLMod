# JL-Mod host with integrated DoJa runtime

## Objective

Extend the supplied JL-Mod Universal application into a dual-runtime emulator while preserving its existing Java ME behavior and Android requirements. Deliver one modified JL-Mod APK only.

## Compatibility baseline

Preserve the supplied JL-Mod Universal baseline: Android 4.0+ (API 14 minimum) and its existing supported ABIs (armeabi-v7a, arm64-v8a, x86 and x86_64). Do not raise minSdk or target SDK. Android 4.4/API 19 is a device test target, not the new minimum.

## Fixed DoJa reference

Use only the PocketDoJa API19 APK committed to this repository. Do not use public PocketDoJa source repositories or another release APK. Inspect its binary manifest, DEX, resources, native libraries and runtime behavior.

## High-level structure

    One Android application (JL-Mod baseline)
      |
      +-- JL-Mod shell, library, settings and lifecycle
      +-- Existing MIDP/CLDC runtime (preserved)
      +-- Runtime selection
            +-- Java ME package -> existing MIDP launch path
            +-- DoJa JAM package -> embedded DoJa runtime
                                  +-- JAM parser
                                  +-- DoJa lifecycle/API
                                  +-- DoJa class loading / DEX bridge
                                  +-- DoJa graphics and GLES
                                  +-- JAR/SP resource provider
                                  +-- DoJa input/audio/timer services

## Host adapter

Provide lifecycle, storage, render surface, frame scheduling, key events, audio/vibration and diagnostics through a narrow adapter.

## Package resolver

Resolve a selected JAM file, its declared application class, companion JAR and optional SP. Validate descriptors and paths. Support user-selected game directories.

## DoJa runtime and graphics

Reconstruct/adapt the runtime from the repository APK. Keep unrelated PocketDoJa Android UI out of JL-Mod. Reuse JL-Mod scheduling/threading patterns where safe, but do not substitute Mascot Capsule APIs for DoJa graphics. Keep GL state/context ownership explicit.

## Input and storage

Translate Android physical keypad events to DoJa events while preserving JL-Mod MIDP mappings. Keep file access compatible with the baseline Android versions.

## Integration rule

Prefer the least invasive working adapter. Do not rewrite JL-Mod's MIDP engine. Do not alter baseline SDK requirements or ABI coverage. Preserve applicable component notices.
