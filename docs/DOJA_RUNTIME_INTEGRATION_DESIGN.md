# DoJa runtime integration design for JL-Mod

## Scope

This design is for one modified JL-Mod Universal APK. It does not create a PocketDoJa companion app and does not depend on a game-specific JAM/JAR/SP. The existing MIDP path remains the default and must not regress.

## Verified integration points

### 1. Existing JL-Mod import/conversion pipeline

Pinned source: `cfb9c209c9546afe32b61dafb67398f5e91f777a`.

- `AppInstaller.install()` already calls `com.android.dx.command.dexer.Main.main()` to convert an imported JAR into `converted.zip`.
- The `dexlib` Gradle module already contains the Android `dx` translator (`com.android.dx.command.dexer.Main`) and ASM dependency.
- `MicroLoader.loadMIDlet()` loads the pre-converted DEX through `AppClassLoader`, which extends `DexClassLoader`.
- `AppClassLoader` also serves resource entries from the original JAR using a ZIP reader.

This is the right baseline for DoJa: resolve JAM metadata and sibling JAR during import, convert once in the installer/background worker, preserve the JAR as the resource archive, then launch through a DoJa-specific class loader. Do not run dx conversion synchronously on the game-launch thread.

### 2. PocketDoJa JAM execution pipeline

The supplied binary's class-level and selected-class decompilation establishes:

- `JamMetadataResolver` reads JAM/ADF properties.
- `JamLauncher.buildLaunchConfig()` requires `AppClass`, resolves the game JAR, reads `AppName`, `PackageURL`, `SPsize`, `DrawArea`, `AppParam`, and profile/compatibility metadata, and prepares scratchpad paths.
- `JamDexHost.ensureDex()` uses `com.android.dx.command.dexer.Main` with `--no-optimize --no-strict --min-sdk-version=1`, validates DEX 035 output, and caches it using a rewrite-version/file-time marker.
- `JamDexHost.createLoader()` creates a `DexClassLoader` and a JAR-backed resource class loader.
- Before dx conversion, `JamDexHost` creates an SJIS-rewritten JAR. ASM rewrites Shift_JIS aliases, default-charset String/reader/writer calls and explicit GC calls. It also contains additional targeted game-compatibility bytecode patches; those patches must not be copied blindly into a generic runtime.

JL-Mod already has the dx and ASM dependencies required for a compatible converter. The integration should use those existing dependencies rather than embedding another converter library.

### 3. API/runtime surface identified in PocketDoJa

The DEX inventory identifies distinct groups:

- DoJa API: `com.nttdocomo.ui`, `com.nttdocomo.opt.ui`, `com.nttdocomo.device`, `com.nttdocomo.fs`, `com.nttdocomo.io`, `com.nttdocomo.system`.
- DoJa/Star APIs: `com.docomostar.*`.
- Runtime internals: `opendoja.host`, `opendoja.compat`, `opendoja.audio`, `opendoja.g3d`.
- Vendor 3D: `com.acrodea.xf3.*`.

The runtime class names establish separate components for launch/session, JAM metadata, class loading, input routing, scratchpad, audio/MLD, device services, 2D graphics, and multiple 3D API families.

## Host integration architecture

```text
JL-Mod MainActivity / AppList / Installer
        |
        +-- existing MIDlet import -> existing MIDP DEX -> existing MicroActivity
        |
        +-- JAM import -> DoJa metadata + sibling JAR/SP
                         |
                         +-- DoJa-specific bytecode normalization
                         +-- existing dx module -> cached DEX
                         +-- JAR resource bridge
                         |
                    MicroActivity (same host Activity)
                         |
                         +-- DoJaSession / app lifecycle thread
                         +-- DoJa event/input adapter -> JL-Mod key mapper
                         +-- DoJa storage adapter -> per-app data directory
                         +-- DoJa 2D/3D API facade
                         +-- JL-Mod display/GL host adapter
```

### Session and lifecycle

PocketDoJa's `DoJaRuntime` has a session object, application attachment, start/shutdown callbacks, a scheduled executor, a single-thread event executor, and a single-thread render executor. It also creates its own compatibility-AWT window and `HostPanel`.

For JL-Mod, retain the lifecycle separation but do not create a second Android Activity or a parallel window system. The DoJa application should run on its own controlled app thread; input callbacks must be serialized; render requests should be handed to the existing JL-Mod display/GL owner. Session teardown must close JAR handles, stop audio, cancel timers, clear static DoJa application state and release class loaders.

