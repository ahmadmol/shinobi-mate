package com.group_finity.mascot.studio;

import com.group_finity.mascot.ui.Theme;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;

/** Slicing, slot resolution, validation and .characterpack export for the Creator Studio. */
public final class StudioExporter {
    public static final int CANVAS = 128;
    private static final int MAX_SPRITE_H = 120, MAX_SPRITE_W = 124;

    private StudioExporter() { }

    public static String sanitizeId(String text) {
        String id = text == null ? "" : java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFKD)
                .replaceAll("[^A-Za-z0-9_-]+", "").replaceAll("^[^A-Za-z0-9]+", "");
        if (id.length() > 48) id = id.substring(0, 48);
        return id;
    }

    /**
     * Cuts the sheet into rows x cols cells, drops empty cells, and normalises sprites to one shared
     * scale. When trimming, every sprite is cropped to its opaque bounds (placement happens per slot).
     */
    public static List<BufferedImage> slice(BufferedImage sheet, int rows, int cols, boolean trim, int bottomPadding) {
        int cw = sheet.getWidth() / cols, ch = sheet.getHeight() / rows;
        List<BufferedImage> raw = new ArrayList<>();
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
            BufferedImage cell = copy(sheet.getSubimage(c * cw, r * ch, cw, ch));
            Rectangle bounds = opaqueBounds(cell);
            if (bounds == null) continue;
            if (trim) {
                int bottom = Math.min(cell.getHeight(), bounds.y + bounds.height + bottomPadding);
                raw.add(copy(cell.getSubimage(bounds.x, bounds.y, bounds.width, bottom - bounds.y)));
            } else raw.add(cell);
        }
        if (raw.isEmpty()) return raw;
        int maxW = raw.stream().mapToInt(BufferedImage::getWidth).max().orElse(1);
        int maxH = raw.stream().mapToInt(BufferedImage::getHeight).max().orElse(1);
        double scale = trim ? Math.min(MAX_SPRITE_H / (double) maxH, MAX_SPRITE_W / (double) maxW) : Math.min(CANVAS / (double) maxW, CANVAS / (double) maxH);
        List<BufferedImage> out = new ArrayList<>();
        for (BufferedImage img : raw) out.add(scaled(img, scale));
        return out;
    }

    /** The slot's frame placed on a 128x128 canvas, following the fallback chain for unassigned slots. */
    public static BufferedImage resolve(String file, Map<String, Integer> assigned, List<BufferedImage> frames) {
        Set<String> seen = new HashSet<>();
        String current = file;
        while (current != null && seen.add(current)) {
            Integer index = assigned.get(current);
            if (index != null && index >= 0 && index < frames.size()) return place(frames.get(index), StudioRig.slot(file).placement());
            StudioRig.Slot slot = StudioRig.slot(current);
            current = slot == null ? null : slot.fallback();
        }
        return null;
    }

    private static BufferedImage place(BufferedImage sprite, StudioRig.Placement placement) {
        BufferedImage canvas = new BufferedImage(CANVAS, CANVAS, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        int w = Math.min(CANVAS, sprite.getWidth()), h = Math.min(CANVAS, sprite.getHeight());
        int x = switch (placement) { case WALL -> 4; default -> (CANVAS - w) / 2; };
        int y = placement == StudioRig.Placement.TOP ? 0 : CANVAS - h;
        g.drawImage(sprite, x, y, w, h, null);
        g.dispose();
        return canvas;
    }

    public static List<String> validate(Map<String, Integer> assigned, List<BufferedImage> frames, String id, String name, boolean rights) {
        List<String> problems = new ArrayList<>();
        if (frames.isEmpty()) problems.add("✖ " + Theme.t("استورد Sprite Sheet أولًا", "Import a sprite sheet first"));
        if (sanitizeId(id).length() < 2) problems.add("✖ " + Theme.t("المعرّف مطلوب (حروف إنجليزية وأرقام)", "An id is required (English letters and digits)"));
        if (name == null || name.isBlank()) problems.add("✖ " + Theme.t("الاسم مطلوب", "A name is required"));
        if (!rights) problems.add("✖ " + Theme.t("أكّد أنك تملك حقوق الرسومات", "Confirm you own the rights to the art"));
        for (StudioRig.Slot slot : StudioRig.SLOTS) {
            if (slot.required() && !assigned.containsKey(slot.file())) problems.add("✖ " + Theme.t("خانة مطلوبة غير معيّنة: ", "Required slot not assigned: ") + slot.label());
        }
        long fallbacks = StudioRig.SLOTS.stream().filter(s -> !assigned.containsKey(s.file())).count();
        if (fallbacks > 0) problems.add("ℹ " + fallbacks + Theme.t(" خانة ستستخدم إطارًا بديلًا تلقائيًا", " slots will reuse a fallback frame automatically"));
        return problems;
    }

    public static void export(Path archive, String id, String name, String author, String description,
                              Map<String, Integer> assigned, List<BufferedImage> frames) throws Exception {
        if (id.length() < 2) throw new IllegalArgumentException("Invalid id");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(archive))) {
            for (StudioRig.Slot slot : StudioRig.SLOTS) {
                BufferedImage frame = resolve(slot.file(), assigned, frames);
                if (frame == null) throw new IllegalStateException("Missing frame for " + slot.file());
                put(zip, id + "/" + slot.file(), png(frame));
            }
            put(zip, id + "/Preview.png", png(resolve("Stand.png", assigned, frames)));
            put(zip, id + "/conf/actions.xml", resource("/studio/ninja-rig/actions.xml"));
            put(zip, id + "/conf/behaviors.xml", resource("/studio/ninja-rig/behaviors.xml"));
            put(zip, id + "/manifest.json", manifest(id, name, author, description).getBytes(StandardCharsets.UTF_8));
            put(zip, id + "/persona.json", ("{\n  \"name\": " + json(name) + ",\n  \"style\": \"a friendly, playful little desktop companion\",\n  \"language\": \"auto\"\n}\n").getBytes(StandardCharsets.UTF_8));
        }
    }

    private static String manifest(String id, String name, String author, String description) {
        return "{\n"
                + "  \"id\": " + json(id) + ",\n"
                + "  \"displayName\": " + json(name) + ",\n"
                + "  \"version\": \"1.0.0\",\n"
                + "  \"author\": " + json(author.isBlank() ? "Unknown" : author) + ",\n"
                + "  \"description\": " + json(description.isBlank() ? "Made with ShinobiMate Creator Studio" : description) + ",\n"
                + "  \"preview\": \"Preview.png\",\n"
                + "  \"supportedLanguages\": [\"ar\", \"en\"],\n"
                + "  \"supportsCombat\": false,\n"
                + "  \"supportsCloud\": false,\n"
                + "  \"supportsMood\": true,\n"
                + "  \"minimumShinobiMateVersion\": \"0.9.0\",\n"
                + "  \"moodPoses\": {\"ANNOYED\": \"DragWince.png\", \"NORMAL\": \"Stand.png\", \"SLEEPY\": \"SitLegsDown.png\", \"BORED\": \"Sit.png\", \"HAPPY\": \"Smile.png\", \"EXCITED\": \"HandSign.png\"},\n"
                + "  \"idleActivities\": {\"sleep\": \"SitLegsDown.png\", \"look\": \"SitHeadTurn3.png\", \"train\": \"HandSign.png\", \"stretch\": \"SitLegsUp.png\", \"sit\": \"Sit.png\", \"relax\": \"Sit.png\"},\n"
                + "  \"socialPoses\": [\"Smile.png\", \"HandSign.png\"],\n"
                + "  \"interactionPoses\": {\"DOUBLE_CLICK\": \"HandSign.png\", \"CLICK\": \"Smile.png\", \"DRAG\": \"DragWince.png\", \"HOVER\": \"MouseSurprise.png\", \"LOOK_UP\": \"SitLookUp.png\"}\n"
                + "}\n";
    }

    private static String json(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                default -> { if (c < 0x20) b.append(String.format(Locale.ROOT, "\\u%04x", (int) c)); else b.append(c); }
            }
        }
        return b.append('"').toString();
    }

    private static byte[] resource(String path) throws Exception {
        try (InputStream in = StudioExporter.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Missing studio template " + path);
            return in.readAllBytes();
        }
    }

    private static void put(ZipOutputStream zip, String name, byte[] data) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(data);
        zip.closeEntry();
    }

    private static byte[] png(BufferedImage image) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", (OutputStream) out);
        return out.toByteArray();
    }

    private static BufferedImage copy(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        out.createGraphics().drawImage(src, 0, 0, null);
        return out;
    }

    private static BufferedImage scaled(BufferedImage src, double scale) {
        int w = Math.max(1, (int) Math.round(src.getWidth() * scale)), h = Math.max(1, (int) Math.round(src.getHeight() * scale));
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        boolean pixelArt = scale >= 2;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, pixelArt ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    static Rectangle opaqueBounds(BufferedImage img) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = -1, maxY = -1;
        for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
            if ((img.getRGB(x, y) >>> 24) > 16) { minX = Math.min(minX, x); minY = Math.min(minY, y); maxX = Math.max(maxX, x); maxY = Math.max(maxY, y); }
        }
        return maxX < 0 ? null : new Rectangle(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }
}
