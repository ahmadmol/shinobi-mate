package com.group_finity.mascot.seasons;

import com.group_finity.mascot.AppPaths;
import com.group_finity.mascot.pack.JsonData;
import com.group_finity.mascot.pack.PackPaths;
import com.group_finity.mascot.render.FrameDecorator;
import com.group_finity.mascot.settings.RuntimeSettings;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

/**
 * Cosmetic accessories (hats, headbands, scarves...) layered at render time.
 *
 * Folder layout (bundled: &lt;app&gt;/cosmetics, user: %LOCALAPPDATA%/ShinobiMate/cosmetics):
 * <pre>
 *   cosmetics/&lt;id&gt;/cosmetic.json  {"name":"Lantern hat","nameAr":"...","slot":"head","image":"item.png",
 *                                 "anchor":[32,58],"offset":[0,6],"scale":1.0,"season":"ramadan","access":"FREE"}
 *   cosmetics/&lt;id&gt;/item.png
 * </pre>
 * Anchor = point in the item image placed on the companion's head; offset/scale are in 128px-frame units.
 * Equipped per character with settings key "Cosmetics.&lt;pack&gt;" (comma-separated ids) or "Cosmetics.all".
 * Items tagged with a season are worn automatically during that season when "SeasonalCosmetics" is on.
 */
public final class CosmeticService {
    public record Cosmetic(String id, String name, String nameAr, String slot, Path image, int anchorX, int anchorY,
                           int offsetX, int offsetY, double scale, String season, String access) {
        public String label() { return com.group_finity.mascot.ui.Theme.t(nameAr.isBlank() ? name : nameAr, name); }
        public boolean usable() { return !"LOCKED".equals(access) && !"PREMIUM".equals(access); }
    }

    private static final Logger log = Logger.getLogger(CosmeticService.class.getName());
    private static final int MAX_LAYERS = 3;
    private static volatile Map<String, Cosmetic> catalog;
    private static final Map<String, BufferedImage> images = new LinkedHashMap<>();
    private static final Map<String, List<FrameDecorator.Accessory>> perPack = new LinkedHashMap<>();
    private static String perPackStamp = "";

    private CosmeticService() { }

    public static Path userFolder() { return AppPaths.userData().resolve("cosmetics"); }

    public static synchronized void reload() {
        catalog = null;
        images.clear();
        perPack.clear();
        FrameDecorator.clear();
    }

    public static Map<String, Cosmetic> catalog() {
        Map<String, Cosmetic> c = catalog;
        if (c != null) return c;
        synchronized (CosmeticService.class) {
            if (catalog != null) return catalog;
            Map<String, Cosmetic> found = new LinkedHashMap<>();
            for (Path root : List.of(AppPaths.application().resolve("cosmetics"), userFolder())) scan(root, found);
            catalog = Map.copyOf(found);
            return catalog;
        }
    }

    private static void scan(Path root, Map<String, Cosmetic> found) {
        if (!Files.isDirectory(root)) return;
        try (Stream<Path> dirs = Files.list(root)) {
            for (Path dir : dirs.filter(Files::isDirectory).limit(200).toList()) {
                Path json = dir.resolve("cosmetic.json");
                if (!Files.isRegularFile(json) || Files.size(json) > 16384) continue;
                try {
                    String id = dir.getFileName().toString();
                    PackPaths.id(id);
                    Map<String, Object> m = JsonData.object(Files.readString(json, StandardCharsets.UTF_8));
                    Path image = PackPaths.inside(dir, JsonData.string(m, "image", "item.png"));
                    if (!Files.isRegularFile(image) || Files.size(image) > 2_000_000) continue;
                    int[] anchor = JsonData.ints(m, "anchor", 0, 0), offset = JsonData.ints(m, "offset", 0, 0);
                    found.put(id, new Cosmetic(id, JsonData.string(m, "name", id), JsonData.string(m, "nameAr", ""),
                            JsonData.string(m, "slot", "head"), image, anchor[0], anchor.length > 1 ? anchor[1] : 0,
                            offset[0], offset.length > 1 ? offset[1] : 0, Math.max(.1, Math.min(4, JsonData.number(m, "scale", 1))),
                            JsonData.string(m, "season", ""), JsonData.string(m, "access", "FREE")));
                } catch (Exception ex) {
                    log.log(Level.WARNING, "Skipping invalid cosmetic " + dir.getFileName(), ex);
                }
            }
        } catch (Exception ex) {
            log.log(Level.WARNING, "Cosmetics folder unreadable: " + root, ex);
        }
    }

