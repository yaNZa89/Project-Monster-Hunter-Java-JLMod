# Native Java ME rewrite architecture

## Design goal

Build a conventional Java ME game for JL-Mod. The DoJa 5.0 application is a source of reference behavior and data, not a runtime dependency. The game should not require PocketDoJa or an Android APK wrapper.

## Runtime layers

### 1. Platform
A small MIDP 2.0 / CLDC 1.1 layer owns the MIDlet lifecycle, Canvas, key events, monotonic-ish frame clock, RMS persistence and supported sound APIs. It exposes narrow interfaces to the engine and contains no game rules.

### 2. Core
A fixed-step simulation loop separates update from drawing. It owns scene transitions, pause/resume, input snapshots, event dispatch and deterministic update ordering. Frame-critical code reuses objects and primitive buffers.

### 3. Asset conversion
Offline tools inspect the original JAR/SP and convert source resources into versioned engine-native files. Each converter must:
- validate magic/version, offsets, lengths and counts;
- reject out-of-range references and truncated records;
- preserve source files unchanged;
- emit a machine-readable inventory and checksums;
- document coordinate systems, units, texture formats and animation timing.

Runtime loading should consume converted data rather than repeatedly parse complex source containers.

### 4. Rendering
Keep game/world code independent of the chosen renderer. Define minimal interfaces for meshes, textures, materials, skeletons, animation clips, camera, render queue and 2D overlay. Select a backend only after actual Monster Hunter assets are proven on JL-Mod. Evaluate Mascot Capsule v3/MascotME, but retain a custom lightweight renderer as a fallback if format or API incompatibility prevents reliable use.

### 5. World and gameplay
World owns map sectors, terrain, bounds, collision and visibility. Gameplay owns player control, monster state/AI, combat, hit reactions, damage, items and hunt progression. Rendering reads simulation state; it does not own gameplay decisions.

### 6. Input
Normalize physical key codes into actions: directions, confirm, cancel, attack/action, camera and pause/menu. Provide a remapping table. Validate codes on Nokia 6300 4G under JL-Mod before final mapping.

## Performance budget principles

- No avoidable allocations during update/draw.
- Predecode immutable geometry and textures.
- Reuse transform, animation and clipping buffers.
- Use fixed-point arithmetic selectively; verify overflow and precision.
- Partition collision and world queries spatially.
- Cull only when it does not change gameplay or hide visible geometry.
- Instrument CPU time and memory per subsystem.
- Test the actual arena and active monster; a title screen is not a performance test.

## Initial source tree direction

```
src/com/yanza89/monsterhunter/
  platform/
  core/
  math/
  assets/
  render/
  animation/
  world/
  gameplay/
  ui/
  audio/
tools/
  inspect/
  convert/
tests/
  fixtures/
docs/
  formats/
  profiling/
```

The current diagnostic MIDlet can remain temporarily until the real platform bootstrap replaces it.
