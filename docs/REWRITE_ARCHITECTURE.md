# JL-Mod-native DoJa emulator architecture

## Objective

Extend JL-Mod into one dual-platform emulator. Users should launch DoJa applications through JL-Mod's ordinary library and game session flow. DoJa-specific complexity is internal to a reusable runtime. This architecture must be designed independently of Monster Hunter or any one game.

Preserve the existing Java ME runtime, app identity, Android requirements and Universal ABI coverage. Deliver one modified JL-Mod APK only.

## Reference boundaries

- Supplied JL-Mod Remod Jafar APK: behavioral baseline.
- Pinned JL-Mod source: editable foundation; audit fork differences before replacing anything.
- Supplied PocketDoJa APK: binary reference for DoJa implementation behavior.
- Game packages are excluded from the current development phase.

## Host architecture

    One JL-Mod Android application
      |
      +-- Existing JL-Mod launcher / library / settings
      +-- Runtime selector
      |     +-- Existing MIDP path (unchanged)
      |     +-- DoJa application path
      |
      +-- Common host services
      |     +-- lifecycle and game-session management
      |     +-- frame scheduler and render surface
      |     +-- event queue and physical/virtual input
      |     +-- audio and vibration
      |     +-- storage and preferences
      |     +-- timers and worker scheduling
      |     +-- diagnostics and resource ownership
      |
      +-- DoJa emulator subsystem
            +-- DoJa application context and lifecycle
            +-- DoJa API facade / compatibility classes
            +-- class loader and bytecode execution bridge
            +-- DoJa 2D graphics implementation
            +-- DoJa 3D graphics implementation / backend adapter
            +-- image, font, sound and resource services
            +-- persistent storage and device/profile services
            +-- JAM/JAR/SP package provider

## Runtime design rules

1. JL-Mod owns the Android process, application lifecycle, launcher, settings, render surface and host services.
2. MIDP remains on its current code path. DoJa is a separate platform runtime within the same application, not a MIDP rewrite.
3. The DoJa API facade preserves public class contracts and observable behavior. Internal implementations delegate to JL-Mod services only when semantics match.
4. Runtime classes must not depend on one game's classes, resources, identifiers or hardcoded behavior.
5. Package parsing and class loading are generic runtime capabilities, not game-specific patches.
6. Keep class loading, verification and any bytecode transformation deterministic, cached and off the UI/frame threads.

## Threading and rendering

- Define explicit ownership for UI, event, game callback, worker and GL/render threads.
- Keep GL operations on the controlled host render thread with a current context.
- Integrate DoJa frame pacing with JL-Mod scheduling; avoid a second busy render loop.
- Use bounded executors and cancellation; do not spawn unbounded threads for timers or resources.
- Reuse buffers and avoid allocations in frame-critical code.
- Cache immutable resources with bounded lifetime and explicit per-session cleanup.
- Instrument callback duration, render submission, GPU wait/swap, load time, memory and stalls.

## 2D / 3D backend

DoJa 5.x 3D graphics has a historical relationship to Mascot Capsule Micro 3D Edition v4. JL-Mod's Mascot/native backend is therefore a candidate for reuse, not an excuse to substitute APIs blindly. First inspect the reference DoJa implementation and JL-Mod backend, then implement a DoJa-facing adapter that preserves DoJa method signatures, state, object lifecycle, coordinate systems, resource formats and rendering behavior.

## Platform services

- Input: preserve key-down/key-up ordering, repeat semantics and DoJa key codes through the host event architecture.
- Audio/vibration: bridge to existing host services with lifecycle-safe playback and cancellation.
- Storage: provide per-application persistent storage and the DoJa scratchpad contract.
- Timers: map to monotonic host scheduling with no busy waits or catch-up spirals.
- Package provider: generic JAM/JAR/SP discovery and validation, independent of any particular game.
- Diagnostics: record startup phases, exceptions, thread stalls and resource failures.

## Implementation sequence

1. Source and binary audit of JL-Mod and PocketDoJa.
2. Runtime subsystem inventory and host-service mapping.
3. DoJa session/lifecycle and class execution bridge.
4. Input, event queue, timer, audio, vibration and storage adapters.
5. 2D graphics and image/font services.
6. 3D graphics/backend adapter.
7. Generic package resolver and import flow.
8. Emulator-level tests and one universal APK build.
9. Independent game compatibility tests (later phase).

## Status

This is the target architecture, not a completed implementation. No DoJa runtime or modified APK has been built or device-tested.
