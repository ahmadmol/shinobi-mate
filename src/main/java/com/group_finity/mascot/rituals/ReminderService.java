package com.group_finity.mascot.rituals;

import com.group_finity.mascot.brain.CompanionEventBus;
import com.group_finity.mascot.settings.RuntimeSettings;
import com.group_finity.mascot.ui.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Gentle wellbeing reminders delivered by a companion: water, breaks, eyes (20-20-20) and posture,
 * plus one-off custom reminders (from the reminders window or from chat).
 * Intervals count active minutes only; nothing fires while the PC is idle or companions are hidden.
 */
public final class ReminderService {
    public enum Kind {
        WATER("ReminderWater", 60, "اشرب كوب ماء 💧", "Time for a glass of water 💧",
                new String[]{"رشفة ماء تنعش الذهن!", "لا تنسَ الماء، النينجا يحتاج طاقة!"}, new String[]{"A sip of water keeps the mind sharp!", "Hydrate, even ninjas need water!"}),
        BREAK("ReminderBreak", 50, "حان وقت استراحة قصيرة 🌿", "Time for a short break 🌿",
                new String[]{"قم وتمشَّ قليلاً.", "خمس دقائق راحة تجدد نشاطك."}, new String[]{"Stand up and walk a little.", "Five minutes away recharges you."}),
        EYES("ReminderEyes", 20, "قاعدة 20-20-20: انظر لشيء بعيد 20 ثانية 👀", "20-20-20: look at something far away for 20 seconds 👀",
                new String[]{"أرح عينيك قليلاً.", "انظر بعيدًا عن الشاشة."}, new String[]{"Rest your eyes for a moment.", "Look away from the screen."}),
        POSTURE("ReminderPosture", 40, "اعتدل في جلستك 🧘", "Check your posture 🧘",
                new String[]{"ظهرك مستقيم؟ كتفاك مرتاحان؟", "اجلس كالنينجا: مستقيم وهادئ."}, new String[]{"Back straight? Shoulders relaxed?", "Sit like a ninja: tall and calm."});

        public final String key; public final int defaultMinutes; final String ar, en; final String[] arExtra, enExtra;
        Kind(String key, int minutes, String ar, String en, String[] arExtra, String[] enExtra) {
            this.key = key; this.defaultMinutes = minutes; this.ar = ar; this.en = en; this.arExtra = arExtra; this.enExtra = enExtra;
        }
        public boolean enabled() { return RuntimeSettings.flag(key + "Enabled", this == BREAK || this == WATER); }
        public int minutes() { return (int) RuntimeSettings.number(key + "Minutes", defaultMinutes, 5, 240); }
        public String label() { return Theme.t(ar, en); }
        String message() {
            int i = ThreadLocalRandom.current().nextInt(arExtra.length);
            return Theme.t(ar + "\n" + arExtra[i], en + "\n" + enExtra[i]);
        }
    }

    public record Custom(String text, long dueAtMillis) { }

    private static final Map<Kind, Long> activeMillis = new ConcurrentHashMap<>();
    private static final List<Custom> custom = new ArrayList<>();
    private static long lastTick;
    private static final long IDLE_LIMIT_MS = 5 * 60_000L;

    private ReminderService() { }

    private static long now() { return System.nanoTime() / 1_000_000L; }

    /** Engine thread. */
    public static void tick() {
        long now = now();
        if (lastTick == 0) { lastTick = now; return; }
        long elapsed = now - lastTick;
        if (elapsed < 1000) return;
        lastTick = now;
        synchronized (custom) {
            for (var it = custom.iterator(); it.hasNext(); ) {
                Custom c = it.next();
                if (now >= c.dueAtMillis()) {
                    CompanionEventBus.post("⏰ " + c.text(), CompanionEventBus.Priority.HIGH, 9000, null, "EXCITED", "ui.character.select", true);
                    it.remove();
                }
            }
        }
        if (!RuntimeSettings.flag("RemindersEnabled", true)) return;
        boolean userActive = com.group_finity.mascot.care.IdleMonitor.idleMillis() < IDLE_LIMIT_MS;
        if (!userActive || com.group_finity.mascot.presence.PresenceService.hidden()) return;
        for (Kind kind : Kind.values()) {
            if (!kind.enabled()) { activeMillis.remove(kind); continue; }
            long total = activeMillis.merge(kind, elapsed, Long::sum);
            if (total >= kind.minutes() * 60_000L) {
                activeMillis.put(kind, 0L);
                CompanionEventBus.post(kind.message(), CompanionEventBus.Priority.NORMAL, 8000, null, "HAPPY", null, false);
            }
        }
    }

    /** Remind once after the given number of minutes (1-1440). Any thread. */
    public static void remindIn(int minutes, String text) {
        if (text == null || text.isBlank()) return;
        int m = Math.max(1, Math.min(1440, minutes));
        synchronized (custom) {
            if (custom.size() >= 50) custom.remove(0);
            custom.add(new Custom(text.strip().length() > 200 ? text.strip().substring(0, 200) : text.strip(), now() + m * 60_000L));
        }
    }

    public static List<Custom> pendingCustom() { synchronized (custom) { return List.copyOf(custom); } }
    public static void clearCustom() { synchronized (custom) { custom.clear(); } }
    public static long minutesUntil(Custom c) { return Math.max(0, (c.dueAtMillis() - now() + 59_999) / 60_000); }
}
