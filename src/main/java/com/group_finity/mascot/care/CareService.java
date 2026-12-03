package com.group_finity.mascot.care;

import com.group_finity.mascot.AppPaths;
import com.group_finity.mascot.Manager;
import com.group_finity.mascot.Mascot;
import com.group_finity.mascot.brain.CompanionEventBus;
import com.group_finity.mascot.settings.RuntimeSettings;
import com.group_finity.mascot.ui.Theme;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Gentle care & bond. Energy and happiness drift slowly; there is no death, no punishment and no
 * guilt notification. Happiness never drops below a friendly floor. Bond grows with every kind
 * interaction and unlocks friendlier lines. Stored locally in care.properties.
 */
public final class CareService {
    public static final class State {
        public volatile double energy = 80, happiness = 70;
        public volatile long bond;
        public int level() { return (int) Math.min(20, Math.floor(Math.sqrt(bond / 40.0))); }
    }

    private static final Logger log = Logger.getLogger(CareService.class.getName());
    private static final double HAPPINESS_FLOOR = 25;
    private static final Map<String, State> states = new ConcurrentHashMap<>();
    private static volatile boolean loaded, dirty;
    private static long nextTick, nextSave, lastWelcome;
    private static boolean wasAway;

    private CareService() { }

    public static boolean enabled() { return RuntimeSettings.flag("CareEnabled", true); }

    public static State state(String pack) {
        load();
        return states.computeIfAbsent(pack, p -> new State());
    }

    /** Engine thread, mascot lock held. */
    public static void tick(Manager manager) {
        long now = System.nanoTime() / 1_000_000L;
        if (now < nextTick) return;
        nextTick = now + 5000;
        load();
        welcomeBack(now);
        if (!enabled() || com.group_finity.mascot.presence.PresenceService.hidden()) { saveIfDue(now); return; }
        Set<String> seen = new HashSet<>();
        for (Mascot m : manager.getMascots()) {
            if (!seen.add(m.getImageSet())) continue;
            State s = state(m.getImageSet());
            boolean resting = m.getCompanionFeatures().resting();
            s.energy = clamp(s.energy + (resting ? 0.25 : -0.05), 0, 100);
            s.happiness = clamp(s.happiness - 0.03, HAPPINESS_FLOOR, 100);
            dirty = true;
            if (s.energy < 15 && resting && ThreadLocalRandom.current().nextInt(40) == 0) m.getCompanionFeatures().activity("sleep", 15000);
        }
        saveIfDue(now);
    }

    private static void welcomeBack(long now) {
        long idle = IdleMonitor.idleMillis();
        long away = (long) RuntimeSettings.number("WelcomeBackMinutes", 10, 2, 240) * 60_000L;
        if (idle >= away) { wasAway = true; return; }
        if (wasAway && idle < 5000) {
            wasAway = false;
            if (enabled() && now - lastWelcome > 30 * 60_000L && RuntimeSettings.flag("WelcomeBack", true)) {
                lastWelcome = now;
                String[] ar = {"مرحبًا بعودتك! اشتقت إليك 😊", "أهلًا! كنت أتدرّب بانتظارك 🥷", "عدت! هيا نكمل معًا ✨"};
                String[] en = {"Welcome back! I missed you 😊", "Hey! I was training while you were away 🥷", "You're back! Let's keep going ✨"};
                int i = ThreadLocalRandom.current().nextInt(ar.length);
                CompanionEventBus.post(Theme.t(ar[i], en[i]), CompanionEventBus.Priority.NORMAL, 5000, null, "EXCITED", null, false);
                for (State s : states.values()) s.happiness = clamp(s.happiness + 3, HAPPINESS_FLOOR, 100);
            }
        }
    }

    public static void interact(String pack, double amount) {
        if (!enabled() || pack == null) return;
        State s = state(pack);
        int before = s.level();
        s.happiness = clamp(s.happiness + amount, HAPPINESS_FLOOR, 100);
        s.bond += Math.max(1, Math.round(amount));
        dirty = true;
        int after = s.level();
        if (after > before) {
            CompanionEventBus.post(Theme.t("ارتفع مستوى صداقتنا إلى " + after + "! 💞", "Our bond reached level " + after + "! 💞"),
                    CompanionEventBus.Priority.NORMAL, 5000, pack, "EXCITED", null, false);
        }
    }

