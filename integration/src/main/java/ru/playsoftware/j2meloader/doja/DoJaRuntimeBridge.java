package ru.playsoftware.j2meloader.doja;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import android.view.KeyEvent;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Embeds the supplied PocketDoJa runtime inside the JL-Mod process.
 *
 * The runtime DEX is isolated from MIDP in a child-first class loader for
 * DoJa-owned namespaces. Its Android window/activity shell is not launched:
 * frames, lifecycle, storage root and physical-key events are bound to JL-Mod.
 */
public final class DoJaRuntimeBridge implements AutoCloseable {
    public interface FrameSink {
        void onFrame(Bitmap bitmap, int sessionId);
    }

    public interface Listener {
        void onStopped();
        void onError(Throwable error);
    }

    private static final String RUNTIME_ASSET = "doja-runtime.apk";
    private static final String RUNTIME_DIR = "doja-runtime";
    private static final String SCRATCHPAD_DIR = "scratchpad";
    private static final String DATA_DIR = "runtime-data";
    private static final String TAG = "DoJaRuntimeBridge";

    private final Context context;
    private final FrameSink frameSink;
    private final Listener listener;
    private final ExecutorService launchExecutor;
    private final AtomicBoolean closed = new AtomicBoolean();
    private final AtomicBoolean launchStarted = new AtomicBoolean();
    private final AtomicBoolean stopNotified = new AtomicBoolean();

    private volatile DoJaClassLoader runtimeLoader;
    private volatile Object runtime;
    private volatile Object inputController;
    private volatile Object platformPresenter;
    private volatile Object shutdownConsumer;
    private volatile Object globalShutdownConsumer;
    private volatile Object gameClassLoaderProvider;
    private volatile int sessionId = -1;
    private volatile boolean running;
    private volatile boolean paused;

