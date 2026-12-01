package ru.playsoftware.j2meloader.doja;

import android.net.Uri;
import android.os.Bundle;
import android.content.DialogInterface;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Properties;
import java.util.zip.ZipFile;

import ru.playsoftware.j2meloader.applist.AppItem;
import ru.playsoftware.j2meloader.applist.AppListModel;
import ru.playsoftware.j2meloader.config.Config;

/**
 * Imports a DoJa JAM/JAR/SP set without passing its game JAR through the
 * ordinary MIDP installer (which correctly requires META-INF/MANIFEST.MF).
 */
public final class DoJaInstallerDialog extends DialogFragment {
    private static final String ARG_URI = "DoJaInstallerDialog.uri";

    private AppListModel appListModel;
    private PackageFiles packageFiles;
    private String validationError;

    public static DoJaInstallerDialog newInstance(Uri uri) {
        DoJaInstallerDialog fragment = new DoJaInstallerDialog();
        Bundle args = new Bundle();
        args.putParcelable(ARG_URI, uri);
        fragment.setArguments(args);
        return fragment;
    }

    /**
     * Route JAM files directly to the DoJa importer. A selected JAR is routed
     * only when it has a same-basename sibling JAM and is not a MIDP JAR.
     */
    public static boolean shouldHandle(Uri uri) {
        if (uri == null) return false;
        File selected = localFile(uri);
        String name = selected == null ? uri.getLastPathSegment() : selected.getName();
        if (name == null) return false;
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".jam")) return true;
        if (!lower.endsWith(".jar") || selected == null) return false;

        String base = name.substring(0, name.length() - 4);
        File jam = new File(selected.getParentFile(), base + ".jam");
        if (!jam.isFile()) return false;
        try (ZipFile zip = new ZipFile(selected)) {
            return zip.getEntry("META-INF/MANIFEST.MF") == null;
        } catch (IOException ignored) {
            return false;
        }
    }

    private static File localFile(Uri uri) {
        if (uri == null) return null;
        String scheme = uri.getScheme();
        if (scheme != null && !"file".equalsIgnoreCase(scheme)) return null;
        String path = uri.getPath();
        return path == null ? null : new File(path);
    }

    @Override
    public void onAttach(@NonNull android.content.Context context) {
        super.onAttach(context);
        appListModel = new ViewModelProvider(requireActivity()).get(AppListModel.class);
    }

    @NonNull
    @Override
    public android.app.Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Uri uri = requireArguments().getParcelable(ARG_URI);
        try {
            packageFiles = inspect(uri);
        } catch (Exception e) {
            validationError = e.getMessage() == null ? e.toString() : e.getMessage();
        }

        String message = validationError != null
                ? validationError
                : packageFiles.appName + "\n" + packageFiles.jar.getName()
                    + (packageFiles.sp == null ? "" : "\n" + packageFiles.sp.getName())
                    + "\n\nDoJa package will be stored in JL-Mod's app library.";
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("DoJa installer")
                .setMessage(message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Install", null)
                .create();
        dialog.setOnShowListener(ignored -> {
            android.widget.Button install = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
            install.setEnabled(packageFiles != null);
            install.setOnClickListener(view -> {
                try {
                    installPackage(packageFiles);
                    Toast.makeText(requireContext(), "DoJa package installed", Toast.LENGTH_SHORT).show();
                    dismissAllowingStateLoss();
                } catch (Exception e) {
                    dialog.setMessage(e.getMessage() == null ? e.toString() : e.getMessage());
                }
            });
        });
        return dialog;
    }

    private PackageFiles inspect(Uri uri) throws IOException {
        File selected = localFile(uri);
        if (selected == null) {
            throw new IOException("For DoJa import, choose the .jam file from JL-Mod's folder picker so its sibling .jar and .sp files can be found.");
        }
        if (!selected.isFile()) {
            throw new IOException("Selected DoJa file does not exist: " + selected);
        }

        File jam;
        String lower = selected.getName().toLowerCase(Locale.ROOT);
        if (lower.endsWith(".jam")) {
            jam = selected;
        } else if (lower.endsWith(".jar")) {
            String base = selected.getName().substring(0, selected.getName().length() - 4);
            jam = new File(selected.getParentFile(), base + ".jam");
        } else {
            throw new IOException("Select a DoJa .jam or its matching .jar file.");
        }
        if (!jam.isFile()) {
            throw new IOException("Matching .jam descriptor was not found beside the selected file.");
        }

        Properties jamInfo = new Properties();
        try (FileInputStream input = new FileInputStream(jam)) {
            jamInfo.load(input);
        }
        String appClass = value(jamInfo, "AppClass");
        if (appClass.isEmpty()) {
            throw new IOException("JAM descriptor has no AppClass entry.");
        }

        String packageName = value(jamInfo, "AppName");
        if (packageName.isEmpty()) packageName = stripExtension(jam.getName());
        String packageUrl = value(jamInfo, "PackageURL");
        String remoteJarName = packageUrl.isEmpty() ? "" : fallback(Uri.parse(packageUrl).getLastPathSegment(), "");
        String jamBase = stripExtension(jam.getName());

        File jar = new File(jam.getParentFile(), jamBase + ".jar");
        if (!jar.isFile() && !remoteJarName.isEmpty()) {
            jar = new File(jam.getParentFile(), remoteJarName);
        }
        if (!jar.isFile() && selected.getName().toLowerCase(Locale.ROOT).endsWith(".jar")) {
            jar = selected;
        }
        if (!jar.isFile()) {
            File[] jars = jam.getParentFile().listFiles(file ->
                    file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(".jar"));
            if (jars != null && jars.length == 1) jar = jars[0];
        }
        if (!jar.isFile()) {
            throw new IOException("Matching DoJa JAR was not found. Keep the .jam and .jar files together.");
        }
        try (ZipFile ignored = new ZipFile(jar)) {
            // A DoJa JAR is not required to contain a MIDP manifest.
        }

        File sp = new File(jam.getParentFile(), jamBase + ".sp");
        if (!sp.isFile() && !remoteJarName.isEmpty()) {
            sp = new File(jam.getParentFile(), stripExtension(remoteJarName) + ".sp");
        }
        int expectedSpSize = parseSize(value(jamInfo, "SPsize"));
        if (!sp.isFile()) {
            File[] sps = jam.getParentFile().listFiles(file ->
                    file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(".sp"));
            if (sps != null && sps.length == 1) sp = sps[0];
        }
        if (!sp.isFile()) sp = null;
        if (expectedSpSize > 0 && (sp == null || sp.length() < expectedSpSize)) {
            throw new IOException("DoJa SP file is missing or shorter than the size declared in the JAM. Expected at least "
                    + expectedSpSize + " bytes beside the JAM/JAR files; found "
                    + (sp == null ? 0 : sp.length()) + ".");
        }

        return new PackageFiles(jam, jar, sp, packageName,
                fallback(value(jamInfo, "CPName"), "DoJa"),
                fallback(value(jamInfo, "AppVer"), "1.0"));
    }

    private void installPackage(PackageFiles files) throws IOException {
        String base = files.appName.replaceAll("[\\\\/:*?<>|]", "_").trim();
        if (base.isEmpty()) base = stripExtension(files.jam.getName());
        File appRoot = new File(Config.getAppDir());
        if (!appRoot.exists() && !appRoot.mkdirs()) {
            throw new IOException("Cannot create JL-Mod app library: " + appRoot);
        }
        String folderName = base;
        for (int suffix = 1; new File(appRoot, folderName).exists(); suffix++) {
            folderName = base + "_" + suffix;
        }
        File destination = new File(appRoot, folderName);
        if (!destination.mkdirs()) {
            throw new IOException("Cannot create DoJa app folder: " + destination);
        }
        try {
            copy(files.jam, new File(destination, files.jam.getName()));
            copy(files.jar, new File(destination, files.jar.getName()));
            if (files.sp != null) copy(files.sp, new File(destination, files.sp.getName()));
            File configDirectory = new File(Config.getConfigsDir(), folderName);
            if (!configDirectory.exists() && !configDirectory.mkdirs()) {
                throw new IOException("Cannot create JL-Mod app configuration directory: " + configDirectory);
            }
            appListModel.addApp(new AppItem(folderName, files.appName, files.vendor, files.version));
        } catch (IOException | RuntimeException e) {
            deleteTree(destination);
            deleteTree(new File(Config.getConfigsDir(), folderName));
            throw e;
        }
    }

    private static void copy(File source, File target) throws IOException {
        try (BufferedInputStream in = new BufferedInputStream(new FileInputStream(source));
             BufferedOutputStream out = new BufferedOutputStream(new FileOutputStream(target))) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
        }
    }

    private static void deleteTree(File file) {
        File[] children = file.listFiles();
        if (children != null) for (File child : children) deleteTree(child);
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    private static int parseSize(String value) {
        try { return Integer.parseInt(value); } catch (NumberFormatException ignored) { return 0; }
    }

    private static String value(Properties properties, String key) {
        String result = properties.getProperty(key);
        return result == null ? "" : result.trim();
    }

    private static String fallback(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    private static String stripExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }

    private static final class PackageFiles {
        final File jam;
        final File jar;
        final File sp;
        final String appName;
        final String vendor;
        final String version;

        PackageFiles(File jam, File jar, File sp, String appName, String vendor, String version) {
            this.jam = jam;
            this.jar = jar;
            this.sp = sp;
            this.appName = appName;
            this.vendor = vendor;
            this.version = version;
        }
    }
}
