package com.group_finity.mascot.ai;

import com.group_finity.mascot.AppPaths;
import com.sun.jna.Platform;
import com.sun.jna.platform.win32.Crypt32Util;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Stores the user's chat API key encrypted with Windows DPAPI (bound to the Windows account).
 * On other platforms the key is kept only in memory for the session and never written to disk.
 */
public final class SecretStore {
    private static volatile String sessionOnly = "";

    private SecretStore() { }

    private static Path file() { return AppPaths.userData().resolve("ai").resolve("api-key.dpapi"); }

    public static boolean persistent() { return Platform.isWindows(); }

    public static void save(String key) throws Exception {
        String value = key == null ? "" : key.strip();
        if (!persistent()) { sessionOnly = value; return; }
        Path f = file();
        if (value.isEmpty()) { Files.deleteIfExists(f); return; }
        Files.createDirectories(f.getParent());
        Files.write(f, Crypt32Util.cryptProtectData(value.getBytes(StandardCharsets.UTF_8)));
    }

    public static String load() {
        if (!persistent()) return sessionOnly;
        try {
            Path f = file();
            if (!Files.isRegularFile(f) || Files.size(f) > 16384) return "";
            return new String(Crypt32Util.cryptUnprotectData(Files.readAllBytes(f)), StandardCharsets.UTF_8);
        } catch (Exception | LinkageError ex) {
            return "";
        }
    }

    public static boolean present() { return !load().isBlank(); }
}
