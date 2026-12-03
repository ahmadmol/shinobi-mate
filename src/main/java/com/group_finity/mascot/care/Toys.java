package com.group_finity.mascot.care;

import com.group_finity.mascot.Main;
import com.group_finity.mascot.Mascot;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Desktop toys: a treat you drag onto a companion, and a ball you can throw.
 * Items are simple procedural icons (UI props), not character art.
 */
public final class Toys {
    private Toys() { }

    /** Nearest companion within range of a screen point (EDT; briefly takes the mascot lock). */
    static Mascot nearest(Point p, int range) {
        var manager = Main.getInstance().getManager();
        Mascot best = null;
        double bestDistance = range;
        synchronized (manager.getMascots()) {
            for (Mascot m : manager.getMascots()) {
                Rectangle b = m.getBounds();
                double d = p.distance(b.getCenterX(), b.getCenterY());
                if (d < bestDistance) { bestDistance = d; best = m; }
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- treats

    public static void treat(CareService.Treat treat, Point near) {
        SwingUtilities.invokeLater(() -> {
            JWindow w = new JWindow();
            w.setName("ShinobiMateTreat");
            w.setAlwaysOnTop(true);
            w.setBackground(new Color(0, 0, 0, 0));
            int size = 56;
            JPanel panel = new JPanel() {
                @Override protected void paintComponent(Graphics g) { paintTreat((Graphics2D) g, treat, getWidth(), getHeight()); }
            };
            panel.setOpaque(false);
            panel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            panel.setToolTipText(com.group_finity.mascot.ui.Theme.t("اسحبه إلى رفيقك", "Drag it to your companion"));
            Point[] grab = new Point[1];
            panel.addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { grab[0] = e.getPoint(); }
                @Override public void mouseReleased(MouseEvent e) {
                    Point drop = new Point(w.getX() + size / 2, w.getY() + size / 2);
                    Mascot m = nearest(drop, 140);
                    if (m != null) { CareService.feed(m.getImageSet(), treat); w.dispose(); }
                    if (SwingUtilities.isRightMouseButton(e)) w.dispose();
                }
            });
            panel.addMouseMotionListener(new MouseAdapter() {
                @Override public void mouseDragged(MouseEvent e) {
                    if (grab[0] != null) w.setLocation(e.getXOnScreen() - grab[0].x, e.getYOnScreen() - grab[0].y);
                }
            });
            w.setContentPane(panel);
            w.setBounds(near.x - size / 2, near.y - size - 40, size, size);
            w.setVisible(true);
            new Timer(120_000, e -> w.dispose()) {{ setRepeats(false); start(); }};
        });
    }

    private static void paintTreat(Graphics2D g0, CareService.Treat treat, int w, int h) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(2f));
        switch (treat) {
            case ONIGIRI -> {
                Path2D tri = new Path2D.Double();
                tri.moveTo(w / 2.0, 6); tri.curveTo(w - 4, h - 16, w - 2, h - 4, w / 2.0, h - 4); tri.curveTo(2, h - 4, 4, h - 16, w / 2.0, 6);
                g.setColor(new Color(250, 250, 246)); g.fill(tri);
                g.setColor(new Color(60, 60, 70)); g.draw(tri);
                g.setColor(new Color(30, 50, 40)); g.fillRoundRect(w / 2 - 10, h - 22, 20, 18, 4, 4);
            }
            case DANGO -> {
                g.setColor(new Color(150, 110, 70)); g.fillRect(w / 2 - 2, 4, 4, h - 8);
                Color[] c = {new Color(255, 182, 193), new Color(250, 248, 240), new Color(160, 210, 140)};
                for (int i = 0; i < 3; i++) { g.setColor(c[i]); g.fillOval(w / 2 - 11, 6 + i * 15, 22, 18); g.setColor(new Color(90, 80, 80)); g.drawOval(w / 2 - 11, 6 + i * 15, 22, 18); }
            }
            case RAMEN -> {
                g.setColor(new Color(240, 200, 120)); g.fillArc(6, h / 2 - 16, w - 12, 30, 0, 180);
                g.setPaint(new GradientPaint(0, h / 2f, new Color(200, 60, 50), 0, h, new Color(140, 30, 30)));
                g.fillArc(4, h / 2 - 16, w - 8, h - 8, 180, 180);
                g.setColor(new Color(240, 220, 200)); g.drawLine(w / 2 + 6, 6, w / 2 - 4, h / 2); g.drawLine(w / 2 + 12, 8, w / 2 + 2, h / 2);
            }
            case TEA -> {
                g.setColor(new Color(110, 160, 90)); g.fillRoundRect(10, h / 2 - 8, w - 20, h / 2, 10, 10);
                g.setColor(new Color(60, 90, 50)); g.drawRoundRect(10, h / 2 - 8, w - 20, h / 2, 10, 10);
                g.setColor(new Color(255, 255, 255, 150)); g.drawArc(w / 2 - 8, 6, 8, 14, 90, 180); g.drawArc(w / 2, 4, 8, 14, 270, 180);
            }
            case DATES -> {
                for (int i = 0; i < 3; i++) {
                    g.setColor(new Color(120 + i * 10, 60, 30)); g.fillOval(6 + i * 13, h / 2 - 10 + (i % 2) * 6, 18, 26);
                    g.setColor(new Color(70, 35, 20)); g.drawOval(6 + i * 13, h / 2 - 10 + (i % 2) * 6, 18, 26);
                }
            }
        }
        g.dispose();
    }

    // ---------------------------------------------------------------- ball

    public static void ball(Point start) {
        SwingUtilities.invokeLater(() -> new Ball(start).show());
    }

    private static final class Ball {
        private final JWindow window = new JWindow();
        private final int size = 34;
        private double x, y, vx = 2, vy = -6;
        private boolean held;
        private Point grab;
        private long lastDragNanos;
        private double lastDragX, lastDragY;
        private long restSince;
        private long lastCheer;
        private final Timer timer = new Timer(16, e -> step());

        Ball(Point start) { x = start.x; y = start.y - 80; }

        void show() {
            window.setName("ShinobiMateBall");
            window.setAlwaysOnTop(true);
            window.setBackground(new Color(0, 0, 0, 0));
            JPanel panel = new JPanel() {
                @Override protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setPaint(new GradientPaint(4, 4, new Color(255, 120, 90), size, size, new Color(200, 40, 60)));
                    g.fillOval(1, 1, size - 2, size - 2);
                    g.setColor(new Color(255, 255, 255, 220));
                    g.setStroke(new BasicStroke(2.5f));
                    g.drawArc(4, 8, size - 8, size - 16, 20, 140);
                    g.drawArc(4, 8, size - 8, size - 16, 200, 140);
                    g.dispose();
                }
            };
            panel.setOpaque(false);
            panel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            panel.setToolTipText(com.group_finity.mascot.ui.Theme.t("ارمِ الكرة! (زر أيمن للإزالة)", "Throw the ball! (right-click to remove)"));
            panel.addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    if (SwingUtilities.isRightMouseButton(e)) { close(); return; }
                    held = true; grab = e.getPoint(); vx = vy = 0; lastDragNanos = System.nanoTime(); lastDragX = e.getXOnScreen(); lastDragY = e.getYOnScreen();
                }
                @Override public void mouseReleased(MouseEvent e) { held = false; restSince = 0; }
            });
            panel.addMouseMotionListener(new MouseAdapter() {
                @Override public void mouseDragged(MouseEvent e) {
                    if (!held) return;
                    long t = System.nanoTime();
                    double dt = Math.max(1, (t - lastDragNanos) / 16_000_000.0);
                    vx = Math.max(-40, Math.min(40, (e.getXOnScreen() - lastDragX) / dt));
                    vy = Math.max(-40, Math.min(40, (e.getYOnScreen() - lastDragY) / dt));
                    lastDragNanos = t; lastDragX = e.getXOnScreen(); lastDragY = e.getYOnScreen();
                    x = e.getXOnScreen() - grab.x + size / 2.0; y = e.getYOnScreen() - grab.y + size / 2.0;
                    window.setLocation((int) x - size / 2, (int) y - size / 2);
                }
            });
            window.setContentPane(panel);
            window.setBounds((int) x - size / 2, (int) y - size / 2, size, size);
            window.setVisible(true);
            timer.start();
        }

        private Rectangle area() {
            GraphicsConfiguration gc = window.getGraphicsConfiguration();
            Rectangle r = new Rectangle(gc.getBounds());
            Insets in = Toolkit.getDefaultToolkit().getScreenInsets(gc);
            r.x += in.left; r.y += in.top; r.width -= in.left + in.right; r.height -= in.top + in.bottom;
            return r;
        }

        private void step() {
            if (held) return;
            Rectangle a = area();
            vy += 0.6;
            x += vx; y += vy;
            double r = size / 2.0;
            if (y + r > a.getMaxY()) { y = a.getMaxY() - r; vy = -vy * 0.62; vx *= 0.92; if (Math.abs(vy) < 1.2) vy = 0; }
            if (y - r < a.y) { y = a.y + r; vy = -vy * 0.6; }
            if (x - r < a.x) { x = a.x + r; vx = -vx * 0.7; }
            if (x + r > a.getMaxX()) { x = a.getMaxX() - r; vx = -vx * 0.7; }
            window.setLocation((int) (x - r), (int) (y - r));
            boolean resting = vy == 0 && Math.abs(vx) < 0.3;
            long now = System.currentTimeMillis();
            Mascot m = nearest(new Point((int) x, (int) y), 110);
            if (m != null && now - lastCheer > 6000 && (Math.abs(vx) + Math.abs(vy) > 2 || resting)) { lastCheer = now; CareService.play(m.getImageSet()); }
            if (resting) {
                vx = 0;
                if (restSince == 0) restSince = now;
                else if (now - restSince > 120_000) close();
            } else restSince = 0;
        }

        private void close() { timer.stop(); window.dispose(); }
    }
}
