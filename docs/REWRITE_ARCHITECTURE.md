# JL-Mod-native DoJa compatibility architecture

## Objective

Extend the supplied JL-Mod Universal application into one dual-runtime emulator. To the user, DoJa titles should be installed, launched, controlled and managed like ordinary Java games in JL-Mod. DoJa-specific complexity belongs inside a compatibility layer, not in a second app or a separate user workflow.

Preserve the existing Java ME runtime, app identity, Android requirements and Universal ABI coverage. Deliver one modified JL-Mod APK only.

## Compatibility baseline

Preserve the supplied JL-Mod Universal baseline: Android 4.0+ (API 14 minimum) and its existing supported ABIs (armeabi-v7a, arm64-v8a, x86 and x86_64). Do not raise minSdk or targetSdk. Android 4.4/API 19 is a device test target, not the new minimum.

## Fixed DoJa reference

Use only the PocketDoJa API19 APK committed to this repository. Do not use public PocketDoJa source repositories or another release APK. Inspect its binary manifest, DEX, resources, native libraries and runtime behavior.

## Architecture

    One JL-Mod Android application
      |
      +-- Existing JL-Mod launcher/library/settings (unchanged in principle)
      +-- Package resolver
      |     +-- MIDP package -> existing MIDP loader
      |     +-- DoJa JAM -> resolve AppClass, JAR, optional SP and metadata
      |
      +-- Common JL-Mod host services
      |     +-- lifecycle / pause / resume / exit
      |     +-- frame scheduler and render surface
      |     +-- event queue and physical/virtual key input
      |     +-- audio / vibration / timers
      |     +-- storage / per-game persistence
      |     +-- diagnostics and resource ownership
      |
      +-- DoJa compatibility runtime
            +-- DoJa API facades preserving required class contracts
            +-- DoJa lifecycle and application context
            +-- class loading / bytecode and DEX bridge
            +-- DoJa Graphics2D semantics
            +-- DoJa Graphics3D semantics and JL-Mod-managed GL backend
            +-- JAR/SP resource provider and ScratchPad-like storage
            +-- DoJa-to-host event, audio, timer and input adapters

## Key principle: normalize implementation, preserve API behavior

DoJa game bytecode must still resolve the DoJa class names, method signatures, constants and behavior it expects. Internally, adapters delegate to common JL-Mod services when equivalent. Where DoJa differs from MIDP, the adapter implements the DoJa contract explicitly. This is not a blind package rename or an assumption that every DoJa call has a MIDP equivalent.

The user-facing flow should be ordinary JL-Mod: choose/import the game, launch, play, pause/resume and exit. JAM/JAR/SP parsing, runtime setup, class loading, compatibility shims and resource bookkeeping remain internal.

## Graphics and performance

Use JL-Mod's proven host patterns for EGL ownership, serialized GL access, event dispatch, frame scheduling, worker management, reusable buffers and resource caching. DoJa 5.0's standard Graphics3D model is historically based on HI Corporation Mascot Capsule Micro 3D Edition v4, but the DoJa API contract is not interchangeable with JL-Mod's Mascot Capsule API. Audit the exact DoJa classes, methods, data formats and state semantics first. Reuse JL-Mod's Mascot/native rendering backend where the semantics match, and implement a DoJa-facing adapter for differences; never perform a blind API substitution.

Keep GL calls on a controlled render thread with a current context. Avoid duplicate frame loops, per-frame archive access, repeated decompression, repeated texture uploads and unbounded task/thread creation. Run conversion, verification and asset decoding away from UI and frame threads.

## Package resolver

Resolve a selected JAM file, its declared application class, companion JAR and optional SP. Validate descriptor values and paths, support user-selected game directories, and present one game entry in JL-Mod. Preserve DoJa application parameters and profile/version metadata needed by the title.

## Input, lifecycle and storage

Translate Android physical keypad and JL-Mod virtual-key events into DoJa events while preserving down/up order, repeats and expected key codes. Keep pause/resume/exit semantics consistent with the host while delivering the callbacks DoJa games expect. Provide isolated per-game persistent storage for SP/ScratchPad behavior.

## Integration rule

Prefer a JL-Mod-native compatibility runtime with narrow adapters. Do not rewrite game logic/assets, do not replace DoJa graphics semantics with unrelated MIDP/Mascot behavior, do not fork the app into two APKs, and do not alter baseline SDK requirements or ABI coverage. Preserve applicable component notices.

## Current implementation status

This document describes the target architecture, not a completed implementation. Binary audit, API coverage mapping, runtime implementation, build and device validation remain required.