package com.group_finity.mascot.brain;

import com.group_finity.mascot.Manager;
import java.util.logging.Level;
import java.util.logging.Logger;

/** One engine-thread hook for every companion service, so Manager stays small. Each service is isolated. */
public final class CompanionServices {
    private static final Logger log = Logger.getLogger(CompanionServices.class.getName());

    private CompanionServices() { }

    /** Engine thread, mascot list lock held. */
    public static void tick(Manager manager) {
        run(() -> com.group_finity.mascot.rituals.ReminderService.tick());
        run(() -> com.group_finity.mascot.rituals.PrayerService.tick());
        run(() -> com.group_finity.mascot.care.CareService.tick(manager));
        run(() -> com.group_finity.mascot.awareness.ActivityWatcher.tick());
        run(() -> CompanionEventBus.tick(manager));
    }

    private static void run(Runnable task) {
        try { task.run(); }
        catch (RuntimeException ex) { log.log(Level.WARNING, "Companion service failed; continuing", ex); }
    }
}
