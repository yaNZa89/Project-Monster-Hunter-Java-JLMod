# JL-Mod + DoJa Runtime

A single modified JL-Mod Universal APK with an integrated DoJa runtime. The current development phase is emulator-first: implement the DoJa platform inside JL-Mod independently of any particular game package.

## Project rules

- JL-Mod remains the only application and the only deliverable APK.
- Preserve the supplied JL-Mod Universal build's Android requirements and ABI coverage. Do not raise minSdk, target SDK, or narrow supported ABIs.
- Preserve the existing Java ME runtime and its behavior.
- Use the supplied JL-Mod Remod Jafar APK as the behavioral/reference baseline and the pinned JL-Mod source as the editable foundation.
- Use the PocketDoJa API19 APK stored in this repository as a binary reference for DoJa runtime behavior. Do not depend on public PocketDoJa source repositories or another PocketDoJa release.
- Do not use any individual game package as an implementation prerequisite. Game files are deferred until the emulator runtime is ready for compatibility testing.
- Adapt DoJa execution to JL-Mod's lifecycle, event, rendering, audio, storage and performance architecture.

## Reference inputs

- JL-Mod v0.87.1-250213 Universal Remod Jafar APK.
- Pinned JL-Mod source revision.
- PocketDoJa legacy v1.3.0a API19 debug APK (binary reference only).

## Architecture

- JL-Mod shell: the only application lifecycle, library, settings, file selection and launch entry point.
- Existing MIDP runtime: preserved.
- DoJa runtime: a new emulator subsystem integrated into the same process and host services.
- Runtime selection: existing MIDP packages retain their current path; DoJa support is added as a platform capability, not as a game-specific patch.

## Development order

1. Audit JL-Mod source and exact reference APK behavior.
2. Map the DoJa runtime architecture and API surface from the supplied PocketDoJa APK.
3. Implement a game-independent DoJa application lifecycle and class/runtime bridge.
4. Integrate common host services: event queue, input, audio, vibration, storage, timers and diagnostics.
5. Integrate DoJa 2D and 3D graphics with JL-Mod's rendering infrastructure.
6. Add generic JAM/JAR/SP package support after the runtime foundation is in place.
7. Validate with multiple independent DoJa titles only after the emulator milestone is ready.

## Performance direction

Follow JL-Mod-style execution patterns: controlled GL/render-thread ownership, efficient frame scheduling, bounded background work, reusable buffers, resource/texture caching, and minimal allocation in frame-critical paths. Preserve DoJa API behavior while reusing host backends where semantics match.

See [DoJa Adapter Integration Map](docs/DOJA_ADAPTER_INTEGRATION_MAP.md), [DoJa Runtime Integration Design](docs/DOJA_RUNTIME_INTEGRATION_DESIGN.md), [Supplied Reference APK Binary Audit](docs/REFERENCE_APK_BINARY_AUDIT.md), [JL-Mod Source Baseline Audit](docs/JLMOD_SOURCE_BASELINE.md), [JL-Mod Runtime Audit](docs/JLMOD_RUNTIME_AUDIT.md), [Port Plan](docs/PORT_PLAN.md), [DoJa API Translation Strategy](docs/DOJA_API_TRANSLATION.md), [Performance Integration](docs/PERFORMANCE_INTEGRATION.md), and [Architecture](docs/REWRITE_ARCHITECTURE.md).

## Current status

The pinned JL-Mod source and both supplied reference APKs have been audited at manifest, native-library, DEX-count and class-inventory level. A successful CI pass decompiled all 42 selected PocketDoJa runtime/API classes and identified the JAM/Dex pipeline, desktop host dependencies, renderer host seam, independent EGL ownership, DoJa 3D object model, input, scratchpad/storage and MLD audio contracts. The host mapping is documented in `docs/DOJA_ADAPTER_INTEGRATION_MAP.md`. An initial reflective DoJa host bridge, child-first DEX loader, direct-Bitmap frame view and DoJa-only MicroActivity branch have been added as a reproducible source overlay. PocketDoJa's JAM conversion path is wired to JL-Mod's existing dx 1.13 / ASM 9.6 toolchain through parent-first class resolution. A Universal debug APK has built successfully with minSdk 14, targetSdk 34 and all four ABIs; a no-game API19 instrumentation smoke test is now being run.
