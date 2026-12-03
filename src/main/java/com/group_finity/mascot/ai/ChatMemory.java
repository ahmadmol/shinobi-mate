package com.group_finity.mascot.ai;

import com.group_finity.mascot.AppPaths;
import com.group_finity.mascot.pack.PackPaths;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Opt-in local memory: a few short facts per companion, stored as plain text, erasable with one click. */
public final class ChatMemory {
    private static final int MAX_FACTS = 30;

    private ChatMemory() { }

    private static Path file(String pack) {
        PackPaths.id(pack);
        return AppPaths.userData().resolve("ai").resolve("memory-" + pack + ".txt");
    }

    public static synchronized List<String> facts(String pack) {
        if (!com.group_finity.mascot.settings.RuntimeSettings.flag("AiMemory", true)) return List.of();
        try {
            Path f = file(pack);
            if (!Files.isRegularFile(f) || Files.size(f) > 32768) return List.of();
            return Files.readAllLines(f, StandardCharsets.UTF_8).stream().filter(s -> !s.isBlank()).limit(MAX_FACTS).toList();
        } catch (Exception ex) {
            return List.of();
        }
    }

    public static synchronized String remember(String pack, String fact) {
        if (!com.group_finity.mascot.settings.RuntimeSettings.flag("AiMemory", true)) return "memory is turned off by the user";
        String clean = fact == null ? "" : fact.replaceAll("[\\r\\n]+", " ").strip();
        if (clean.isEmpty()) return "nothing to remember";
        if (clean.length() > 200) clean = clean.substring(0, 200);
        try {
            List<String> facts = new ArrayList<>(facts(pack));
            if (facts.contains(clean)) return "already remembered";
            facts.add(clean);
            while (facts.size() > MAX_FACTS) facts.remove(0);
            Path f = file(pack);
            Files.createDirectories(f.getParent());
            Files.write(f, facts, StandardCharsets.UTF_8);
            return "remembered";
        } catch (Exception ex) {
            return "could not save";
        }
    }

    public static synchronized void forget(String pack) {
        try { Files.deleteIfExists(file(pack)); } catch (Exception ignored) { }
    }

    public static synchronized void forgetAll() {
        try (var files = Files.list(AppPaths.userData().resolve("ai"))) {
            for (Path p : files.filter(p -> p.getFileName().toString().startsWith("memory-")).toList()) Files.deleteIfExists(p);
        } catch (Exception ignored) { }
    }
}
