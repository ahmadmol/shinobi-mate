package com.group_finity.mascot.ui;

import com.group_finity.mascot.settings.RuntimeSettings;
import com.group_finity.mascot.settings.SettingsService;
import com.group_finity.mascot.stream.StageWindow;
import com.group_finity.mascot.stream.StreamService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/** Streamer mode: Twitch chat commands (anonymous, read-only) and the OBS stage window. */
public final class StreamDialog extends JDialog {
    public StreamDialog(Window owner) {
        super(owner, Theme.t("وضع البث", "Streamer mode"), ModalityType.MODELESS);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel p = Theme.card();
        p.add(Theme.title(Theme.t("دع مشاهديك يحرّكون رفاقك", "Let your viewers move your companions")));
        p.add(Theme.description(Theme.t("الأوامر: ‎!jump ‎!wave ‎!sit ‎!cheer ‎!sleep (و‎!battle إن سمحت). القراءة فقط ودون تسجيل دخول.",
                "Commands: !jump !wave !sit !cheer !sleep (and !battle if allowed). Read-only, no login.")));
        JTextField channel = new JTextField(RuntimeSettings.text("StreamChannel", ""), 20);
        JLabel status = new JLabel(StreamService.running() ? StreamService.status() : Theme.t("غير متصل", "Not connected"));
        JButton connect = Theme.primary(StreamService.running() ? Theme.t("قطع الاتصال", "Disconnect") : Theme.t("اتصال بقناة Twitch", "Connect to Twitch channel"));
        connect.addActionListener(e -> {
            if (StreamService.running()) {
                StreamService.stop();
                connect.setText(Theme.t("اتصال بقناة Twitch", "Connect to Twitch channel"));
                status.setText(Theme.t("غير متصل", "Not connected"));
                return;
            }
            try { SettingsService.set("StreamChannel", channel.getText().trim()); } catch (Exception ignored) { }
            StreamService.start(channel.getText(), status::setText);
            connect.setText(Theme.t("قطع الاتصال", "Disconnect"));
        });
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEADING));
        row.setOpaque(false);
        row.add(new JLabel(Theme.t("القناة", "Channel")));
        row.add(channel);
        row.add(connect);
        p.add(row);
        p.add(status);
        p.add(toggle(Theme.t("السماح بأمر ‎!battle (مرة كل دقيقتين على الأقل)", "Allow !battle (at most every 2 minutes)"), "StreamAllowBattle", false));
        p.add(toggle(Theme.t("إظهار اسم المشاهد في فقاعة صغيرة", "Show the viewer's name in a small bubble"), "StreamShowNames", true));
        JButton stage = Theme.button(Theme.t("فتح نافذة المسرح لـ OBS", "Open OBS stage window"));
        stage.addActionListener(e -> StageWindow.open());
        p.add(stage);
        p.add(Theme.description(Theme.t("في OBS: أضف «التقاط نافذة» واختر «ShinobiMate Stage»، ثم مرشّح «مفتاح الكروما» باللون الأخضر.",
                "In OBS: add a Window Capture of “ShinobiMate Stage (OBS)”, then a Chroma Key filter (green).")));
        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(new EmptyBorder(16, 16, 16, 16));
        root.add(p, BorderLayout.CENTER);
        setContentPane(root);
        Theme.orient(this);
        Theme.fit(this, 640, 520);
    }

    private static JCheckBox toggle(String label, String key, boolean fallback) {
        JCheckBox box = new JCheckBox(label, RuntimeSettings.flag(key, fallback));
        box.addActionListener(e -> { try { SettingsService.set(key, Boolean.toString(box.isSelected())); } catch (Exception ignored) { } });
        return box;
    }
}
