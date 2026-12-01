# DoJa API translation strategy for a standalone JL-Mod converter

## Goal

Convert generic DoJa JAM/JAR/optional SP packages into ordinary Java ME/MIDP JAR packages that JL-Mod's existing MIDP launcher can load. The converter and all compatibility classes must be implemented in this repository.

**Runtime restriction:** the final APK must not bundle, install, launch, load or depend on PocketDoJa. PocketDoJa may be used only offline as a binary reference for API signatures and observable behavior. Do not transplant its DEX, activity shell, skin, renderer or runtime classes.

## Conversion model

The output JAR contains:
- original game classes after deterministic bytecode transformation;
- JL-Mod-owned DoJa compatibility classes under the required `com.nttdocomo.*` API namespaces;
- original game resources and a JL-Mod-managed representation of SP/scratchpad data;
- a generated MIDP manifest that points to the DoJa app entry class through the compatibility lifecycle.

A valid MIDP manifest alone is not conversion. A successful output must also resolve every referenced DoJa class, field and method and preserve the expected lifecycle and resource behavior.

## Bytecode analysis and transformation

Use the ASM version already present in JL-Mod's toolchain. First build a reference inventory for every class:
- superclass and implemented interfaces;
- field and method descriptors;
- method and field instructions;
- class literals, annotations and exception types;
- string constants that name classes/resources;
- reflection and resource lookup patterns.

Apply narrowly scoped transformations only where semantics are known. Examples include charset alias normalization and replacement of unsupported Java library calls with equivalent JL-Mod compatibility helpers. Do not blindly apply game-specific patches. Do not remove explicit GC calls or rewrite APIs based only on matching names.

Generate a machine-readable report that lists each DoJa API symbol as implemented, transformed, intentionally unsupported or unresolved. Fail conversion for unresolved symbols rather than creating a JAR that only appears installable.

## Compatibility API implementation areas

1. Application lifecycle: `IApplication`, application context, start/destroy/pause/resume and callback ordering.
2. Display and 2D graphics: `Display`, `Canvas`, `Graphics`, `Image`, `Font`, repaint and clipping semantics.
3. Input/events: DoJa key codes, soft keys, pointer events, event serialization and timers.
4. Storage: SP/scratchpad, ADF permissions, resource streams and per-app namespaces.
5. Device services: vibration, clock, capability queries and error mapping.
6. Audio: MLD/MIDI/PCM contracts mapped to JL-Mod's audio services.
7. 3D: DoJa object model, transforms, projection, lighting, textures, depth and rendering mapped through JL-Mod's existing graphics backend.

Implement the API facades in this repository, backed by JL-Mod host services. Do not assume MIDP and DoJa semantics are identical; preserve DoJa behavior at the facade boundary.

## Input package requirements

- JAM, JAR and optional SP are resolved as a sibling package.
- The JAR is not required to contain `META-INF/MANIFEST.MF`.
- Parse AppClass and metadata without relying on a particular game title.
- Validate SP length against JAM SPsize while permitting container overhead.
- Preserve resource entry names and contents unless a documented transformation is required.

## Current implementation

`DoJaInstallerDialog` currently imports the package into JL-Mod's library. `DoJaPackageConverter` now provides Phase-A package inspection and MIDP-container normalization without any PocketDoJa dependency. Its normalizer preserves resources and writes MIDP manifest metadata, but it intentionally does not claim to translate DoJa bytecode or provide the DoJa API yet.

The existing `DoJaRuntimeBridge` is a legacy DEX-loading prototype that bundles PocketDoJa and violates the final runtime restriction. It is not the converter architecture and must be removed from the production path before a standalone APK is delivered.

See [Standalone DoJa Converter](STANDALONE_DOJA_CONVERTER.md) for the staged implementation plan.
