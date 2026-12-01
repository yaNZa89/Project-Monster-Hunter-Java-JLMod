# Standalone DoJa-to-MIDP Converter

## Non-negotiable output contract

The converter is part of JL-Mod. It must not install, bundle, launch, load, or depend on PocketDoJa at runtime. PocketDoJa may be inspected offline as a binary reference for API signatures and behavior only. The final installed JL-Mod APK contains the converter and the independently implemented DoJa compatibility layer, not PocketDoJa DEX files or its APK.

Input is a sibling set of `.jam`, `.jar`, and optional `.sp` files. Output is an ordinary Java ME/MIDP `.jar` with a valid `META-INF/MANIFEST.MF`, suitable for JL-Mod's existing MIDP import path. The original input files remain untouched.

## Conversion pipeline

1. **Package inspection** — parse JAM/ADF properties, resolve AppClass, PackageURL, AppName, AppVer, CPName, SPsize, DrawArea, AppParam and related metadata; locate the matching JAR and optional SP in the same directory.
2. **Container validation** — validate ZIP/JAR structure, class-file versions, class entry names, duplicate entries and declared SP length. A DoJa JAR is not required to have a MIDP manifest.
3. **Bytecode analysis** — enumerate class references, method/field references, constant-pool strings, invokedynamic/bootstrap entries and resource lookups. Produce a deterministic compatibility report before rewriting.
4. **Bytecode transformation** — apply only semantics-preserving rewrites (encoding aliases, unsupported Java library calls, known DoJa-to-MIDP equivalents). Unknown DoJa API calls must be reported as unsupported; never silently delete methods or replace behavior with stubs.
5. **Compatibility API packaging** — include JL-Mod-owned `com.nttdocomo.*` compatibility classes compiled against MIDP/CLDC. These classes implement DoJa lifecycle, UI, graphics, input, storage, audio and device contracts using JL-Mod host APIs. They are authored/maintained in this repository and are not copied from PocketDoJa.
6. **Resource and SP adaptation** — preserve game resources and transform SP access into a JL-Mod-owned per-app storage provider. Keep resource names and byte contents unless a documented conversion requires otherwise.
7. **MIDP packaging** — generate a valid manifest with MIDlet metadata and entry point, preserve resources, include compatibility classes, and write a standard JAR. Generate a matching JAD only when useful to the installer.
8. **Verification** — reopen the output JAR, verify manifest and AppClass, verify every referenced DoJa class/method is supplied by either transformed bytecode or the compatibility API, run dx conversion, and produce a report with unsupported APIs.

## Important distinction

Adding a MIDP manifest to the original DoJa JAR is only package normalization; it does not convert DoJa bytecode or implement DoJa APIs. A JAR that merely passes JL-Mod's installer but fails with `ClassNotFoundException` or `NoSuchMethodError` is not a successful conversion.

The converter must not claim universal compatibility until the API coverage report is complete and independent DoJa test applications pass.

## Implementation phases

- **Phase A — package normalizer:** robust JAM/JAR/SP association, metadata extraction, output manifest generation, resource-preserving JAR writer and structural verification.
- **Phase B — analyzer:** ASM-based reference inventory and machine-readable unsupported API report.
- **Phase C — core compatibility API:** application lifecycle, Display/Canvas/Graphics/Image/Font, events and key input.
- **Phase D — device services:** storage/scratchpad, timers, vibration, audio and encoding.
- **Phase E — 3D compatibility:** DoJa Graphics3D/Mascot Capsule API surface mapped to JL-Mod's existing rendering backend without PocketDoJa UI or renderer.
- **Phase F — regression:** MIDP packages retain the original import/launch path; API19 smoke tests exercise the converter and compatibility layer without depending on emulator boot where avoidable.

## Current implementation boundary

The existing `DoJaInstallerDialog` only imports JAM/JAR/SP into the app library. The existing `DoJaRuntimeBridge` is a PocketDoJa DEX-loading prototype and violates the standalone converter contract; it must be removed from the production path and must not be included in the final APK. Its implementation may be consulted only to understand the audited API surface. The next code change should implement Phase A in a new converter class and route DoJa import through it, leaving MIDP installation unchanged.
