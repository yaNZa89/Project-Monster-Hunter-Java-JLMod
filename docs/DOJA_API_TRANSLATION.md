# Generic DoJa API integration strategy

## Goal

Implement a general DoJa runtime inside JL-Mod, independent of any one game. DoJa applications should use the standard JL-Mod launcher/session experience while the compatibility layer absorbs DoJa-specific APIs and platform behavior.

## Reference

Use only the supplied PocketDoJa API19 APK as the DoJa binary reference. Inspect its manifest, DEX, resources, native libraries, loader, class execution path, graphics and Android service integration. Do not use public PocketDoJa source checkouts. Use pinned JL-Mod source as the host foundation and audit Remod Jafar differences before altering host behavior.

## Runtime areas to inventory

- Application lifecycle and application context.
- DoJa API classes, method signatures, constants and callback contracts.
- Class loading, verification and bytecode/DEX bridge.
- Event queue, timers and callback scheduling.
- Display, Canvas, Graphics, Image, Font and repaint semantics.
- Graphics3D, object/model lifecycle, textures, lighting, transforms and collision.
- Audio playback, vibration and device capabilities.
- Storage, scratchpad and application preferences.
- JAM/ADF metadata and generic package/resource loading.
- Error reporting, diagnostics and cleanup.

## Backend strategy

DoJa 5.x 3D APIs are historically based on Mascot Capsule Micro 3D Edition v4. JL-Mod's Mascot/native rendering backend is a candidate for reuse. Preserve the DoJa API contract with a dedicated facade/adapter; only delegate operations whose coordinate, state, lifecycle, resource and rendering semantics are equivalent.

Normalize the internal implementation and host integration, not the public behavior expected by DoJa bytecode. Do not assume DoJa and MIDP are identical.

## Integration order

1. Extract subsystem map from the PocketDoJa APK.
2. Map each subsystem to JL-Mod host facilities.
3. Define DoJa session, lifecycle, thread and rendering contracts.
4. Implement runtime facade and class execution bridge.
5. Implement input/events/timers/audio/vibration/storage.
6. Implement 2D graphics and image/font services.
7. Implement 3D API adapter and backend reuse.
8. Add generic JAM/JAR/SP package handling.
9. Run emulator-level fixtures, then test independent DoJa applications.

## Current phase boundary

Do not inspect or modify any game JAR, JAM or SP in the current phase. No game-specific class references, resource assumptions or compatibility hacks may enter the emulator implementation. The Monster Hunter package audit is deferred and must not be used as a prerequisite.

## Status

This is the intended generic runtime plan. Binary audit and implementation remain outstanding; no integrated APK is claimed complete.
