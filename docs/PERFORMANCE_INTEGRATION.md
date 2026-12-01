# Single-APK JL-Mod + DoJa performance integration

## Release shape

Deliver exactly one installable APK: a modified JL-Mod application. PocketDoJa remains an internal reference binary only and is not a second app in the deliverable.

## Performance direction

Use JL-Mod's architecture and performance practices as the host standard. Do not merely embed PocketDoJa's Android application or run it as a second Activity/process. Bring the DoJa runtime into the JL-Mod process and adapt its execution to the host's lifecycle, scheduling, rendering and resource-management patterns.

### 1. Rendering and frame loop

- Keep all GL calls on one well-defined render thread with a current EGL context.
- Avoid creating a second continuously-running render loop if the DoJa renderer can be driven by the host frame scheduler.
- Reuse the host surface/frame lifecycle where safe; isolate GL state and renderer ownership to prevent MIDP regressions.
- Avoid redundant bitmap/texture uploads and repeated shader/program setup.
- Cache immutable textures, decoded resources and reusable buffers; release per-game resources on exit.
- Measure CPU submission time, GPU/frame wait, swap time and frame pacing separately.
- Do not force a target FPS unsupported by the device; use measured frame pacing and avoid busy-wait loops.

### 2. Game and runtime threads

- Separate game logic, resource loading and rendering only where the runtime requires it.
- Use bounded executors and explicit cancellation on pause/exit; never create a thread per resource or frame.
- Do not block the UI thread on DEX conversion, archive scans, asset decoding or GL work.
- Avoid serializing unrelated work behind one long-running task.
- Keep class loading and DEX conversion out of the gameplay frame path; cache generated output safely per game/version.

### 3. Memory and asset loading

- Reuse byte buffers and temporary arrays in hot paths.
- Avoid per-frame object creation, repeated archive lookups and redundant decompression.
- Stream large assets where practical; use bounded caches with explicit eviction.
- Keep texture formats and dimensions appropriate to the target GPU/memory budget.
- Track Java heap, native heap, texture residency and peak load-time allocation separately.

### 4. Input and timing

- Forward physical keypad events without polling or blocking the render thread.
- Preserve key down/up ordering and repeat behavior.
- Use monotonic time for frame/game timing and prevent catch-up spirals after stalls.
- Keep audio, vibration and timers independent of render scheduling.

### 5. API and device constraints

- Preserve Android 4.4 / API 19 compatibility.
- Keep the app process and package as JL-Mod; integrate DoJa selection inside the same launcher/library.
- Do not add an external PocketDoJa APK dependency or a second installable product.
- Keep the existing Java ME execution path intact.

## JL-Mod performance techniques to audit and adapt

Inspect the actual JL-Mod source corresponding as closely as possible to the repository's baseline APK, especially:
- render-thread ownership and EGL lifecycle;
- M3G/Mascot 3D command execution and render queue;
- native GLES/JNI helpers and reusable native buffers;
- single-threaded GL access and synchronization;
- event queue behavior and key event filtering;
- image/texture decode and caching paths;
- sound/player worker management.

Use these as architectural patterns, not as permission to route DoJa graphics through Mascot Capsule APIs. DoJa Graphics3D semantics and asset formats must remain correct.

## Performance instrumentation

Add optional lightweight diagnostics for:
- total frame time and frame-time percentiles;
- game logic/update time;
- render submission and GL swap time;
- resource decode/upload time;
- DEX conversion/class loading time;
- Java/native heap high-water marks;
- cache hits/misses and texture count;
- dropped/late frames and thread stalls.

Instrumentation must be disabled or low-overhead in normal release builds.

## Required verification

1. Build one JL-Mod-based APK with both runtimes.
2. Confirm a regular Java ME game still runs.
3. Confirm a simple DoJa app launches.
4. Run Monster Hunter with the repository's JAM/JAR/SP package.
5. Compare the same DoJa workload against the reference PocketDoJa APK on the same device.
6. Confirm that performance changes improve measured bottlenecks without changing game behavior.

Do not claim an optimization is successful from code inspection alone. Report actual measurements and device test results.
