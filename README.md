# JL-Mod + DoJa Runtime

A single modified JL-Mod APK that retains the existing Java ME emulator and adds an integrated DoJa i-appli runtime.

## Project rules

- JL-Mod remains the only application and the only deliverable APK.
- Preserve the supplied JL-Mod Universal build's Android requirements and ABI coverage. Do not raise minSdk, target SDK, or narrow supported ABIs as an integration shortcut.
- The supplied JL-Mod build targets Android 4.0+ (API 14 minimum); Android 4.4 / API 19 is one of the physical test environments, not the new minimum requirement.
- Preserve the existing Java ME runtime and its behavior.
- Add DoJa execution for JAM + companion JAR + optional SP packages.
- Use only the PocketDoJa API 19 APK stored in this repository as the DoJa binary reference. Do not depend on public PocketDoJa source repositories or another PocketDoJa release.
- Adapt DoJa runtime execution to JL-Mod's performance architecture without replacing DoJa graphics semantics with Mascot Capsule APIs.

## Reference inputs

- JL-Mod v0.87.1-250213 Universal Remod Jafar APK.
- PocketDoJa legacy v1.3.0a API19 debug APK.
- Monster Hunter test package: mhi_9_ID.jam, mhi_9_ID.jar, mhi_9_ID.sp.

## Architecture

- JL-Mod shell: the only application lifecycle, library, settings, file selection and launch entry point.
- MIDP runtime: existing JL-Mod implementation, preserved.
- DoJa runtime: implementation inspected and adapted from the repository's PocketDoJa API19 APK, embedded behind a runtime adapter.
- Runtime selection: MIDP packages use the existing JL-Mod path; JAM packages use the DoJa path.

## Performance direction

Follow JL-Mod-style execution patterns: controlled GL/render-thread ownership, efficient frame scheduling, bounded background work, asynchronous DEX/resource loading, reusable buffers, resource/texture caching, and minimal allocation in frame-critical paths. Preserve DoJa rendering semantics.

See [JL-Mod Source Baseline Audit](docs/JLMOD_SOURCE_BASELINE.md), [Port Plan](docs/PORT_PLAN.md), [DoJa API Translation Strategy](docs/DOJA_API_TRANSLATION.md), [Performance Integration](docs/PERFORMANCE_INTEGRATION.md), and [Architecture](docs/REWRITE_ARCHITECTURE.md).

## Current status

The repository pins the closest matching public JL-Mod source revision (2025-02-13), includes manual workflows for auditing both reference APK binaries and the exact Monster Hunter DoJa package, and documents the DoJa-to-JL-Mod compatibility strategy. The Jafar-specific source delta and PocketDoJa binary internals still need extraction/audit. No DoJa integration or modified APK has been built yet; no performance improvement or device test is claimed.
