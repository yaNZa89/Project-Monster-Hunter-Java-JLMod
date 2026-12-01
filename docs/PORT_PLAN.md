# JL-Mod + DoJa runtime integration plan

## Product definition

Produce one Android application based on JL-Mod that retains the existing Java ME emulator and adds DoJa i-appli execution. Target Android 4.4 / API 19. Do not convert each DoJa game into a MIDlet and do not rebuild Monster Hunter as a separate Java ME game.

## Guiding principle: minimum invasive integration

Keep the JL-Mod application shell and MIDP runtime intact. Integrate the smallest self-contained DoJa runtime layer that can load and execute JAM + JAR (+ SP) packages. Avoid merging APKs as archives and avoid rewriting either emulator wholesale.

## Phase 1 — establish exact source baselines

- Record the JL-Mod APK version, package name, min/target SDK, DEX count, bundled libraries, native libraries, manifest components and permissions.
- Record the PocketDoJa API 19 APK version, package name, min/target SDK, DEX count, bundled libraries, native libraries, manifest components and permissions.
- Locate and pin the exact source revisions corresponding to both reference APKs.
- Compare source and binary inventories; do not assume the checked-in PocketDoJa APK matches the latest public source.
- Inspect licenses and preserve upstream notices.

## Phase 2 — map integration boundary

JL-Mod owns:
- Android application entry points and lifecycle.
- Existing Java ME library/import/profile flow.
- MIDP/CLDC runtime and existing Mascot Capsule implementation.
- Device display and physical-key input behavior.

DoJa module owns:
- JAM descriptor parsing and validation.
- DoJa application lifecycle and API classes.
- DoJa-specific class loading / bytecode conversion if required by the runtime.
- DoJa graphics, audio, vibration, timers and resource APIs.
- SP/JAR resource resolution and per-game state.

Define a narrow host interface for:
- Activity/application context and lifecycle.
- Game storage and file access.
- Display surface and frame scheduling.
- Key events and orientation.
- Audio/vibration.
- Logging and crash reporting.

Do not let DoJa classes depend directly on JL-Mod implementation internals unless unavoidable.

## Phase 3 — API 19 compatibility pass

- Preserve minSdk 19.
- Audit Android framework calls and support libraries in both projects.
- Replace post-API-19 calls or guard them with API checks.
- Reconcile Gradle/Android Gradle Plugin/JDK requirements with a toolchain that can build API 19-compatible bytecode/resources.
- Check multidex and DEX method limits.
- Check Java language/desugaring features and runtime library dependencies.
- Check file picker/storage behavior on Android 4.4, including removable storage.
- Verify GLES 1.1 context creation and lifecycle on the target device.

## Phase 4 — smallest working integration

1. Add DoJa runtime as an isolated Gradle module or source package.
2. Resolve package/class/resource collisions and manifest requirements.
3. Add a game-type selector: Java ME continues through existing JL-Mod; DoJa launches through the DoJa adapter.
4. Add JAM import and companion JAR/SP discovery.
5. Launch a minimal DoJa sample first.
6. Add pause/resume, back, orientation and key forwarding.
7. Confirm an ordinary MIDlet still runs unchanged.

## Phase 5 — real game validation

Use the original Monster Hunter i for SH package as the first demanding DoJa test:
- mhi_9_ID.jam
- mhi_9_ID.jar
- mhi_9_ID.sp

Validate startup, resource loading, title/menu, transition into arena, 3D scene, animation, input and gameplay. Capture logs at every stage. Keep other DoJa samples as compatibility checks if available.

## Phase 6 — performance and release

Measure frame time, renderer cost, Java heap, allocation rate, texture/model loading, input latency and stability. Optimize only measured bottlenecks. Produce a reproducible APK build and test it on Android 4.4.

## Acceptance criteria

- Android API 19 installation and launch.
- Existing JL-Mod MIDP functionality preserved.
- JAM/JAR/SP DoJa package import works.
- Minimal DoJa application launches.
- Monster Hunter gets beyond startup and renders the real scene.
- Physical navigation/keypad controls work on Nokia 6300 4G.
- Logs and test evidence accompany each milestone.

## Important limitations

The repository currently contains APK reference binaries, not the full source trees for both applications. APK integration cannot be safely completed by simply copying files between archives. The exact source matching the supplied PocketDoJa API 19 APK must be identified before implementation. No integrated APK or successful runtime test exists yet.
