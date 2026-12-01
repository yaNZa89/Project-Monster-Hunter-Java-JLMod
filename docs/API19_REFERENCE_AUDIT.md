# Reference APK and upstream source audit

## Files present in this repository

- JL-Mod reference APK: 7,784,400 bytes.
- PocketDoJa API 19 debug APK: 9,190,454 bytes.

The PocketDoJa binary is the user's replacement and must be treated as the exact compatibility reference for this integration. Its package metadata, manifest, DEX contents, native libraries and runtime behavior still need to be inspected before implementation.

## Public upstream Pocket DoJa

Repository: https://github.com/shibesan-dev/Pocket_DoJa

The public upstream project identifies itself as an Android emulator based on OpenDoJa. Its documented source layout separates:
- app: Android application/UI and integration.
- opendoja: OpenDoJa host/runtime implementation.
- dexlib: DEX utilities.
- configs and public resources.

The upstream README currently documents compileSdk 34, minSdk 24 and JDK 17. This is not compatible with the project's API 19 target as-is. The user's replacement APK is labelled API 19, so it may be a legacy build, fork, or specially modified build. Do not assume current upstream main is the exact source for that APK.

## Required binary audit

Before copying source or changing Gradle configuration, inspect both APKs and record:
- applicationId/package name and version;
- minSdkVersion and targetSdkVersion;
- manifest activities, services, providers, permissions and themes;
- DEX files, class/package inventory and multidex setup;
- native libraries and supported ABIs;
- bundled JAR/AAR dependencies and resource collisions;
- Java class-file/DEX conversion path;
- OpenGL ES requirements and renderer lifecycle.

Then identify the source commit that produced the API 19 PocketDoJa APK. If exact source cannot be identified, use the public source as a reference and validate each difference against the APK. Do not blindly copy the public app module into JL-Mod.

## Licensing

Pocket DoJa declares GPL-3.0. OpenDoJa and third-party components have their own notices/terms. Any source integration must retain copyright and license notices and comply with the applicable license obligations. JL-Mod is Apache-2.0; combining components requires preserving both sets of obligations and checking compatibility before distribution.
