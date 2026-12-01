#!/usr/bin/env python3
"""Apply the DoJa-only launch branch to the pinned JL-Mod MicroActivity."""

from pathlib import Path
import sys

source = Path(sys.argv[1])
text = source.read_text(encoding="utf-8")


def replace_once(old: str, new: str, label: str) -> None:
    global text
    if new in text:
        return
    if old not in text:
        raise SystemExit(f"patch anchor not found: {label}")
    text = text.replace(old, new, 1)


replace_once(
    "import android.widget.EditText;\n",
    "import android.widget.EditText;\nimport android.widget.FrameLayout;\n",
    "FrameLayout import",
)
replace_once(
    "import ru.playsoftware.j2meloader.databinding.DialogInputBinding;\n",
    "import ru.playsoftware.j2meloader.databinding.DialogInputBinding;\n"
    "import ru.playsoftware.j2meloader.doja.DoJaFrameView;\n"
    "import ru.playsoftware.j2meloader.doja.DoJaRuntimeBridge;\n",
    "DoJa bridge imports",
)
replace_once(
    "\tprivate ActivityMicroBinding binding;\n",
    "\tprivate ActivityMicroBinding binding;\n"
    "\tprivate DoJaRuntimeBridge doJaBridge;\n"
    "\tprivate DoJaFrameView doJaFrameView;\n"
    "\tprivate boolean doJaActive;\n",
    "DoJa host fields",
)
replace_once(
    "\t\tmicroLoader = new MicroLoader(this, appPath);\n",
    "\t\tif (BuildConfig.FULL_EMULATOR) {\n"
    "\t\t\tFile jamFile = DoJaRuntimeBridge.resolveJamFile(appPath);\n"
    "\t\t\tif (jamFile != null) {\n"
    "\t\t\t\tstartDoJa(jamFile);\n"
    "\t\t\t\treturn;\n"
    "\t\t\t}\n"
    "\t\t}\n"
    "\t\tmicroLoader = new MicroLoader(this, appPath);\n",
    "DoJa launch selection",
)
replace_once(
    "\tpublic void onResume() {\n"
    "\t\tsuper.onResume();\n"
    "\t\tvisible = true;\n"
    "\t\tMidletThread.resumeApp();\n"
    "\t}\n",
    "\tpublic void onResume() {\n"
    "\t\tsuper.onResume();\n"
    "\t\tvisible = true;\n"
    "\t\tif (doJaActive && doJaBridge != null) {\n"
    "\t\t\tdoJaBridge.resume();\n"
    "\t\t} else {\n"
    "\t\t\tMidletThread.resumeApp();\n"
    "\t\t}\n"
    "\t}\n",
    "DoJa resume branch",
)
replace_once(
    "\tpublic void onPause() {\n"
    "\t\tvisible = false;\n"
    "\t\thideSoftInput();\n"
    "\t\tMidletThread.pauseApp();\n"
    "\t\tsuper.onPause();\n"
    "\t}\n",
    "\tpublic void onPause() {\n"
    "\t\tvisible = false;\n"
    "\t\thideSoftInput();\n"
    "\t\tif (doJaActive && doJaBridge != null) {\n"
    "\t\t\tdoJaBridge.pause();\n"
    "\t\t} else {\n"
    "\t\t\tMidletThread.pauseApp();\n"
    "\t\t}\n"
    "\t\tsuper.onPause();\n"
    "\t}\n",
    "DoJa pause branch",
)
replace_once(
    "\t\t\t\t\tMidletThread.destroyApp();\n"
    "\t\t\t\t})\n"
    "\t\t\t\t.setNeutralButton(R.string.action_settings, (d, w) -> {\n"
    "\t\t\t\t\thideSoftInput();\n"
    "\t\t\t\t\tConfig.startApp(this, appName, appPath, true);\n"
    "\t\t\t\t\tMidletThread.destroyApp();\n",
    "\t\t\t\t\tif (doJaActive) {\n"
    "\t\t\t\t\t\tif (doJaBridge != null) doJaBridge.close();\n"
    "\t\t\t\t\t\tfinish();\n"
    "\t\t\t\t\t} else {\n"
    "\t\t\t\t\t\tMidletThread.destroyApp();\n"
    "\t\t\t\t\t}\n"
    "\t\t\t\t})\n"
    "\t\t\t\t.setNeutralButton(R.string.action_settings, (d, w) -> {\n"
    "\t\t\t\t\thideSoftInput();\n"
    "\t\t\t\t\tConfig.startApp(this, appName, appPath, true);\n"
    "\t\t\t\t\tif (doJaActive) {\n"
    "\t\t\t\t\t\tif (doJaBridge != null) doJaBridge.close();\n"
    "\t\t\t\t\t\tfinish();\n"
    "\t\t\t\t\t} else {\n"
    "\t\t\t\t\t\tMidletThread.destroyApp();\n"
    "\t\t\t\t\t}\n",
    "DoJa exit confirmation",
)
replace_once(
    "\tpublic boolean dispatchKeyEvent(KeyEvent event) {\n"
    "\t\tif (event.getKeyCode() == KeyEvent.KEYCODE_MENU)\n",
    "\tpublic boolean dispatchKeyEvent(KeyEvent event) {\n"
    "\t\tif (doJaActive && doJaBridge != null && doJaBridge.dispatchKeyEvent(event)) {\n"
    "\t\t\treturn true;\n"
    "\t\t}\n"
    "\t\tif (event.getKeyCode() == KeyEvent.KEYCODE_MENU)\n",
    "DoJa physical key routing",
)
insert_before = "\tprivate class SetCurrentEvent extends SimpleEvent {"
start_method = """
\tprivate void startDoJa(File jamFile) {
\t\tif (!DoJaRuntimeBridge.isSupported()) {
\t\t\tshowDoJaError(new UnsupportedOperationException(
\t\t\t\t\t"DoJa support requires Android 4.4 / API 19 or later"));
\t\t\treturn;
\t\t}
\t\tdoJaActive = true;
\t\tbinding.displayableContainer.removeAllViews();
\t\tdoJaFrameView = new DoJaFrameView(this);
\t\tbinding.displayableContainer.addView(doJaFrameView,
\t\t\t\tnew FrameLayout.LayoutParams(
\t\t\t\t\tFrameLayout.LayoutParams.MATCH_PARENT,
\t\t\t\t\tFrameLayout.LayoutParams.MATCH_PARENT));
\t\tbinding.toolbar.setVisibility(View.GONE);
\t\tif (getSupportActionBar() != null) {
\t\t\tgetSupportActionBar().hide();
\t\t}
\t\thideSystemUI();
\t\tdoJaBridge = new DoJaRuntimeBridge(this,
\t\t\t\t(bitmap, sessionId) -> {
\t\t\t\t\tDoJaFrameView target = doJaFrameView;
\t\t\t\t\tif (target != null && !isFinishing()) {
\t\t\t\t\t\ttarget.present(bitmap, sessionId);
\t\t\t\t\t}
\t\t\t\t},
\t\t\t\tnew DoJaRuntimeBridge.Listener() {
\t\t\t\t\t@Override
\t\t\t\t\tpublic void onStopped() {
\t\t\t\t\t\trunOnUiThread(() -> {
\t\t\t\t\t\t\tif (!isFinishing()) finish();
\t\t\t\t\t\t});
\t\t\t\t\t}

\t\t\t\t\t@Override
\t\t\t\t\tpublic void onError(Throwable error) {
\t\t\t\t\t\trunOnUiThread(() -> showDoJaError(error));
\t\t\t\t\t}
\t\t\t\t});
\t\tdoJaBridge.launchJam(jamFile);
\t}

\tprivate void showDoJaError(Throwable error) {
\t\tif (isFinishing()) return;
\t\tString message = error == null || error.getMessage() == null
\t\t\t\t? "DoJa runtime could not start" : error.getMessage();
\t\tnew AlertDialog.Builder(this)
\t\t\t\t.setTitle(R.string.error)
\t\t\t\t.setMessage(message)
\t\t\t\t.setCancelable(false)
\t\t\t\t.setPositiveButton(android.R.string.ok, (dialog, which) -> finish())
\t\t\t\t.show();
\t}

\t@Override
\tprotected void onDestroy() {
\t\tif (doJaBridge != null) {
\t\t\tdoJaBridge.close();
\t\t\tdoJaBridge = null;
\t\t}
\t\tsuper.onDestroy();
\t}

"""
if start_method.strip() not in text:
    if insert_before not in text:
        raise SystemExit("patch anchor not found: DoJa helper insertion")
    text = text.replace(insert_before, start_method + insert_before, 1)

source.write_text(text, encoding="utf-8")
print(f"Patched {source}")
