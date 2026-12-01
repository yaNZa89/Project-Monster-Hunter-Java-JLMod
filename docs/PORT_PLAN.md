# Single-APK JL-Mod + DoJa integration plan

## Product definition

Build exactly one modified JL-Mod APK. JL-Mod remains the application shell, scheduler, rendering host and Java ME runtime. DoJa games should be launched and managed like ordinary Java games from the user's perspective; DoJa-specific complexity is absorbed by an internal compatibility/translation layer.

## Non-negotiable compatibility requirements

- Preserve the supplied JL-Mod Universal APK's Android requirements. Its minimum is Android 4.0+ (API 14); do not raise minSdk or target SDK as a shortcut.
- Preserve Universal ABI coverage: armeabi-v7a, arm64-v8a, x86 and x86_64, to the extent present in the supplied baseline.
- Android 4.4 / API 19 is a test target, not the new minimum Android version.
- Keep existing JL-Mod Java ME behavior and settings compatible.

## Fixed binary inputs

Use the JL-Mod v0.87.1-250213 Universal Remod Jafar APK and the PocketDoJa API19 debug APK stored in this repository. The PocketDoJa APK is the sole DoJa implementation reference. Do not use a public PocketDoJa source checkout or another release APK.

## Core engineering principle: hide DoJa complexity behind JL-Mod

Do not merely embed PocketDoJa as a second Android app or expose its separate launcher/runtime workflow. Do not rewrite the game's gameplay or assets.

Create a DoJa compatibility layer whose public-facing game APIs preserve the class names, signatures, constants and behavioral contracts expected by DoJa bytecode, while its implementations delegate to JL-Mod-hosted services wherever semantics permit. Internally, normalize lifecycle, scheduling, input, audio, vibration, storage, timers, resource management and diagnostics to common JL-Mod services. A DoJa API facade may remain visible to game bytecode; the underlying implementation should use the host's ordinary execution and performance architecture.

This is API/runtime adaptation, not a blind renaming of DoJa APIs to MIDP. Where DoJa and MIDP semantics differ, preserve DoJa behavior in the adapter rather than silently substituting a non-equivalent MIDP method.

## Phase 1 — audit exact binaries and source baseline

- Inspect both APKs' package metadata, binary manifest, SDK declarations, activities, permissions, DEX files, native libraries and ABIs.
- Match the JL-Mod source baseline as closely as possible to the supplied Remod Jafar APK, including fork-specific changes.
- Reverse-engineer the repository PocketDoJa APK's DoJa classes, loader/DEX conversion, renderer, resources and Android dependencies.
- Build a DoJa API inventory from the actual Monster Hunter JAR and the reference APK; classify each API as directly reusable, adaptable, requiring a dedicated implementation, or unsupported.

## Phase 2 — one host execution model

- JL-Mod owns the single application, launcher/library, lifecycle, settings, render surface, frame scheduler, event dispatch and Java ME runtime.
- A JAM package is recognized by the normal JL-Mod import/launch flow and resolved to its companion JAR and optional SP.
- The DoJa compatibility layer creates a game session inside the JL-Mod process and routes it through host lifecycle and services.
- Existing MIDP packages continue through the original MIDP path without behavior changes.
- Keep DoJa class loading and any required bytecode/DEX transformation isolated, deterministic and cached; never perform conversion on the UI or frame thread.

## Phase 3 — API normalization

- Preserve DoJa-facing API contracts required by game bytecode, including lifecycle, application parameters, graphics, image/sprite handling, sound, timers, input, storage and ScratchPad-like persistence.
- Map equivalent functions to common JL-Mod services; implement semantic differences explicitly in DoJa adapters.
- Do not assume DoJa is just MIDP with different package names.
- Preserve the DoJa graphics model and rendering results. Route drawing commands through a JL-Mod-managed renderer/backend, with a dedicated DoJa Graphics3D implementation where needed. Do not replace DoJa Graphics3D with Mascot Capsule APIs merely because JL-Mod supports Mascot Capsule.
- Convert JAM/JAR/SP handling into a single game-install/session abstraction so users do not manage separate DoJa tools.

## Phase 4 — performance-oriented execution

- Use one controlled GL context/render-thread ownership model.
- Integrate DoJa frame execution with host scheduling where safe; avoid duplicate busy render loops.
- Move archive scanning, DEX conversion, class verification and asset decoding off UI and frame threads.
- Use bounded executors, cancellation, reusable buffers and per-game caches.
- Reduce repeated decompression, allocation, texture uploads, archive lookups and redundant GL state changes in hot paths.
- Keep audio, vibration, timers and game callbacks correctly scheduled independently of rendering.
- Profile game update, CPU render submission, GPU wait/swap, asset loading, heap and thread stalls separately.

## Phase 5 — controls and compatibility

- Preserve physical keypad/navigation mapping on Nokia 6300 4G, including key-down/key-up order and repeat behavior.
- Preserve JL-Mod's existing virtual controls and configuration behavior.
- Preserve the baseline Android minimum and Universal ABI coverage. API19 is an explicit test target, not the app minimum.
- Support user-selected folders containing the JAM and its related JAR/SP files.

## Phase 6 — validation

- Verify installation on Android 4.0+ compatibility environments, including Android 4.4/API 19.
- Run ordinary Java ME titles to detect regressions.
- Run a simple DoJa title, then Monster Hunter using mhi_9_ID.jam, mhi_9_ID.jar and mhi_9_ID.sp.
- Compare the same DoJa workload against the repository PocketDoJa APK on the same device.
- Record frame-time percentiles, update/render breakdown, memory, loading time, class-loading/DEX conversion time and stalls.
- Do not call the build complete until one JL-Mod-based APK is installable and both MIDP and DoJa paths work.

## Current state

The repository contains reference APKs and test assets, but no integrated DoJa compatibility layer or modified single APK has been built. The next concrete step is binary audit of the two supplied APKs and an API inventory from the Monster Hunter JAR, followed by implementation of the host adapters.