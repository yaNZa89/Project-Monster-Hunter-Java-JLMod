# Full rewrite plan — Monster Hunter i for SH

## Product definition

Deliver an ordinary Java ME game package (`.jar` + `.jad`) that runs in JL-Mod on Android KitKat/API 19, with the Nokia 6300 4G physical navigation keys/keypad supported.

This is a **from-the-ground-up Java ME implementation** using the original game as the reference. Do not treat the original DoJa classes as the application architecture. Do not merely rename the original JAR, translate its descriptor, or wrap it in an Android APK.

## What is retained and what is rewritten

### Retain / decode
- Original character, monster, weapon, environment, texture, animation and other game assets.
- Original map/layout and gameplay data wherever it can be decoded.
- Observable game rules, combat behavior, timing, UI flow and progression, verified from source data and behavior.

### Rewrite
- MIDlet lifecycle and application structure.
- Main loop, timing, state machine and event system.
- Rendering and 3D scene management.
- Model/mesh/material/texture loading and animation playback.
- Camera, terrain, collision and spatial queries.
- Player controller, monster AI, combat and hit reactions.
- Menus, HUD, audio, save/load and input configuration.
- Asset loaders and conversion pipeline for formats that are unsuitable for direct runtime loading.

Small compatibility adapters are acceptable only when they reduce risk; they must not turn the project into a DoJa emulator.

## Java ME target constraints

- MIDP 2.0 / CLDC 1.1 baseline.
- Avoid APIs unavailable on CLDC 1.1; no NIO, reflection-heavy frameworks, desktop Java libraries, Android APIs or runtime dependencies that JL-Mod does not provide.
- Keep heap use bounded; prefer compact primitive arrays and reusable buffers.
- Avoid allocations in frame-critical paths.
- Keep converted assets versioned and validate offsets, lengths, counts and checksums before use.
- Use a 240x320 logical layout initially, with scaling/letterboxing handled deliberately.
- Confirm actual device/JL-Mod key codes before finalizing controls.

## Proposed module boundaries

- `platform/`: MIDlet, Canvas, clock, input events, RMS, sound bridge.
- `core/`: game loop, fixed-step update, states, scene lifecycle, event queue.
- `assets/`: runtime readers for converted package formats.
- `tools/`: offline parsers, validators, extractors and converters.
- `math/`: vectors, matrices, fixed-point helpers and bounds.
- `render/`: renderer interface, JL-Mod-tested backend, materials, camera, 2D overlay.
- `world/`: maps, terrain, collision and spatial partitioning.
- `animation/`: skeletons, clips, pose evaluation and blending.
- `gameplay/`: player, monster, AI, combat, items and quest state.
- `ui/`: title, menus, HUD and dialogs.

## Renderer decision

JL-Mod's Mascot Capsule v3 support and MascotME are candidates to investigate, not assumptions. First establish whether the original asset formats can be converted to the candidate renderer's supported model/animation/material representation. If not, implement a small custom renderer suitable for the device and target assets. Choose based on a proof using the actual Monster Hunter models and arena data, not a generic rotating cube.

## Milestones and acceptance evidence

1. **Source audit:** hashes, class/API inventory, data-file map and SP format investigation.
2. **Asset decoding:** validated model, texture, animation, map and collision extraction; compare decoded counts and checksums.
3. **Asset preview:** render actual original character/monster/arena assets in a host-side preview or renderer test.
4. **JL-Mod graphics proof:** actual asset rendered on the target runtime; verify depth, textures, animation and memory.
5. **Playable core:** player movement, camera, arena collision and stable update loop.
6. **Hunt prototype:** one original monster, AI, attack/hit reactions, damage and win/lose flow.
7. **Game systems:** menus, HUD, audio, save/load and remaining content.
8. **Device optimization:** measure frame time, render cost, animation, AI, collision, heap and load times; optimize the measured bottlenecks.
9. **Release package:** reproducible build, valid JAR/JAD, install/launch test and documented control map.

No milestone is complete merely because source compiles or a blank screen launches. A playable build must be tested in JL-Mod, and performance claims must be backed by measurements.

## Current scaffold caveat

The current `MHMidlet` and `MHCanvas` are only a temporary MIDP packaging/input diagnostic. Replace or substantially refactor them as the native platform layer is implemented. They do not yet load original assets or implement Monster Hunter gameplay.
