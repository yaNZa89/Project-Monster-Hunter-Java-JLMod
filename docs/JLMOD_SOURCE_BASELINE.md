# JL-Mod source baseline audit

## Source identified

- Upstream project: https://github.com/woesss/JL-Mod
- Candidate source revision: `cfb9c209c9546afe32b61dafb67398f5e91f777a`
- Revision date: 2025-02-13
- Commit message: `Update proguard rules`
- The supplied Remod Jafar APK filename contains `0.87.1-250213`; the public version listing identifies the matching build suffix as `cfb9c20112`. This is a strong version/revision match, but does not prove that the Jafar APK is byte-for-byte an upstream build. Jafar-specific modifications remain to be identified from the APK.

## What this gives the project

The upstream revision is a complete Android Gradle project, not just emulator Java classes. It includes:
- Android app module and manifest;
- Java/Kotlin application sources;
- native C/C++ and JNI/GLES code;
- dexlib module and Gradle dependency configuration;
- Android build workflow and ABI split configuration.

The checked source configuration sets:
- `minSdk = 14`;
- `targetSdk = 34`;
- ABI outputs for `x86`, `armeabi-v7a`, `x86_64`, and `arm64-v8a`, plus a universal APK.

The public listing for the supplied Remod Jafar variant reports Android 4.0 minimum and target SDK 14. The target-SDK difference is therefore a fork/build-configuration delta to verify against the actual APK manifest. Do not silently copy the upstream target SDK over the supplied Jafar build's behavior. Keep the existing minimum and all four ABIs.

## What is not established yet

- No Jafar-specific source repository has been located.
- The supplied Jafar APK's binary manifest, DEX and native libraries have not yet been extracted in this environment. GitHub's text-file API does not return binary APK contents.
- Therefore, we have not yet proven which Jafar-only patches, resources, settings or build changes differ from upstream commit `cfb9c20`.
- No integrated DoJa code has been written and no modified APK has been built.

## Integration decision

Use upstream commit `cfb9c20` as the reproducible source foundation, then compare it against the supplied Remod Jafar APK before changing the app shell. Preserve the supplied APK's package identity, Android 4.0+ minimum, target-SDK behavior and Universal ABI coverage. Port only confirmed Jafar-specific differences that matter to the existing app behavior.

Do not replace the app with current `dev` branch blindly: it has moved on since February 2025. Do not use a newer upstream build as a substitute for the user's supplied Jafar APK.

## Next binary audit

Obtain the actual APK bytes in a build environment with Android SDK/build-tools (or download the exact repository asset), then inspect with `apkanalyzer`, `aapt dump badging`, `apkanalyzer dex packages`, `unzip -l`, and native-library inventory. Record SHA-256 hashes so later comparisons are reproducible.

## Host integration points found in the source snapshot

The source tree was inspected at the pinned revision, not at today's moving `dev` branch.

- `ru.playsoftware.j2meloader.MainActivity` owns the launcher/library and incoming package intents.
- `javax.microedition.shell.MicroActivity` owns the MIDlet session lifecycle, pause/resume, screen, key handling and MIDlet launch.
- `javax.microedition.lcdui.event.EventQueue` is a dedicated serialized event thread with a synchronized queue and event recycling/coalescing behavior. DoJa callbacks should not be pushed into the MIDP queue blindly; use an adapter that preserves each runtime's callback ordering.
- `javax.microedition.m3g.Platform` creates a single-thread executor named `M3G`; native M3G calls are submitted to it and synchronously awaited. This is a concrete thread-ownership pattern, not a general instruction to run all DoJa work on the UI thread.
- `com.mexa.opgl.OpglGraphics` owns EGL10/GL interfaces and uses executor-backed GL operations. Its context lifecycle and synchronization need to be traced before sharing any GL surface.
- `javax.microedition.lcdui.keyboard.KeyMapper` already maps Android DPAD, numeric keypad, star/pound, enter, soft keys, and custom layouts. The DoJa input adapter should consume raw Android key down/up events before or alongside the MIDP mapping without changing MIDP behavior.

### Consequence for DoJa

Keep the DoJa runtime isolated behind a host adapter. Reuse host lifecycle, input source, storage/file-picker services and proven executor/cache patterns, but do not call DoJa Graphics3D through the Mascot Capsule or M3G APIs. DoJa rendering must retain its own API semantics and explicit EGL/GL ownership. The correct GL integration point can only be selected after tracing the complete `OpglGraphics` surface/context lifecycle and inspecting the PocketDoJa APK renderer.

## Pinned source added to this project

The upstream source has now been attached as a Git submodule at `upstream/JL-Mod`, pinned to `cfb9c209c9546afe32b61dafb67398f5e91f777a`. This keeps the source revision reproducible and avoids copying a moving branch into the project.

When cloning locally, initialize it with:

```sh
git clone --recurse-submodules https://github.com/yaNZa89/Project-Monster-Hunter-Java-JLMod.git
```

This is upstream JL-Mod source, **not Jafar's private/remodified source**. It is the closest matching public baseline identified so far. The supplied Jafar APK remains the reference whose fork-specific differences must be audited before finalizing the build.
