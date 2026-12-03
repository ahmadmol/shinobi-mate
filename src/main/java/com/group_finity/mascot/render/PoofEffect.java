package com.group_finity.mascot.render;

import com.group_finity.mascot.win.jna.User32;
import com.sun.jna.Native;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.util.Random;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * A short ninja-style smoke "poof" used when a companion appears or leaves.
 * Purely procedural VFX (soft translucent puffs); it does not draw any character.
 */
public final class PoofEffect {
    private static final int DURATION_MS = 520;
    private static final int MAX_ACTIVE = 6;
    private static int active;

    private PoofEffect() { }

    /** Any thread. Centre = roughly the companion's body centre; size = sprite height. */
    public static void play(Point centre, int size) {
        if (!com.group_finity.mascot.settings.RuntimeSettings.flag("SpawnEffects", true)) return;
        if (com.group_finity.mascot.presence.PresenceService.hidden() || java.awt.GraphicsEnvironment.isHeadless()) return;
        SwingUtilities.invokeLater(() -> show(centre, Math.max(64, Math.min(320, size))));
    }

    private static void show(Point centre, int size) {
        if (active >= MAX_ACTIVE) return;
        active++;
        int extent = (int) (size * 1.5);
        JWindow window = new JWindow();
        window.setName("ShinobiMatePoof");
        window.setFocusableWindowState(false);
        window.setAutoRequestFocus(false);
        window.setAlwaysOnTop(com.group_finity.mascot.ui.CompanionLayering.alwaysOnTop());
        window.setBackground(new Color(0, 0, 0, 0));
        long seed = System.nanoTime();
        long start = System.nanoTime();
        JPanel panel = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                float t = Math.min(1f, (System.nanoTime() - start) / 1_000_000f / DURATION_MS);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Random random = new Random(seed);
                int puffs = 11;
                float cx = getWidth() / 2f, cy = getHeight() * 0.58f;
                float ease = 1 - (1 - t) * (1 - t);
                for (int i = 0; i < puffs; i++) {
                    double angle = (Math.PI * 2 * i / puffs) + random.nextDouble() * 0.5;
                    float distance = (float) (size * (0.18 + 0.32 * ease) * (0.7 + random.nextDouble() * 0.5));
                    float radius = (float) (size * (0.16 + 0.12 * ease) * (0.8 + random.nextDouble() * 0.4));
                    float x = cx + (float) Math.cos(angle) * distance;
                    float y = cy + (float) Math.sin(angle) * distance * 0.7f - ease * size * 0.12f;
                    int alpha = (int) (200 * (1 - t) * (0.7 + random.nextDouble() * 0.3));
                    int shade = 225 + random.nextInt(25);
                    g2.setPaint(new RadialGradientPaint(x, y, radius, new float[]{0f, 0.7f, 1f}, new Color[]{
                            new Color(shade, shade, shade + Math.min(5, 255 - shade), alpha),
                            new Color(shade - 20, shade - 18, shade - 10, alpha / 2),
                            new Color(200, 200, 210, 0)}));
                    g2.fillOval((int) (x - radius), (int) (y - radius), (int) (radius * 2), (int) (radius * 2));
                }
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        window.setContentPane(panel);
        window.setBounds(centre.x - extent / 2, centre.y - extent / 2, extent, extent);
        window.addNotify();
        if (com.sun.jna.Platform.isWindows()) {
            var handle = Native.getComponentPointer(window);
            int style = User32.INSTANCE.GetWindowLongW(handle, -20);
            User32.INSTANCE.SetWindowLongW(handle, -20, style | 0x20 | 0x08000000 | 0x80);
        }
        window.setVisible(true);
        Timer timer = new Timer(33, null);
        timer.addActionListener(e -> {
            if ((System.nanoTime() - start) / 1_000_000 >= DURATION_MS) {
                timer.stop();
                window.dispose();
                active--;
            } else {
                panel.repaint();
            }
        });
        timer.start();
    }
}