    public DoJaRuntimeBridge(Context context, FrameSink frameSink, Listener listener) {
        if (context == null) {
            throw new NullPointerException("context");
        }
        if (frameSink == null) {
            throw new NullPointerException("frameSink");
        }
        this.context = context.getApplicationContext();
        this.frameSink = frameSink;
        this.listener = listener;
        this.launchExecutor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "DoJaLaunch");
            thread.setDaemon(true);
            return thread;
        });
    }

    public static boolean isSupported() {
        return Build.VERSION.SDK_INT >= 19;
    }

    public static File resolveJamFile(String input) {
        if (input == null || input.trim().isEmpty()) {
            return null;
        }
        Uri uri = Uri.parse(input);
        File file;
        if (uri.getScheme() == null) {
            file = new File(input);
        } else if ("file".equalsIgnoreCase(uri.getScheme())) {
            file = new File(uri.getPath());
        } else {
            // SAF/content URIs must first be imported with their sibling JAR/SP
            // files; do not silently copy only the JAM descriptor.
            return null;
        }
        if (file.isDirectory()) {
            File[] jams = file.listFiles(candidate -> isJamFile(candidate));
            return jams != null && jams.length == 1 ? jams[0] : null;
        }
        return isJamFile(file) ? file : null;
    }

    public static boolean isJamFile(File file) {
        return file != null && file.isFile()
                && file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".jam");
    }

    public boolean isRunning() {
        return running && !closed.get();
    }

    public int sessionId() {
        return sessionId;
    }

    /**
     * No-game smoke probe used by the API19 instrumentation test. It verifies
     * the embedded DEX path, all runtime namespaces, JL-Mod's parent dx/ASM
     * toolchain and the reflective host service bindings. No game is launched.
     * Any temporary global DoJa state is reset before this method returns.
     */
    public boolean verifyRuntimeClasses() throws Exception {
        if (!isSupported()) {
            throw new UnsupportedOperationException("DoJa runtime requires API 19");
        }
        ClassLoader previousContextLoader = Thread.currentThread().getContextClassLoader();
        try {
            Log.i(TAG, "API19_SMOKE phase=runtime-loader-start");
            runtimeLoader = loadRuntimeClassLoader();
            Log.i(TAG, "API19_SMOKE phase=runtime-loader-ready");
            Thread.currentThread().setContextClassLoader(runtimeLoader);
            verifyHostBytecodeToolchain(runtimeLoader);
            Log.i(TAG, "API19_SMOKE phase=host-bytecode-tools-ready");
            String[] required = {
                    "opendoja.host.DoJaRuntime",
                    "opendoja.host.JamLauncher",
                    "opendoja.host.JamGameClassLoaderFactory",
                    "opendoja.android.JamDexHost",
                    "opendoja.android.JamInputController",
                    "opendoja.g3d.DojaGraphics3DRenderer",
                    "opendoja.compat.awt.image.BufferedImage",
                    "opendoja.audio.mld.MLDPlayer",
                    "com.nttdocomo.ui.IApplication",
                    "com.nttdocomo.ui.Canvas",
                    "com.nttdocomo.opt.ui.j3d.Graphics3D",
                    "com.docomostar.ui.graphics3d.Graphics3D"
            };
            for (String className : required) {
                runtimeLoader.loadClass(className);
                Log.i(TAG, "API19_SMOKE class-ready=" + className);
            }
            // Exercise the embedded DoJa software 3D state path on the
            // API19 Dalvik VM without creating an EGL context or launching a game.
            Class<?> rendererClass = runtimeLoader.loadClass("opendoja.g3d.DojaGraphics3DRenderer");
            Object renderer = rendererClass.getConstructor(boolean.class).newInstance(false);
            Method parallelView = rendererClass.getMethod("setParallelView", int.class, int.class);
            Method perspectiveView = rendererClass.getMethod(
                    "setPerspectiveView", float.class, float.class, int.class, int.class);
            if (((Boolean) parallelView.invoke(renderer, 240, 320)).booleanValue()) {
                throw new IllegalStateException("DoJa software renderer did not start in parallel view");
            }
            if (!((Boolean) perspectiveView.invoke(renderer, 1.0f, 1000.0f, 240, 320))
                    .booleanValue()) {
                throw new IllegalStateException("DoJa software perspective view transition failed");
            }
            if (!((Boolean) parallelView.invoke(renderer, 240, 320)).booleanValue()) {
                throw new IllegalStateException("DoJa software parallel view transition failed");
            }
            rendererClass.getMethod("setClipRectFor3D",
                    int.class, int.class, int.class, int.class, int.class, int.class)
                    .invoke(renderer, 0, 0, 0, 0, 240, 320);
            rendererClass.getMethod("resetLights").invoke(renderer);
            rendererClass.getMethod("setFrameDepthBuffer", float[].class)
                    .invoke(renderer, (Object) new float[240 * 320]);
            Log.i(TAG, "API19_SMOKE phase=doja-software-3d-state-ready");

            Class<?> bufferedImageClass =
                    runtimeLoader.loadClass("opendoja.compat.awt.image.BufferedImage");
            Object bufferedImage = bufferedImageClass
                    .getConstructor(int.class, int.class, int.class)
                    .newInstance(2, 2, 2);
            Bitmap bitmap = (Bitmap) bufferedImageClass.getMethod("getBitmap")
                    .invoke(bufferedImage);
            if (bitmap == null || bitmap.getWidth() != 2 || bitmap.getHeight() != 2) {
                throw new IllegalStateException("DoJa BufferedImage did not expose its Android Bitmap");
            }
            DoJaFrameView frameView = new DoJaFrameView(context);
            frameView.present(bitmap, 19);
            if (frameView.getFrameSessionId() != 19) {
                throw new IllegalStateException("JL-Mod DoJa frame view rejected the test frame");
            }
            frameView.clearFrame();
            bitmap.recycle();
            configureHostServices(runtimeLoader);
            Log.i(TAG, "API19_SMOKE phase=host-services-ready");
            return true;
        } finally {
            Thread.currentThread().setContextClassLoader(previousContextLoader);
            clearRuntimeHooks();
        }
    }

    public void launchJam(final File jamFile) {
        if (!isSupported()) {
            notifyError(new UnsupportedOperationException(
                    "DoJa runtime requires Android 4.4 / API 19 or later"));
            return;
        }
        if (!isJamFile(jamFile)) {
            notifyError(new IOException("Selected DoJa package is not a JAM file"));
            return;
        }
        if (closed.get()) {
            notifyError(new IllegalStateException("DoJa session bridge is closed"));
            return;
        }
        if (!launchStarted.compareAndSet(false, true)) {
            notifyError(new IllegalStateException("A DoJa launch is already active"));
            return;
        }
        launchExecutor.execute(() -> runLaunch(jamFile));
    }

    private void runLaunch(File jamFile) {
        ClassLoader previousContextLoader = Thread.currentThread().getContextClassLoader();
        try {
            if (closed.get()) {
                return;
            }
            runtimeLoader = loadRuntimeClassLoader();
            // JamLauncher derives the game class loader's parent from the
            // current thread context loader. It must see the isolated DoJa
            // runtime, not JL-Mod's MIDP host loader.
            Thread.currentThread().setContextClassLoader(runtimeLoader);
            configureHostServices(runtimeLoader);
            if (closed.get()) {
                return;
            }

            Class<?> pathsClass = runtimeLoader.loadClass("j$.nio.file.Paths");
            Object jamPath = makePath(pathsClass, jamFile.getAbsolutePath());
            File scratchpad = new File(new File(context.getFilesDir(), RUNTIME_DIR),
                    SCRATCHPAD_DIR);
            if (!scratchpad.exists() && !scratchpad.mkdirs()) {
                throw new IOException("Cannot create DoJa scratchpad directory: " + scratchpad);
            }
            Object scratchpadPath = makePath(pathsClass, scratchpad.getAbsolutePath());

            Class<?> jamLauncherClass = runtimeLoader.loadClass("opendoja.host.JamLauncher");
            Class<?> pathClass = runtimeLoader.loadClass("j$.nio.file.Path");
            Method buildConfig = jamLauncherClass.getMethod(
                    "buildLaunchConfig", pathClass, boolean.class, pathClass);
            Object launchConfig = buildConfig.invoke(null, jamPath, false, scratchpadPath);

            if (closed.get()) {
                return;
            }

            Class<?> desktopLauncherClass =
                    runtimeLoader.loadClass("opendoja.host.DesktopLauncher");
            Class<?> launchConfigClass = runtimeLoader.loadClass("opendoja.host.LaunchConfig");
            Method launch = desktopLauncherClass.getMethod("launch", launchConfigClass);
            launch.invoke(null, launchConfig);

            Class<?> runtimeClass = runtimeLoader.loadClass("opendoja.host.DoJaRuntime");
            runtime = runtimeClass.getMethod("lastRuntime").invoke(null);
            if (runtime == null) {
                throw new IllegalStateException("DoJa launcher returned without a runtime session");
            }
            if (closed.get()) {
                try {
                    runtime.getClass().getMethod("shutdown").invoke(runtime);
                } catch (Throwable ignored) {
                }
                return;
            }

            sessionId = ((Integer) runtimeClass.getMethod("sessionId").invoke(runtime)).intValue();
            attachInputController(runtimeLoader, runtimeClass, runtime);
            attachShutdownCallback(runtimeClass, runtime);
            running = true;
            if (paused) {
                pause();
            }

            // PocketDoJa's launch path returns after IApplication.start(); the
            // runtime remains active on its own callback/render/scheduler threads.
            runtimeClass.getMethod("awaitShutdown").invoke(runtime);
            running = false;
            releaseInputController();
            notifyStoppedOnce();
        } catch (Throwable error) {
            running = false;
            releaseInputController();
            if (!closed.get()) {
                notifyError(unwrap(error));
            }
        } finally {
            Thread.currentThread().setContextClassLoader(previousContextLoader);
            clearRuntimeHooks();
        }
    }

    private DoJaClassLoader loadRuntimeClassLoader() throws Exception {
        File runtimeDir = new File(context.getFilesDir(), RUNTIME_DIR);
        if (!runtimeDir.exists() && !runtimeDir.mkdirs()) {
            throw new IOException("Cannot create DoJa runtime directory: " + runtimeDir);
        }

        File runtimeApk = new File(runtimeDir, "reference-runtime.apk");
        File assetVersion = new File(runtimeDir, "runtime-asset-version.txt");
        String installedVersion = Long.toString(installedPackageUpdateTime());
        boolean refreshRuntime = !runtimeApk.isFile()
                || !installedVersion.equals(readSmallText(assetVersion));
        if (refreshRuntime) {
            File temporaryApk = new File(runtimeDir, "reference-runtime.apk.tmp");
            try (InputStream input = context.getAssets().open(RUNTIME_ASSET);
                 FileOutputStream output = new FileOutputStream(temporaryApk)) {
                copy(input, output);
            }
            if (runtimeApk.exists() && !runtimeApk.delete()) {
                throw new IOException("Cannot replace cached DoJa runtime APK");
            }
            if (!temporaryApk.renameTo(runtimeApk)) {
                temporaryApk.delete();
                throw new IOException("Cannot commit embedded DoJa runtime APK");
            }
            writeSmallText(assetVersion, installedVersion);
            File[] cachedDex = runtimeDir.listFiles(file ->
                    file.getName().matches("classes[0-9]*\\.dex\\.jar"));
            if (cachedDex != null) {
                for (File file : cachedDex) {
                    file.delete();
                }
            }
            clearDirectoryContents(context.getDir("doja-dex-opt", Context.MODE_PRIVATE));
        }

        List<String> dexNames = new ArrayList<>();
        try (ZipFile zip = new ZipFile(runtimeApk)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                String name = entries.nextElement().getName();
                if (name.matches("classes[0-9]*\\.dex")) {
                    dexNames.add(name);
                }
            }
            Collections.sort(dexNames, (left, right) ->
                    Integer.compare(dexIndex(left), dexIndex(right)));

            if (dexNames.isEmpty()) {
                throw new IOException("PocketDoJa runtime APK contains no DEX files");
            }

            StringBuilder dexPath = new StringBuilder();
            for (String dexName : dexNames) {
                ZipEntry dexEntry = zip.getEntry(dexName);
                if (dexEntry == null) {
                    continue;
                }
                File jar = new File(runtimeDir, dexName + ".jar");
                if (!jar.isFile() || jar.length() == 0
                        || jar.lastModified() < runtimeApk.lastModified()) {
                    try (InputStream input = zip.getInputStream(dexEntry);
                         ZipOutputStream output = new ZipOutputStream(new FileOutputStream(jar))) {
                        byte[] magic = new byte[8];
                        int read = readFully(input, magic);
                        if (read != 8 || magic[0] != 'd' || magic[1] != 'e'
                                || magic[2] != 'x' || magic[3] != '\n'
                                || magic[4] != '0' || magic[5] != '3' || magic[6] != '5'
                                || magic[7] != 0) {
                            throw new IOException("DoJa DEX is not Android 4.4-compatible DEX 035: "
                                    + dexName);
                        }
                        output.putNextEntry(new ZipEntry("classes.dex"));
                        output.write(magic);
                        copy(input, output);
                        output.closeEntry();
                    }
                }
                if (dexPath.length() > 0) {
                    dexPath.append(File.pathSeparator);
                }
                dexPath.append(jar.getAbsolutePath());
            }

            File optimized = context.getDir("doja-dex-opt", Context.MODE_PRIVATE);
            if (!optimized.exists() && !optimized.mkdirs()) {
                throw new IOException("Cannot create DoJa optimized DEX directory");
            }
            return new DoJaClassLoader(dexPath.toString(),
                    optimized.getAbsolutePath(), context.getClassLoader());
        }
    }

    private void configureHostServices(final ClassLoader loader) throws Exception {
        File dataRoot = new File(new File(context.getFilesDir(), RUNTIME_DIR), DATA_DIR);
        if (!dataRoot.exists() && !dataRoot.mkdirs()) {
            throw new IOException("Cannot create DoJa data root: " + dataRoot);
        }

        verifyHostBytecodeToolchain(loader);

        Class<?> pathsClass = loader.loadClass("j$.nio.file.Paths");
        Object dataPath = makePath(pathsClass, dataRoot.getAbsolutePath());
        Class<?> pathsOwner = loader.loadClass("opendoja.host.OpenDoJaPaths");
        pathsOwner.getMethod("setHostDataRoot",
                loader.loadClass("j$.nio.file.Path")).invoke(null, dataPath);

        Class<?> encodingClass = loader.loadClass("opendoja.host.DoJaEncoding");
        invokeNoArgs(encodingClass, "installDefaultCharsetOverride");
        Class<?> vibrationClass = loader.loadClass("opendoja.host.device.DoJaVibrationSupport");
        vibrationClass.getMethod("initialize", Context.class).invoke(null, context);

        installGameClassLoaderProvider(loader);
        installPlatformPresenter(loader);
        installGlobalShutdownCallback(loader);
        Class<?> runtimeClass = loader.loadClass("opendoja.host.DoJaRuntime");
        invokeNoArgs(runtimeClass, "setPresentDebounceEnabled", false);

        try {
            Class<?> dexHost = loader.loadClass("opendoja.android.JamDexHost");
            PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            dexHost.getMethod("setAppUpdateTime", long.class)
                    .invoke(null, info.lastUpdateTime);
        } catch (Throwable ignored) {
            // Cache validation still checks the DEX/JAR itself when update time is unavailable.
        }
    }

    private void verifyHostBytecodeToolchain(ClassLoader loader) throws Exception {
        Class<?> dxVersion = loader.loadClass("com.android.dx.Version");
        Class<?> dxMain = loader.loadClass("com.android.dx.command.dexer.Main");
        Class<?> asmOpcodes = loader.loadClass("org.objectweb.asm.Opcodes");
        Class<?> dexReader = loader.loadClass("com.android.dex.Dex");
        ClassLoader hostLoader = context.getClassLoader();
        if (dxVersion.getClassLoader() != hostLoader
                || dxMain.getClassLoader() != hostLoader
                || asmOpcodes.getClassLoader() != hostLoader
                || dexReader.getClassLoader() != hostLoader) {
            throw new IllegalStateException(
                    "DoJa bytecode tools did not resolve to JL-Mod's host toolchain");
        }
        dxMain.getMethod("main", String[].class);
        loader.loadClass("com.android.dx.rop.code.RegisterSpec")
                .getMethod("clearInternTable");
        loader.loadClass("com.android.dx.rop.cst.CstType")
                .getMethod("clearInternTable");
        loader.loadClass("com.android.dx.rop.type.Prototype")
                .getMethod("clearInternTable");
        loader.loadClass("com.android.dx.rop.type.Type")
                .getMethod("clearInternTable");
        String dx = String.valueOf(dxVersion.getField("VERSION").get(null));
        asmOpcodes.getField("ASM9");
        Log.i(TAG, "DoJa bytecode tools: JL-Mod dx " + dx + ", ASM9");
    }

    private void installPlatformPresenter(ClassLoader loader) throws Exception {
        Class<?> runtimeClass = loader.loadClass("opendoja.host.DoJaRuntime");
        Class<?> presenterClass =
                loader.loadClass("opendoja.host.DoJaRuntime$PlatformPresenter");
        platformPresenter = Proxy.newProxyInstance(loader,
                new Class<?>[]{presenterClass}, (proxy, method, args) -> {
                    if ("accept".equals(method.getName()) && args != null && args.length == 2
                            && args[0] != null && !closed.get()) {
                        Object image = args[0];
                        Bitmap bitmap = (Bitmap) image.getClass()
                                .getMethod("getBitmap").invoke(image);
                        int frameSession = ((Integer) args[1]).intValue();
                        if (bitmap != null && !bitmap.isRecycled()) {
                            frameSink.onFrame(bitmap, frameSession);
                        }
                        return null;
                    }
                    return objectMethod(proxy, method, args);
                });
        runtimeClass.getMethod("setPlatformPresenter", presenterClass)
                .invoke(null, platformPresenter);
    }

    private void installGameClassLoaderProvider(ClassLoader loader) throws Exception {
        Class<?> factoryClass =
                loader.loadClass("opendoja.host.JamGameClassLoaderFactory");
        Class<?> providerClass = loader.loadClass(
                "opendoja.host.JamGameClassLoaderFactory$GameClassLoaderProvider");
        gameClassLoaderProvider = Proxy.newProxyInstance(loader,
                new Class<?>[]{providerClass}, (proxy, method, args) -> {
                    if ("create".equals(method.getName()) && args != null && args.length == 2) {
                        Object gamePath = args[0];
                        ClassLoader parent = (ClassLoader) args[1];
                        File jar = (File) gamePath.getClass().getMethod("toFile")
                                .invoke(gamePath);
                        Class<?> dexHost = loader.loadClass("opendoja.android.JamDexHost");
                        File dex = (File) dexHost.getMethod("ensureDex", File.class)
                                .invoke(null, jar);
                        return dexHost.getMethod("createLoader", File.class,
                                ClassLoader.class, Context.class)
                                .invoke(null, dex, parent, context);
                    }
                    return objectMethod(proxy, method, args);
                });
        factoryClass.getMethod("setProvider", providerClass)
                .invoke(null, gameClassLoaderProvider);
    }

    private void installGlobalShutdownCallback(ClassLoader loader) throws Exception {
        Class<?> runtimeClass = loader.loadClass("opendoja.host.DoJaRuntime");
        Method setter = findSingleArgumentMethod(runtimeClass, "setGlobalShutdownCallback");
        Class<?> consumerClass = setter.getParameterTypes()[0];
        globalShutdownConsumer = Proxy.newProxyInstance(loader,
                new Class<?>[]{consumerClass}, (proxy, method, args) -> {
                    if ("accept".equals(method.getName())) {
                        running = false;
                        notifyStoppedOnce();
                        return null;
                    }
                    return objectMethod(proxy, method, args);
                });
        setter.invoke(null, globalShutdownConsumer);
    }

    private void attachShutdownCallback(Class<?> runtimeClass, Object runtime)
            throws Exception {
        Method setter = findSingleArgumentMethod(runtimeClass, "setShutdownCallback");
        Class<?> consumerClass = setter.getParameterTypes()[0];
        shutdownConsumer = Proxy.newProxyInstance(runtimeLoader,
                new Class<?>[]{consumerClass}, (proxy, method, args) -> {
                    if ("accept".equals(method.getName())) {
                        running = false;
                        notifyStoppedOnce();
                        return null;
                    }
                    return objectMethod(proxy, method, args);
                });
        setter.invoke(runtime, shutdownConsumer);
    }

    private void attachInputController(ClassLoader loader, Class<?> runtimeClass,
                                       Object runtime) throws Exception {
        Class<?> controllerClass = loader.loadClass("opendoja.android.JamInputController");
        Object controller = controllerClass.getDeclaredConstructor().newInstance();
        controllerClass.getMethod("setRuntime", runtimeClass).invoke(controller, runtime);
        inputController = controller;
    }

    public boolean dispatchKeyEvent(KeyEvent event) {
        Object controller = inputController;
        if (controller == null || closed.get() || event == null
                || (event.getAction() != KeyEvent.ACTION_DOWN
                && event.getAction() != KeyEvent.ACTION_UP)) {
            return false;
        }

        int androidCode = event.getKeyCode();
        int dojaCode = dojaKeyCode(androidCode);
        int softKey = dojaSoftKeyIndex(androidCode);
        if (dojaCode < 0 && softKey < 0) {
            return false;
        }

        try {
            boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
            if (softKey >= 0) {
                invokeController(controller, down ? "pressSoft" : "releaseSoft", softKey);
            } else {
                invokeController(controller, down ? "pressDojaKey" : "releaseDojaKey",
                        dojaCode);
            }
            return true;
        } catch (Throwable error) {
            notifyError(unwrap(error));
            return false;
        }
    }

    static int dojaSoftKeyIndex(int androidCode) {
        if (androidCode == KeyEvent.KEYCODE_SOFT_LEFT || androidCode == KeyEvent.KEYCODE_F1) {
            return 0;
        }
        if (androidCode == KeyEvent.KEYCODE_SOFT_RIGHT || androidCode == KeyEvent.KEYCODE_F2) {
            return 1;
        }
        return -1;
    }

    static int dojaKeyCode(int androidCode) {
        switch (androidCode) {
            case KeyEvent.KEYCODE_0: return 0;
            case KeyEvent.KEYCODE_1: return 1;
            case KeyEvent.KEYCODE_2: return 2;
            case KeyEvent.KEYCODE_3: return 3;
            case KeyEvent.KEYCODE_4: return 4;
            case KeyEvent.KEYCODE_5: return 5;
            case KeyEvent.KEYCODE_6: return 6;
            case KeyEvent.KEYCODE_7: return 7;
            case KeyEvent.KEYCODE_8: return 8;
            case KeyEvent.KEYCODE_9: return 9;
            case KeyEvent.KEYCODE_STAR: return 10;
            case KeyEvent.KEYCODE_POUND: return 11;
            case KeyEvent.KEYCODE_DPAD_LEFT: return 16;
            case KeyEvent.KEYCODE_DPAD_UP: return 17;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return 18;
            case KeyEvent.KEYCODE_DPAD_DOWN: return 19;
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_DPAD_CENTER: return 20;
            case KeyEvent.KEYCODE_DEL:
            case KeyEvent.KEYCODE_CLEAR: return 32;
            case KeyEvent.KEYCODE_MENU: return 35;
            case KeyEvent.KEYCODE_CAMERA: return 56;
            default: return -1;
        }
    }

    public void pause() {
        paused = true;
        releaseAllKeys();
        if (runtimeLoader == null) {
            return;
        }
        invokeStaticIfPresent(runtimeLoader, "opendoja.host.DoJaRuntime", "suspendGlobal");
        invokeStaticIfPresent(runtimeLoader, "com.nttdocomo.ui.AudioPresenter",
                "suspendAllActive");
        invokeStaticIfPresent(runtimeLoader, "opendoja.host.device.DoJaVibrationSupport",
                "pause");
    }

    public void resume() {
        paused = false;
        if (!isRunning()) {
            return;
        }
        invokeStaticIfPresent(runtimeLoader, "opendoja.host.DoJaRuntime", "resumeGlobal");
        invokeStaticIfPresent(runtimeLoader, "com.nttdocomo.ui.AudioPresenter",
                "resumeAllActive");
        invokeStaticIfPresent(runtimeLoader, "opendoja.host.device.DoJaVibrationSupport",
                "resume");
    }

    public void releaseAllKeys() {
        Object controller = inputController;
        if (controller != null) {
            try {
                controller.getClass().getMethod("releaseAll").invoke(controller);
            } catch (Throwable ignored) {
            }
        }
    }

    private void releaseInputController() {
        Object controller = inputController;
        inputController = null;
        if (controller != null) {
            try {
                controller.getClass().getMethod("releaseAll").invoke(controller);
                controller.getClass().getMethod("clearRuntime").invoke(controller);
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        releaseInputController();
        Object activeRuntime = runtime;
        if (activeRuntime != null) {
            try {
                activeRuntime.getClass().getMethod("shutdown").invoke(activeRuntime);
            } catch (Throwable ignored) {
            }
        }
        // The launch worker owns final hook cleanup after awaitShutdown returns.
        launchExecutor.shutdown();
        running = false;
    }

    private synchronized void clearRuntimeHooks() {
        ClassLoader loader = runtimeLoader;
        if (loader == null) {
            return;
        }
        try {
            Class<?> runtimeClass = loader.loadClass("opendoja.host.DoJaRuntime");
            Object candidate = runtime != null ? runtime
                    : runtimeClass.getMethod("lastRuntime").invoke(null);
            if (candidate != null) {
                Object shutdownState = candidate.getClass().getMethod("isShutdown")
                        .invoke(candidate);
                if (!Boolean.TRUE.equals(shutdownState)) {
                    candidate.getClass().getMethod("shutdown").invoke(candidate);
                }
            }
            Method presenterSetter = findSingleArgumentMethod(runtimeClass,
                    "setPlatformPresenter");
            presenterSetter.invoke(null, new Object[]{null});
            Method globalSetter = findSingleArgumentMethod(runtimeClass,
                    "setGlobalShutdownCallback");
            globalSetter.invoke(null, new Object[]{null});
            invokeNoArgs(runtimeClass, "resetCurrent");
        } catch (Throwable ignored) {
        }
        try {
            Class<?> factory = loader.loadClass("opendoja.host.JamGameClassLoaderFactory");
            factory.getMethod("setProvider",
                    loader.loadClass("opendoja.host.JamGameClassLoaderFactory$GameClassLoaderProvider"))
                    .invoke(null, new Object[]{null});
        } catch (Throwable ignored) {
        }
        try {
            Class<?> bridge = loader.loadClass("opendoja.host.JamNamedModuleResourceBridge");
            invokeNoArgs(bridge, "reset");
        } catch (Throwable ignored) {
        }
        invokeStaticIfPresent(loader, "opendoja.host.DoJaEncoding", "resetDefaultCharset");
        invokeStaticIfPresent(loader, "opendoja.host.DoJaSjisCompatibility", "reset");
        invokeStaticBooleanIfPresent(loader, "com.nttdocomo.ui.AudioPresenter",
                "setAudioEnabled", false);
        invokeStaticIfPresent(loader, "com.nttdocomo.ui.AudioPresenter",
                "releaseStaleSessions");
        invokeStaticIfPresent(loader, "com.nttdocomo.ui.AudioPresenter",
                "releaseAllSessions");
        invokeStaticIfPresent(loader, "com.nttdocomo.ui.AudioPresenter",
                "releaseAll");
        invokeStaticIfPresent(loader, "opendoja.host.device.DoJaVibrationSupport",
                "cancel");
        try {
            Class<?> pathsOwner = loader.loadClass("opendoja.host.OpenDoJaPaths");
            Method resetPath = findSingleArgumentMethod(pathsOwner, "setHostDataRoot");
            resetPath.invoke(null, new Object[]{null});
        } catch (Throwable ignored) {
        }
        platformPresenter = null;
        shutdownConsumer = null;
        globalShutdownConsumer = null;
        gameClassLoaderProvider = null;
        runtime = null;
        sessionId = -1;
    }

    private void notifyStoppedOnce() {
        running = false;
        if (!closed.get() && listener != null && stopNotified.compareAndSet(false, true)) {
            listener.onStopped();
        }
    }

    private void notifyError(Throwable error) {
        if (listener != null && !closed.get()) {
            listener.onError(error);
        }
    }

    private static Object makePath(Class<?> pathsClass, String path) throws Exception {
        Method get = pathsClass.getMethod("get", String.class, String[].class);
        return get.invoke(null, path, new String[0]);
    }

    private static Method findSingleArgumentMethod(Class<?> owner, String name)
            throws NoSuchMethodException {
        for (Method method : owner.getMethods()) {
            if (name.equals(method.getName()) && method.getParameterTypes().length == 1) {
                return method;
            }
        }
        throw new NoSuchMethodException(owner.getName() + "." + name);
    }

    private static void invokeController(Object controller, String name, int code)
            throws Exception {
        controller.getClass().getMethod(name, int.class).invoke(controller, code);
    }

    private long installedPackageUpdateTime() throws Exception {
        PackageInfo info = context.getPackageManager()
                .getPackageInfo(context.getPackageName(), 0);
        return info.lastUpdateTime;
    }

    private static String readSmallText(File file) throws IOException {
        if (file == null || !file.isFile()) {
            return "";
        }
        byte[] buffer = new byte[128];
        try (FileInputStream input = new FileInputStream(file)) {
            int count = input.read(buffer);
            if (count < 0 || input.read() != -1) {
                return "";
            }
            return new String(buffer, 0, count, "UTF-8").trim();
        }
    }

    private static void writeSmallText(File file, String value) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Cannot create cache metadata directory: " + parent);
        }
        try (FileOutputStream output = new FileOutputStream(file, false)) {
            output.write((value == null ? "" : value).getBytes("UTF-8"));
            output.getFD().sync();
        }
    }

    private static void clearDirectoryContents(File directory) throws IOException {
        if (directory == null || !directory.exists()) {
            return;
        }
        File[] children = directory.listFiles();
        if (children == null) {
            throw new IOException("Cannot list cache directory: " + directory);
        }
        for (File child : children) {
            if (child.isDirectory()) {
                clearDirectoryContents(child);
            }
            if (!child.delete()) {
                throw new IOException("Cannot clear stale DEX cache entry: " + child);
            }
        }
    }

    private static void invokeStaticBooleanIfPresent(ClassLoader loader, String className,
                                                     String methodName, boolean value) {
        if (loader == null) {
            return;
        }
        try {
            loader.loadClass(className).getMethod(methodName, boolean.class)
                    .invoke(null, value);
        } catch (Throwable ignored) {
        }
    }

    private static void invokeStaticIfPresent(ClassLoader loader, String className,
                                              String methodName) {
        if (loader == null) {
            return;
        }
        try {
            invokeNoArgs(loader.loadClass(className), methodName);
        } catch (Throwable ignored) {
        }
    }

    private static void invokeNoArgs(Class<?> owner, String methodName) throws Exception {
        owner.getMethod(methodName).invoke(null);
    }

    private static void invokeNoArgs(Class<?> owner, String methodName, boolean value)
            throws Exception {
        owner.getMethod(methodName, boolean.class).invoke(null, value);
    }

    private static Object objectMethod(Object proxy, Method method, Object[] args) {
        String name = method.getName();
        if ("toString".equals(name)) {
            return "DoJaHostProxy";
        }
        if ("hashCode".equals(name)) {
            return System.identityHashCode(proxy);
        }
        if ("equals".equals(name)) {
            return proxy == (args == null || args.length == 0 ? null : args[0]);
        }
        return null;
    }

    private static Throwable unwrap(Throwable error) {
        Throwable current = error;
        while (current.getCause() != null
                && (current instanceof java.lang.reflect.InvocationTargetException
                || current.getClass().getName().contains("UndeclaredThrowable"))) {
            current = current.getCause();
        }
        return current;
    }

    private static int dexIndex(String name) {
        if ("classes.dex".equals(name)) {
            return 1;
        }
        int dot = name.indexOf('.');
        try {
            return Integer.parseInt(name.substring(7, dot));
        } catch (Exception ignored) {
            return Integer.MAX_VALUE;
        }
    }

    private static int readFully(InputStream input, byte[] target) throws IOException {
        int offset = 0;
        while (offset < target.length) {
            int count = input.read(target, offset, target.length - offset);
            if (count < 0) {
                break;
            }
            offset += count;
        }
        return offset;
    }

    private static void copy(InputStream input, java.io.OutputStream output)
            throws IOException {
        byte[] buffer = new byte[16 * 1024];
        int count;
        while ((count = input.read(buffer)) >= 0) {
            if (count > 0) {
                output.write(buffer, 0, count);
            }
        }
    }
}
