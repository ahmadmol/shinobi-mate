package com.group_finity.mascot.ui;

import com.group_finity.mascot.Main;
import com.group_finity.mascot.Mascot;
import com.group_finity.mascot.care.CareService;
import com.group_finity.mascot.care.Toys;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Point;
import java.awt.Window;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/** Energy, happiness and bond for each active companion, plus treats and the ball. */
public final class CareDialog extends JDialog {
    private final JPanel list = Theme.card();
    private final Timer timer = new Timer(5000, e -> refresh());

    public CareDialog(Window owner) {
        super(owner, Theme.t("الرعاية والصداقة", "Care & bond"), ModalityType.MODELESS);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(16, 16, 16, 16));
        root.add(new JScrollPane(list), BorderLayout.CENTER);
        JPanel toys = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        for (CareService.Treat treat : CareService.Treat.values()) {
            JButton b = Theme.button(treat.label());
            b.addActionListener(e -> Toys.treat(treat, near()));
            toys.add(b);
        }
        JButton ball = Theme.primary(Theme.t("رمي كرة ⚽", "Throw a ball ⚽"));
        ball.addActionListener(e -> Toys.ball(near()));
        toys.add(ball);
        root.add(toys, BorderLayout.SOUTH);
        root.add(Theme.muted(Theme.t("اسحب الطعام إلى رفيقك. لا عقاب ولا موت: الرفاق ينتظرونك دائمًا 💞", "Drag treats onto a companion. No punishment, ever: companions always wait for you 💞")), BorderLayout.NORTH);
        setContentPane(root);
        Theme.orient(this);
        Theme.fit(this, 720, 560);
        refresh();
        timer.start();
    }

    @Override public void dispose() { timer.stop(); super.dispose(); }

    static Point near() {
        var manager = Main.getInstance().getManager();
        synchronized (manager.getMascots()) {
            for (Mascot m : manager.getMascots()) return new Point((int) m.getBounds().getCenterX(), m.getBounds().y);
        }
        var p = java.awt.MouseInfo.getPointerInfo();
        return p == null ? new Point(400, 400) : p.getLocation();
    }

    private void refresh() {
        list.removeAll();
        Map<String, Integer> active = new LinkedHashMap<>();
        var manager = Main.getInstance().getManager();
        synchronized (manager.getMascots()) { for (Mascot m : manager.getMascots()) active.merge(m.getImageSet(), 1, Integer::sum); }
        if (active.isEmpty()) list.add(Theme.text(Theme.t("لا يوجد رفاق نشطون الآن.", "No active companions right now.")));
        for (String pack : active.keySet()) {
            CareService.State s = CareService.state(pack);
            list.add(Theme.title(pack + Theme.t("  • مستوى الصداقة ", "  • Bond level ") + s.level()));
            list.add(bar(Theme.t("الطاقة", "Energy"), s.energy));
            list.add(bar(Theme.t("السعادة", "Happiness"), s.happiness));
            list.add(Box.createVerticalStrut(12));
        }
        list.revalidate();
        list.repaint();
    }

    private static JPanel bar(String label, double value) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.add(new JLabel(label), BorderLayout.LINE_START);
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue((int) Math.round(value));
        bar.setStringPainted(true);
        row.add(bar, BorderLayout.CENTER);
        row.setAlignmentX(LEFT_ALIGNMENT);
        return row;
    }
}
