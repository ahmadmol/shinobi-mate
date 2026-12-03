package com.group_finity.mascot.studio;

import com.group_finity.mascot.ui.Theme;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The 50-slot "ninja rig": the generic behaviour/action configuration shared by the bundled
 * ninja packs (studio/ninja-rig/*.xml). The Creator Studio fills these slots with the user's frames.
 */
public final class StudioRig {
    public enum Placement { BOTTOM, TOP, WALL }

    public record Slot(String file, String ar, String en, boolean required, String fallback, Placement placement) {
        public String label() { return Theme.t(ar, en) + " (" + file.replace(".png", "") + ")"; }
    }

    private static Slot s(String file, String ar, String en, boolean required, String fallback) { return new Slot(file, ar, en, required, fallback, Placement.BOTTOM); }
    private static Slot top(String file, String ar, String en, String fallback) { return new Slot(file, ar, en, false, fallback, Placement.TOP); }
    private static Slot wall(String file, String ar, String en, String fallback) { return new Slot(file, ar, en, false, fallback, Placement.WALL); }

    /** Order matters: "auto-assign" fills slots in this order (essentials first). */
    public static final List<Slot> SLOTS = List.of(
            s("Stand.png", "وقوف", "Stand", true, null),
            s("WalkLeft.png", "مشي 1", "Walk 1", true, "Stand.png"),
            s("WalkPass1.png", "مشي 2", "Walk 2", false, "Stand.png"),
            s("WalkRight.png", "مشي 3", "Walk 3", true, "WalkLeft.png"),
            s("WalkPass2.png", "مشي 4", "Walk 4", false, "WalkPass1.png"),
            s("Falling.png", "سقوط", "Falling", true, "Stand.png"),
            s("DragWince.png", "مسحوب بالماوس", "Dragged", true, "Falling.png"),
            s("Sit.png", "جلوس", "Sit", true, "Stand.png"),
            s("JumpStart.png", "استعداد للقفز", "Jump start", false, "BounceCompress.png"),
            s("BounceCompress.png", "هبوط (انضغاط)", "Landing (compress)", false, "Sit.png"),
            s("BounceExtend.png", "هبوط (نهوض)", "Landing (rise)", false, "Stand.png"),
            s("NinjaJump.png", "قفزة النينجا", "Ninja jump", false, "Falling.png"),
            wall("GrabWall.png", "تعلّق بالجدار", "Grab wall", "Stand.png"),
            wall("ClimbWallExtend.png", "تسلق الجدار 1", "Climb wall 1", "GrabWall.png"),
            wall("ClimbWallContract.png", "تسلق الجدار 2", "Climb wall 2", "GrabWall.png"),
            top("GrabCeiling.png", "تعلّق بالسقف", "Grab ceiling", "Falling.png"),
            top("ClimbCeiling1.png", "زحف على السقف 1", "Ceiling crawl 1", "GrabCeiling.png"),
            top("ClimbCeiling2.png", "زحف على السقف 2", "Ceiling crawl 2", "ClimbCeiling1.png"),
            s("Smile.png", "ابتسامة", "Smile", false, "Stand.png"),
            s("Blink.png", "رمش", "Blink", false, "Stand.png"),
            s("MouseSurprise.png", "مفاجأة", "Surprised", false, "Smile.png"),
            s("HandSign.png", "حماس", "Excited", false, "Smile.png"),
            s("CreepContract.png", "زحف 1", "Creep 1", false, "Sit.png"),
            s("CreepExtend.png", "زحف 2", "Creep 2", false, "CreepContract.png"),
            s("StruggleHard3.png", "مقاومة", "Struggle", false, "DragWince.png"),
            s("SitLegsUp.png", "جلوس رافع الساقين", "Sit legs up", false, "Sit.png"),
            s("SitLegsDown.png", "جلوس مسترخٍ", "Sit relaxed", false, "Sit.png"),
            s("SitLookUp.png", "جلوس ناظرًا للأعلى", "Sit look up", false, "Sit.png"),
            s("SitHeadTurn1.png", "التفات 1", "Head turn 1", false, "Sit.png"),
            s("SitHeadTurn2.png", "التفات 2", "Head turn 2", false, "SitHeadTurn1.png"),
            s("SitHeadTurn3.png", "التفات 3", "Head turn 3", false, "SitHeadTurn2.png"),
            s("SitHeadTurn4.png", "التفات 4", "Head turn 4", false, "SitHeadTurn3.png"),
            s("SitHeadTurn5.png", "التفات 5", "Head turn 5", false, "SitHeadTurn4.png"),
            s("SitHeadTurn6.png", "التفات 6", "Head turn 6", false, "SitHeadTurn5.png"),
            s("SitDangle1.png", "تدلية الساقين 1", "Dangle legs 1", false, "Sit.png"),
            s("SitDangle2.png", "تدلية الساقين 2", "Dangle legs 2", false, "SitDangle1.png"),
            s("StandWithWindow.png", "حمل نافذة", "Hold window", false, "Stand.png"),
            s("ThrowWindow.png", "رمي نافذة", "Throw window", false, "StandWithWindow.png"),
            s("PullUpPrepare.png", "صعود 1", "Pull up 1", false, "GrabWall.png"),
            s("PullUpHalf.png", "صعود 2", "Pull up 2", false, "PullUpPrepare.png"),
            s("PullUpEffort.png", "صعود 3", "Pull up 3", false, "PullUpHalf.png"),
            s("PullUpComplete.png", "صعود 4", "Pull up 4", false, "Stand.png"),
            s("DivideTwist1.png", "انقسام 1", "Split 1", false, "Stand.png"),
            s("DivideTwist2.png", "انقسام 2", "Split 2", false, "DivideTwist1.png"),
            s("DivideTwist3.png", "انقسام 3", "Split 3", false, "DivideTwist2.png"),
            s("DivideSplit.png", "انقسام 4", "Split 4", false, "DivideTwist3.png"),
            s("DivideComplete.png", "انقسام 5", "Split 5", false, "Stand.png"),
            s("Hug1.png", "عناق 1", "Hug 1", false, "Smile.png"),
            s("Hug2.png", "عناق 2", "Hug 2", false, "Hug1.png"),
            s("Hug3.png", "عناق 3", "Hug 3", false, "Hug2.png"),
            s("Hug4.png", "عناق 4", "Hug 4", false, "Hug3.png"));

    public static final Map<String, List<String>> ANIMATIONS = new LinkedHashMap<>();
    static {
        ANIMATIONS.put(Theme.t("مشي", "Walk"), List.of("WalkLeft.png", "WalkPass1.png", "WalkRight.png", "WalkPass2.png"));
        ANIMATIONS.put(Theme.t("خمول", "Idle"), List.of("Stand.png", "Stand.png", "Stand.png", "Blink.png", "Stand.png", "Smile.png"));
        ANIMATIONS.put(Theme.t("قفز وهبوط", "Jump & land"), List.of("JumpStart.png", "NinjaJump.png", "Falling.png", "Falling.png", "BounceCompress.png", "BounceExtend.png", "Stand.png"));
        ANIMATIONS.put(Theme.t("تسلق الجدار", "Wall climb"), List.of("GrabWall.png", "ClimbWallExtend.png", "GrabWall.png", "ClimbWallContract.png"));
        ANIMATIONS.put(Theme.t("السقف", "Ceiling"), List.of("GrabCeiling.png", "ClimbCeiling1.png", "GrabCeiling.png", "ClimbCeiling2.png"));
        ANIMATIONS.put(Theme.t("مسحوب", "Dragged"), List.of("DragWince.png", "StruggleHard3.png"));
        ANIMATIONS.put(Theme.t("جلوس", "Sit"), List.of("Sit.png", "SitHeadTurn1.png", "SitHeadTurn2.png", "SitHeadTurn3.png", "SitLookUp.png", "Sit.png"));
    }

    public static Slot slot(String file) {
        for (Slot s : SLOTS) if (s.file().equals(file)) return s;
        return null;
    }

    private StudioRig() { }
}
