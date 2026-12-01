# DoJa-to-JL-Mod adapter integration map

## Audit basis

This map is based on:

- The exact PocketDoJa API19 APK committed at the project root.
- JADX 1.5.7 decompilation of 42 selected runtime/API classes from that APK.
- The pinned JL-Mod source submodule at `cfb9c209c9546afe32b61dafb67398f5e91f777a`.
- The supplied JL-Mod Remod Jafar APK inventory.

The latest successful expanded reference audit is GitHub Actions run [46608440736](https://github.com/yaNZa89/Project-Monster-Hunter-Java-JLMod/actions/runs/46608440736). It decompiled all 42 selected files without JADX warnings and uploaded the selected source extracts as the `reference-apk-audit` artifact. No game package was used.

This is an implementation map, not a claim that the runtime is already integrated.

### 0. The supplied runtime DEX is directly loadable by the API19 Dalvik baseline

The reference APK contains three DEX files, and all three have the `dex\\n035\\0` magic required by Android 4.4's Dalvik runtime:

- `classes.dex`: 5,088,188 bytes
- `classes2.dex`: 2,635,088 bytes
- `classes3.dex`: 2,450,984 bytes

The supplied JL-Mod APK's two DEX files are also DEX 035. This makes a multi-entry `DexClassLoader` bridge technically viable without converting the PocketDoJa runtime DEX itself. The bridge extracts each runtime DEX into a small JAR containing `classes.dex` and loads the JARs as one child-first DoJa class path. This avoids merging duplicate `javax.microedition.io` classes into JL-Mod's MIDP DEX.

## Key findings from PocketDoJa bytecode

### 1. The DoJa runtime is not a thin API wrapper

`opendoja.host.DoJaRuntime` is a substantial session host. Its fields and methods show distinct application-callback, event, render and scheduler executors; a game thread; a surface lock; frame/presentation state; a scratchpad store; keypad state; and explicit shutdown-resource ownership. It also creates desktop window/panel objects and uses a compatibility AWT/Swing layer.

**Integration consequence:** retain the DoJa API and runtime semantics, but replace its desktop host/window assumptions with JL-Mod-owned session, display and lifecycle services. Do not bring PocketDoJa's Android activities or desktop window hierarchy into the final app. There is a useful existing seam: `DoJaRuntime.setPlatformPresenter(PlatformPresenter)` accepts each presented `BufferedImage` plus its session ID. The reference `BufferedImage.getBitmap()` returns the underlying Android `Bitmap` directly, and PocketDoJa's own `JamSurfaceView.present()` consumes that bitmap without converting the frame to a pixel array. A JL-Mod display bridge can therefore forward the same bitmap into a host-owned view without a full-frame CPU copy. The callback's session ID must be checked so late frames from an old session cannot overwrite a new game. This avoids embedding PocketDoJa's `JamSurfaceView` or its separate activity flow; the frame sink belongs in JL-Mod's existing `MicroActivity` display container.

### 2. JAM execution has a separable package/class-loading pipeline

The reference `JamLauncher`:

- Reads JAM/ADF properties and requires `AppClass`.
- Locates the associated JAR.
- Resolves package identity/compatibility and scratchpad sizing.
- Installs a named-module resource bridge and DoJa encoding compatibility.
- Loads the declared application class and verifies it implements `com.nttdocomo.ui.IApplication`.
- Builds a launch configuration and starts the application through the DoJa runtime.

`JamDexHost` performs more than class loading: it rewrites Shift-JIS-sensitive class data with ASM, invokes Android dx's `Main.main(...)` to convert the JAR to DEX, caches the result, then creates a `DexClassLoader` with a sibling-JAR resource provider.

JL-Mod already has a separate MIDP `AppClassLoader extends DexClassLoader` that loads a prepared DEX and serves JAR resources. It is not safe to repurpose that MIDP loader because its resource paths and static state are MIDP-specific. JL-Mod's `dexlib` module also supplies dx 1.13, `com.android.dex`, and ASM 9.6. The DoJa child loader now deliberately resolves `com.android.dx`, `com.android.dex` and `org.objectweb.asm` parent-first, so PocketDoJa's `JamDexHost` uses JL-Mod's existing bytecode toolchain while retaining its DoJa-specific Shift-JIS rewrite and DEX cache. The bridge checks at runtime that those classes came from JL-Mod's host class loader.

**Integration consequence:** create a DoJa-only package resolver and class loader. Keep the DoJa ASM/encoding rewrite contract and cache, but run it through JL-Mod's dx/ASM classes via the parent loader. Conversion stays on the dedicated DoJa launch worker, never on the UI, event-callback or render thread. This reuses JL-Mod's engine without changing its MIDP `AppClassLoader`.

### 3. PocketDoJa's renderer has a host seam, but its GL context is not JL-Mod's

The decompiled `OglRenderer.Host` contract consists of:

- `delegate()` for its AWT-compatible 2D graphics delegate;
- `flushSurfacePresentation()`;
- `markOpenGlesActivity()`;
- `onSoftwareSurfaceMutation()`;
- `surface()`, returning PocketDoJa's `DesktopSurface`.

The renderer contains both a software renderer and a hardware backend. The Android hardware backend owns EGL14 display/config/context/surface state and issues GLES10/GLES11 calls. JL-Mod's main Canvas uses a GLSurfaceView/GLES20 path; its separate `OpglGraphics` path uses EGL10 with GL11/GL11Ext and an executor. These are not automatically the same context or thread. PocketDoJa also has `HostDisplayTarget.set(width, height)` and an Android `JamSurfaceView`; the latter is a PocketDoJa-specific Android View with its own display/skin/control presentation and should not be transplanted as-is.

**Integration consequence:** do not instantiate PocketDoJa's EGL14 backend unchanged inside JL-Mod and do not assume JL-Mod's M3G or Mascot Capsule APIs are equivalent to DoJa Graphics3D. First replace the renderer's host surface/presentation seam with a JL-Mod-owned target, then route hardware calls through one selected host GL context owner. The software renderer is a useful fallback and a way to validate the host contract before hardware sharing is attempted.

### 4. DoJa 3D is a distinct API and object model

`DojaGraphics3DRenderer` owns a `Software3DContext` and accepts DoJa-specific `DrawableObject3D`, `Figure`, `Group`, `Object3D`, `Primitive`, `Light`, `Fog` and `Transform` types. Its public operations include parallel/perspective view setup, transform, lights, fog, clipping, frame depth-buffer handoff and object rendering.

**Integration consequence:** preserve those DoJa API signatures and state semantics. Reuse JL-Mod's rendering resources only beneath this DoJa-facing layer and only after validating coordinate systems, matrices, depth, texture and blend behavior. M3G Graphics3D and Mascot Capsule v3 remain separate APIs, not substitutes.

### 5. Input, storage and audio are runtime services

- `HostInputRouter` resolves host key/controller bindings; `DesktopKeyInputAdapter` preserves key-down state and debounces key-up events so a held/repeated key does not become a sequence of false releases.
- `DoJaRuntime` owns keypad state, synthetic-key dispatch, timer dispatch and application callback draining.
- `ScratchpadStorage` is session/application storage; `DoJaStorageHost` separately models DoJa external storage, ADF `UseStorage` permission, storage capabilities, namespaces, open-file tracking and DoJa-specific I/O error translation.
- `MLDPlayer` and `MLDPCMPlayer` are substantial DoJa audio paths, not a simple wrapper around MIDP Player.

**Integration consequence:** route physical Android key events from the existing JL-Mod activity into a DoJa-only input adapter before MIDP key mapping consumes them; preserve down/up/repeat ordering and never change MIDP key behavior. Reimplement the storage roots/provider against JL-Mod's application data and selected document access while preserving DoJa permission and scratchpad semantics. Bridge MLD playback to the host audio output through a DoJa audio service; keep MLD parsing/synthesis semantics separate from MIDP media APIs.

## Concrete Android keypad mapping

The reference Android shell routes physical `KeyEvent` values through its own preferences and then calls `JamInputController`. The controller uses `DesktopKeyInputAdapter` with a 50 ms release debounce and dispatches into `DoJaRuntime.dispatchSyntheticKey` or `dispatchHostSoftKey`.

For the JL-Mod host adapter, keep the Android-to-DoJa mapping separate from MIDP `KeyMapper`. The DoJa action codes established by the reference `HostControlAction` enum are:

| Android key | DoJa action |
|---|---:|
| D-pad left / up / right / down | 16 / 17 / 18 / 19 |
| Enter / center | 20 |
| Numeric 0–9 | 0–9 |
| Star / pound | 10 / 11 |
| Backspace / clear | 32 |
| Menu | 35 |
| Soft-left / soft-right | host soft keys 0 / 1 |
| Camera (if present) | 56 |

Use the host's raw Android key down/up events. Call `JamInputController.pressDojaKey(code)` and `releaseDojaKey(code)` for DoJa actions, and `pressSoft(0/1)` / `releaseSoft(0/1)` for soft keys. Ignore repeated down events at the host boundary or let the DoJa controller's pressed-key/debounce state handle them. Release all held keys on pause, focus loss and shutdown. This table is a runtime default; future JL-Mod DoJa key settings can override it without changing MIDP mappings.

## Concrete host mapping

| PocketDoJa component | JL-Mod host target | Required modification |
|---|---|---|
| `DoJaRuntime`, `LaunchConfig` | `MicroActivity`, a new DoJa session/thread beside `MidletThread` | Remove desktop window ownership; lifecycle, pause/resume, shutdown and callbacks become JL-Mod-owned |
| `DesktopLauncher`, `JFrame`, `HostPanel`, `DesktopSurface`, `PlatformPresenter` | `MicroActivity` display container, existing overlay and Canvas/surface host | Replace AWT/Swing window/surface dependencies; bind `PlatformPresenter` to a JL-Mod-owned frame sink and size it from the host display target |
| `JamLauncher`, `JamMetadataResolver` | JL-Mod app import/library and a DoJa launch branch | Preserve JAM/ADF metadata semantics and resolve sibling JAR/SP resources generically |
| `JamDexHost`, `JamGameClassLoaderFactory` | A new DoJa class loader; reuse Android `DexClassLoader` and suitable JL-Mod tooling | Keep DoJa class/resource isolation; adapt bytecode rewrite and conversion/cache path independently of MIDP |
| `OglRenderer.Host`, `DesktopSurface` | JL-Mod display target / GL surface | Implement the host seam and a single GL-context ownership strategy; do not create a competing EGL context |
| `OglSoftwareRenderer`, `Software3DContext` | DoJa software frame target integrated with JL-Mod presentation | Keep as compatibility fallback; share buffers and frame scheduling with the host |
| `AndroidOglHardwareBackend` | One selected JL-Mod GL backend | Rework EGL/GLES entry points to use the selected context; no direct EGL14 context duplication |
| DoJa `Graphics`, `Canvas`, `Display`, `Frame` | JL-Mod surface and drawing target | Keep DoJa public API and paint/event behavior; adapt drawing and presentation, not MIDP classes |
| `JamInputController`, `DesktopKeyInputAdapter`, `HostControlAction` | `MicroActivity` raw Android key events | Use a DoJa-only Android-key-to-DoJa-code table and 50 ms release debounce; keep the MIDP `KeyMapper` unchanged |
| `ScratchpadStorage`, `DoJaStorageHost` | JL-Mod app-private data and document/storage access | Preserve per-app namespaces, ADF permissions, storage error mapping and cleanup |
| MLD players and audio presenters | JL-Mod audio output/session service | Adapt sample output, lifecycle and focus; retain MLD/MIDI parsing and timing |
| `DoJaVibrationSupport` | JL-Mod vibration/context service | Gate capability and use the active DoJa session; do not alter MIDP vibration settings |

## JL-Mod integration points verified in source

- `MainActivity` owns the app library and receives incoming package intents.
- `MicroActivity` receives the selected application path, owns the running display container and currently constructs `MicroLoader`, then loads MIDlets.
- `MicroLoader` initializes MIDP Display/M3G services and discovers MIDlet classes. Its existing implementation should remain on the MIDP path.
- `MidletThread` serializes MIDlet init/start/pause/destroy on a HandlerThread. A separate DoJa session thread should follow the host's threading discipline but call DoJa lifecycle contracts, not MIDlet methods.
- `Canvas` owns the current Android display surface and posts MIDP key events through `Display.postEvent`.
- `KeyMapper` already knows Android D-pad, numeric keypad, star/pound, enter and soft-key codes. DoJa must receive its own translated events without changing this MIDP mapping.
- JL-Mod's M3G `Platform` serializes native work on a dedicated executor. This is a useful ownership pattern, not permission to route DoJa 3D through M3G.
- `OpglGraphics` is an existing EGL10/GL11 backend. Its context lifecycle must be the chosen integration reference only if the DoJa backend can be safely adapted to it.

## Fixed compatibility gates

1. The DoJa runtime is enabled only when `Build.VERSION.SDK_INT >= 19`; below API 19, the existing JL-Mod Java ME path remains available and unchanged.
2. Do not raise JL-Mod's global minSdk or change its targetSdk to match PocketDoJa.
3. Keep all four source-supported ABIs: x86, armeabi-v7a, x86_64 and arm64-v8a. Do not remove native libraries or ABI outputs as an integration shortcut.
4. Do not replace JL-Mod's main renderer, activity, launcher or MIDP loader.
5. Do not use game-specific class names, resources, metadata or assumptions during this phase.
6. The final deliverable remains one JL-Mod APK.

## Implementation order after this audit

1. Add a DoJa host/session contract and API19 capability gate without touching the MIDP path.
2. Add the DoJa package resolver/class-loader boundary and generic resource provider.
3. Replace PocketDoJa desktop UI dependencies with a JL-Mod display bridge.
4. Connect DoJa key events, timers, callbacks, pause/resume and shutdown to the host.
5. Adapt scratchpad/storage and MLD audio to host services.
6. Integrate 2D rendering and software 3D presentation.
7. Adapt the DoJa hardware renderer to the selected host GL context; validate API semantics before enabling it.
8. Build the Universal APK and run emulator-level fixtures before opening any game package.

## Status after this pass

- [x] Decompiled all 42 selected PocketDoJa runtime/API classes from the exact reference APK.
- [x] Verified all three PocketDoJa DEX files are DEX 035 and suitable for the API19 Dalvik loader.
- [x] Added initial JL-Mod source bridge classes: isolated DoJa class loader, direct-Bitmap frame view and reflective runtime/session bridge.
- [x] Routed PocketDoJa `JamDexHost` to JL-Mod's existing dx 1.13 / ASM 9.6 toolchain through parent-first class resolution.
- [x] Added an API19 no-game instrumentation smoke test that loads the runtime DEX and verifies the host bytecode toolchain; CI execution is pending.
- [x] Added a reproducible overlay script and DoJa-only `MicroActivity` launch/lifecycle/key branch; the overlay step has succeeded in CI. Build/compile validation is still pending.
- [x] Identified the `PlatformPresenter` frame callback and direct Android `Bitmap` handoff as the host-display seam, plus desktop host/window dependencies, JAM/Dex pipeline, renderer host seam, independent EGL ownership, DoJa 3D object model, keypad action codes/debounce and storage contracts.
- [x] Mapped those responsibilities to concrete JL-Mod source integration points.
- [ ] Implement DoJa host/session and API19 gate.
- [ ] Implement the generic DoJa class/resource loader.
- [ ] Adapt display, input, audio, storage and 2D/3D render backends.
- [ ] Build and validate the single Universal APK.

No modified APK has been built yet.
