package com.group_finity.mascot.render;

import com.group_finity.mascot.NativeFactory;
import com.group_finity.mascot.image.MascotImage;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Render-time decoration of an existing frame: optional outline, squash/stretch and breathing
 * transforms, and cosmetic accessory layers. It never alters pack art on disk and never draws
 * a character; it only transforms and layers what the pack (and cosmetic packs) provide.
 *
 * Decorated frames are cached (LRU) because a frame is shown many times.
 */
public final class FrameDecorator {
    /** Outline: 0 none, 1 dark, 2 light. Scales are quantised by callers to keep the cache small. */
    public record Look(int outline, float sx, float sy, List<Accessory> accessories, boolean lookRight) {
        public static final Look PLAIN = new Look(0, 1f, 1f, List.of(), false);
        public boolean plain() { return outline == 0 && sx == 1f && sy == 1f && accessories.isEmpty(); }
    }

    /** A cosmetic layer attached at the auto-detected head point. Offsets are in 128px-base pixels. */
    public record Accessory(String id, BufferedImage image, int anchorX, int anchorY, int offsetX, int offsetY, double scale) { }

    private record Key(MascotImage base, Look look) { }

    private static final int CACHE_LIMIT = 192;
    private static final Map<Key, MascotImage> cache = new LinkedHashMap<>(64, .75f, true);
    private static final Map<BufferedImage, Point> heads = new java.util.WeakHashMap<>();
    private static final Map<BufferedImage, BufferedImage> straightCache = new java.util.WeakHashMap<>();

    private FrameDecorator() { }

    public static synchronized void clear() { cache.clear(); heads.clear(); straightCache.clear(); }

    private static BufferedImage straight(BufferedImage src) {
        synchronized (FrameDecorator.class) { BufferedImage hit = straightCache.get(src); if (hit != null) return hit; }
        int w = src.getWidth(), h = src.getHeight();
        int[] px = src.getRGB(0, 0, w, h, null, 0, w);
        for (int i = 0; i < px.length; i++) {
            int a = px[i] >>> 24;
            if (a == 0 || a == 255) continue;
            int r = Math.min(255, ((px[i] >> 16) & 0xff) * 255 / a), g = Math.min(255, ((px[i] >> 8) & 0xff) * 255 / a), b = Math.min(255, (px[i] & 0xff) * 255 / a);
            px[i] = (a << 24) | (r << 16) | (g << 8) | b;
        }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        out.setRGB(0, 0, w, h, px, 0, w);
        synchronized (FrameDecorator.class) { straightCache.put(src, out); }
        return out;
    }

    public static MascotImage decorate(MascotImage base, Look look) {
        if (base == null || look == null || look.plain()) return base;
        Key key = new Key(base, look);
        synchronized (FrameDecorator.class) {
            MascotImage hit = cache.get(key);
            if (hit != null) return hit;
        }
        BufferedImage src = base.image().pixels();
        if (src == null) return base;
        MascotImage made = build(base, src, look);
        synchronized (FrameDecorator.class) {
            cache.put(key, made);
            if (cache.size() > CACHE_LIMIT) {
                var it = cache.entrySet().iterator();
                it.next();
                it.remove();
            }
        }
        return made;
    }

