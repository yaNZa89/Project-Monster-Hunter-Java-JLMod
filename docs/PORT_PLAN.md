# Port plan — Monster Hunter i for SH

## Target

A normal Java ME .jar + .jad game launched by JL-Mod. Not an Android APK and not the original DoJa application running unchanged.

Original descriptor facts from mhi_9_ID.jam:
- Application: Monster Hunter i for SH
- Application class: main
- DoJa profile: 5.0
- Target device: SH904i
- Draw area: 240x320
- Original JAR size in descriptor: 856,321 bytes
- Supplemental package size: 56,320 bytes
- Copyright notice: CAPCOM

## Why a rebuild is required

The original game targets DoJa 5.0, not MIDP. Its application lifecycle, UI, resource handling, networking, sound, and 3D APIs must be mapped or reimplemented. Changing the file extension or descriptor is insufficient.

## Proposed architecture

1. MIDP 2.0 / CLDC 1.1 MIDlet entry point.
2. Input abstraction for keypad/navigation controls.
3. DoJa compatibility layer limited to APIs confirmed in the original bytecode.
4. Resource container reader with strict bounds checks and integrity tests.
5. Model/mesh, material, texture, skeleton, and animation decoders.
6. Renderer adapter, selected only after a proof-of-concept.
7. Scene/state machine, camera, terrain, collision, player and monster simulation.
8. Combat, hit reactions, AI, UI, audio, save data, and remaining game systems.
9. Profiling and optimization on the actual JL-Mod/device configuration.

## Renderer investigation

JL-Mod has Mascot Capsule v3 support. MascotME is a pure-J2ME implementation based on JL-Mod's MCv3 implementation and is worth evaluating for a JAR-bundled renderer. However, the original title uses DoJa APIs; the DoJa 3D API and Mascot Capsule API must not be assumed equivalent. Validate binary format, coordinate conventions, materials, skeletons, animation, depth, blending, and 2D/3D composition first.

References:
- https://github.com/woesss/JL-Mod
- https://github.com/rmn20/MascotME

## Performance principles

- Measure arena rendering, animation evaluation, AI, collision, and memory independently.
- Avoid per-frame object allocation and unnecessary data conversion.
- Cache decoded static geometry and textures.
- Use fixed-point math only where it is beneficial and numerically safe.
- Cull invisible geometry and reduce detail only when visual/gameplay fidelity remains acceptable.
- Keep simulation and rendering costs observable with repeatable profiling tests.
- Do not claim the game is smooth based on compilation or a static screen.

## Control requirements

The final input map must support the Nokia 6300 4G's physical navigation keys and keypad. Confirm actual JL-Mod key codes with a diagnostic MIDlet before binding gameplay actions. Provide configurable mappings for movement, confirm/cancel, attack/action, camera, and pause/menu.

## Milestones

- M0 — repository and MIDP packaging scaffold.
- M1 — exact source package inventory and hashes.
- M2 — resource extraction and format validation.
- M3 — model/animation preview tools.
- M4 — JL-Mod renderer proof-of-concept.
- M5 — title/menu and controllable player scene.
- M6 — one complete hunting arena with terrain, camera, collision, and one monster.
- M7 — combat, AI, UI, audio, persistence, and remaining content.
- M8 — profiling, optimization, and compatibility verification.

Each milestone requires reproducible evidence. A successful compile alone does not complete a milestone.
