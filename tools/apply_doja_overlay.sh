#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
JL="$ROOT/upstream/JL-Mod"
SRC="$ROOT/integration/src/main/java/ru/playsoftware/j2meloader/doja"
DEST="$JL/app/src/main/java/ru/playsoftware/j2meloader/doja"
ASSETS="$JL/app/src/emulator/assets"
TEST_SRC="$ROOT/integration/src/androidTest/java/ru/playsoftware/j2meloader/doja"
TEST_DEST="$JL/app/src/androidTest/java/ru/playsoftware/j2meloader/doja"

if [[ ! -d "$JL/app/src/main/java" ]]; then
  echo "Pinned JL-Mod source submodule is missing" >&2
  exit 2
fi
mkdir -p "$DEST" "$ASSETS" "$TEST_DEST"
cp "$SRC"/*.java "$DEST/"
cp "$TEST_SRC"/*.java "$TEST_DEST/"
cp "$ROOT/PocketDoJa-legacy-v1.3.0a-api19-debug.apk" "$ASSETS/doja-runtime.apk"
python3 "$ROOT/tools/patch_microactivity.py" \
  "$JL/app/src/main/java/javax/microedition/shell/MicroActivity.java"
python3 "$ROOT/tools/patch_doja_installer.py" "$JL"
