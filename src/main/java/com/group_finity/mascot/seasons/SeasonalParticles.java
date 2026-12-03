package com.group_finity.mascot.seasons;

import com.group_finity.mascot.win.jna.User32;
import com.sun.jna.Native;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Subtle procedural seasonal ambience around a resting companion: petals, snow, lantern glow,
 * fireflies, confetti or autumn leaves. Click-through, low frame rate, few particles.
 */
public final class SeasonalParticles {
    private static final int COUNT = 9;
    private final AtomicBoolean queued = new AtomicBoolean();
    private final Random random = new Random();
    private final List<float[]> particles = new ArrayList<>(); // x, y, vx, vy, size, phase
    private volatile Rectangle area;
    private volatile SeasonService.Season season = SeasonService.Season.NONE;
    private volatile boolean disposed;
    private JWindow window;
    private Timer timer;

    /** Engine thread. sprite = on-screen sprite bounds, or null to hide. */
    public void update(Rectangle sprite, boolean visible) {
        if (disposed) return;
        SeasonService.Season s = SeasonService.current();
        boolean enabled = visible && sprite != null && s != SeasonService.Season.NONE
                && com.group_finity.mascot.settings.RuntimeSettings.flag("SeasonalEffects", true)
                && com.group_finity.mascot.performance.PerformanceProfile.current().fps() >= 20
                && !com.group_finity.mascot.presence.PresenceService.lowPower();
        area = enabled ? new Rectangle(sprite.x - 48, sprite.y - 40, sprite.width + 96, sprite.height + 56) : null;
        season = s;
        if (!queued.compareAndSet(false, true)) return;
        SwingUtilities.invokeLater(() -> { queued.set(false); render(); });
    }

    public void hide() { area = null; SwingUtilities.invokeLater(this::render); }

    private void render() {
        if (disposed) return;
        Rectangle a = area;
        if (a == null) {
            if (window != null && window.isVisible()) { window.setVisible(false); timer.stop(); }
            return;
        }
        if (window == null) create();
        boolean onTop = com.group_finity.mascot.ui.CompanionLayering.alwaysOnTop();
        if (window.isAlwaysOnTop() != onTop) window.setAlwaysOnTop(onTop);
        if (!window.getBounds().equals(a)) window.setBounds(a);
        if (!window.isVisible()) { window.setVisible(true); timer.start(); }
    }

    private void create() {
        window = new JWindow();
        window.setName("ShinobiMateSeason");
        window.setFocusableWindowState(false);
        window.setAutoRequestFocus(false);
        window.setBackground(new Color(0, 0, 0, 0));
        JPanel panel = new JPanel() {
            @Override protected void paintComponent(Graphics g) { paintParticles((Graphics2D) g, getWidth(), getHeight()); }
        };
        panel.setOpaque(false);
        window.setContentPane(panel);
        window.setSize(1, 1);
        window.addNotify();
        if (com.sun.jna.Platform.isWindows()) {
            var handle = Native.getComponentPointer(window);
            int style = User32.INSTANCE.GetWindowLongW(handle, -20);
            User32.INSTANCE.SetWindowLongW(handle, -20, style | 0x20 | 0x08000000 | 0x80);
        }
        timer = new Timer(66, e -> { step(); panel.repaint(); });
    }

    private void step() {
        Rectangle a = area;
        if (a == null) return;
        while (particles.size() < COUNT) particles.add(spawn(a.width, a.height, true));
        for (int i = 0; i < particles.size(); i++) {
            float[] p = particles.get(i);
            p[5] += 0.08f;
            p[0] += p[2] + (float) Math.sin(p[5]) * 0.4f;
            p[1] += p[3];
            if (p[1] > a.height + 10 || p[1] < -20 || p[0] < -20 || p[0] > a.width + 20) particles.set(i, spawn(a.width, a.height, false));
        }
    }

    private float[] spawn(int w, int h, boolean anywhere) {
        boolean rising = season == SeasonService.Season.RAMADAN || season == SeasonService.Season.SUMMER_MATSURI;
        float x = random.nextFloat() * w;
        float y = anywhere ? random.nextFloat() * h : (rising ? h + 5 : -10);
        float vy = rising ? -(0.3f + random.nextFloat() * 0.5f) : 0.5f + random.nextFloat() * 0.9f;
        return new float[]{x, y, (random.nextFloat() - 0.5f) * 0.5f, vy, 3 + random.nextFloat() * 4, random.nextFloat() * 6};
    }

    private void paintParticles(Graphics2D g0, int w, int h) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (float[] p : particles) {
            float fade = Math.max(0, Math.min(1, Math.min(p[1] / 25f, (h - p[1]) / 25f)));
            int alpha = (int) (200 * fade);
            if (alpha <= 0) continue;
            float s = p[4];
            switch (season) {
                case HANAMI -> { g.setColor(new Color(255, 183, 213, alpha)); g.rotate(p[5], p[0], p[1]); g.fillOval((int) p[0], (int) p[1], (int) (s * 1.6), (int) s); g.rotate(-p[5], p[0], p[1]); }
                case WINTER -> { g.setColor(new Color(255, 255, 255, alpha)); g.fillOval((int) p[0], (int) p[1], (int) s, (int) s); }
                case RAMADAN, SUMMER_MATSURI -> {
                    Color core = season == SeasonService.Season.RAMADAN ? new Color(255, 205, 110, alpha) : new Color(235, 255, 140, alpha);
                    g.setPaint(new RadialGradientPaint(p[0], p[1], s * 1.8f, new float[]{0f, 1f}, new Color[]{core, new Color(core.getRed(), core.getGreen(), core.getBlue(), 0)}));
                    g.fillOval((int) (p[0] - s * 1.8f), (int) (p[1] - s * 1.8f), (int) (s * 3.6f), (int) (s * 3.6f));
                }
                case EID_AL_FITR, EID_AL_ADHA -> {
                    Color[] palette = {new Color(255, 196, 0, alpha), new Color(0, 190, 160, alpha), new Color(236, 90, 140, alpha), new Color(120, 110, 255, alpha)};
                    g.setColor(palette[(int) (p[4] * 10) % palette.length]);
                    g.fillRect((int) p[0], (int) p[1], (int) s, (int) (s / 2));
                }
                case HALLOWEEN -> { g.setColor(new Color(230, 120, 30, alpha)); g.fillOval((int) p[0], (int) p[1], (int) (s * 1.4), (int) s); }
                default -> { }
            }
        }
        g.dispose();
    }

    public void dispose() {
        disposed = true;
        SwingUtilities.invokeLater(() -> {
            if (timer != null) timer.stop();
            if (window != null) { window.dispose(); window = null; }
        });
    }
}
