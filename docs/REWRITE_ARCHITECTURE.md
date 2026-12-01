# JL-Mod host with integrated DoJa runtime

## Objective

Extend JL-Mod into a dual-runtime emulator while preserving its Java ME behavior. Add DoJa execution as an isolated subsystem. Android minimum target remains API 19.

## High-level structure

    Android application (JL-Mod base)
      |
      +-- Existing JL-Mod shell
      |     +-- Library / importer / settings
      |     +-- MIDP / CLDC runtime (keep working)
      |     +-- Existing Mascot Capsule support
      |
      +-- Runtime selection
            +-- Java ME package -> existing MIDP launch path
            +-- DoJa JAM package -> DoJa host adapter
                                  +-- JAM parser
                                  +-- DoJa lifecycle/API
                                  +-- DoJa class loading / DEX bridge
                                  +-- DoJa graphics and GLES
                                  +-- JAR/SP resource provider
                                  +-- DoJa input/audio/timer services

## Module boundaries

### Host adapter

A small interface isolates DoJa from JL-Mod internals:
- attach/detach application lifecycle;
- request/release render surface;
- receive normalized key events;
- open game resources safely;
- schedule frames and timers;
- route audio/vibration;
- report logs and crashes.

### Package resolver

Given a selected JAM file, resolve its declared application class and companion JAR, plus supplemental SP when required. Validate file sizes, paths and descriptors. Keep each game's files in one selected directory unless the descriptor explicitly defines another arrangement.

### DoJa runtime

Bring in the OpenDoJa-derived runtime from the exact PocketDoJa source revision. Avoid copying the entire PocketDoJa Android application if the runtime can be isolated. Keep Android UI/theme/library code out of the embedded module.

### Graphics

First try to reuse the DoJa renderer as-is behind a surface adapter. Do not assume JL-Mod's Mascot Capsule renderer is a substitute for DoJa Graphics3D; they expose different APIs and data models. Share an EGL/GLES context only if lifecycle and state ownership can be made safe. Otherwise use a separate context/surface for DoJa.

### Input

Translate Android key events into the DoJa key model while preserving JL-Mod's existing MIDP key behavior. Provide a configurable mapping for the Nokia 6300 4G physical navigation and keypad keys. Test key-down, key-up, repeat and softkey behavior.

### Storage

Use Android 4.4-compatible file access. Avoid relying on scoped storage or APIs introduced after API 19. Support user-selected game directories and resolve JAM/JAR/SP companions.

## Compatibility checklist

- Android manifest components, permissions, themes and authorities.
- Gradle plugin, JDK, Java bytecode and desugaring.
- DEX count, multidex setup and classloader assumptions.
- Duplicate packages, resources, native libraries and licenses.
- Activity lifecycle, orientation and back handling.
- EGL/GLES version, context ownership and surface recreation.
- File access, character encoding and path normalization.
- Audio, vibration, timers and thread shutdown.
- Physical keyboard mapping and focus behavior.

## Performance and stability

Keep the two runtime paths isolated. Avoid per-frame allocations in either engine. Track DoJa boot stages and frame timing separately. Record crashes with game identity, DoJa version, thread, exception and last resource loaded.

## Integration rule

Prefer the least invasive working adapter. Do not rewrite JL-Mod's MIDP engine, and do not rewrite OpenDoJa's DoJa APIs, unless testing proves a specific incompatibility. Keep upstream code/license notices intact.
