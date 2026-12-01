# Repository APK binary audit

## Fixed reference inputs

Use only these two APKs already stored in this repository:

- JL-Mod reference APK: 7,784,400 bytes.
- PocketDoJa API 19 debug APK: 9,190,454 bytes.

The PocketDoJa APK in this repository is the sole source of truth for the DoJa implementation. Do not use a public PocketDoJa source checkout, a different release APK, or assumptions about another build.

## Required PocketDoJa APK inspection

Inspect the actual APK archive and record:
- application package name and version;
- minSdkVersion and targetSdkVersion from the binary manifest;
- activities, services, providers, permissions and themes;
- DEX files, package/class inventory and multidex setup;
- native libraries and supported ABIs;
- bundled JAR/AAR assets and embedded runtime resources;
- DoJa API implementation and application lifecycle;
- DEX conversion/loading path, if present;
- GLES renderer, surface/context lifecycle and rendering dependencies;
- file import flow and JAM/JAR/SP resolution;
- Android framework calls that may exceed API 19.

Perform the same metadata inventory on the JL-Mod APK. Compare the two binaries to identify collisions and the smallest integration boundary.

## Integration method

The APK is a binary reference, not a source tree. Do not merge the APKs by copying ZIP entries blindly. Extract and inspect classes/resources/manifest/native libraries, then integrate the minimum required implementation into the JL-Mod source base. Reconstruct or adapt source only where needed, and retain original notices.

Do not claim a successful integration until a reproducible JL-Mod-based APK builds and runs on Android 4.4/API 19.

## Scope restriction

This project deliberately does not depend on public PocketDoJa source repositories or their current build requirements. All DoJa-specific investigation must be grounded in the exact PocketDoJa APK committed to this repository.