### Display and graphics

PocketDoJa's host includes `DojaGraphics3DRenderer`, `Software3DContext`, `OglRenderer`, `OglSoftwareRenderer`, and `AndroidOglHardwareBackend`. The DoJa API inventory also includes:

- `com.nttdocomo.ui.graphics3d`
- `com.nttdocomo.opt.ui.j3d`
- `com.nttdocomo.opt.ui.j3d2`
- `com.docomostar.ui.graphics3d`
- `com.docomostar.opt.ui.j3d`

This is not equivalent to Mascot Capsule v3 or JSR-184 M3G. JL-Mod's Mascot/M3G facilities may be reused as lower-level resources where semantics match, but API-level object lifecycle, matrix conventions, lighting, textures, animation, clipping and depth behavior must be explicitly adapted. Do not substitute one 3D API for another by renaming classes.

### API 19 compatibility

PocketDoJa is built with minSdk 19 and uses desugared `j$.*` APIs, including `j$.nio.file`. JL-Mod's supplied APK supports minSdk 14. Do not transplant `j$.*` code or raise minSdk as a shortcut. Use `java.io`/existing JL-Mod storage and compatibility utilities where possible, and isolate any newer Android APIs behind SDK-gated adapters.

## Runtime reuse decision still pending

The binary audit shows that PocketDoJa is not just a small API shim: it contains 4,339 classes and a complete DoJa host/runtime. There are two materially different ways to proceed:

- **Internal DEX bridge (fastest route):** package the supplied PocketDoJa DEX files as internal runtime payloads inside the single JL-Mod APK, load them with an isolated `DexClassLoader`, and replace PocketDoJa's Android Activity/shell with JL-Mod's `MicroActivity`, app list, input mapping and display host. The DoJa API surface remains intact. JL-Mod's own dx/ASM pipeline can pre-convert the game JAR during import. This is not a second APK, but it does reuse PocketDoJa's runtime implementation and its current 3D renderer.
- **Strict JL-Mod source port (larger route):** reimplement/port the DoJa API and host classes into JL-Mod source, then map DoJa 2D/3D operations to JL-Mod's Canvas/GL/M3G/Mascot backends. This avoids embedding PocketDoJa DEX and is closer to using JL-Mod's renderer end-to-end, but it is substantially more work and requires broad API validation.

The internal DEX bridge is the shortest path to broad DoJa API coverage. It must not be adopted without explicit approval because it changes the role of the supplied PocketDoJa APK from binary reference to an internal runtime payload. PocketDoJa declares minSdk 19; the JL-Mod APK can remain minSdk 14, but DoJa-mode execution below API 19 would need a separate compatibility pass and cannot be claimed yet.

## Implementation sequence

1. Add a generic JAM metadata resolver and import record; verify JAM/JAR/SP association without loading any game.
2. Add a DoJa-specific installer path that calls the existing dx module in a background worker and stores a validated DEX cache plus original JAR resources and SP data.
3. Add a DoJa resource-aware `DexClassLoader` and resolve `AppClass` from JAM metadata.
4. Add a DoJa session/lifecycle controller beside `MidletThread`; keep MIDP lifecycle untouched.
5. Add serialized DoJa key/timer/pointer events and map Nokia 6300 4G physical keys through JL-Mod's key-mapping layer.
6. Add the core DoJa 2D API and storage/audio adapters.
7. Add explicit DoJa 3D API adapters to JL-Mod's rendering pipeline; validate 2D and 3D separately.
8. Build the full emulator flavor and verify manifest minSdk 14, targetSdk 34 and ABI coverage (at minimum the supplied ARMv7/ARM64 ABIs).
9. Only after emulator-level validation, test with a DoJa game package.

## Current status

- [x] JL-Mod source integration points inspected.
- [x] PocketDoJa manifest and DEX class inventory audited.
- [x] Selected PocketDoJa JAM loader, runtime, 3D, audio, storage and DoJa API classes decompiled for analysis.
- [x] Existing dx/ASM reuse path confirmed.
- [ ] JAM import/install path implemented.
- [ ] DoJa class loader/session implemented.
- [ ] API and rendering adapters implemented.
- [ ] Build and API 19 device validation completed.

No game package has been opened or used, and no modified APK has been built yet.
