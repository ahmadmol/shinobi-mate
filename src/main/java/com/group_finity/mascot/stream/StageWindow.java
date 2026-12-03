package com.group_finity.mascot.stream;

import com.group_finity.mascot.Main;
import com.group_finity.mascot.Mascot;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * An ordinary window that mirrors every companion on a chroma-key (or dark) background, so OBS
 * "Window Capture" can add the companions to a stream without capturing the whole desktop.
 * The view maps the whole virtual desktop into the stage, preserving aspect ratio.
 */
public final class StageWindow extends JFrame {
    private record Sprite(BufferedImage image, Rectangle bounds) { }
    private static StageWindow instance;
    private final Timer timer;
    private volatile List<Sprite> sprites = List.of();

    public static void open() {
        if (instance == null || !instance.isDisplayable()) instance = new StageWindow();
        instance.setVisible(true);
        instance.toFront();
    }

    private StageWindow() {
        super("ShinobiMate Stage (OBS)");
        setName("ShinobiMateStage");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        Color background = Color.decode(com.group_finity.mascot.settings.RuntimeSettings.text("StageColor", "#00FF00"));
        JPanel panel = new JPanel() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setColor(background);
                g.fillRect(0, 0, getWidth(), getHeight());
                Rectangle desktop = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
                for (var d : GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices()) desktop = desktop.union(d.getDefaultConfiguration().getBounds());
                double scale = Math.min(getWidth() / (double) desktop.width, getHeight() / (double) desktop.height);
                double ox = (getWidth() - desktop.width * scale) / 2, oy = (getHeight() - desktop.height * scale) / 2;
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                for (Sprite s : sprites) {
                    int x = (int) (ox + (s.bounds().x - desktop.x) * scale), y = (int) (oy + (s.bounds().y - desktop.y) * scale);
                    g.drawImage(s.image(), x, y, (int) Math.max(1, s.bounds().width * scale), (int) Math.max(1, s.bounds().height * scale), null);
                }
                g.dispose();
            }
        };
        setContentPane(panel);
        setSize(960, 540);
        setLocationByPlatform(true);
        timer = new Timer(40, e -> { capture(); panel.repaint(); });
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowOpened(java.awt.event.WindowEvent e) { timer.start(); }
            @Override public void windowClosed(java.awt.event.WindowEvent e) { timer.stop(); }
        });
        com.group_finity.mascot.ui.AppIcon.apply(this);
    }

    private void capture() {
        var manager = Main.getInstance().getManager();
        List<Sprite> next = new ArrayList<>();
        synchronized (manager.getMascots()) {
            for (Mascot m : manager.getMascots()) {
                if (m.getImage() == null) continue;
                BufferedImage pixels = m.getImage().image().pixels();
                if (pixels != null) next.add(new Sprite(straight(pixels), m.getBounds()));
            }
        }
        sprites = next;
    }

    /** Frames are stored premultiplied for layered windows; convert for normal Java2D drawing (cached). */
    private static final java.util.Map<BufferedImage, BufferedImage> converted = new java.util.WeakHashMap<>();
    private static BufferedImage straight(BufferedImage src) {
        BufferedImage hit = converted.get(src);
        if (hit != null) return hit;
        int w = src.getWidth(), h = src.getHeight();
        int[] px = src.getRGB(0, 0, w, h, null, 0, w);
        for (int i = 0; i < px.length; i++) {
            int a = px[i] >>> 24;
            if (a == 0 || a == 255) continue;
            int r = Math.min(255, ((px[i] >> 16) & 0xff) * 255 / a), gg = Math.min(255, ((px[i] >> 8) & 0xff) * 255 / a), b = Math.min(255, (px[i] & 0xff) * 255 / a);
            px[i] = (a << 24) | (r << 16) | (gg << 8) | b;
        }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        out.setRGB(0, 0, w, h, px, 0, w);
        converted.put(src, out);
        return out;
    }
}
