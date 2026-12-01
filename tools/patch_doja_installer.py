#!/usr/bin/env python3
"""Route DoJa JAM packages around JL-Mod's MIDP-only installer."""

from pathlib import Path
import sys


def replace_once(path: Path, old: str, new: str, label: str) -> None:
    text = path.read_text(encoding="utf-8")
    if new in text:
        return
    if old not in text:
        raise SystemExit(f"patch anchor not found ({label}) in {path}")
    path.write_text(text.replace(old, new, 1), encoding="utf-8")


root = Path(sys.argv[1])
main = root / "app/src/main/java/ru/playsoftware/j2meloader/MainActivity.java"
fragment = root / "app/src/main/java/ru/playsoftware/j2meloader/applist/AppsListFragment.java"
picker = root / "app/src/main/java/ru/playsoftware/j2meloader/filepicker/FilteredFilePickerFragment.java"

replace_once(
    main,
    "import ru.woesss.j2me.installer.InstallerDialog;\n",
    "import ru.woesss.j2me.installer.InstallerDialog;\n"
    "import ru.playsoftware.j2meloader.doja.DoJaInstallerDialog;\n",
    "MainActivity DoJa installer import",
)
replace_once(
    main,
    "\t\tif (uri != null) {\n"
    "\t\t\tInstallerDialog.newInstance(uri).show(getSupportFragmentManager(), \"installer\");\n"
    "\t\t}\n",
    "\t\tif (uri != null) {\n"
    "\t\t\tif (DoJaInstallerDialog.shouldHandle(uri)) {\n"
    "\t\t\t\tDoJaInstallerDialog.newInstance(uri).show(getSupportFragmentManager(), \"doja-installer\");\n"
    "\t\t\t} else {\n"
    "\t\t\t\tInstallerDialog.newInstance(uri).show(getSupportFragmentManager(), \"installer\");\n"
    "\t\t\t}\n"
    "\t\t}\n",
    "MainActivity incoming package route",
)

replace_once(
    fragment,
    "import ru.woesss.j2me.installer.InstallerDialog;\n",
    "import ru.woesss.j2me.installer.InstallerDialog;\n"
    "import ru.playsoftware.j2meloader.doja.DoJaInstallerDialog;\n",
    "AppsListFragment DoJa installer import",
)
replace_once(
    fragment,
    "\t\tif (appUri != null) {\n"
    "\t\t\tInstallerDialog.newInstance(appUri).show(getParentFragmentManager(), \"installer\");\n"
    "\t\t\tappUri = null;\n"
    "\t\t}\n",
    "\t\tif (appUri != null) {\n"
    "\t\t\tshowInstaller(appUri);\n"
    "\t\t\tappUri = null;\n"
    "\t\t}\n",
    "AppsListFragment incoming package route",
)
replace_once(
    fragment,
    "\tprivate void onActivityResult(Uri uri) {\n"
    "\t\tif (uri == null) {\n"
    "\t\t\treturn;\n"
    "\t\t}\n"
    "\t\tpreferences.edit()\n"
    "\t\t\t\t.putString(PREF_LAST_PATH, uri.getPath())\n"
    "\t\t\t\t.apply();\n"
    "\t\tInstallerDialog.newInstance(uri).show(getParentFragmentManager(), \"installer\");\n"
    "\t}\n",
    "\tprivate void showInstaller(Uri uri) {\n"
    "\t\tif (DoJaInstallerDialog.shouldHandle(uri)) {\n"
    "\t\t\tDoJaInstallerDialog.newInstance(uri).show(getParentFragmentManager(), \"doja-installer\");\n"
    "\t\t} else {\n"
    "\t\t\tInstallerDialog.newInstance(uri).show(getParentFragmentManager(), \"installer\");\n"
    "\t\t}\n"
    "\t}\n\n"
    "\tprivate void onActivityResult(Uri uri) {\n"
    "\t\tif (uri == null) {\n"
    "\t\t\treturn;\n"
    "\t\t}\n"
    "\t\tpreferences.edit()\n"
    "\t\t\t\t.putString(PREF_LAST_PATH, uri.getPath())\n"
    "\t\t\t\t.apply();\n"
    "\t\tshowInstaller(uri);\n"
    "\t}\n",
    "AppsListFragment package dispatcher",
)

replace_once(
    picker,
    'Arrays.asList(".jad", ".jar", ".kjx")',
    'Arrays.asList(".jad", ".jar", ".kjx", ".jam")',
    "show JAM files in picker",
)

print("Installed DoJa-aware package routing in MainActivity, app list and file picker")
