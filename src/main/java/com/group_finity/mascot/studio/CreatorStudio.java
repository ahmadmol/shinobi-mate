package com.group_finity.mascot.studio;

import com.group_finity.mascot.ui.Theme;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Character Creator Studio: turn a sprite sheet into a working character pack without editing XML.
 * 1. Import a sprite sheet and set its grid. 2. Pick a frame, then click a slot to assign it.
 * 3. Preview animations. 4. Fill in name/author and confirm the rights. 5. Export .characterpack or install.
 */
public final class CreatorStudio extends JDialog {
    private final List<BufferedImage> frames = new ArrayList<>();
    private final Map<String, Integer> assigned = new LinkedHashMap<>();
    private BufferedImage sheet;
    private final JSpinner rows = new JSpinner(new SpinnerNumberModel(4, 1, 64, 1));
    private final JSpinner cols = new JSpinner(new SpinnerNumberModel(8, 1, 64, 1));
    private final JCheckBox trim = new JCheckBox(Theme.t("قصّ الهوامش ووضع القدمين أسفل المنتصف", "Trim and place feet at bottom-centre"), true);
    private final JSpinner padding = new JSpinner(new SpinnerNumberModel(0, 0, 40, 1));
    private final JPanel frameGrid = new JPanel(new GridLayout(0, 6, 4, 4));
    private final DefaultListModel<String> slotModel = new DefaultListModel<>();
    private final JList<String> slotList = new JList<>(slotModel);
    private final JLabel preview = new JLabel();
    private final JComboBox<String> animation = new JComboBox<>();
    private final JTextField name = new JTextField(18), id = new JTextField(14), author = new JTextField(14), description = new JTextField(24);
    private final JCheckBox rights = new JCheckBox(Theme.t("أملك هذه الرسومات أو لدي إذن بتوزيعها", "I own this art or have permission to distribute it"));
    private final JLabel status = new JLabel(" ");
    private int selectedFrame = -1;
    private int previewTick;

