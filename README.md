# Monster Hunter i for SH — native Java ME rebuild for JL-Mod

The project is a **full rewrite/port**, not a DoJa compatibility wrapper and not a repackaging exercise. The original DoJa program is treated as a reference for game behavior and as the source of game data. The new application is designed as an ordinary MIDP 2.0 / CLDC 1.1 Java ME game for JL-Mod.

## Target

- Output: `MonsterHunter.jar` + `MonsterHunter.jad`
- Runtime: JL-Mod on Android KitKat/API 19
- Device focus: Nokia 6300 4G, including its physical navigation keys and keypad
- Preserve original Monster Hunter assets, characters, monsters, animation, arena layouts, and hunting mechanics as far as decoding and runtime constraints allow.

## Full-rewrite rule

Do not build the game around the original DoJa classes. Recreate the application in Java ME-native modules: game loop, input, scenes, resource loading, renderer, animation, collision, AI, combat, UI, audio, and save system. Implement only small adapters where they make ported game logic or converted data easier to reuse. DoJa API emulation is not the architecture.

The original bytecode is a behavioral reference to inspect, not the runtime foundation. The original data files are to be decoded and converted into formats efficient for the new Java ME engine. Any data conversion must preserve source files unchanged and record format/version/hash information.

## Source materials

- `mhi_9_ID.jam` — original DoJa descriptor (DoJa 5.0, SH904i, 240x320).
- `mhi_9_ID.jar` — original classes and game data.
- `mhi_9_ID.sp` — supplemental data package; its internal structure still needs reverse engineering.
- JL-Mod and MascotME are renderer/runtime research references, not assumed drop-in DoJa replacements.

Original game material is copyrighted. Keep extracted/converted copyrighted assets local and do not publish them without permission.

## Architecture direction

1. **MIDP platform layer:** MIDlet lifecycle, Canvas, key events, timing, RMS persistence, sound and device capability checks.
2. **Game core:** deterministic update loop, state machine, scene transitions, gameplay rules and event dispatch.
3. **Asset pipeline:** parsers for original containers and converters to compact engine-native model, texture, animation, map and collision data.
4. **3D engine:** renderer abstraction with a tested JL-Mod-compatible backend; model/skin/animation, camera, materials, depth, lighting and 2D overlay.
5. **World/gameplay:** terrain, collision, player, monster AI, combat/hit reactions, camera behavior, HUD, menus, audio and saves.
6. **Device input:** configurable Nokia 6300 4G navigation/keypad mapping, verified against actual JL-Mod key codes.
7. **Profiling:** frame time, render stages, animation, AI, collision, heap and asset loading measured separately on the target device.

See `docs/PORT_PLAN.md`, `docs/REWRITE_ARCHITECTURE.md`, and `docs/ASSET_INVENTORY.md`.

## Status

The repository currently contains documentation, a diagnostic MIDlet scaffold, and early inspection tooling. **It is not yet a playable port and has not yet produced a verified game JAR/JAD.** The diagnostic Canvas is temporary and must not be mistaken for the game implementation.
