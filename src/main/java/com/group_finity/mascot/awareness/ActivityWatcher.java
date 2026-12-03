package com.group_finity.mascot.awareness;

import com.group_finity.mascot.brain.CompanionEventBus;
import com.group_finity.mascot.presence.PresenceService;
import com.group_finity.mascot.settings.RuntimeSettings;
import com.group_finity.mascot.ui.Theme;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Optional, local, privacy-first context comments. Uses ONLY the foreground process name
 * (e.g. "code.exe"); it never reads window titles, contents, URLs or keystrokes, and nothing leaves the PC.
 * Off by default ("ContextComments").
 */
public final class ActivityWatcher {
    public enum Category {
        CODING(90, new String[]{"ما زلت تبرمج منذ %d دقيقة! ما رأيك بتمدد قصير؟ 🧘", "مبرمج نينجا! خذ رشفة ماء قبل الدالّة التالية 💧"},
                new String[]{"You've been coding for %d minutes! Stretch break? 🧘", "Ninja coder! Grab some water before the next function 💧"}),
        DESIGN(90, new String[]{"تصميم رائع يحتاج عيونًا مرتاحة. انظر بعيدًا قليلًا 👀"}, new String[]{"Great design needs rested eyes. Look away for a moment 👀"}),
        OFFICE(90, new String[]{"عمل متواصل منذ %d دقيقة. استراحة قصيرة؟ ☕"}, new String[]{"%d minutes of focused work. Short break? ☕"}),
        BROWSING(120, new String[]{"تصفّحت كثيرًا! هل تريد جلسة تركيز؟ 🎯"}, new String[]{"That's a lot of browsing! Want a focus session? 🎯"}),
        VIDEO(120, new String[]{"مشاهدة ممتعة! لا تنسَ أن تريح عينيك 🍿"}, new String[]{"Enjoy the show! Remember to rest your eyes 🍿"});
        final int minutes; final String[] ar, en;
        Category(int minutes, String[] ar, String[] en) { this.minutes = minutes; this.ar = ar; this.en = en; }
    }

    private static final Map<String, Category> APPS = Map.ofEntries(
            Map.entry("code.exe", Category.CODING), Map.entry("idea64.exe", Category.CODING), Map.entry("pycharm64.exe", Category.CODING),
            Map.entry("devenv.exe", Category.CODING), Map.entry("webstorm64.exe", Category.CODING), Map.entry("clion64.exe", Category.CODING),
            Map.entry("rider64.exe", Category.CODING), Map.entry("studio64.exe", Category.CODING), Map.entry("sublime_text.exe", Category.CODING),
            Map.entry("notepad++.exe", Category.CODING), Map.entry("cursor.exe", Category.CODING), Map.entry("windowsterminal.exe", Category.CODING),
            Map.entry("photoshop.exe", Category.DESIGN), Map.entry("illustrator.exe", Category.DESIGN), Map.entry("figma.exe", Category.DESIGN),
            Map.entry("blender.exe", Category.DESIGN), Map.entry("krita.exe", Category.DESIGN), Map.entry("clipstudiopaint.exe", Category.DESIGN),
            Map.entry("winword.exe", Category.OFFICE), Map.entry("excel.exe", Category.OFFICE), Map.entry("powerpnt.exe", Category.OFFICE),
            Map.entry("outlook.exe", Category.OFFICE), Map.entry("onenote.exe", Category.OFFICE), Map.entry("notion.exe", Category.OFFICE),
            Map.entry("chrome.exe", Category.BROWSING), Map.entry("msedge.exe", Category.BROWSING), Map.entry("firefox.exe", Category.BROWSING),
            Map.entry("brave.exe", Category.BROWSING), Map.entry("opera.exe", Category.BROWSING),
            Map.entry("vlc.exe", Category.VIDEO), Map.entry("mpc-hc64.exe", Category.VIDEO), Map.entry("potplayermini64.exe", Category.VIDEO));

    private static Category current;
    private static long categorySince, lastSeen, nextCheck, lastComment;

    private ActivityWatcher() { }

    /** Engine thread. */
    public static void tick() {
        long now = System.nanoTime() / 1_000_000L;
        if (now < nextCheck) return;
        nextCheck = now + 5000;
        if (!RuntimeSettings.flag("ContextComments", false) || PresenceService.quiet()) return;
        if (com.group_finity.mascot.care.IdleMonitor.idleMillis() > 5 * 60_000L) { current = null; return; }
        Category seen = APPS.get(PresenceService.foregroundProcess());
        if (seen != null) {
            if (seen != current && (current == null || now - lastSeen > 2 * 60_000L)) { current = seen; categorySince = now; }
            if (seen == current) lastSeen = now;
        }
        if (current == null) return;
        long minutes = (now - categorySince) / 60_000L;
        if (minutes >= current.minutes && now - lastComment > 45 * 60_000L) {
            lastComment = now;
            categorySince = now; // next comment only after another full stretch
            int i = ThreadLocalRandom.current().nextInt(current.ar.length);
            String text = Theme.t(String.format(current.ar[i], minutes), String.format(current.en[i], minutes));
            CompanionEventBus.post(text, CompanionEventBus.Priority.LOW, 7000, null, "HAPPY", null, false);
        }
    }
}