    public static List<String> equippedIds(String pack) {
        String own = RuntimeSettings.text("Cosmetics." + pack, "").trim();
        String all = RuntimeSettings.text("Cosmetics.all", "").trim();
        List<String> ids = new ArrayList<>();
        for (String s : (own.isEmpty() ? all : own).split(",")) if (!s.isBlank() && !ids.contains(s.trim())) ids.add(s.trim());
        if (RuntimeSettings.flag("SeasonalCosmetics", true)) {
            String season = SeasonService.current().id();
            for (Cosmetic c : catalog().values()) if (!c.season().isBlank() && c.season().equalsIgnoreCase(season) && !ids.contains(c.id())) ids.add(c.id());
        }
        return ids;
    }

    /** Render-thread call; cached per pack until settings or season change. */
    public static List<FrameDecorator.Accessory> accessories(String pack) {
        if (!RuntimeSettings.flag("CosmeticsEnabled", true)) return List.of();
        String stamp = RuntimeSettings.text("Cosmetics." + pack, "") + "|" + RuntimeSettings.text("Cosmetics.all", "") + "|"
                + SeasonService.current() + "|" + RuntimeSettings.flag("SeasonalCosmetics", true) + "|" + System.identityHashCode(catalog());
        synchronized (CosmeticService.class) {
            if (!stamp.equals(perPackStamp)) { perPack.clear(); perPackStamp = stamp; }
            List<FrameDecorator.Accessory> hit = perPack.get(pack);
            if (hit != null) return hit;
        }
        List<FrameDecorator.Accessory> layers = new ArrayList<>();
        Map<String, Cosmetic> all = catalog();
        java.util.Set<String> slots = new java.util.HashSet<>();
        for (String id : equippedIds(pack)) {
            Cosmetic c = all.get(id);
            if (c == null || !c.usable() || !slots.add(c.slot()) || layers.size() >= MAX_LAYERS) continue;
            BufferedImage image = image(c);
            if (image != null) layers.add(new FrameDecorator.Accessory(c.id(), image, c.anchorX(), c.anchorY(), c.offsetX(), c.offsetY(), c.scale()));
        }
        List<FrameDecorator.Accessory> result = List.copyOf(layers);
        synchronized (CosmeticService.class) { perPack.put(pack, result); }
        return result;
    }

    private static synchronized BufferedImage image(Cosmetic c) {
        return images.computeIfAbsent(c.id(), id -> {
            try {
                BufferedImage raw = ImageIO.read(c.image().toFile());
                if (raw == null || raw.getWidth() > 1024 || raw.getHeight() > 1024) return null;
                BufferedImage argb = new BufferedImage(raw.getWidth(), raw.getHeight(), BufferedImage.TYPE_INT_ARGB);
                argb.createGraphics().drawImage(raw, 0, 0, null);
                return argb;
            } catch (Exception ex) {
                log.log(Level.WARNING, "Cosmetic image unreadable: " + c.id(), ex);
                return null;
            }
        });
    }

    public static void equip(String pack, List<String> ids) throws java.io.IOException {
        com.group_finity.mascot.settings.SettingsService.set("Cosmetics." + pack, String.join(",", ids));
        FrameDecorator.clear();
    }

}
