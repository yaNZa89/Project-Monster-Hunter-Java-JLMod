# JL-Mod + DoJa Runtime (Android API 19)

This repository now targets a single JL-Mod-based Android application with an integrated DoJa runtime. It is no longer a Monster Hunter-to-Java-ME porting project.

## Project goal

Keep JL-Mod as the Java ME emulator and application shell, then integrate the DoJa runtime used by PocketDoJa so the same app can launch both Java ME applications through JL-Mod's existing MIDP/CLDC runtime and DoJa i-appli games through an embedded OpenDoJa-derived runtime.

Primary Android target: Android 4.4 / API 19, including testing on Nokia 6300 4G. The supplied JL-Mod APK is the baseline reference; the PocketDoJa API 19 APK stored in this repository is the sole DoJa implementation/reference to inspect. Do not use or depend on any public PocketDoJa source repository.

## Repository reference binaries

- JL-Mod v0.87.1 Remod Jafar ARM Universal APK — JL-Mod baseline.
- PocketDoJa-legacy-v1.3.0a-api19-debug.apk — user's replacement PocketDoJa API 19 APK.
- mhi_9_ID.jam, mhi_9_ID.jar, mhi_9_ID.sp — Monster Hunter i for SH test package. Keep game files separate from emulator source and do not redistribute copyrighted content.

## Integration strategy

Do not merge APK files by ZIP extraction, copy activities blindly, or rename packages. Work from source code and integrate runtime components:

1. Audit JL-Mod source, build configuration, Android minimum SDK, Java/Gradle versions, activity lifecycle, storage access, input and rendering ownership.
2. Reverse-engineer the exact PocketDoJa API 19 APK stored in this repository. Identify its DoJa runtime classes, DEX conversion utilities, GLES renderer, resource loading and Android-specific dependencies directly from the APK.
3. Choose the smallest integration seam: keep JL-Mod's launcher/library and MIDP engine intact; add a DoJa package detector/launcher and a separately isolated DoJa runtime module.
4. Reconcile dependencies, manifest declarations, resources, native libraries, Android support APIs and package conflicts.
5. Preserve Android API 19 compatibility. Replace APIs newer than 19 only where needed; do not raise minSdk to make integration easier.
6. Add JAM + matching JAR + optional SP import, validation and launch flow.
7. Route physical keypad/navigation input to the active runtime. Keep Java ME behavior unchanged.
8. Build and test both a known Java ME title and a DoJa title. Monster Hunter is the primary DoJa compatibility test. The release deliverable is one modified JL-Mod APK; PocketDoJa is only an internal reference binary and is not installed alongside it.

## Runtime architecture

- JL-Mod shell: application lifecycle, library, settings, file selection and Java ME launch.
- MIDP runtime: existing JL-Mod implementation, unchanged unless integration requires a narrow shared interface.
- DoJa runtime: OpenDoJa-derived classes and DoJa API implementation isolated behind a runtime adapter.
- Game package layer: identify JAM/JAR/SP sets, parse descriptors, manage game-specific configuration and storage.
- Graphics/input bridge: connect DoJa rendering and key events to Android/JL-Mod surfaces without breaking MIDP rendering or keypad handling.

Prefer a separate rendering surface/context for DoJa if sharing JL-Mod's renderer would require invasive changes. Reuse host services only through explicit interfaces.

## Compatibility and acceptance criteria

- APK installs and launches on Android 4.4/API 19.
- Existing Java ME games still install and run as before.
- DoJa JAM packages can be selected and their matching JAR/SP files resolved.
- A DoJa test application launches without crashing.
- Monster Hunter progresses beyond startup and displays its actual 3D scene.
- Nokia 6300 4G navigation/keypad controls work.
- No claim of compatibility or performance until verified on device.

## Current status

The repository contains the two APK reference binaries, Monster Hunter test files, and earlier MIDlet/porting scaffolding. No single modified JL-Mod + DoJa APK has been built yet. The earlier Monster Hunter MIDlet scaffold is obsolete for the new project goal and is retained only as historical material until the integration work replaces it.

## Upstream projects

- JL-Mod: https://github.com/woesss/JL-Mod
- OpenDoJa: https://github.com/GrenderG/openDoJa

## Performance target

The DoJa runtime must follow JL-Mod-style execution patterns: one controlled GL/render thread, host-driven frame scheduling where safe, bounded background workers, asynchronous DEX/resource loading, reusable buffers, resource/texture caching, and minimal allocation in frame-critical paths. Preserve DoJa rendering semantics rather than substituting JL-Mod's Mascot Capsule implementation. See [Performance Integration](docs/PERFORMANCE_INTEGRATION.md).