    public static void feed(String pack, Treat treat) {
        if (!enabled()) return;
        State s = state(pack);
        s.energy = clamp(s.energy + treat.energy, 0, 100);
        interact(pack, treat.happiness);
        CompanionEventBus.post(treat.thanks(), CompanionEventBus.Priority.NORMAL, 4000, pack, "HAPPY", "ui.character.select", false);
    }

    public static void play(String pack) {
        if (!enabled()) return;
        State s = state(pack);
        s.energy = clamp(s.energy - 2, 0, 100);
        interact(pack, 4);
        CompanionEventBus.act(CompanionEventBus.Action.CHEER, pack);
    }

    public static void cheer(String pack) { interact(pack, 2); }

    public enum Treat {
        ONIGIRI("أونيغيري", "Onigiri", 18, 6), DANGO("دانغو", "Dango", 10, 9), RAMEN("رامن", "Ramen", 28, 8), TEA("شاي أخضر", "Green tea", 8, 5), DATES("تمر", "Dates", 15, 8);
        public final String ar, en; final double energy, happiness;
        Treat(String ar, String en, double energy, double happiness) { this.ar = ar; this.en = en; this.energy = energy; this.happiness = happiness; }
        public String label() { return Theme.t(ar, en); }
        String thanks() {
            String[] ar = {"شكرًا! " + this.ar + " لذيذ جدًا 😋", "يمّ! " + this.ar + " يعطيني طاقة 💪"};
            String[] en = {"Thank you! The " + this.en.toLowerCase() + " is delicious 😋", "Yum! " + this.en + " gives me energy 💪"};
            int i = ThreadLocalRandom.current().nextInt(ar.length);
            return Theme.t(ar[i], en[i]);
        }
    }

    private static double clamp(double v, double min, double max) { return Math.max(min, Math.min(max, v)); }

    private static Path file() { return AppPaths.userData().resolve("care.properties"); }

    private static synchronized void load() {
        if (loaded) return;
        loaded = true;
        Path f = file();
        if (!Files.isRegularFile(f)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(f)) {
            p.load(in);
            for (String key : p.stringPropertyNames()) {
                int dot = key.lastIndexOf('.');
                if (dot <= 0) continue;
                State s = states.computeIfAbsent(key.substring(0, dot), k -> new State());
                double v = Double.parseDouble(p.getProperty(key));
                switch (key.substring(dot + 1)) {
                    case "energy" -> s.energy = clamp(v, 0, 100);
                    case "happiness" -> s.happiness = clamp(v, HAPPINESS_FLOOR, 100);
                    case "bond" -> s.bond = Math.max(0, (long) v);
                    default -> { }
                }
            }
        } catch (Exception ex) {
            log.log(Level.WARNING, "Care data unreadable; starting fresh", ex);
        }
    }

    private static void saveIfDue(long now) {
        if (!dirty || now < nextSave) return;
        nextSave = now + 60_000;
        save();
    }

    public static synchronized void save() {
        if (!dirty) return;
        dirty = false;
        Properties p = new Properties();
        states.forEach((pack, s) -> {
            p.setProperty(pack + ".energy", String.format(java.util.Locale.ROOT, "%.2f", s.energy));
            p.setProperty(pack + ".happiness", String.format(java.util.Locale.ROOT, "%.2f", s.happiness));
            p.setProperty(pack + ".bond", Long.toString(s.bond));
        });
        try {
            Path f = file();
            Files.createDirectories(f.getParent());
            Path temp = Files.createTempFile(f.getParent(), ".care-", ".tmp");
            try (OutputStream out = Files.newOutputStream(temp)) { p.store(out, "ShinobiMate care & bond"); }
            Files.move(temp, f, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            log.log(Level.WARNING, "Care data could not be saved", ex);
        }
    }
}
