package com.group_finity.mascot.brain;

import java.awt.SystemTray;
import java.awt.TrayIcon;
import javax.swing.SwingUtilities;

/** Fallback when no companion is visible: a tray balloon (Windows notification). */
public final class Notifier {
    private Notifier() { }

    public static void tray(String text) {
        SwingUtilities.invokeLater(() -> {
            try {
                if (!SystemTray.isSupported()) return;
                TrayIcon[] icons = SystemTray.getSystemTray().getTrayIcons();
                if (icons.length > 0) icons[0].displayMessage("ShinobiMate", text, TrayIcon.MessageType.INFO);
            } catch (RuntimeException ignored) {
                // Notifications are best-effort.
            }
        });
    }
}
