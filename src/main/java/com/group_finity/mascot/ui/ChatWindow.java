package com.group_finity.mascot.ui;

import com.group_finity.mascot.Main;
import com.group_finity.mascot.Mascot;
import com.group_finity.mascot.ai.ChatMemory;
import com.group_finity.mascot.ai.ChatService;
import com.group_finity.mascot.ai.ClaudeProvider;
import com.group_finity.mascot.ai.SecretStore;
import com.group_finity.mascot.settings.RuntimeSettings;
import com.group_finity.mascot.settings.SettingsService;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/** Small chat window for talking with a companion, plus the chat provider settings. */
public final class ChatWindow extends JFrame {
    private static ChatWindow instance;
    private final JComboBox<String> companion = new JComboBox<>();
    private final List<String> packs = new ArrayList<>();
    private final JTextArea log = new JTextArea();
    private final JTextField input = new JTextField();
    private final JLabel privacy = new JLabel(" ");
    private final JButton send = Theme.primary(Theme.t("إرسال", "Send"));

    /** Opens the window, optionally focused on a companion pack. EDT-safe. */
    public static void open(String pack) {
        if (!SwingUtilities.isEventDispatchThread()) { SwingUtilities.invokeLater(() -> open(pack)); return; }
        if (instance == null || !instance.isDisplayable()) instance = new ChatWindow();
        instance.reloadCompanions(pack);
        instance.setVisible(true);
        instance.toFront();
        instance.input.requestFocusInWindow();
    }

    private ChatWindow() {
        super(Theme.t("تحدّث مع رفيقك", "Talk with your companion"));
        setName("ShinobiMateChat");
        setDefaultCloseOperation(HIDE_ON_CLOSE);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab(Theme.t("المحادثة", "Chat"), chatPanel());
        tabs.addTab(Theme.t("الإعدادات والخصوصية", "Settings & privacy"), new JScrollPane(settingsPanel()));
        if (!ChatService.enabled()) tabs.setSelectedIndex(1);
        setContentPane(tabs);
        Theme.orient(this);
        Theme.fit(this, 620, 640);
    }

