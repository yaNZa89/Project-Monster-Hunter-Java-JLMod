#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
AAPT="$ANDROID_HOME/build-tools/35.0.0/aapt"
OUT="$ROOT/audit-output"
mkdir -p "$OUT"
REPORT="$OUT/reference-apk-audit.md"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

{
  echo "# Reference APK binary audit"
  echo
  echo "- Audit time (UTC): $(date -u +%FT%TZ)"
  echo "- JL-Mod source submodule: $(git -C upstream/JL-Mod rev-parse HEAD)"
  echo
  for apk in ./*.apk; do
    [ -f "$apk" ] || continue
    name="$(basename "$apk")"
    safe="$(printf '%s' "$name" | tr ' /()' '____' | tr -cd '[:alnum:]_.-')"
    work="$TMP/$safe"
    mkdir -p "$work"
    echo "## $name"
    echo
    echo "- Size: $(stat -c '%s bytes' "$apk")"
    echo "- SHA-256: $(sha256sum "$apk" | awk '{print $1}')"
    echo
    echo "### Manifest metadata"
    "$AAPT" dump badging "$apk" | grep -E '^(package:|sdkVersion:|targetSdkVersion:|native-code:|application-label:|launchable-activity:)' || true
    echo
    echo "### Manifest components and features"
    "$AAPT" dump xmltree "$apk" AndroidManifest.xml 2>/dev/null | grep -E 'E: (activity|activity-alias|service|receiver|provider|uses-feature|uses-permission)|A: android:name|A: android:exported|A: android:launchMode' | head -n 240 || true
    echo
    echo "### Permissions"
    "$AAPT" dump permissions "$apk" || true
    echo
    echo "### DEX files"
    unzip -Z1 "$apk" | grep -E '^classes([0-9]+)?\.dex$' || true
    echo
    echo "### Native libraries / ABIs"
    unzip -Z1 "$apk" | awk -F/ '$1 == "lib" && NF >= 3 {print $2 "/" $3}' | sort -u || true
    echo
    echo "### Resource and asset inventory"
    printf 'Resource files: '
    unzip -Z1 "$apk" | grep -c '^res/' || true
    printf 'Asset files: '
    unzip -Z1 "$apk" | grep -c '^assets/' || true
    printf 'Native libraries: '
    unzip -Z1 "$apk" | grep -Ec '^lib/[^/]+/[^/]+\.so$' || true
    echo
    echo "### DEX class inventory (JADX)"
    if jadx --no-res -d "$work/decompiled" "$apk" >"$work/jadx.log" 2>&1; then
      find "$work/decompiled/sources" -type f -name '*.java' 2>/dev/null | sed "s#^$work/decompiled/sources/##; s#/#.#g; s#\.java$##" | sort > "$work/classes.txt"
      printf 'Decompiled classes: '
      wc -l < "$work/classes.txt"
      echo
      echo "Top-level package counts:"
      awk -F. '{print $1 "." $2 "." $3}' "$work/classes.txt" | sort | uniq -c | sort -nr | head -n 60
      echo
      echo "Runtime-relevant class name matches:"
      grep -Ei 'doja|j2me|micro3d|mascot|midlet|microedition|loader|renderer|render|audio|sound|vibration|storage|file|jam|jad|classloader|dex' "$work/classes.txt" | head -n 300 || true
      echo
      cp "$work/classes.txt" "$OUT/$safe-classes.txt"
    else
      echo "JADX failed; see diagnostic excerpt below."
      tail -n 80 "$work/jadx.log" || true
    fi
    echo
    echo "### ZIP entry samples"
    unzip -Z1 "$apk" | grep -E '^(assets/|res/raw/|lib/)' | head -n 160 || true
    echo
  done
  echo "## Pinned JL-Mod source comparison"
  find upstream/JL-Mod/app/src -type f -name '*.java' 2>/dev/null | sed 's#^upstream/JL-Mod/app/src/##; s#/#.#g; s#\.java$##' | sort > "$TMP/upstream-classes.txt"
  echo "- Source Java files: $(wc -l < "$TMP/upstream-classes.txt")"
  echo
  echo "### Source build settings"
  grep -nE 'minSdk|targetSdk|compileSdk|abiFilters|splits|include\(' upstream/JL-Mod/build.gradle.kts upstream/JL-Mod/app/build.gradle.kts 2>/dev/null || true
  echo
  echo "The class lists for each supplied APK are attached as separate audit artifacts."
} | tee "$REPORT"
