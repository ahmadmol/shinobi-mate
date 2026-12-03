package com.group_finity.mascot.brain;

import com.group_finity.mascot.Main;
import com.group_finity.mascot.Manager;
import com.group_finity.mascot.Mascot;
import com.group_finity.mascot.config.Configuration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Maps abstract actions to whatever behaviors/poses a pack actually provides. Never invents art. */
public final class CompanionActions {
    private static final Logger log = Logger.getLogger(CompanionActions.class.getName());
    private static final List<String> JUMP = List.of("NinjaJump", "Jumping", "Jump", "JumpFromBottomOfIE");
    private static final List<String> SIT = List.of("SitDown", "SitAndFaceMouse", "SitWhileDanglingLegs", "SitAndSpinHead");
    private static final List<String> SLEEP = List.of("LieDown", "Sleep", "SitDown");

    private CompanionActions() { }

    /** A companion that can be interrupted: not fighting, not dragged, animating. Mascot lock held. */
    public static Mascot pick(Manager manager, String pack) {
        List<Mascot> candidates = new ArrayList<>();
        for (Mascot m : manager.getMascots()) {
            if (m.getManager() != manager || m.isDragging() || !m.isAnimationActive() || manager.getCombat().active(m)) continue;
            if (pack != null && !pack.equals(m.getImageSet())) continue;
            candidates.add(m);
        }
        if (candidates.isEmpty() && pack != null) return pick(manager, null);
        if (candidates.isEmpty()) return null;
        return candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
    }

    public static boolean perform(Manager manager, CompanionEventBus.Action action, String pack) {
        if (action == CompanionEventBus.Action.BATTLE) return battle(manager);
        Mascot m = pick(manager, pack);
        if (m == null) return false;
        return switch (action) {
            case JUMP -> behavior(m, JUMP) || m.getCompanionFeatures().react("EXCITED", 1500);
            case SIT -> m.getCompanionFeatures().activity("sit", 6000) || behavior(m, SIT);
            case SLEEP -> m.getCompanionFeatures().activity("sleep", 12000) || behavior(m, SLEEP);
            case WAVE -> m.getCompanionFeatures().greet() || m.getCompanionFeatures().react("HAPPY", 2400);
            case CHEER -> {
                boolean shown = m.getCompanionFeatures().react("EXCITED", 2400) || m.getCompanionFeatures().react("HAPPY", 2400);
                com.group_finity.mascot.care.CareService.cheer(m.getImageSet());
                yield shown;
            }
            case LOOK_AT_CURSOR -> {
                m.setLookRight(m.getEnvironment().getCursor().getX() > m.getAnchor().x);
                yield true;
            }
            case BATTLE -> false;
        };
    }

    /** First enabled behavior from the list that the pack defines. */
    static boolean behavior(Mascot m, List<String> names) {
        Configuration config = Main.getInstance().getConfiguration(m.getImageSet());
        if (config == null) return false;
        for (String name : names) {
            if (!config.getBehaviorNames().contains(name) || !config.isBehaviorEnabled(name, m)) continue;
            try {
                m.setBehavior(config.buildBehavior(name, m));
                return true;
            } catch (Exception ex) {
                log.log(Level.FINE, "Behavior unavailable: " + name, ex);
            }
        }
        return false;
    }

    /** Manual-combat rules still apply: two different combat-capable, idle companions, setting enabled. */
    private static boolean battle(Manager manager) {
        if (!com.group_finity.mascot.settings.RuntimeSettings.flag("CombatEnabled", true)) return false;
        List<Mascot> idle = new ArrayList<>();
        for (Mascot m : manager.getMascots()) if (!manager.getCombat().active(m) && !m.isDragging() && m.isAnimationActive()) idle.add(m);
        java.util.Collections.shuffle(idle);
        for (int i = 0; i < idle.size(); i++) for (int j = i + 1; j < idle.size(); j++) {
            try { if (manager.getCombat().start(idle.get(i), idle.get(j))) return true; }
            catch (RuntimeException ex) { log.log(Level.FINE, "Battle could not start", ex); }
        }
        return false;
    }
}
