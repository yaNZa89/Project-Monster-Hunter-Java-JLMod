# JL-Mod-native DoJa compatibility and performance

## Product shape

Deliver exactly one installable APK: modified JL-Mod. PocketDoJa is an internal reference binary only. DoJa games should behave like ordinary Java game entries in JL-Mod; users should not have to operate a second PocketDoJa app or manually manage runtime internals.

Preserve the supplied JL-Mod Universal build's Android requirements and ABI coverage. The baseline is Android 4.0+ (API 14 minimum), with armeabi-v7a, arm64-v8a, x86 and x86_64 support. Do not raise minSdk/targetSdk or remove ABI support. Android 4.4/API 19 is a test environment, not the product's minimum.

## Architecture rule

Build DoJa API facades/adapters that preserve the exact contracts required by game bytecode but delegate to JL-Mod host services wherever semantics match. Explicitly implement DoJa-specific behavior where it differs from MIDP. The aim is to normalize the internal implementation and execution model, not to pretend the APIs are identical.

## Rendering and frame loop

- Keep GL calls on one well-defined render thread with a current EGL context.
- Integrate DoJa frame execution with host frame scheduling where safe; avoid a second busy render loop.
- Reuse host surface/frame lifecycle where safe; isolate GL state and renderer ownership to prevent MIDP regressions.
- Implement DoJa Graphics2D/Graphics3D semantics on a JL-Mod-managed rendering backend. DoJa 5.0 Graphics3D is historically based on Mascot Capsule Micro 3D Edition v4, so JL-Mod's Mascot/native backend is a strong reuse candidate; however, its API is not a drop-in replacement. Preserve DoJa method, state, timing, resource and model-loading semantics through an explicit adapter.
- Avoid redundant bitmap/texture uploads and repeated shader/program setup.
- Cache immutable textures, decoded resources and reusable buffers; release per-game resources on exit.
- Measure CPU submission time, GPU/frame wait, swap time and frame pacing separately.

## Runtime and class loading

- Resolve JAM metadata, AppClass, JAR and optional SP as one package operation.
- Inspect the actual DoJa bytecode/API references before choosing a translation strategy.
- Preserve required DoJa class names and signatures through a compatibility class layer.
- Keep class loading, verification, any bytecode rewriting and DEX conversion deterministic and cached per game/version.
- Run archive scans, conversion and asset decoding off UI and gameplay frame threads.
- Use bounded executors and explicit cancellation on pause/exit; never create a thread per resource or frame.

## Memory and assets

- Reuse byte buffers and temporary arrays in hot paths.
- Avoid per-frame object creation, repeated archive lookups and redundant decompression.
- Use bounded caches with explicit eviction and per-game cleanup.
- Track Java heap, native heap, texture residency and peak load-time allocation separately.

## Input, timing and services

- Forward physical keypad events without polling or blocking the render thread; preserve key down/up ordering and repeat behavior.
- Normalize DoJa and MIDP event dispatch onto host queues while preserving each runtime's callback semantics.
- Use monotonic time and prevent catch-up spirals after stalls.
- Keep audio, vibration, timers and persistent storage isolated per game session and lifecycle-safe.

## Instrumentation and validation

Collect frame-time percentiles, game update time, render submission/swap time, resource decode/upload time, class-loading/DEX conversion time, Java/native heap high-water marks, cache hits/misses, dropped frames and thread stalls.

Compare the same DoJa workload against the repository PocketDoJa APK on the same device. Confirm ordinary MIDlets still run. Do not claim improvement without measurements.

## Status

This is the implementation target. No integrated runtime or modified APK is claimed complete until code is integrated, built, installed and validated.