    private JPanel chatPanel() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        companion.addActionListener(e -> showHistory());
        root.add(companion, BorderLayout.NORTH);
        log.setEditable(false);
        log.setLineWrap(true);
        log.setWrapStyleWord(true);
        log.setFont(log.getFont().deriveFont(Font.PLAIN, 15f));
        root.add(new JScrollPane(log), BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout(8, 6));
        bottom.add(input, BorderLayout.CENTER);
        bottom.add(send, BorderLayout.LINE_END);
        bottom.add(privacy, BorderLayout.SOUTH);
        root.add(bottom, BorderLayout.SOUTH);
        send.addActionListener(e -> sendMessage());
        input.addActionListener(e -> sendMessage());
        input.putClientProperty("JTextField.placeholderText", Theme.t("اكتب رسالة…", "Type a message…"));
        updatePrivacy();
        return root;
    }

    private JPanel settingsPanel() {
        JPanel p = Theme.card();
        JCheckBox enabled = new JCheckBox(Theme.t("تفعيل المحادثة الذكية", "Enable AI chat"), ChatService.enabled());
        enabled.addActionListener(e -> save("AiEnabled", Boolean.toString(enabled.isSelected())));
        p.add(enabled);
        String[] ids = {"ollama", "claude", "openai"};
        JComboBox<String> provider = new JComboBox<>(new String[]{
                Theme.t("Ollama على جهازك (خاص، دون إنترنت)", "Ollama on this PC (private, offline)"),
                Theme.t("Claude من Anthropic (مفتاحك الخاص)", "Claude by Anthropic (your own key)"),
                Theme.t("خادم متوافق آخر (HTTPS)", "Other compatible server (HTTPS)")});
        provider.setSelectedIndex(Math.max(0, java.util.Arrays.asList(ids).indexOf(RuntimeSettings.text("AiProvider", "ollama"))));
        JTextField model = new JTextField(RuntimeSettings.text("AiModel", ""), 22);
        model.putClientProperty("JTextField.placeholderText", Theme.t("افتراضي: ", "Default: ") + ClaudeProvider.DEFAULT_MODEL + " / llama3.1");
        JTextField baseUrl = new JTextField(RuntimeSettings.text("AiBaseUrl", ""), 28);
        baseUrl.putClientProperty("JTextField.placeholderText", "https://…/v1");
        JPasswordField key = new JPasswordField(28);
        key.putClientProperty("JTextField.placeholderText", SecretStore.present() ? Theme.t("محفوظ (مشفّر)", "Saved (encrypted)") : Theme.t("الصق المفتاح هنا", "Paste key here"));
        provider.addActionListener(e -> { save("AiProvider", ids[provider.getSelectedIndex()]); updatePrivacy(); });
        row(p, Theme.t("المزوّد", "Provider"), provider);
        row(p, Theme.t("النموذج", "Model"), model);
        row(p, Theme.t("عنوان الخادم (للخادم الآخر فقط)", "Server URL (other server only)"), baseUrl);
        row(p, Theme.t("مفتاح API", "API key"), key);
        JLabel status = new JLabel(" ");
        JButton saveButton = Theme.primary(Theme.t("حفظ", "Save"));
        saveButton.addActionListener(e -> {
            save("AiModel", model.getText().trim());
            save("AiBaseUrl", baseUrl.getText().trim());
            char[] secret = key.getPassword();
            if (secret.length > 0) {
                try { SecretStore.save(new String(secret)); key.setText(""); status.setText(Theme.t("تم حفظ المفتاح مشفّرًا", "Key saved (encrypted)")); }
                catch (Exception ex) { status.setText(ex.getMessage()); }
                java.util.Arrays.fill(secret, '\0');
            } else status.setText(Theme.t("تم الحفظ", "Saved"));
            updatePrivacy();
        });
        JButton removeKey = Theme.button(Theme.t("حذف المفتاح", "Remove key"));
        removeKey.addActionListener(e -> { try { SecretStore.save(""); status.setText(Theme.t("تم حذف المفتاح", "Key removed")); } catch (Exception ex) { status.setText(ex.getMessage()); } });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEADING));
        buttons.setOpaque(false);
        buttons.add(saveButton);
        buttons.add(removeKey);
        p.add(buttons);
        p.add(status);
        JCheckBox memory = new JCheckBox(Theme.t("السماح للرفيق بتذكّر حقائق بسيطة عنك (محليًا)", "Let companions remember simple facts about you (locally)"), RuntimeSettings.flag("AiMemory", true));
        memory.addActionListener(e -> save("AiMemory", Boolean.toString(memory.isSelected())));
        p.add(memory);
        JButton forget = Theme.button(Theme.t("مسح كل الذكريات", "Erase all memories"));
        forget.addActionListener(e -> { ChatMemory.forgetAll(); status.setText(Theme.t("تم المسح", "Erased")); });
        p.add(forget);
        p.add(Theme.description(Theme.t(
                "الخصوصية: مع Ollama لا يغادر أي شيء جهازك. مع Claude أو خادم آخر تُرسل رسائل المحادثة وشخصية الرفيق وذكرياته إلى ذلك الخادم فقط عند الإرسال. لا يُرسل أي شيء آخر من جهازك. يُحفظ المفتاح مشفّرًا بحساب Windows.",
                "Privacy: with Ollama nothing leaves your PC. With Claude or another server, only the chat messages, the companion persona and its memories are sent to that server when you press Send. Nothing else from your PC is sent. The key is stored encrypted with your Windows account.")));
        return p;
    }

    private void reloadCompanions(String preferred) {
        LinkedHashSet<String> active = new LinkedHashSet<>();
        var manager = Main.getInstance().getManager();
        synchronized (manager.getMascots()) { for (Mascot m : manager.getMascots()) active.add(m.getImageSet()); }
        if (preferred != null) active.add(preferred);
        packs.clear();
        packs.addAll(active);
        companion.removeAllItems();
        for (String pack : packs) companion.addItem(pack);
        if (preferred != null) companion.setSelectedItem(preferred);
        send.setEnabled(!packs.isEmpty());
        showHistory();
    }

    private String selectedPack() { return companion.getSelectedIndex() < 0 ? null : packs.get(companion.getSelectedIndex()); }

    private void showHistory() {
        String pack = selectedPack();
        StringBuilder text = new StringBuilder();
        if (pack != null) for (var t : ChatService.history(pack)) text.append("user".equals(t.role()) ? Theme.t("أنت: ", "You: ") : pack + ": ").append(t.text()).append("\n\n");
        if (pack == null) text.append(Theme.t("شغّل رفيقًا أولًا من نافذة الشخصيات.", "Launch a companion first from the Characters window."));
        log.setText(text.toString());
        log.setCaretPosition(log.getDocument().getLength());
    }

    private void sendMessage() {
        String pack = selectedPack(), text = input.getText().trim();
        if (pack == null || text.isEmpty()) return;
        input.setText("");
        log.append(Theme.t("أنت: ", "You: ") + text + "\n\n");
        send.setEnabled(false);
        ChatService.send(pack, text, result -> {
            send.setEnabled(true);
            log.append((result.error() ? "⚠ " : pack + ": ") + result.text() + "\n\n");
            log.setCaretPosition(log.getDocument().getLength());
        });
    }

    private void updatePrivacy() {
        String kind = RuntimeSettings.text("AiProvider", "ollama");
        privacy.setText("ollama".equals(kind) ? Theme.t("🔒 محلي: لا يغادر شيء جهازك", "🔒 Local: nothing leaves your PC")
                : Theme.t("☁ تُرسل الرسائل إلى ", "☁ Messages are sent to ") + ("claude".equals(kind) ? "api.anthropic.com" : RuntimeSettings.text("AiBaseUrl", "?")));
    }

    private static void save(String key, String value) {
        try { SettingsService.set(key, value); } catch (Exception ignored) { }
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
}
