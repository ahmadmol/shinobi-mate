package com.group_finity.mascot.ui;

import com.group_finity.mascot.character.CharacterDescriptor;
import com.group_finity.mascot.character.CharacterService;
import com.group_finity.mascot.seasons.CosmeticService;
import com.group_finity.mascot.seasons.SeasonService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;

/** Equip cosmetic accessories per character (or for everyone). Items come from cosmetic packs. */
public final class CosmeticsDialog extends JDialog {
    private final JComboBox<String> target = new JComboBox<>();
    private final List<String> targetIds = new ArrayList<>();
    private final JPanel items = Theme.card();
    private final javax.swing.JLabel status = new javax.swing.JLabel(" ");

    public CosmeticsDialog(Window owner) {
        super(owner, Theme.t("الأزياء والإكسسوارات", "Cosmetics & accessories"), ModalityType.MODELESS);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        targetIds.add("all");
        target.addItem(Theme.t("جميع الشخصيات", "All characters"));
        for (CharacterDescriptor d : new CharacterService().installed()) { targetIds.add(d.id()); target.addItem(d.displayName()); }
        target.addActionListener(e -> refresh());
        JPanel top = new JPanel(new BorderLayout(10, 6));
        top.add(target, BorderLayout.CENTER);
        String season = SeasonService.current() == SeasonService.Season.NONE ? Theme.t("لا يوجد موسم الآن", "No season right now") : Theme.t("الموسم الحالي: ", "Current season: ") + SeasonService.current().label();
        top.add(Theme.muted(season), BorderLayout.SOUTH);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 6));
        JButton folder = Theme.button(Theme.t("فتح مجلد الأزياء", "Open cosmetics folder"));
        folder.addActionListener(e -> {
            try {
                java.nio.file.Files.createDirectories(CosmeticService.userFolder());
                java.awt.Desktop.getDesktop().open(CosmeticService.userFolder().toFile());
            } catch (Exception ex) { status.setText(ex.getMessage()); }
        });
        JButton reload = Theme.button(Theme.t("إعادة تحميل", "Reload"));
        reload.addActionListener(e -> { CosmeticService.reload(); refresh(); });
        bottom.add(folder);
        bottom.add(reload);
        bottom.add(status);
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(16, 16, 12, 16));
        root.add(top, BorderLayout.NORTH);
        root.add(new JScrollPane(items), BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);
        setContentPane(root);
        Theme.orient(this);
        Theme.fit(this, 640, 560);
        refresh();
    }

    private void refresh() {
        items.removeAll();
        String pack = targetIds.get(Math.max(0, target.getSelectedIndex()));
        String key = pack.equals("all") ? "Cosmetics.all" : "Cosmetics." + pack;
        List<String> equipped = new ArrayList<>(List.of(com.group_finity.mascot.settings.RuntimeSettings.text(key, "").split(",")));
        equipped.removeIf(String::isBlank);
        var catalog = CosmeticService.catalog();
        if (catalog.isEmpty()) {
            items.add(Theme.description(Theme.t("لا توجد أزياء مثبّتة بعد. ضع مجلدات الأزياء (cosmetic.json + صورة PNG) في مجلد الأزياء ثم اضغط إعادة تحميل.",
                    "No cosmetics installed yet. Put cosmetic folders (cosmetic.json + PNG) in the cosmetics folder, then press Reload.")));
        }
        for (var c : catalog.values()) {
            JCheckBox box = new JCheckBox(c.label() + "  [" + c.slot() + "]" + (c.season().isBlank() ? "" : "  🗓 " + c.season()) + (c.usable() ? "" : Theme.t("  🔒 مقفل", "  🔒 locked")));
            box.setEnabled(c.usable());
            box.setSelected(equipped.contains(c.id()));
            box.addActionListener(e -> {
                if (box.isSelected()) equipped.add(c.id()); else equipped.remove(c.id());
                try { com.group_finity.mascot.settings.SettingsService.set(key, String.join(",", equipped)); status.setText(Theme.t("تم الحفظ", "Saved")); }
                catch (Exception ex) { status.setText(ex.getMessage()); }
            });
            items.add(box);
        }
        items.revalidate();
        items.repaint();
    }
}
