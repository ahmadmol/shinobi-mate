package com.group_finity.mascot.render;

import com.group_finity.mascot.win.jna.User32;
import com.sun.jna.Native;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;

/** A soft, click-through contact shadow on the surface below a companion. Shrinks and fades while airborne. */
public final class GroundShadow {
    private final AtomicBoolean queued = new AtomicBoolean();
    private volatile Rectangle target;
    private volatile float strength;
    private volatile boolean disposed;
    private JWindow window;

    /** Engine thread: feet x, surface y, sprite width, height above the surface. Null surface hides it. */
    public void update(int feetX, Integer surfaceY, int spriteWidth, int heightAbove, boolean visible) {
        if (disposed) return;
        if (!visible || surfaceY == null || heightAbove < -4 || heightAbove > 600) {
            target = null;
        } else {
            double lift = Math.min(1, Math.max(0, heightAbove) / 300.0);
            int w = (int) Math.max(18, spriteWidth * 0.62 * (1 - 0.45 * lift));
            int h = Math.max(6, w / 5);
            target = new Rectangle(feetX - w / 2, surfaceY - h / 2, w, h);
            strength = (float) (0.42 * (1 - 0.7 * lift));
        }
        if (!queued.compareAndSet(false, true)) return;
        SwingUtilities.invokeLater(() -> { queued.set(false); render(); });
    }

    public void hide() { target = null; SwingUtilities.invokeLater(this::render); }

    private void render() {
        if (disposed) return;
        Rectangle t = target;
        if (t == null) { if (window != null && window.isVisible()) window.setVisible(false); return; }
        if (window == null) create();
        boolean onTop = com.group_finity.mascot.ui.CompanionLayering.alwaysOnTop();
        if (window.isAlwaysOnTop() != onTop) window.setAlwaysOnTop(onTop);
        if (!window.getBounds().equals(t)) window.setBounds(t);
        window.getContentPane().repaint();
        if (!window.isVisible()) window.setVisible(true);
    }

    private void create() {
        window = new JWindow();
        window.setName("ShinobiMateShadow");
        window.setFocusableWindowState(false);
        window.setAutoRequestFocus(false);
        window.setBackground(new Color(0, 0, 0, 0));
        JPanel panel = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                int alpha = (int) (255 * Math.max(0, Math.min(1, strength)));
                g2.scale(1, h / (double) Math.max(1, w));
                g2.setPaint(new RadialGradientPaint(w / 2f, w / 2f, w / 2f, new float[]{0f, 1f},
                        new Color[]{new Color(10, 8, 20, alpha), new Color(10, 8, 20, 0)}));
                g2.fillOval(0, 0, w, w);
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        window.setContentPane(panel);
        window.setSize(1, 1);
        window.addNotify();
        if (com.sun.jna.Platform.isWindows()) {
            var handle = Native.getComponentPointer(window);
            int style = User32.INSTANCE.GetWindowLongW(handle, -20);
            User32.INSTANCE.SetWindowLongW(handle, -20, style | 0x20 | 0x08000000 | 0x80); // transparent, noactivate, toolwindow
        }
    }

    public void dispose() {
        disposed = true;
        SwingUtilities.invokeLater(() -> { if (window != null) { window.dispose(); window = null; } });
    }
}