    public CreatorStudio(Window owner) {
        super(owner, Theme.t("استوديو صنع الشخصيات", "Character Creator Studio"), ModalityType.MODELESS);
        setName("ShinobiMateCreatorStudio");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        root.add(toolbar(), BorderLayout.NORTH);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(frameGrid), slotsPanel());
        split.setResizeWeight(0.6);
        root.add(split, BorderLayout.CENTER);
        root.add(exportPanel(), BorderLayout.SOUTH);
        setContentPane(root);
        refreshSlots();
        for (String a : StudioRig.ANIMATIONS.keySet()) animation.addItem(a);
        new Timer(160, e -> animatePreview()).start();
        Theme.orient(this);
        Theme.fit(this, 1180, 820);
    }

    private JPanel toolbar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 4));
        JButton open = Theme.primary(Theme.t("استيراد Sprite Sheet…", "Import sprite sheet…"));
        open.addActionListener(e -> importSheet());
        JButton slice = Theme.button(Theme.t("تقطيع", "Slice"));
        slice.addActionListener(e -> slice());
        JButton auto = Theme.button(Theme.t("تعيين تلقائي بالترتيب", "Auto-assign in order"));
        auto.addActionListener(e -> autoAssign());
        bar.add(open);
        bar.add(new JLabel(Theme.t("صفوف", "Rows")));
        bar.add(rows);
        bar.add(new JLabel(Theme.t("أعمدة", "Columns")));
        bar.add(cols);
        bar.add(trim);
        bar.add(new JLabel(Theme.t("هامش سفلي", "Bottom padding")));
        bar.add(padding);
        bar.add(slice);
        bar.add(auto);
        return bar;
    }

    private JPanel slotsPanel() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        slotList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        slotList.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || slotList.getSelectedIndex() < 0) return;
            String slot = StudioRig.SLOTS.get(slotList.getSelectedIndex()).file();
            if (selectedFrame >= 0) { assigned.put(slot, selectedFrame); selectedFrame = -1; refreshSlots(); refreshFrames(); }
        });
        p.add(new JLabel(Theme.t("1) اختر إطارًا  2) اضغط على الخانة", "1) Pick a frame  2) Click a slot")), BorderLayout.NORTH);
        p.add(new JScrollPane(slotList), BorderLayout.CENTER);
        JPanel previewPanel = new JPanel(new BorderLayout(4, 4));
        preview.setPreferredSize(new Dimension(160, 160));
        preview.setHorizontalAlignment(JLabel.CENTER);
        preview.setBorder(BorderFactory.createLineBorder(new Color(120, 120, 140)));
        previewPanel.add(animation, BorderLayout.NORTH);
        previewPanel.add(preview, BorderLayout.CENTER);
        JButton clear = Theme.button(Theme.t("إلغاء تعيين الخانة", "Unassign slot"));
        clear.addActionListener(e -> {
            if (slotList.getSelectedIndex() >= 0) { assigned.remove(StudioRig.SLOTS.get(slotList.getSelectedIndex()).file()); refreshSlots(); refreshFrames(); }
        });
        previewPanel.add(clear, BorderLayout.SOUTH);
        p.add(previewPanel, BorderLayout.SOUTH);
        return p;
    }

    private JPanel exportPanel() {
        JPanel p = new JPanel(new BorderLayout(8, 6));
        JPanel fields = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 2));
        fields.add(new JLabel(Theme.t("الاسم", "Name")));
        fields.add(name);
        fields.add(new JLabel(Theme.t("المعرّف", "Id")));
        fields.add(id);
        fields.add(new JLabel(Theme.t("المؤلف", "Author")));
        fields.add(author);
        fields.add(new JLabel(Theme.t("الوصف", "Description")));
        fields.add(description);
        name.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            void sync() { if (!id.isFocusOwner()) id.setText(StudioExporter.sanitizeId(name.getText())); }
            public void insertUpdate(javax.swing.event.DocumentEvent e) { sync(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { sync(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { sync(); }
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 2));
        JButton validate = Theme.button(Theme.t("تحقق", "Validate"));
        validate.addActionListener(e -> showValidation());
        JButton export = Theme.button(Theme.t("تصدير .characterpack…", "Export .characterpack…"));
        export.addActionListener(e -> export(false));
        JButton install = Theme.primary(Theme.t("تثبيت وتشغيل", "Install"));
        install.addActionListener(e -> export(true));
        actions.add(rights);
        actions.add(validate);
        actions.add(export);
        actions.add(install);
        p.add(fields, BorderLayout.NORTH);
        p.add(actions, BorderLayout.CENTER);
        p.add(status, BorderLayout.SOUTH);
        return p;
    }

    private void importSheet() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("PNG", "png"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        try {
            if (file.length() > 40_000_000) throw new IllegalArgumentException(Theme.t("الملف كبير جدًا", "File too large"));
            BufferedImage image = ImageIO.read(file);
            if (image == null || image.getWidth() > 8192 || image.getHeight() > 8192) throw new IllegalArgumentException(Theme.t("صورة غير صالحة أو كبيرة جدًا", "Invalid or too large image"));
            sheet = image;
            if (name.getText().isBlank()) name.setText(file.getName().replaceFirst("\\.[^.]+$", ""));
            slice();
        } catch (Exception ex) {
            status.setText(Theme.t("تعذر فتح الصورة: ", "Could not open image: ") + ex.getMessage());
        }
    }

    private void slice() {
        if (sheet == null) return;
        frames.clear();
        assigned.clear();
        frames.addAll(StudioExporter.slice(sheet, (Integer) rows.getValue(), (Integer) cols.getValue(), trim.isSelected(), (Integer) padding.getValue()));
        status.setText(Theme.t("عدد الإطارات غير الفارغة: ", "Non-empty frames: ") + frames.size());
        refreshFrames();
        refreshSlots();
    }

    private void autoAssign() {
        for (int i = 0; i < Math.min(frames.size(), StudioRig.SLOTS.size()); i++) assigned.put(StudioRig.SLOTS.get(i).file(), i);
        refreshSlots();
        refreshFrames();
    }

    private void refreshFrames() {
        frameGrid.removeAll();
        for (int i = 0; i < frames.size(); i++) {
            final int index = i;
            JButton b = new JButton(new ImageIcon(thumbnail(frames.get(i), 96)));
            b.setToolTipText("#" + i);
            boolean used = assigned.containsValue(i);
            b.setBorder(BorderFactory.createLineBorder(index == selectedFrame ? Theme.ACCENT : used ? new Color(80, 180, 120) : new Color(90, 90, 110), index == selectedFrame ? 3 : 1));
            b.addActionListener(e -> { selectedFrame = index; refreshFrames(); status.setText(Theme.t("الإطار ", "Frame ") + index + Theme.t(" مختار: اضغط على خانة لتعيينه", " selected: click a slot to assign it")); });
            frameGrid.add(b);
        }
        frameGrid.revalidate();
        frameGrid.repaint();
    }

    private void refreshSlots() {
        int keep = slotList.getSelectedIndex();
        slotModel.clear();
        for (StudioRig.Slot s : StudioRig.SLOTS) {
            Integer f = assigned.get(s.file());
            slotModel.addElement((s.required() ? "★ " : "   ") + s.label() + "  →  " + (f == null ? Theme.t("(بديل تلقائي)", "(auto fallback)") : "#" + f));
        }
        if (keep >= 0 && keep < slotModel.size()) slotList.setSelectedIndex(keep);
    }

    private void animatePreview() {
        if (frames.isEmpty() || animation.getSelectedItem() == null) { preview.setIcon(null); return; }
        List<String> sequence = StudioRig.ANIMATIONS.get(animation.getSelectedItem().toString());
        previewTick = (previewTick + 1) % sequence.size();
        BufferedImage frame = StudioExporter.resolve(sequence.get(previewTick), assigned, frames);
        preview.setIcon(frame == null ? null : new ImageIcon(withGround(frame)));
    }

    private static BufferedImage withGround(BufferedImage frame) {
        BufferedImage out = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(110, 110, 130, 140));
        g.setStroke(new BasicStroke(1f));
        g.drawLine(0, frame.getHeight() - 1, frame.getWidth(), frame.getHeight() - 1);
        g.drawLine(frame.getWidth() / 2, frame.getHeight() - 6, frame.getWidth() / 2, frame.getHeight());
        g.drawImage(frame, 0, 0, null);
        g.dispose();
        return out;
    }

    private static BufferedImage thumbnail(BufferedImage image, int size) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        double s = Math.min(size / (double) image.getWidth(), size / (double) image.getHeight());
        int w = (int) (image.getWidth() * s), h = (int) (image.getHeight() * s);
        g.drawImage(image, (size - w) / 2, (size - h) / 2, w, h, null);
        g.dispose();
        return out;
    }

    private void showValidation() {
        List<String> problems = StudioExporter.validate(assigned, frames, id.getText(), name.getText(), rights.isSelected());
        JOptionPane.showMessageDialog(this, problems.isEmpty() ? Theme.t("جاهز للتصدير ✔", "Ready to export ✔") : String.join("\n", problems), "Creator Studio",
                problems.isEmpty() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
    }

    private void export(boolean install) {
        List<String> problems = StudioExporter.validate(assigned, frames, id.getText(), name.getText(), rights.isSelected());
        if (problems.stream().anyMatch(p -> p.startsWith("✖"))) { showValidation(); return; }
        try {
            Path archive;
            if (install) {
                archive = java.nio.file.Files.createTempFile("shinobimate-studio-", ".characterpack");
            } else {
                JFileChooser chooser = new JFileChooser();
                chooser.setSelectedFile(new File(StudioExporter.sanitizeId(id.getText()) + ".characterpack"));
                if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
                archive = chooser.getSelectedFile().toPath();
            }
            StudioExporter.export(archive, StudioExporter.sanitizeId(id.getText()), name.getText().trim(), author.getText().trim(), description.getText().trim(), assigned, frames);
            if (install) {
                boolean ok = com.group_finity.mascot.ui.PackImportDialog.installWithPreview(this, archive);
                java.nio.file.Files.deleteIfExists(archive);
                status.setText(ok ? Theme.t("تم التثبيت. شغّلها من نافذة الشخصيات.", "Installed. Launch it from the Characters window.") : Theme.t("لم يتم التثبيت", "Not installed"));
                if (ok) com.group_finity.mascot.ui.CharacterManagerWindow.open();
            } else {
                status.setText(Theme.t("تم التصدير: ", "Exported: ") + archive.getFileName());
            }
        } catch (Exception ex) {
            status.setText(Theme.t("تعذر التصدير: ", "Export failed: ") + ex.getMessage());
        }
    }

}
