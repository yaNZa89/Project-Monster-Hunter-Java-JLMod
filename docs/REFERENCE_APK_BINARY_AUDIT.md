# Supplied reference APK binary audit

## Inputs and method

The audit was run against the exact two APK files stored at the repository root, using Android build-tools `aapt` and a dependency-free DEX class-definition parser. The report and full class inventories are produced by `.github/workflows/audit-reference-apks.yml` and `tools/audit_reference_apks.sh`.

No game JAM/JAR/SP was inspected or used.

## JL-Mod Remod Jafar reference

File: `JL-Mod    v0.87.1-250213  Arm Universal  Remod Jafar (SFILE.MOBI).apk`

- Package: `ru.woesss.j2meloader`
- Version: `0.87.1 (Remod Jafar)`, versionCode 48
- minSdk: 14 (Android 4.0)
- targetSdk: 34
- DEX: 2 files, 4,580 defined classes
- Native libraries: 36 shared objects
- ABIs actually present in this APK: `armeabi-v7a`, `arm64-v8a`
- Main activity: `ru.playsoftware.j2meloader.MainActivity`
- Runtime activity: `javax.microedition.shell.MicroActivity`

Important distinction: the supplied APK filename says “Arm Universal”. Its actual manifest and ZIP inventory contain the two ARM ABIs above, not x86 or x86_64. The pinned upstream source build configuration includes x86, armeabi-v7a, x86_64 and arm64-v8a. The integrated build must not drop either ABI from the supplied APK; any additional ABI can be retained if the native build supports it.

The binary includes `libmicro3d.so`, `libjavam3g.so`, `libgles_utils.so`, MMAPI/audio native libraries and other multimedia libraries. Its Java class inventory includes the existing Mascot Capsule v3 API (`com.mascotcapsule.micro3d.v3`), Motorola 3D compatibility classes, M3G and JL-Mod's MIDP runtime.

### Jafar-specific delta clue

The binary contains `com.tubagus.jafar.sodik` (plus three nested classes). No matching Java source path exists in the pinned upstream JL-Mod tree at commit `cfb9c209c9546afe32b61dafb67398f5e91f777a`. This is a confirmed binary-only class-family difference worth inspecting before changing the launcher or settings. Its behavior has not yet been decompiled or attributed, so do not assume it is part of the core emulator.

## PocketDoJa reference

File: `PocketDoJa-legacy-v1.3.0a-api19-debug.apk`

- Package: `com.shibesan.pocketdoja`
- Version: `1.3.0a-api19`, versionCode 4
- minSdk: 19
- targetSdk: 30
- DEX: 3 files, 4,339 defined classes
- Native libraries: none
- Main activity: `opendoja.android.HomeActivity`
- Other Android activities: `EntryActivity`, `DisplayActivity`, `KeyMappingActivity`, `ThemeActivity`

The DEX class inventory is a much better guide than the manifest alone. Its major class families are:

| Family | Defined classes | What the class names establish |
|---|---:|---|
| `opendoja.host` | 423 | Generic DoJa host/runtime: launch/session, JAM metadata, class loading, input, scratchpad/storage, logging, host display and GL backend |
| `opendoja.android` | 263 | Android-specific shell, file picker, input surface, display settings, themes and DoJa-to-Android glue |
| `opendoja.compat` | 167 | Compatibility shims, including AWT-like Java APIs |
| `opendoja.audio` | 151 | Audio playback and MLD/ADPCM/MIDI synthesis paths |
| `opendoja.g3d` | 94 | DoJa 3D object/model loading, Mascot/D4 model parsing, software rendering and DoJa Graphics3D rendering |
| `com.nttdocomo` | 642 | DoJa/DoCoMo API families: UI, optional APIs, device, system, I/O, file-system, security and audio |
| `com.docomostar` | 86 | Star API families, including Canvas/Display/Graphics, media, storage and 3D |
| `com.acrodea` | 82 | Acrodea XF3 3D engine and model/resource classes |

The APK also contains 13 `javax.microedition` classes and Android multidex support. Its class inventory is not simply a small wrapper around MIDP.

### Selected runtime behavior confirmed by decompilation

The selected classes were decompiled from the supplied APK for analysis:

- `JamGameJarLocator` resolves a matching sibling JAR in this order: `.dex.rewritten.jar`, `.rewritten.jar`, same-basename `.jar`, the filename in `PackageURL`, then the only sibling JAR. Ambiguous multiple JARs are rejected.
- `JamLauncher` resolves `AppClass`, creates a game class loader, and builds a `LaunchConfig` from JAM metadata.
- `JamDexHost` normalizes Shift-JIS use in the JAR with ASM, runs dx with `--no-optimize --no-strict --min-sdk-version=1`, validates DEX 035, and caches the result. Its transformer also contains special-case patches for particular game classes; those are not generic DoJa API behavior and must be separated from the base transformer.
- `DoJaRuntime` owns application lifecycle, a scheduler, a serialized event executor and a render executor. It exposes a `PlatformPresenter` callback that receives a frame as an AWT-compatible `BufferedImage`.
- `EntryActivity` creates `JamSurfaceView`, sets the presenter, starts the launch on a dedicated game thread, installs a watchdog/diagnostics path and routes Android input to the runtime.
- `JamSurfaceView.present()` extracts the Android `Bitmap` from the runtime's `BufferedImage`; its `onDraw()` paints that bitmap and optional keypad/skin overlays. It is the final Android presentation layer, not the DoJa 3D renderer itself.
- `OglRenderer` contains an OpenGL 1.1 API emulator, an Android EGL/pbuffer hardware backend and a software fallback. The DoJa 3D renderer is therefore distinct from the Android View that presents the final frame.

