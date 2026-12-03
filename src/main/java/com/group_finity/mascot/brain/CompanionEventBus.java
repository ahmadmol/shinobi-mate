package com.group_finity.mascot.brain;

import com.group_finity.mascot.Manager;
import com.group_finity.mascot.Mascot;
import com.group_finity.mascot.focus.FocusService;
import com.group_finity.mascot.presence.PresenceService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * The companion "brain": every feature that wants a companion to speak or act posts here
 * instead of driving a mascot directly. The bus arbitrates priority, one bubble at a time,
 * combat/drag protection, focus sessions and do-not-disturb.
 *
 * Producers may post from any thread. Delivery happens on the engine thread in {@link #tick(Manager)}
 * while the manager's mascot list lock is held.
 */
public final class CompanionEventBus {
    public enum Priority { LOW, NORMAL, HIGH, URGENT }

    /** Things a companion can be asked to do (chat tools, stream commands, care). */
    public enum Action { JUMP, SIT, WAVE, CHEER, SLEEP, LOOK_AT_CURSOR, BATTLE }

    public record Speech(String text, Priority priority, long durationMillis, String pack, String mood,
                         String audioEvent, boolean trayFallback, long createdAt, long expiresAt) { }

    private record PendingAction(Action action, String pack, long createdAt) { }

    private static final ConcurrentLinkedQueue<Speech> incoming = new ConcurrentLinkedQueue<>();
    private static final ConcurrentLinkedQueue<PendingAction> actions = new ConcurrentLinkedQueue<>();
    private static final List<Speech> pending = new ArrayList<>();
    private static long busyUntil;
    private static volatile int pendingCount;
    private static final long GAP_MILLIS = 900;
    private static final int MAX_PENDING = 24;

    private CompanionEventBus() { }

    public static long now() { return System.nanoTime() / 1_000_000L; }

    /** Short message from any companion. */
    public static void say(String text, Priority priority) {
        post(text, priority, defaultDuration(text), null, null, null, priority.ordinal() >= Priority.HIGH.ordinal());
    }

    /** Full control: target pack (nullable), mood pose key (nullable), audio event (nullable). */
    public static void post(String text, Priority priority, long durationMillis, String pack, String mood,
                            String audioEvent, boolean trayFallback) {
        if (text == null || text.isBlank()) return;
        long now = now();
        long ttl = switch (priority) { case LOW -> 5 * 60_000L; case NORMAL -> 30 * 60_000L; case HIGH -> 60 * 60_000L; case URGENT -> 2 * 60 * 60_000L; };
        incoming.add(new Speech(text.strip(), priority, durationMillis, pack, mood, audioEvent, trayFallback, now, now + ttl));
    }

    public static void act(Action action, String pack) {
        if (action != null) actions.add(new PendingAction(action, pack, now()));
    }

    public static long defaultDuration(String text) {
        // About 14 characters per second of reading time, within sensible bounds.
        return Math.max(3500, Math.min(20000, 2000 + (long) text.length() * 70));
    }

    /** Engine thread, mascot list lock held. */
    public static void tick(Manager manager) {
        long now = now();
        for (Speech s; (s = incoming.poll()) != null; ) pending.add(s);
        pending.removeIf(s -> now > s.expiresAt());
        if (pending.size() > MAX_PENDING) {
            pending.sort(Comparator.comparing((Speech s) -> s.priority()).reversed().thenComparingLong(Speech::createdAt));
            pending.subList(MAX_PENDING, pending.size()).clear();
        }
        for (PendingAction a; (a = actions.poll()) != null; ) {
            if (now - a.createdAt() < 10_000 && !PresenceService.hidden()) CompanionActions.perform(manager, a.action(), a.pack());
        }
        pendingCount = pending.size();
        if (pending.isEmpty() || now < busyUntil) return;

        Speech next = null;
        for (Speech s : pending) if (deliverable(s) && (next == null || s.priority().compareTo(next.priority()) > 0)) next = s;
        if (next == null) return;

        Mascot target = PresenceService.hidden() ? null : CompanionActions.pick(manager, next.pack());
        if (target == null) {
            if (next.trayFallback() || PresenceService.hidden()) {
                if (next.priority().compareTo(Priority.HIGH) >= 0) { Notifier.tray(next.text()); pending.remove(next); }
                // Lower priorities wait for a companion (or expire).
            }
            return;
        }
        pending.remove(next);
        target.say(next.text(), next.durationMillis());
        if (next.mood() != null) target.getCompanionFeatures().react(next.mood(), Math.min(next.durationMillis(), 4000));
        if (next.audioEvent() != null && !PresenceService.quiet()) target.playAudio(next.audioEvent());
        busyUntil = now + next.durationMillis() + GAP_MILLIS;
    }

    private static boolean deliverable(Speech s) {
        if (PresenceService.hidden()) return s.priority().compareTo(Priority.HIGH) >= 0;
        if (PresenceService.quiet() && s.priority().compareTo(Priority.HIGH) < 0) return false;
        // Focus sessions defer chatter and ordinary reminders; HIGH (e.g. prayer) and URGENT always pass.
        if (FocusService.session().quiet() && s.priority().compareTo(Priority.HIGH) < 0) return false;
        return true;
    }

    /** For UI: how many messages are waiting (deferred by focus or do-not-disturb). */
    public static int waiting() { return pendingCount + incoming.size(); }
}
