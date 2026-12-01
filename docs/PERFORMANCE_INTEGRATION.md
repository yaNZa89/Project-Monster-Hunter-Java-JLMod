# Single-APK JL-Mod + DoJa performance integration

## Release shape and compatibility

Deliver exactly one installable APK: modified JL-Mod. PocketDoJa is an internal reference binary only.

Preserve the supplied JL-Mod Universal build's Android requirements and ABI coverage. The baseline is listed as Android 4.0+ (API 14 minimum), with armeabi-v7a, arm64-v8a, x86 and x86_64 support. Do not raise minSdk/target SDK or remove ABI support just to simplify integration. Android 4.4/API 19 is a test environment, not the product's minimum.

## Performance direction

Adapt the embedded DoJa runtime to JL-Mod's performance architecture. Do not simply embed PocketDoJa's Android application or run it as a second Activity/process.

### Rendering and frame loop

- Keep GL calls on one well-defined render thread with a current EGL context.
- Avoid a second continuously running render loop if DoJa can be driven by host frame scheduling.
- Reuse the host surface/frame lifecycle where safe; isolate GL state and renderer ownership to prevent MIDP regressions.
- Avoid redundant bitmap/texture uploads and repeated shader/program setup.
- Cache immutable textures, decoded resources and reusable buffers; release per-game resources on exit.
- Measure CPU submission time, GPU/frame wait, swap time and frame pacing separately.
- Avoid busy-wait loops and unsupported forced frame rates.

### Runtime threads

- Use bounded executors and explicit cancellation on pause/exit; never create a thread per resource or frame.
- Keep DEX conversion, archive scans and asset decoding off the UI and gameplay frame threads.
- Cache generated DEX output safely per game/version; do not run conversion repeatedly during gameplay.
- Avoid serializing unrelated work behind one long-running task.

### Memory and assets

- Reuse byte buffers and temporary arrays in hot paths.
- Avoid per-frame object creation, repeated archive lookups and redundant decompression.
- Use bounded caches with explicit eviction.
- Track Java heap, native heap, texture residency and peak load-time allocation separately.

### Input and timing

- Forward physical keypad events without polling or blocking the render thread.
- Preserve key down/up ordering and repeat behavior.
- Use monotonic time and prevent catch-up spirals after stalls.
- Keep audio, vibration and timers independent of render scheduling.

### JL-Mod performance patterns to audit

Inspect render-thread ownership, EGL lifecycle, M3G/Mascot rendering, native GLES/JNI helpers, reusable buffers, event queues, texture decode/caching and sound worker management. Adapt these as architectural patterns only; DoJa Graphics3D semantics remain separate.

## Instrumentation and validation

Collect frame-time percentiles, game update time, render submission/swap time, resource decode/upload time, DEX/class-loading time, Java/native heap high-water marks, cache hits/misses, dropped frames and thread stalls.

Compare the same DoJa workload against the repository PocketDoJa APK on the same device. Confirm ordinary MIDlets still run. Do not claim improvement without measurements.