The following names are present in the supplied PocketDoJa DEX:

- Launch and metadata: `JamLauncher`, `JamMetadataResolver`, `JamGameJarLocator`, `JamGameClassLoaderFactory`, `JamNamedModuleResourceBridge`, `LaunchConfig`.
- Runtime and display: `DoJaRuntime`, `HostDisplayTarget`, `DesktopSurface`, `ExternalFrameRenderer`, `HostOverlayRenderer`.
- Input: `HostInputRouter`, `DesktopKeyInputAdapter`, `JamInputController`, `DpadKeyboardView`.
- Storage: `ScratchpadStorage`, `ScratchpadJournal`, `DoJaStorageHost`, plus DoJa file-system APIs.
- Graphics: `OglRenderer`, `OglSoftwareRenderer`, `AndroidOglHardwareBackend`, `DojaGraphics3DRenderer`, `Software3DContext`, `MascotLoader`, `D4ObjectLoader`.
- Audio: `MLDPlayer`, `MLDPCMPlayer`, `MLDNativeADPCMDecoder`, MIDI and sampled PCM players.
- Device services: `DoJaVibrationSupport`, camera, storage and security support.
- JAM execution: `opendoja.android.JamDexHost`, with a `GameResourceClassLoader` and bytecode mutation visitors.

The API entry classes include `IApplication`, `MApplication`, `Canvas`, `Display`, `Graphics`, `Frame` and `ShortTimer`. The selected runtime classes have now been inspected at source-decompilation level. A complete behavioral audit of every API class is still outstanding.

## Integration decisions derived from the audit

1. **One JL-Mod application only.** Do not transplant PocketDoJa's HomeActivity/EntryActivity/DisplayActivity as a second Android app flow. Reuse JL-Mod's MainActivity, MicroActivity host surface, file selection, settings and profile infrastructure.
2. **A separate DoJa session path.** Add a DoJa session/loader beside the existing MIDP loader. Keep MIDP class loading and lifecycle behavior unchanged.
3. **Reuse the host rendering architecture, not DoJa's Android shell.** Preserve DoJa Graphics/Graphics3D API semantics through adapters. The PocketDoJa binary has both hardware OpenGL and software renderer classes; JL-Mod has EGL/GL, M3G and Mascot v3 facilities. Their coordinate systems, object lifecycle, threading and render-state semantics must be reconciled before delegating calls.
4. **Do not equate Mascot Capsule v3 with DoJa 3D.** PocketDoJa's DoJa/Star 3D API surface includes separate object, figure, group, action-table, texture and renderer classes. JL-Mod's Mascot v3 backend is a possible low-level rendering resource, not a drop-in API implementation.
5. **Treat JAM execution as a first-class subsystem.** The reference has a dedicated JAM metadata resolver, JAR locator, class loader, resource bridge and bytecode/Dex host. These responsibilities must be integrated with JL-Mod's loader/session architecture, not implemented as a game-specific patch.
6. **Preserve generic DoJa services.** Input, timers/events, scratchpad, storage, MLD/audio, vibration, and lifecycle belong to the runtime layer. Optional device APIs can be capability-gated; unsupported APIs should fail predictably rather than silently corrupting execution.
7. **Do not port all 4,339 classes blindly.** Inventory the DoJa public API surface and the runtime classes required by it. Keep Android UI/theme/file-picker classes out of the DoJa compatibility core; route their responsibilities to JL-Mod host facilities.

## Status

- [x] Exact binary manifests, permissions, components, DEX counts, ABI/native library inventories.
- [x] Full DEX defined-class inventory for both supplied APKs.
- [x] Initial DoJa subsystem map from PocketDoJa class families.
- [x] Selected method/signature and bytecode inspection of 42 core PocketDoJa runtime/API classes (JADX 1.5.7; successful CI run 46604126768).
- [ ] Full Jafar binary-to-upstream source delta audit.
- [x] Concrete PocketDoJa-to-JL-Mod adapter integration map: `docs/DOJA_ADAPTER_INTEGRATION_MAP.md`.
- [ ] DoJa host/session/loader implementation.
- [ ] Renderer adapter implementation and emulator-level validation.
- [ ] Modified JL-Mod APK build and device testing.

No modified JL-Mod APK has been built yet.
