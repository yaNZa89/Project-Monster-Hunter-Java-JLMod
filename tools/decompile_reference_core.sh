#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
OUT="$ROOT/audit-output/pocketdoja-core"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$OUT"

APK="$ROOT/PocketDoJa-legacy-v1.3.0a-api19-debug.apk"
VERSION="1.5.7"
curl -fsSL "https://github.com/skylot/jadx/releases/download/v$VERSION/jadx-$VERSION.zip" -o "$TMP/jadx.zip"
unzip -q "$TMP/jadx.zip" -d "$TMP/jadx"
JADX="$(find "$TMP/jadx" -type f -name jadx | head -n 1)"
if [ -z "$JADX" ]; then
  echo "JADX executable not found in official release archive" >&2
  find "$TMP/jadx" -maxdepth 4 -type f | head -n 80 >&2
  exit 1
fi
chmod +x "$JADX"
"$JADX" --version

"$JADX" --no-res -d "$TMP/decompiled" "$APK" >"$TMP/jadx.log" 2>&1 || {
  echo "JADX returned a non-zero exit; retaining any source files it produced." >&2
  tail -n 80 "$TMP/jadx.log" >&2
}

SOURCE="$TMP/decompiled/sources"
CLASSES=(
  opendoja/host/DoJaRuntime.java
  opendoja/host/JamLauncher.java
  opendoja/host/JamMetadataResolver.java
  opendoja/host/JamGameJarLocator.java
  opendoja/host/JamGameClassLoaderFactory.java
  opendoja/host/DoJaEncoding.java
  opendoja/host/LaunchConfig.java
  opendoja/host/DoJaProfile.java
  opendoja/host/DesktopLauncher.java
  opendoja/host/DesktopSurface.java
  opendoja/host/ExternalFrameRenderer.java
  opendoja/host/HostDisplayTarget.java
  opendoja/android/EntryActivity.java
  opendoja/android/JamSurfaceView.java
  opendoja/android/DisplayActivity.java
  opendoja/android/JamDexHost.java
  com/android/dx/Version.java
  com/android/dx/command/dexer/Main.java
  org/objectweb/asm/Opcodes.java
  opendoja/host/ogl/OglRenderer.java
  opendoja/host/ogl/OglSoftwareRenderer.java
  opendoja/host/ogl/AndroidOglHardwareBackend.java
  opendoja/g3d/DojaGraphics3DRenderer.java
  opendoja/g3d/OptJ3DRenderer.java
  opendoja/g3d/MascotFigure.java
  opendoja/g3d/MbacModel.java
  opendoja/g3d/MascotActionTableData.java
  opendoja/g3d/SoftwareTexture.java
  opendoja/g3d/TextureCoordinateTransform.java
  com/nttdocomo/ui/graphics3d/Figure.java
  com/nttdocomo/ui/graphics3d/_Graphics3DInternalAccess.java
  com/nttdocomo/ui/graphics3d/_PrimitiveRenderStateAccess.java
  com/nttdocomo/opt/ui/j3d/Figure.java
  com/nttdocomo/opt/ui/j3d/Texture.java
  com/nttdocomo/opt/ui/j3d/PrimitiveArray.java
  opendoja/g3d/Software3DContext.java
  opendoja/g3d/MascotLoader.java
  opendoja/g3d/D4ObjectLoader.java
  opendoja/host/storage/DoJaStorageHost.java
  opendoja/host/ScratchpadStorage.java
  opendoja/host/HostInputRouter.java
  opendoja/host/HostControlAction.java
  opendoja/host/HostKeybindProfile.java
  opendoja/host/HostInputBinding.java
  opendoja/android/JamInputController.java
  opendoja/host/HostDisplayTarget.java
  opendoja/host/OpenDoJaPaths.java
  opendoja/host/JamNamedModuleResourceBridge.java
  opendoja/compat/awt/image/BufferedImage.java
  opendoja/host/DesktopKeyInputAdapter.java
  opendoja/host/device/DoJaVibrationSupport.java
  opendoja/audio/mld/MLDPlayer.java
  opendoja/audio/mld/MLDPCMPlayer.java
  com/nttdocomo/ui/IApplication.java
  com/nttdocomo/ui/MApplication.java
  com/nttdocomo/ui/Canvas.java
  com/nttdocomo/ui/Display.java
  com/nttdocomo/ui/Graphics.java
  com/nttdocomo/ui/Frame.java
  com/nttdocomo/ui/graphics3d/Graphics3D.java
  com/nttdocomo/ui/ShortTimer.java
  com/nttdocomo/opt/ui/j3d/Graphics3D.java
  com/nttdocomo/opt/ui/j3d2/C3DGraphics.java
  com/nttdocomo/opt/ui/j3d2/C3DCanvas.java
  com/docomostar/ui/graphics3d/Graphics3D.java
)
: > "$OUT/decompiled-class-index.txt"
for rel in "${CLASSES[@]}"; do
  src="$SOURCE/$rel"
  if [ -f "$src" ]; then
    mkdir -p "$OUT/$(dirname "$rel")"
    cp "$src" "$OUT/$rel"
    printf 'FOUND %s\n' "$rel" >> "$OUT/decompiled-class-index.txt"
  else
    printf 'NOT_DECOMPILED %s\n' "$rel" >> "$OUT/decompiled-class-index.txt"
  fi
done
cp "$TMP/jadx.log" "$OUT/jadx.log" 2>/dev/null || true
echo "Selected core source files: $(grep -c '^FOUND ' "$OUT/decompiled-class-index.txt" || true)"
echo "Class index: $OUT/decompiled-class-index.txt"
