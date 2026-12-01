# Renderer research

## JL-Mod

Repository: https://github.com/woesss/JL-Mod

JL-Mod is the target Java ME emulator. Its Mascot Capsule v3 support makes it a relevant runtime and implementation reference. Support does not prove that this DoJa 5.0 game will render correctly or at acceptable speed.

## MascotME

Repository: https://github.com/rmn20/MascotME

MascotME is a pure-J2ME Mascot Capsule v3 implementation based on JL-Mod's MCv3 code. It is a candidate for investigating a renderer that can be bundled with a normal Java ME game JAR.

## Required compatibility proof

Before committing to a renderer, verify:
- DoJa model data can be decoded into its expected geometry.
- Skeleton hierarchy and animation tracks preserve joint transforms.
- Texture formats, palettes, transparency, and materials match.
- Coordinate system, winding, depth, clipping, and blending are correct.
- 3D output composites correctly with the MIDP UI.
- Memory and frame time remain acceptable on the intended handset/runtime.

Do not claim Mascot Capsule is a drop-in replacement for DoJa 3D. Build a small proof-of-concept using actual game assets before choosing.
