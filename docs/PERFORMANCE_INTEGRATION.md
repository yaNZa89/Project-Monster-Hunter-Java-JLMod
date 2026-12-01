# JL-Mod-native DoJa emulator performance

## Scope

This phase optimizes and integrates the emulator runtime itself. No specific game package is required or analyzed. The product remains one modified JL-Mod Universal APK, preserving the original Java ME path and Android/ABI requirements.

## Runtime and scheduling

- Use JL-Mod's lifecycle, event queue and scheduling architecture as the host.
- Define bounded worker pools for class loading, package inspection and resource preparation.
- Keep conversion and verification off UI and render threads.
- Use cancellation on pause, exit and failed launch.
- Avoid per-frame tasks, thread-per-timer designs, busy waits and unbounded queues.

## Rendering

- Maintain one well-defined EGL/GL context owner.
- Integrate DoJa frame callbacks with host frame scheduling; avoid competing render loops.
- Reuse the host backend where semantics match through explicit DoJa-facing adapters.
- Preserve DoJa 2D/3D API behavior and resource lifecycle.
- Reuse render buffers and cached state; avoid redundant texture uploads and shader/program setup.
- Separate CPU callback time, render submission, GPU wait and swap/frame pacing in instrumentation.

## Memory and resource services

- Define generic per-session resource ownership and cleanup.
- Use bounded caches with explicit eviction.
- Reuse temporary buffers and reduce allocation in hot paths.
- Keep package/archive access behind a resource provider; do not repeatedly scan archives from callbacks.
- Track Java heap, native heap, graphics resources and peak startup allocation independently.

## Input and platform services

- Forward physical and virtual key events without blocking render.
- Preserve key down/up order and repeat behavior.
- Bridge audio, vibration, timers and persistent storage through lifecycle-safe host services.
- Use monotonic timing and prevent catch-up spirals after pauses/stalls.

## Instrumentation

Record runtime startup phases, class load/verification duration, queue depth, callback duration, frame-time percentiles, render submission/swap time, cache hit/miss rates, memory high-water marks, dropped frames and thread stalls.

## Status

No performance improvement is claimed until the runtime is implemented and measured. Game-specific profiling is deferred to a later compatibility phase.
