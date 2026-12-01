# Single-APK JL-Mod + DoJa integration plan

## Product definition

Build exactly one modified JL-Mod APK for Android 4.4 / API 19. JL-Mod remains the app shell and Java ME runtime. Add DoJa i-appli support inside that same app. The PocketDoJa APK stored in this repository is an internal binary reference only, not a separate product or runtime dependency at install time.

## Core strategy

Adapt DoJa execution to JL-Mod's performance architecture: controlled render-thread ownership, efficient frame scheduling, bounded background work, resource caching, reusable buffers, and low-allocation hot paths. Preserve DoJa API behavior and keep the existing MIDP path intact.

## Phase 1 — audit the exact binaries and host source

- Inspect the two APKs stored in this repository.
- Use the JL-Mod source version that most closely matches the supplied v0.87.1 Remod Jafar APK; identify fork-specific differences before replacing the baseline.
- Reverse-engineer the exact PocketDoJa API 19 APK stored in this repository. Do not use public PocketDoJa source repositories.
- Inventory manifest, DEX, native libraries, renderer, loader, dependencies, package IDs and resource conflicts.

## Phase 2 — integration boundary

- JL-Mod owns the single application, launcher/library, lifecycle, settings and MIDP runtime.
- DoJa is an embedded runtime selected by JAM package type.
- Reuse JL-Mod host services through narrow adapters; do not launch or depend on a separate PocketDoJa app.
- Keep DoJa rendering semantics intact; use JL-Mod's render scheduling/threading patterns where compatible.

## Phase 3 — performance-oriented runtime adaptation

- Put GL work on one controlled render thread/context.
- Integrate DoJa frames with the host scheduler where safe; avoid duplicate busy render loops.
- Move archive scanning, DEX conversion and asset decoding off the UI and frame threads.
- Use bounded executors, cancellation, reusable buffers and per-game caches.
- Remove repeated decompression, allocation, texture uploads and redundant GL state changes in hot paths.
- Profile game update, CPU render submission, GPU wait/swap, asset loading, heap and thread stalls separately.
- Keep timing monotonic and avoid frame catch-up spirals after long stalls.
- Do not sacrifice DoJa rendering correctness to force use of JL-Mod's Mascot Capsule renderer.

## Phase 4 — one application and dual runtime

- Keep the JL-Mod package/application as the only installable APK.
- Add JAM import and companion JAR/SP discovery.
- Route Java ME packages to the original MIDP runtime.
- Route DoJa packages to the embedded DoJa runtime.
- Preserve physical keypad/navigation mapping on Nokia 6300 4G.
- Preserve API 19 compatibility and existing Java ME behavior.

## Phase 5 — validation

- Verify install/launch on Android 4.4.
- Run at least one ordinary Java ME title to catch regressions.
- Run a simple DoJa title, then Monster Hunter using mhi_9_ID.jam, mhi_9_ID.jar and mhi_9_ID.sp.
- Compare performance against the repository's PocketDoJa reference APK on the same hardware.
- Record FPS/frame-time percentiles, render/update breakdown, memory, load time and stalls.
- Do not call the build complete until the single APK is installable and both runtimes work.

## Current state

The repository currently contains reference APKs and earlier porting scaffolding, but not the JL-Mod Android source project or an integrated DoJa implementation. No modified single APK has been built yet. The next concrete step is to establish the JL-Mod source baseline matching the supplied APK and inspect the PocketDoJa APK binary directly.
