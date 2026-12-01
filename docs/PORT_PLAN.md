# Emulator-first JL-Mod + DoJa integration plan

## Product definition

Build exactly one modified JL-Mod Universal APK. JL-Mod remains the application shell, scheduler, rendering host and existing Java ME runtime. Add DoJa as a general platform runtime inside JL-Mod. Do not make implementation dependent on a specific game or its assets.

## Non-negotiable compatibility requirements

- Preserve the supplied JL-Mod Universal APK's Android requirements and ABI coverage.
- Do not change minSdk, target SDK, package identity or supported ABIs as an integration shortcut.
- Keep existing JL-Mod Java ME behavior and settings compatible.
- Deliver one APK, not a separate PocketDoJa application.

## Fixed binary references

- JL-Mod v0.87.1-250213 Universal Remod Jafar APK: behavioral baseline.
- Pinned JL-Mod source revision: editable source foundation, subject to auditing differences from Jafar's fork.
- PocketDoJa API19 debug APK in this repository: binary reference for DoJa runtime behavior.
- No public PocketDoJa source checkout or other PocketDoJa release is part of this project.

## Current scope: emulator only

Game-specific work is explicitly deferred. Do not inspect, disassemble, convert, patch or optimize Monster Hunter or any other game package during this phase. Do not use game bytecode/API references to decide the initial emulator architecture. First build the general DoJa runtime and its host integration.

## Core engineering principle

DoJa-specific complexity is hidden behind a JL-Mod-native compatibility/runtime layer. The game-facing DoJa class names, signatures, constants and behavioral contracts remain available. Internally, lifecycle, scheduling, input, audio, vibration, storage, timers, diagnostics and rendering are routed through common JL-Mod services wherever semantics match. Do not blindly rename DoJa APIs to MIDP APIs; implement DoJa-specific behavior where necessary.

## Phase 1 — audit the emulator references

- Inspect the exact JL-Mod source tree, build variants, app lifecycle, launcher, game session, event queue, key mapping, render surface, GL/EGL ownership, audio, storage and settings.
- Compare the source baseline with the supplied Remod Jafar APK to identify fork-specific behavior that must be preserved.
- Inspect the PocketDoJa APK's manifest, DEX inventory, runtime components, class loader, bytecode/DEX conversion, renderer, resource handling, native libraries and Android framework dependencies.
- Produce a subsystem map of DoJa runtime independent of any game.

## Phase 2 — define the host runtime contract

- JL-Mod owns the one application process, launcher, lifecycle, settings, render surface, event dispatch and Java ME runtime.
- Add a platform/runtime selector and DoJa game-session abstraction without changing the existing MIDP path.
- Define lifecycle, thread ownership, render scheduling, input, audio, storage, timer and cleanup contracts.
- Keep DoJa runtime implementation behind internal interfaces so it can reuse JL-Mod host services without leaking DoJa assumptions into MIDP code.

## Phase 3 — implement the general DoJa runtime

- Add DoJa application lifecycle and execution context.
- Implement required DoJa API facades and runtime services from the reference APK.
- Add class loading and any bytecode/DEX bridge as a reusable platform component, not a per-game patch.
- Implement generic JAM/JAR/SP package handling only after the runtime foundation and package contract are defined.
- Keep all conversion, verification and archive preparation off UI and frame threads.

## Phase 4 — graphics and performance integration

- Use one controlled GL context/render-thread ownership model.
- Integrate DoJa frame execution with JL-Mod scheduling; avoid duplicate busy render loops.
- Reuse JL-Mod's renderer/backend where semantics match, with explicit DoJa-facing adapters.
- Preserve DoJa 2D/3D API behavior and lifecycle.
- Use bounded workers, cancellation, reusable buffers, bounded caches and deterministic resource cleanup.
- Keep audio, timers and callbacks correctly scheduled independently of rendering.

## Phase 5 — general input and device services

- Route physical and virtual key events through JL-Mod's key/event architecture while preserving DoJa codes and down/up/repeat semantics.
- Reuse host audio, vibration, storage and settings services where equivalent.
- Preserve universal device architecture and original Android support requirements.

## Phase 6 — emulator validation before game testing

- Build the modified JL-Mod APK with the original build variants and ABI coverage.
- Verify ordinary MIDP titles still work.
- Verify DoJa runtime startup, lifecycle, rendering surface, input dispatch, audio service, storage, pause/resume and exit using runtime-level test fixtures.
- Only after these emulator-level gates pass, begin testing independent DoJa game packages. Monster Hunter is deferred and is not an implementation prerequisite.

## Current state

The repository has a pinned JL-Mod source baseline, two reference APKs and architecture/audit documentation. No DoJa runtime implementation or modified APK has been completed. The immediate next work is emulator/source audit and runtime subsystem extraction, not game-file analysis.
