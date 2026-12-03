package com.group_finity.mascot.render;

import com.group_finity.mascot.settings.RuntimeSettings;
import java.awt.Point;

/**
 * Per-companion procedural motion polish on top of pack animation:
 * landing squash & stretch and a subtle breathing transform while resting.
 * Values are quantised so the decorated-frame cache stays small.
 */
public final class MotionFx {
    private Point previous;
    private int vy, fallTicks, landingTick = -1, breathTick;
    private float sx = 1f, sy = 1f;

    /** Engine tick. onFloor: standing on the work area floor or a window top. */
    public void tick(Point anchor, boolean onFloor, boolean resting, boolean dragging) {
        int dy = previous == null ? 0 : anchor.y - previous.y;
        previous = new Point(anchor);
        if (dragging) { fallTicks = 0; landingTick = -1; sx = sy = 1f; return; }
        if (dy > 2) fallTicks++;
        boolean landed = onFloor && vy > 6 && fallTicks >= 4 && dy <= 0;
        vy = dy;
        if (!(dy > 2)) fallTicks = onFloor ? 0 : fallTicks;
        if (landed && RuntimeSettings.flag("SquashStretch", true)) landingTick = 0;

        if (landingTick >= 0) {
            // 40 ms ticks: squash, rebound, settle.
            switch (landingTick) {
                case 0, 1 -> { sx = 1.12f; sy = 0.88f; }
                case 2, 3 -> { sx = 0.95f; sy = 1.05f; }
                case 4 -> { sx = 1.02f; sy = 0.98f; }
                default -> { sx = 1f; sy = 1f; landingTick = -2; }
            }
            landingTick++;
            return;
        }
        if (resting && RuntimeSettings.flag("Breathing", true)) {
            breathTick = (breathTick + 1) % 100; // 4 s cycle
            double wave = Math.sin(breathTick / 100.0 * Math.PI * 2);
            int step = (int) Math.round((wave + 1) * 1.5); // 0..3
            sy = 1f + step * 0.006f;
            sx = 1f - step * 0.002f;
        } else {
            breathTick = 0;
            sx = sy = 1f;
        }
    }

    public float scaleX() { return sx; }
    public float scaleY() { return sy; }
}
