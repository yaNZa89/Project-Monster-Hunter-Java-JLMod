# Monster Hunter i for SH — Java ME / JL-Mod Port

This repository is the working home for rebuilding Monster Hunter i for SH as a conventional Java ME game package (.jar + .jad) intended to run in JL-Mod.

## Important status

This is a porting workspace, not a playable conversion yet. The original game is a DoJa 5.0 application. Renaming its JAR, changing its descriptor, or placing it in JL-Mod will not convert its DoJa APIs or 3D runtime into MIDP.

The goal is to rebuild the application/runtime layer for MIDP 2.0 / CLDC 1.1, while preserving the original game assets and hunting gameplay as far as technically possible.

## Existing source material in this repository

- mhi_9_ID.jam — original DoJa descriptor; identifies the title as Monster Hunter i for SH, DoJa-5.0, SH904i, 240x320.
- mhi_9_ID.jar — original game package (856,321 bytes according to the descriptor).
- mhi_9_ID.sp — original supplemental package (56,320 bytes).
- A JL-Mod APK is present as a reference/runtime installer. It is not part of the game deliverable.
- A PocketDoJa APK is also present from earlier experiments; it is legacy reference material, not the target runtime or output.

Original game files are copyrighted by their respective rights holders. Do not redistribute extracted or modified game assets publicly without permission.

## Target deliverable

- MonsterHunter.jar
- MonsterHunter.jad
- MIDP 2.0 / CLDC 1.1
- JL-Mod runtime
- Physical navigation/keypad controls, including the Nokia 6300 4G control layout

## Technical approach

1. Inventory and verify this repository's exact mhi_9_ID package variant.
2. Inspect the original DoJa classes and resource formats.
3. Implement a MIDP application shell and a compatibility layer for the APIs actually used.
4. Decode the original model, animation, texture, terrain, collision, and game-data resources.
5. Evaluate JL-Mod's Mascot Capsule v3 support and the pure-J2ME MascotME implementation as renderer candidates. Neither is assumed to be a drop-in replacement for DoJa 3D.
6. Rebuild scene management, camera, player controls, monster AI, combat, UI, audio, and save behavior.
7. Profile the arena and optimize measured bottlenecks before expanding content.

See docs/PORT_PLAN.md and docs/ASSET_INVENTORY.md.

## Repository layout

- src/ — new MIDlet source
- resources/ — manifest and JAD template
- docs/ — port plan and reverse-engineering notes
- research/ — runtime and license research
- tools/ — future extractors, validators, and converters
- private-assets/ — local-only extracted copyrighted data; ignored by Git

## Build status

The first commit establishes documentation and a minimal MIDP packaging scaffold. A complete Java ME toolchain (MIDP 2.0 and CLDC 1.1 APIs) is required to build. The scaffold does not yet load the original assets or implement game rendering/gameplay.
