# JL-Mod runtime source audit (pinned baseline)

## Audited source revision

- Repository: https://github.com/woesss/JL-Mod
- Pinned source commit: cfb9c209c9546afe32b61dafb67398f5e91f777a
- Branch at audit time: dev
- Scope: emulator source only. No game package was used.

## Verified build configuration

From build.gradle.kts and app/build.gradle.kts at the pinned commit:

- minSdk is 14 (Android 4.0).
- targetSdk is 34 in this source revision.
- compileSdk is 34.
- NDK version is 22.1.7171670.
- Application namespace is ru.playsoftware.j2meloader.
- Application ID is ru.woesss.j2meloader.
- ABI splits include x86, armeabi-v7a, x86_64 and arm64-v8a, with a universal APK enabled.
- Main source compatibility and target compatibility are Java 17; Kotlin JVM target is 17.
- The app has emulator and midlet product flavors. The intended deliverable for this project is the full emulator flavor, not the midlet-port flavor.

Do not infer the exact supplied Remod Jafar APK's manifest values from source configuration. The binary audit workflow must still compare the actual APK. The user requirement remains to preserve the supplied Universal APK's Android baseline and ABI set.

## Host lifecycle and session

### MicroActivity

Path: app/src/main/java/javax/microedition/shell/MicroActivity.java

Verified responsibilities:
- Owns the Android activity hosting a running MIDlet.
- Reads display, status bar, vibration and screen behavior preferences.
- Creates MicroLoader and applies the selected profile configuration.
- Attaches skin and virtual keyboard layers to the overlay.
- Handles Android resume/pause and delegates to MidletThread.
- Resolves the selected application path from the launch intent.

DoJa integration should not replace this activity with a second Android app/activity workflow. Add a runtime/session abstraction while retaining the host activity and overlay behavior.

### MicroLoader

Path: app/src/main/java/javax/microedition/shell/MicroLoader.java

Verified responsibilities:
- Loads per-application ProfileModel configuration.
- Initializes Display and M3G Graphics3D services.
- Reads the application descriptor and discovers MIDlet entry classes.
- For full emulator mode, loads converted DEX through AppClassLoader and reflectively constructs the selected MIDlet.
- Applies runtime properties and configuration.

DoJa needs its own generic descriptor/entry-point and class-loading adapter, but must not contaminate or regress the existing MIDP loader path.

### MidletThread

Path: app/src/main/java/javax/microedition/shell/MidletThread.java

Verified responsibilities:
- Is a HandlerThread named MidletMain.
- Serializes MIDlet init/start/pause/destroy state transitions through a Handler.
- Loads the MIDlet during INIT and invokes lifecycle callbacks on the thread.
- Handles pause/resume and destroy requests.

This is a strong host pattern for a DoJa application thread/session state machine. DoJa callback ordering and lifecycle semantics still need a dedicated adapter.

## Event and input architecture

### EventQueue

Path: app/src/main/java/javax/microedition/lcdui/event/EventQueue.java

Verified behavior:
- Owns a dedicated MIDletEventQueue thread.
- Uses a synchronized linked queue and a callback lock to serialize event callbacks.
- Supports an optional immediate mode that runs events inline; its own comment warns that this violates serialization and can make behavior unpredictable.
- Supports queue clearing, start/stop, and serialized repaint processing.

DoJa events should be adapted into a compatible host event contract. Do not globally enable immediate mode as a performance shortcut. Key-down/key-up ordering and callback serialization must be preserved.

### Canvas

Path: app/src/main/java/javax/microedition/lcdui/Canvas.java

Verified source imports and structure show that Canvas is a major host display/input/render integration point. It uses Android OpenGL ES, GLSurfaceView, surface and overlay components, event objects, key mapping, and virtual keyboard support.

DoJa display integration should attach to the host surface/overlay architecture without changing the existing MIDP Canvas behavior.

## Existing 3D and GL infrastructure

### M3G Graphics3D

Path: app/src/main/java/javax/microedition/m3g/Graphics3D.java

Verified behavior:
- Implements the JSR-184 M3G API, not DoJa Graphics3D.
- Has a singleton instance and native peer/interface.
- Supports binding Graphics or Image2D targets.
- Uses Platform.executeInUIThread with M3gRunnable for several native operations, including target binding/release, clear and render calls.
- Tracks target, viewport, depth and render state.

This is an existing host 3D facility, but it is not a substitute for DoJa APIs. Its threading and render-target contracts must be respected by any adapter.

### M3gRunnable

Path: app/src/main/java/javax/microedition/m3g/M3gRunnable.java

Wraps UI-thread native operations, captures thrown exceptions and rethrows unchecked failures through checkAndThrow. DoJa integration must preserve failure propagation across thread boundaries.

### OpglGraphics

Path: app/src/main/java/com/mexa/opgl/OpglGraphics.java

Uses EGL10, GL11/GL11Ext and an ExecutorService for GL work. This is another important existing GL backend. Its context ownership and serialization model must be traced before choosing a single render-thread integration strategy.

### Mascot Capsule RenderProxy

Path: app/src/main/java/com/mascotcapsule/micro3d/v3/RenderProxy.java

Maps Mascot Capsule v3 render state such as transforms, textures, lighting, toon shading, transparency and projection into the JL-Mod rendering implementation. This is a possible backend reuse point only where DoJa semantics match; it is not itself a DoJa API adapter.

## Immediate implementation implications

1. Add a platform-neutral game-session contract at the host boundary, preserving the existing MIDlet session implementation.
2. Add a DoJa session/thread state machine modeled on the host lifecycle pattern, not by invoking MIDlet callbacks.
3. Add a DoJa event adapter into the existing serialized event architecture.
4. Add a DoJa display bridge that cooperates with the existing Canvas/overlay/surface lifecycle.
5. Audit GL context ownership across Canvas, M3G Platform, OpglGraphics and Mascot before writing the DoJa Graphics3D adapter.
6. Keep all DoJa code in a separate package/module namespace and keep MIDP code unchanged wherever possible.
7. Only after the host contract is stable, inspect the PocketDoJa reference APK to identify the general DoJa runtime components that must be ported or reconstructed.

## Supplied Jafar APK binary facts

The exact supplied Remod Jafar APK was inspected on 2026-12-01:

- Package `ru.woesss.j2meloader`, version `0.87.1 (Remod Jafar)`, versionCode 48.
- minSdk 14, targetSdk 34.
- Two DEX files, 4,580 defined classes.
- Native ABIs actually packaged: `armeabi-v7a` and `arm64-v8a`.
- 36 native libraries, including `libmicro3d.so`, `libjavam3g.so`, `libgles_utils.so`, and MMAPI/audio libraries.
- MainActivity: `ru.playsoftware.j2meloader.MainActivity`; game host: `javax.microedition.shell.MicroActivity`.
- The binary contains `com.tubagus.jafar.sodik` and three nested classes, with no corresponding Java source path in the pinned upstream tree. This is a Jafar-specific binary difference candidate; behavior remains to be inspected.

## Not yet verified

- Full method/signature and bytecode behavior of the Jafar-only class family.
- Exact GL context ownership across every rendering subsystem.
- A working DoJa runtime implementation or APK build.

See [Supplied Reference APK Binary Audit](REFERENCE_APK_BINARY_AUDIT.md) for the full binary inventory and PocketDoJa class-family map.

This audit records inspected source facts, not a completed integration.
