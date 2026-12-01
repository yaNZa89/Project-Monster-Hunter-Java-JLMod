# Emulator audit tools

## Current development scope

This phase focuses exclusively on modifying JL-Mod and integrating a generic DoJa runtime. Game-specific JAM/JAR/SP inspection, bytecode analysis, asset extraction and compatibility patches are deferred. Do not run the Monster Hunter package auditor as part of the current work.

## Emulator reference audit

The next audit must inspect the two supplied APKs and pinned source:

- JL-Mod Remod Jafar APK: package metadata, binary manifest, DEX, native ABIs, resources, permissions and component configuration.
- PocketDoJa API19 APK: package metadata, binary manifest, DEX class inventory, runtime entry points, class loader, bytecode/DEX conversion, renderer, resources, native libraries and Android framework dependencies.
- Pinned JL-Mod source: app lifecycle, launcher, game session, event queue, input, EGL/GL, renderer, audio, storage, settings and build variants.

The audit should produce a subsystem inventory and a host-integration matrix. Do not infer implementation behavior from filenames alone.

## Deferred game tools

The audit_doja_package.py script remains available for a later game-compatibility phase. It is not part of the current emulator implementation path.

## Legacy MIDlet scaffold

The files under src/com/yanza89/monsterhunter/ and root build.xml are remnants of the abandoned MIDlet-conversion experiment. They are not the base for the current project. The target is a general DoJa runtime integrated into JL-Mod.
