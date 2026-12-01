# JL-Mod Universal + Standalone DoJa Converter

A modified JL-Mod Universal build with an independently implemented DoJa-to-Java ME/MIDP conversion layer.

## Product contract

- JL-Mod remains the only application and deliverable APK.
- DoJa games are converted from sibling JAM/JAR/optional SP files into ordinary Java ME/MIDP JAR packages.
- The converter and DoJa compatibility API are implemented in this repository.
- PocketDoJa is permitted only as an offline binary reference for API signatures and behavior. Its APK, DEX, runtime classes, activity shell, skin and renderer must not be bundled, installed, loaded or required by the final product.
- Preserve JL-Mod's fullscreen gameplay presentation, original UI/performance, MIDP runtime and existing MIDP import/launch behavior.
- Do not add game-specific hacks to the generic converter.

## Input and output

Input: `.jam` + matching `.jar` + optional `.sp` in the same folder.

Output: a standard Java ME/MIDP `.jar` with a valid `META-INF/MANIFEST.MF`, converted bytecode, JL-Mod-owned DoJa compatibility classes and preserved resources. A manifest-only wrapper is not a successful conversion.

## Architecture

- JL-Mod shell: only application lifecycle, app library, settings, file selection and launch entry point.
- Existing MIDP runtime: unchanged and remains the default path for MIDP packages.
- DoJa converter: JAM metadata parser, package validator, ASM bytecode analyzer/rewriter and MIDP JAR writer.
- DoJa compatibility API: JL-Mod-owned `com.nttdocomo.*` classes backed by JL-Mod lifecycle, rendering, input, storage, audio and device services.
- Renderer: JL-Mod-owned fullscreen display/GL path; no PocketDoJa skin, window, overlay or renderer.

## Development order

1. Audit JL-Mod host APIs and the DoJa API signatures from the supplied binary reference.
2. Implement JAM/JAR/SP package inspection and standard MIDP JAR output.
3. Add ASM-based DoJa API reference analysis and unsupported-API reporting.
4. Implement core DoJa lifecycle, 2D graphics and input compatibility classes.
5. Implement storage, timers, vibration and audio adapters.
6. Implement DoJa 3D API compatibility over JL-Mod's renderer.
7. Verify converted output with dx and API19 tests, then validate independent DoJa titles.

## Current status

The Universal APK build pipeline and DoJa package import prototype exist. The current import code stores JAM/JAR/SP but does not yet convert the DoJa API. The previous `DoJaRuntimeBridge` prototype loads PocketDoJa DEX and is explicitly not acceptable for the final standalone product; it must be excluded from the production APK. A standalone converter contract and phased implementation plan are documented in [STANDALONE_DOJA_CONVERTER.md](docs/STANDALONE_DOJA_CONVERTER.md).

The latest recorded package-import fix accepts SP container overhead while ensuring the SP is not shorter than the JAM-declared size. The latest Universal APK build succeeded, but full DoJa conversion and gameplay compatibility are not yet complete.