    private static MascotImage build(MascotImage base, BufferedImage src, Look look) {
        double k = base.size().width > 0 ? src.getWidth() / (double) base.size().width : 1.0; // hi-DPI supersampling factor
        double cx = base.center().x * k, cy = base.center().y * k;
        double sx = look.sx(), sy = look.sy();
        int outline = look.outline() == 0 ? 0 : Math.max(1, (int) Math.round(1.5 * k));

        // Sprite bounds relative to the anchor (feet), after scaling around the anchor.
        double left = -cx * sx, top = -cy * sy, right = left + src.getWidth() * sx, bottom = top + src.getHeight() * sy;
        double minX = left - outline, minY = top - outline, maxX = right + outline, maxY = bottom + outline;

        Point head = look.accessories().isEmpty() ? null : headPoint(src);
        record Placed(BufferedImage img, double x, double y, double w, double h, boolean flip) { }
        java.util.List<Placed> layers = new java.util.ArrayList<>();
        if (head != null) {
            for (Accessory a : look.accessories()) {
                double scale = a.scale() * k;
                double w = a.image().getWidth() * scale, h = a.image().getHeight() * scale;
                double hx = (head.x - cx) * sx, hy = (head.y - cy) * sy; // head relative to anchor
                double ox = (look.lookRight() ? -a.offsetX() : a.offsetX()) * k, oy = a.offsetY() * k;
                double ax = look.lookRight() ? (a.image().getWidth() - a.anchorX()) * scale : a.anchorX() * scale;
                double x = hx + ox - ax, y = hy + oy - a.anchorY() * scale;
                layers.add(new Placed(a.image(), x, y, w, h, look.lookRight()));
                minX = Math.min(minX, x); minY = Math.min(minY, y); maxX = Math.max(maxX, x + w); maxY = Math.max(maxY, y + h);
            }
        }

        int width = (int) Math.ceil(maxX - minX), height = (int) Math.ceil(maxY - minY);
        double ox = -minX, oy = -minY; // anchor position on the canvas
        BufferedImage canvas = new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        // Frames are stored premultiplied for layered windows; compose in straight alpha, premultiply once at the end.
        BufferedImage straight = straight(src);
        int dx = (int) Math.round(ox + left), dy = (int) Math.round(oy + top);
        int dw = (int) Math.round(src.getWidth() * sx), dh = (int) Math.round(src.getHeight() * sy);
        if (outline > 0) {
            BufferedImage silhouette = silhouette(straight, look.outline() == 1 ? new Color(24, 22, 38, 235) : new Color(255, 255, 255, 235));
            for (int ix = -outline; ix <= outline; ix++) for (int iy = -outline; iy <= outline; iy++) {
                if (ix * ix + iy * iy > outline * outline + 1 || (ix == 0 && iy == 0)) continue;
                g.drawImage(silhouette, dx + ix, dy + iy, dw, dh, null);
            }
        }
        g.setComposite(AlphaComposite.SrcOver);
        g.drawImage(straight, dx, dy, dw, dh, null);
        for (Placed p : layers) {
            int px = (int) Math.round(ox + p.x()), py = (int) Math.round(oy + p.y()), pw = (int) Math.round(p.w()), ph = (int) Math.round(p.h());
            if (p.flip()) g.drawImage(p.img(), px + pw, py, -pw, ph, null);
            else g.drawImage(p.img(), px, py, pw, ph, null);
        }
        g.dispose();
        premultiplyClearTransparent(canvas);
        Point center = new Point((int) Math.round(ox / k), (int) Math.round(oy / k));
        Dimension size = new Dimension(Math.max(1, (int) Math.round(width / k)), Math.max(1, (int) Math.round(height / k)));
        return new MascotImage(NativeFactory.getInstance().newNativeImage(canvas), center, size);
    }

    private static BufferedImage silhouette(BufferedImage src, Color color) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.setComposite(AlphaComposite.SrcIn);
        g.setColor(color);
        g.fillRect(0, 0, src.getWidth(), src.getHeight());
        g.dispose();
        return out;
    }

    /**
     * Native layered windows expect premultiplied ARGB, matching ImagePairLoader.premultiply.
     * Fully transparent pixels are zeroed.
     */
    private static void premultiplyClearTransparent(BufferedImage image) {
        int w = image.getWidth(), h = image.getHeight();
        int[] px = image.getRGB(0, 0, w, h, null, 0, w);
        for (int i = 0; i < px.length; i++) {
            int a = px[i] >>> 24;
            if (a == 0) { px[i] = 0; continue; }
            if (a == 255) continue;
            int r = ((px[i] >> 16) & 0xff) * a / 255, gg = ((px[i] >> 8) & 0xff) * a / 255, b = (px[i] & 0xff) * a / 255;
            px[i] = (a << 24) | (r << 16) | (gg << 8) | b;
        }
        image.setRGB(0, 0, w, h, px, 0, w);
    }

    /** Top-centre of the opaque silhouette (first rows with alpha), in source pixels. */
    static Point headPoint(BufferedImage src) {
        synchronized (FrameDecorator.class) {
            Point cached = heads.get(src);
            if (cached != null) return cached;
        }
        int w = src.getWidth(), h = src.getHeight();
        int top = -1;
        for (int y = 0; y < h && top < 0; y++) for (int x = 0; x < w; x++) if ((src.getRGB(x, y) >>> 24) > 96) { top = y; break; }
        if (top < 0) top = 0;
        long sum = 0;
        int count = 0;
        int band = Math.max(2, h / 16);
        for (int y = top; y < Math.min(h, top + band); y++) for (int x = 0; x < w; x++) if ((src.getRGB(x, y) >>> 24) > 96) { sum += x; count++; }
        Point p = new Point(count == 0 ? w / 2 : (int) (sum / count), top);
        synchronized (FrameDecorator.class) { heads.put(src, p); }
        return p;
    }
}
