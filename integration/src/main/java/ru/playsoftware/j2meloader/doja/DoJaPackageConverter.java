package ru.playsoftware.j2meloader.doja;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Enumeration;
import java.util.Locale;
import java.util.Properties;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;

/**
 * Phase-A standalone DoJa package normalizer.
 *
 * This class deliberately has no PocketDoJa dependency. It validates a JAM
 * package and can create a MIDP-shaped JAR container while preserving the
 * original application bytecode/resources. It is NOT a complete DoJa API
 * converter: callers must not present its output as playable until the ASM
 * analyzer/rewriter and JL-Mod-owned DoJa compatibility API are integrated.
 */
public final class DoJaPackageConverter {
    private static final String MANIFEST_PATH = "META-INF/MANIFEST.MF";
    private static final int BUFFER_SIZE = 16 * 1024;

    private DoJaPackageConverter() {
    }

    public static PackageInfo inspect(File jamFile) throws IOException {
        if (jamFile == null || !jamFile.isFile()
                || !jamFile.getName().toLowerCase(Locale.ROOT).endsWith(".jam")) {
            throw new IOException("Select a valid DoJa .jam descriptor.");
        }

        Properties jam = new Properties();
        try (FileInputStream input = new FileInputStream(jamFile)) {
            jam.load(input);
        }

        String appClass = value(jam, "AppClass");
        if (appClass.length() == 0) {
            throw new IOException("JAM descriptor is missing AppClass.");
        }
        appClass = appClass.replace('/', '.');

        String base = stripExtension(jamFile.getName());
        String packageUrl = value(jam, "PackageURL");
        String remoteJar = packageUrl.length() == 0
                ? "" : new File(packageUrl.replace('\\', '/')).getName();

        File jar = new File(jamFile.getParentFile(), base + ".jar");
        if (!jar.isFile() && remoteJar.length() > 0) {
            jar = new File(jamFile.getParentFile(), remoteJar);
        }
        if (!jar.isFile()) {
            File[] jars = jamFile.getParentFile().listFiles(file ->
                    file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(".jar"));
            if (jars != null && jars.length == 1) jar = jars[0];
        }
        if (!jar.isFile()) {
            throw new IOException("Matching DoJa JAR was not found beside the JAM file.");
        }

        File sp = new File(jamFile.getParentFile(), base + ".sp");
        if (!sp.isFile() && remoteJar.length() > 0) {
            sp = new File(jamFile.getParentFile(),
                    stripExtension(remoteJar) + ".sp");
        }
        if (!sp.isFile()) {
            File[] sps = jamFile.getParentFile().listFiles(file ->
                    file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(".sp"));
            if (sps != null && sps.length == 1) sp = sps[0];
        }
        if (!sp.isFile()) sp = null;

        int declaredSpSize = parseSize(value(jam, "SPsize"));
        if (declaredSpSize > 0 && (sp == null || sp.length() < declaredSpSize)) {
            throw new IOException("DoJa SP is missing or shorter than JAM SPsize ("
                    + declaredSpSize + " bytes).");
        }

        boolean appClassFound = false;
        try (JarFile input = new JarFile(jar)) {
            Enumeration<JarEntry> entries = input.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                if (entry.isDirectory()) continue;
                String name = entry.getName();
                if (name.startsWith("/") || name.indexOf('\\') >= 0
                        || name.contains("../") || name.equals("..")) {
                    throw new IOException("Unsafe JAR entry path: " + name);
                }
                if (name.equals(appClass.replace('.', '/') + ".class")) {
                    appClassFound = true;
                }
            }
        } catch (IOException e) {
            throw new IOException("DoJa JAR is not a readable ZIP/JAR: " + e.getMessage(), e);
        }
        if (!appClassFound) {
            throw new IOException("JAM AppClass " + appClass
                    + " was not found in the associated JAR.");
        }

        String appName = value(jam, "AppName");
        if (appName.length() == 0) appName = base;
        String vendor = value(jam, "CPName");
        if (vendor.length() == 0) vendor = "DoJa";
        String version = value(jam, "AppVer");
        if (version.length() == 0) version = "1.0";

        return new PackageInfo(jamFile, jar, sp, appClass, appName, vendor,
                version, declaredSpSize);
    }

    /**
     * Creates a MIDP-manifest JAR container and preserves all game resources.
     * The bytecode is not yet translated; see the class-level warning.
     */
    public static void normalizeToMidpJar(PackageInfo info, File output)
            throws IOException {
        if (info == null || output == null) {
            throw new NullPointerException("Package info and output are required.");
        }
        File parent = output.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Cannot create converter output directory: " + parent);
        }

        Manifest manifest = new Manifest();
        Attributes main = manifest.getMainAttributes();
        main.putValue("Manifest-Version", "1.0");
        main.putValue("MIDlet-Name", info.appName);
        main.putValue("MIDlet-Version", info.version);
        main.putValue("MIDlet-Vendor", info.vendor);
        main.putValue("MIDlet-1", info.appName + ", , " + info.appClass);
        main.putValue("MicroEdition-Profile", "MIDP-2.0");
        main.putValue("MicroEdition-Configuration", "CLDC-1.1");
        main.putValue("X-DoJa-AppClass", info.appClass);
        main.putValue("X-DoJa-Source-JAM", info.jam.getName());

        try (JarFile source = new JarFile(info.jar);
             JarOutputStream target = new JarOutputStream(
                     new BufferedOutputStream(new FileOutputStream(output)), manifest)) {
            byte[] buffer = new byte[BUFFER_SIZE];
            Enumeration<JarEntry> entries = source.entries();
            while (entries.hasMoreElements()) {
                JarEntry original = entries.nextElement();
                if (original.isDirectory()) continue;
                String name = original.getName();
                if (MANIFEST_PATH.equalsIgnoreCase(name)
                        || name.startsWith("META-INF/") && isSignatureFile(name)) {
                    continue;
                }
                JarEntry copy = new JarEntry(name);
                copy.setTime(original.getTime());
                target.putNextEntry(copy);
                try (BufferedInputStream input =
                             new BufferedInputStream(source.getInputStream(original))) {
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        target.write(buffer, 0, count);
                    }
                }
                target.closeEntry();
            }

            if (info.sp != null) {
                String spName = "META-INF/doja/" + info.sp.getName();
                target.putNextEntry(new JarEntry(spName));
                try (BufferedInputStream input =
                             new BufferedInputStream(new FileInputStream(info.sp))) {
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        target.write(buffer, 0, count);
                    }
                }
                target.closeEntry();
            }
        }
    }

    private static boolean isSignatureFile(String name) {
        String upper = name.toUpperCase(Locale.ROOT);
        return upper.endsWith(".SF") || upper.endsWith(".RSA")
                || upper.endsWith(".DSA") || upper.endsWith(".EC");
    }

    private static String value(Properties properties, String key) {
        String value = properties.getProperty(key);
        return value == null ? "" : value.trim();
    }

    private static int parseSize(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static String stripExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }

    public static final class PackageInfo {
        public final File jam;
        public final File jar;
        public final File sp;
        public final String appClass;
        public final String appName;
        public final String vendor;
        public final String version;
        public final int declaredSpSize;

        PackageInfo(File jam, File jar, File sp, String appClass, String appName,
                    String vendor, String version, int declaredSpSize) {
            this.jam = jam;
            this.jar = jar;
            this.sp = sp;
            this.appClass = appClass;
            this.appName = appName;
            this.vendor = vendor;
            this.version = version;
            this.declaredSpSize = declaredSpSize;
        }
    }
}
