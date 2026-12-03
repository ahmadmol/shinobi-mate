package com.group_finity.mascot.ui;

import com.group_finity.mascot.rituals.Cities;
import com.group_finity.mascot.rituals.PrayerService;
import com.group_finity.mascot.rituals.PrayerTimes;
import com.group_finity.mascot.rituals.ReminderService;
import com.group_finity.mascot.seasons.SeasonService;
import com.group_finity.mascot.settings.RuntimeSettings;
import com.group_finity.mascot.settings.SettingsService;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.format.DateTimeFormatter;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/** Prayer times (offline), Hijri date, Ramadan countdown and one-off custom reminders. */
public final class RitualsDialog extends JDialog {
    private final JPanel timesPanel = new JPanel(new GridLayout(0, 2, 10, 6));
    private final JLabel header = Theme.title("");
    private final JLabel nextLabel = new JLabel();
    private final JLabel status = new JLabel(" ");
    private final Timer timer = new Timer(30_000, e -> refreshTimes());

    public RitualsDialog(Window owner) {
        super(owner, Theme.t("التذكيرات ومواقيت الصلاة", "Reminders & prayer times"), ModalityType.MODELESS);
        setName("ShinobiMateRituals");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab(Theme.t("مواقيت الصلاة", "Prayer times"), new JScrollPane(prayerTab()));
        tabs.addTab(Theme.t("تذكير مخصص", "Custom reminder"), customTab());
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(16, 16, 12, 16));
        root.add(tabs, BorderLayout.CENTER);
        root.add(status, BorderLayout.SOUTH);
        setContentPane(root);
        Theme.orient(this);
        Theme.fit(this, 760, 720);
        refreshTimes();
        timer.start();
    }

    @Override public void dispose() { timer.stop(); super.dispose(); }

    private JPanel prayerTab() {
        JPanel p = Theme.card();
        p.add(header);
        p.add(nextLabel);
        p.add(Box.createVerticalStrut(10));
        timesPanel.setOpaque(false);
        timesPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(timesPanel);
        p.add(Box.createVerticalStrut(14));

        JCheckBox enabled = new JCheckBox(Theme.t("تذكيري بمواقيت الصلاة", "Remind me at prayer times"), PrayerService.enabled());
        enabled.addActionListener(e -> save("PrayerTimesEnabled", Boolean.toString(enabled.isSelected())));
        p.add(enabled);

        JComboBox<Object> city = new JComboBox<>();
        for (Cities.City c : Cities.ALL) city.addItem(c);
        city.addItem(Theme.t("موقع مخصص…", "Custom location…"));
        String current = RuntimeSettings.text("PrayerCity", "makkah");
        Cities.City selected = Cities.byId(current);
        if (selected != null) city.setSelectedItem(selected); else city.setSelectedIndex(city.getItemCount() - 1);
        JTextField lat = new JTextField(Double.toString(RuntimeSettings.number("PrayerLat", 21.4225, -66, 66)), 8);
        JTextField lng = new JTextField(Double.toString(RuntimeSettings.number("PrayerLng", 39.8262, -180, 180)), 8);
        JTextField zone = new JTextField(RuntimeSettings.text("PrayerZone", java.time.ZoneId.systemDefault().getId()), 14);
        JPanel custom = new JPanel(new FlowLayout(FlowLayout.LEADING));
        custom.setOpaque(false);
        custom.add(new JLabel(Theme.t("خط العرض", "Latitude")));
        custom.add(lat);
        custom.add(new JLabel(Theme.t("خط الطول", "Longitude")));
        custom.add(lng);
        custom.add(new JLabel(Theme.t("المنطقة الزمنية", "Time zone")));
        custom.add(zone);
        JButton applyCustom = new JButton(Theme.t("حفظ الموقع", "Save location"));
        applyCustom.addActionListener(e -> {
            try {
                double la = Double.parseDouble(lat.getText().trim()), lo = Double.parseDouble(lng.getText().trim());
                java.time.ZoneId.of(zone.getText().trim());
                if (Math.abs(la) > 66 || Math.abs(lo) > 180) throw new IllegalArgumentException();
                save("PrayerLat", Double.toString(la));
                save("PrayerLng", Double.toString(lo));
                save("PrayerZone", zone.getText().trim());
                save("PrayerCity", "custom");
            } catch (Exception ex) {
                status.setText(Theme.t("إحداثيات أو منطقة زمنية غير صالحة", "Invalid coordinates or time zone"));
            }
        });
        custom.add(applyCustom);
        custom.setVisible(selected == null);
        city.addActionListener(e -> {
            Object item = city.getSelectedItem();
            if (item instanceof Cities.City c) {
                custom.setVisible(false);
                save("PrayerCity", c.id());
                save("PrayerMethod", c.method().name());
            } else {
                custom.setVisible(true);
            }
            pack();
            Theme.fit(this, 760, 720);
        });
        row(p, Theme.t("المدينة", "City"), city);
        p.add(custom);

        JComboBox<String> method = new JComboBox<>();
        for (PrayerTimes.Method m : PrayerTimes.Method.values()) method.addItem(m.label());
        method.setSelectedIndex(PrayerService.method().ordinal());
        method.addActionListener(e -> save("PrayerMethod", PrayerTimes.Method.values()[method.getSelectedIndex()].name()));
        row(p, Theme.t("طريقة الحساب", "Calculation method"), method);

        JComboBox<String> asr = new JComboBox<>(new String[]{Theme.t("الجمهور (شافعي، مالكي، حنبلي)", "Standard (Shafi, Maliki, Hanbali)"), Theme.t("حنفي", "Hanafi")});
        asr.setSelectedIndex("HANAFI".equals(RuntimeSettings.text("PrayerAsr", "STANDARD")) ? 1 : 0);
        asr.addActionListener(e -> save("PrayerAsr", asr.getSelectedIndex() == 1 ? "HANAFI" : "STANDARD"));
        row(p, Theme.t("حساب العصر", "Asr calculation"), asr);

        JComboBox<String> high = new JComboBox<>(new String[]{Theme.t("حسب الزاوية", "Angle based"), Theme.t("منتصف الليل", "Middle of night"), Theme.t("سُبع الليل", "One seventh"), Theme.t("بدون", "None")});
        try { high.setSelectedIndex(PrayerTimes.HighLatitude.valueOf(RuntimeSettings.text("PrayerHighLatitude", "ANGLE_BASED")).ordinal()); } catch (IllegalArgumentException ignored) { }
        high.addActionListener(e -> save("PrayerHighLatitude", PrayerTimes.HighLatitude.values()[high.getSelectedIndex()].name()));
        row(p, Theme.t("خطوط العرض العليا", "High latitudes"), high);

        JPanel offsets = new JPanel(new FlowLayout(FlowLayout.LEADING));
        offsets.setOpaque(false);
        for (PrayerTimes.Prayer prayer : PrayerTimes.Prayer.values()) {
            JSpinner s = new JSpinner(new SpinnerNumberModel((int) RuntimeSettings.number("PrayerOffset." + prayer.name(), 0, -30, 30), -30, 30, 1));
            s.setPreferredSize(new Dimension(70, 30));
            s.addChangeListener(e -> save("PrayerOffset." + prayer.name(), s.getValue().toString()));
            offsets.add(new JLabel(prayer.label()));
            offsets.add(s);
        }
        p.add(new JLabel(Theme.t("تعديل بالدقائق لكل صلاة (لمطابقة مسجدك):", "Minute adjustments per prayer (to match your mosque):")));
        p.add(offsets);

        JSpinner pre = new JSpinner(new SpinnerNumberModel((int) RuntimeSettings.number("PrayerPreAlertMinutes", 10, 0, 60), 0, 60, 1));
        pre.addChangeListener(e -> save("PrayerPreAlertMinutes", pre.getValue().toString()));
        row(p, Theme.t("تنبيه قبل الصلاة (دقائق، 0 لإيقافه)", "Heads-up before prayer (minutes, 0 = off)"), pre);

        JCheckBox ramadan = new JCheckBox(Theme.t("رسائل رمضان (السحور والإفطار)", "Ramadan messages (suhoor & iftar)"), RuntimeSettings.flag("RamadanMessages", true));
        ramadan.addActionListener(e -> save("RamadanMessages", Boolean.toString(ramadan.isSelected())));
        p.add(ramadan);
        JSpinner hijri = new JSpinner(new SpinnerNumberModel((int) RuntimeSettings.number("HijriAdjustDays", 0, -2, 2), -2, 2, 1));
        hijri.addChangeListener(e -> save("HijriAdjustDays", hijri.getValue().toString()));
        row(p, Theme.t("تعديل التاريخ الهجري (أيام)", "Hijri date adjustment (days)"), hijri);

        JCheckBox sound = new JCheckBox(Theme.t("تشغيل صوت عند دخول الوقت", "Play a sound at prayer time"), RuntimeSettings.flag("PrayerSound", false));
        sound.addActionListener(e -> save("PrayerSound", Boolean.toString(sound.isSelected())));
        p.add(sound);
        JLabel file = new JLabel(RuntimeSettings.text("AdhanSoundFile", "").isBlank() ? Theme.t("لم يُختر ملف (WAV)", "No file chosen (WAV)") : RuntimeSettings.text("AdhanSoundFile", ""));
        JButton choose = new JButton(Theme.t("اختيار ملف صوت WAV…", "Choose WAV file…"));
        choose.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("WAV", "wav"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                save("AdhanSoundFile", chooser.getSelectedFile().getAbsolutePath());
                file.setText(chooser.getSelectedFile().getName());
            }
        });
        JPanel soundRow = new JPanel(new FlowLayout(FlowLayout.LEADING));
        soundRow.setOpaque(false);
        soundRow.add(choose);
        soundRow.add(file);
        p.add(soundRow);
        p.add(Theme.description(Theme.t("المواقيت محسوبة فلكيًا على جهازك دون إنترنت. قد تختلف دقيقة أو دقيقتين عن تقويم مسجدك؛ استخدم التعديل بالدقائق.",
                "Times are calculated astronomically on your PC, offline. They may differ by a minute or two from your local mosque; use the minute adjustments.")));
        return p;
    }

    private JPanel customTab() {
        JPanel p = Theme.card();
        p.add(Theme.title(Theme.t("ذكّرني لاحقًا", "Remind me later")));
        JTextField text = new JTextField(30);
        JSpinner minutes = new JSpinner(new SpinnerNumberModel(30, 1, 1440, 5));
        row(p, Theme.t("الرسالة", "Message"), text);
        row(p, Theme.t("بعد (دقائق)", "In (minutes)"), minutes);
        JLabel list = new JLabel();
        Runnable refresh = () -> {
            StringBuilder s = new StringBuilder("<html>");
            for (var c : ReminderService.pendingCustom()) s.append("• ").append(escape(c.text())).append(" — ").append(ReminderService.minutesUntil(c)).append(Theme.t(" د", " min")).append("<br>");
            list.setText(s.append("</html>").toString());
        };
        JButton add = Theme.primary(Theme.t("إضافة تذكير", "Add reminder"));
        add.addActionListener(e -> {
            if (text.getText().isBlank()) return;
            ReminderService.remindIn((Integer) minutes.getValue(), text.getText());
            text.setText("");
            refresh.run();
            status.setText(Theme.t("تمت إضافة التذكير", "Reminder added"));
        });
        JButton clear = Theme.button(Theme.t("مسح الكل", "Clear all"));
        clear.addActionListener(e -> { ReminderService.clearCustom(); refresh.run(); });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEADING));
        buttons.setOpaque(false);
        buttons.add(add);
        buttons.add(clear);
        p.add(buttons);
        p.add(list);
        refresh.run();
        return p;
    }

    private void refreshTimes() {
        timesPanel.removeAll();
        var place = PrayerService.place();
        String hijri = SeasonService.hijriToday();
        header.setText(place.label() + (hijri.isBlank() ? "" : "  •  " + hijri));
        DateTimeFormatter format = DateTimeFormatter.ofPattern("HH:mm");
        for (var e : PrayerService.today().entrySet()) {
            timesPanel.add(new JLabel(e.getKey().label()));
            timesPanel.add(new JLabel(e.getValue() == null ? "—" : e.getValue().format(format)));
        }
        var next = PrayerService.next();
        if (next != null) {
            long minutes = java.time.Duration.between(java.time.ZonedDateTime.now(place.zone()), next.getValue()).toMinutes() + 1;
            String rest = minutes >= 60 ? (minutes / 60) + Theme.t(" س ", " h ") + (minutes % 60) + Theme.t(" د", " min") : minutes + Theme.t(" دقيقة", " min");
            nextLabel.setText(Theme.t("الصلاة القادمة: ", "Next prayer: ") + next.getKey().label() + Theme.t(" بعد ", " in ") + rest
                    + (SeasonService.ramadan() ? Theme.t("   🌙 رمضان كريم", "   🌙 Ramadan Kareem") : ""));
        } else nextLabel.setText(" ");
        timesPanel.revalidate();
        timesPanel.repaint();
    }

    private void save(String key, String value) {
        try { SettingsService.set(key, value); status.setText(Theme.t("تم الحفظ", "Saved")); refreshTimes(); }
        catch (Exception ex) { status.setText(Theme.t("تعذر الحفظ: ", "Could not save: ") + ex.getMessage()); }
    }

    private static void row(JPanel p, String label, Component input) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.add(new JLabel(label), BorderLayout.CENTER);
        row.add(input, BorderLayout.LINE_END);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        p.add(row);
    }

    private static String escape(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }
}
