# Single-APK JL-Mod + DoJa integration plan

## Product definition

Build exactly one modified JL-Mod APK. JL-Mod remains the application shell and Java ME runtime; DoJa i-appli support is embedded in that same app.

## Non-negotiable compatibility requirements

- Preserve the supplied JL-Mod Universal APK's Android requirements. Its minimum is Android 4.0+ (API 14); do not raise minSdk or target SDK as a shortcut.
- Preserve the Universal ABI coverage: armeabi-v7a, arm64-v8a, x86 and x86_64, to the extent present in the supplied baseline.
- Android 4.4 / API 19 is a test target, not the new minimum Android version.
- Keep existing JL-Mod Java ME behavior and settings compatible.

## Fixed binary inputs

Use the JL-Mod v0.87.1-250213 Universal Remod Jafar APK and the PocketDoJa API19 debug APK stored in this repository. The PocketDoJa APK is the sole DoJa implementation reference. Do not use a public PocketDoJa source checkout or another release APK.

## Phase 1 — audit exact binaries and source baseline

- Inspect both APKs' package metadata, binary manifest, SDK declarations, activities, permissions, DEX files, native libraries and ABIs.
- Match the JL-Mod source baseline as closely as possible to the supplied Remod Jafar APK, including fork-specific changes.
- Reverse-engineer the repository PocketDoJa APK's DoJa classes, loader/DEX conversion, renderer, resources and Android dependencies.

## Phase 2 — integration boundary

- JL-Mod owns the single application, launcher/library, lifecycle, settings and MIDP runtime.
- DoJa is an embedded runtime selected by JAM package type.
- Do not launch or depend on a separate PocketDoJa app.
- Reuse JL-Mod host services through narrow adapters. Preserve DoJa graphics semantics; use JL-Mod's scheduling and threading patterns where compatible.

## Phase 3 — performance-oriented runtime adaptation

- Put GL work on one controlled render thread/context.
- Integrate DoJa frames with host scheduling where safe; avoid duplicate busy render loops.
- Move archive scanning, DEX conversion and asset decoding off the UI and frame threads.
- Use bounded executors, cancellation, reusable buffers and per-game caches.
- Reduce repeated decompression, allocation, texture uploads and redundant GL state changes in hot paths.
- Profile game update, CPU render submission, GPU wait/swap, asset loading, heap and thread stalls separately.
- Keep DoJa timing and rendering behavior correct; do not force Mascot Capsule rendering onto DoJa.

## Phase 4 — one app, dual runtime

- Keep JL-Mod's existing package/application and only one installable APK.
- Add JAM import and companion JAR/SP discovery.
- Route Java ME packages to the original MIDP runtime.
- Route DoJa packages to the embedded DoJa runtime.
- Preserve physical keypad/navigation mapping on Nokia 6300 4G.
- Preserve the baseline Android minimum and Universal ABI coverage. Test explicitly on Android 4.4/API 19.

## Phase 5 — validation

- Verify installation on Android 4.0+ compatibility environments, including Android 4.4/API 19.
- Run an ordinary Java ME title to catch regressions.
- Run a simple DoJa title, then Monster Hunter using mhi_9_ID.jam, mhi_9_ID.jar and mhi_9_ID.sp.
- Compare performance against the repository PocketDoJa APK on the same hardware.
- Record frame-time percentiles, render/update breakdown, memory, loading time and stalls.
- Do not call the build complete until one JL-Mod-based APK is installable and both runtimes work.

## Current state

The repository contains reference APKs and test assets, but no integrated DoJa implementation or modified single APK has been built. The next concrete step is to establish the source baseline matching the supplied JL-Mod Remod Jafar APK and inspect the PocketDoJa APK binary directly.
