# DoJa 5.0 API translation strategy

## Why this layer exists

The goal is for a DoJa game to behave like an ordinary game entry inside JL-Mod. The compatibility layer absorbs JAM parsing, DoJa application lifecycle, API differences, storage, class loading and rendering integration. The original game bytecode and assets remain intact unless a measured compatibility defect requires a narrowly scoped transform.

This document is a strategy baseline. Exact implementation priorities must be confirmed by the constant-pool/member-reference audit of the repository's mhi_9_ID.jar and by inspection of the PocketDoJa reference APK.

## Important Graphics3D fact

The official DoJa 5.x guide states that the standard DoJa 4.0+ 3D graphics API was based on HI Corporation's Mascot Capsule Engine Micro 3D Edition v4. DoJa 5.0 also adds the Graphics3D collision package. Therefore JL-Mod's existing Mascot/native rendering implementation is a potentially valuable engine/backend to reuse.

That does **not** mean the DoJa API can be replaced with JL-Mod's Mascot Capsule API by renaming packages. DoJa's public class contracts, method behavior, object lifecycle, model/resource loading, render state and timing must be preserved by an explicit DoJa-facing adapter. Reuse the backend only after confirming semantic equivalence for each operation.

Reference: [NTT DOCOMO i-appli Content Developer's Guide for DoJa 5.x, Chapter 13](https://www.docomo.ne.jp/english/binary/pdf/service/developer/make/content/iappli/technical_data/doja/jguidefordoja5_x_en_080527.pdf#page=193).

## Translation layers

| DoJa surface | JL-Mod host service / implementation direction | Compatibility requirement |
|---|---|---|
| JAM / ADF | JL-Mod package resolver | Parse AppClass, AppParam, ProfileVer, AppSize, SPsize, DrawArea, TargetDevice and companion package relationships. |
| IApplication lifecycle | JL-Mod game session lifecycle | Preserve init/start/pause/resume/destroy ordering and application arguments. |
| Canvas / Display / event callbacks | JL-Mod event queue and surface lifecycle | Preserve callback ordering, current-frame rules, repaint semantics and key event behavior. |
| Graphics / Image / Font | JL-Mod-managed 2D renderer and image/font resources | Match clipping, coordinate, color, alpha, font metrics and image semantics. |
| Graphics3D / Object3D / Figure / Group / Primitive / Texture / Light / Fog | DoJa facade over JL-Mod Mascot/native backend where equivalent | Preserve DoJa API and model state; translate unsupported differences explicitly. |
| Graphics3D collision package | Existing collision implementation if equivalent, otherwise compatibility implementation | Match DoJa collision shapes, bounds and query behavior. |
| JAR resources / InputConnection | Unified per-game resource provider | Resolve archive entries efficiently; avoid repeated ZIP scans/decompression in frame callbacks. |
| ScratchPad / SP | Per-game persistent storage adapter | Preserve declared size, offsets, read/write semantics and persistence across sessions. |
| Sound / AudioPresenter / vibration | JL-Mod audio and device services | Preserve asynchronous playback, volume, stop and lifecycle behavior. |
| Timer / utility callbacks | Host scheduler / bounded worker queues | Preserve timing and callback ordering without busy loops or thread-per-timer design. |
| Physical keys / soft keys | JL-Mod key mapper and event queue | Preserve DoJa key codes, down/up order, repeats and Nokia 6300 4G navigation controls. |

## Runtime pipeline

1. User selects a JAM package from the normal JL-Mod library/import flow.
2. Resolver parses JAM and validates the declared AppClass, JAR size, profile, draw area and SP requirement.
3. Resolver locates the companion JAR and optional SP in the selected folder; it does not require copying files into an app-private-only directory.
4. Bytecode/API audit identifies required DoJa classes and signatures. Class loading or DEX transformation is performed once, off the UI and frame threads, and cached by package hash plus runtime version.
5. A DoJa game session is created inside the JL-Mod process and attached to the host lifecycle, event queue, render surface, audio and input services.
6. DoJa API facades preserve the game-facing contracts while delegating to host services.
7. Session teardown releases GL resources, workers, archive handles and per-session state without disturbing the MIDP runtime.

## First compatibility milestone

Do not begin by implementing the entire DoJa 5.0 API. Use the bytecode audit to build a minimum API closure for this exact game:
- all directly referenced DoJa classes and member signatures;
- superclass/interface requirements;
- transitively required runtime classes;
- resources and SP access paths;
- 3D model, animation, texture and collision APIs actually invoked.

Implement and test this closure first, then expand the runtime toward broader DoJa compatibility. Monster Hunter is the primary stress test, not the only supported title.

## Performance rules

- Keep one controlled EGL/GL context owner and avoid a competing second frame loop.
- Reuse the JL-Mod render scheduler when DoJa callback timing permits; otherwise bridge it with explicit pacing.
- Cache immutable model, texture and archive data; use bounded caches and per-game cleanup.
- Decode resources and perform class conversion off the render thread.
- Reuse typed buffers and avoid per-frame allocations in model submission and animation.
- Measure game update, CPU render submission, GPU wait/swap, model/texture load, class load and heap separately.

## Validation gates

- API closure report generated from the exact repository JAR.
- Binary audit of the exact PocketDoJa reference APK completed.
- JAM/JAR/SP package resolution tested independently of rendering.
- 2D title reaches gameplay and responds to keys.
- Monster Hunter reaches its first 3D scene with correct model/animation/resource loading.
- Compare frame pacing and memory against the PocketDoJa APK on the same physical device.
- Ordinary JL-Mod MIDlets continue to launch unchanged.
- One universal JL-Mod APK installs without changing the original Android 4.0+ minimum or supported ABIs.
