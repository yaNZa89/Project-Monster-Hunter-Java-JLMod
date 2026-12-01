package ru.playsoftware.j2meloader.doja;

import dalvik.system.DexClassLoader;

/**
 * Isolates PocketDoJa's API/runtime namespaces from JL-Mod's MIDP classes.
 *
 * Android framework and ordinary host libraries remain parent-first. Only
 * namespaces owned by the supplied DoJa runtime are child-first.
 */
public final class DoJaClassLoader extends DexClassLoader {
    public DoJaClassLoader(String dexPath, String optimizedDirectory, ClassLoader parent) {
        super(dexPath, optimizedDirectory, null, parent);
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve)
            throws ClassNotFoundException {
        synchronized (this) {
            Class<?> loaded = findLoadedClass(name);
            if (loaded == null && isDoJaOwned(name)) {
                try {
                    loaded = findClass(name);
                } catch (ClassNotFoundException ignored) {
                    // Fall through to the parent for optional host-side classes.
                }
            }
            if (loaded == null) {
                loaded = super.loadClass(name, false);
            }
            if (resolve) {
                resolveClass(loaded);
            }
            return loaded;
        }
    }

    private static boolean isDoJaOwned(String name) {
        return name.startsWith("opendoja.")
                || name.startsWith("com.nttdocomo.")
                || name.startsWith("com.docomostar.")
                || name.startsWith("com.acrodea.")
                // Use JL-Mod's existing dexlib toolchain (dx 1.13 + ASM 9.6)
                // for PocketDoJa's JamDexHost bytecode rewrite and JAR-to-DEX.
                || name.startsWith("j$.")
                // PocketDoJa bundles its own DoJa-oriented Connector API.
                // Do not let JL-Mod's MIDP Connector classes shadow it.
                || name.startsWith("javax.microedition.io.");
    }
}
