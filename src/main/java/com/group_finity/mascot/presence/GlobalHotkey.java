package com.group_finity.mascot.presence;

import com.group_finity.mascot.settings.RuntimeSettings;
import com.sun.jna.Platform;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinUser;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Windows global hotkey (default Ctrl+Alt+H) that hides companions for a while, or brings them back.
 * RegisterHotKey delivers WM_HOTKEY to the registering thread, so a small daemon thread owns the loop.
 */
public final class GlobalHotkey {
    private static final Logger log = Logger.getLogger(GlobalHotkey.class.getName());
    private static final int ID = 0x5348; // "SH"
    private static final int WM_HOTKEY = 0x0312;
    private static Thread thread;

    private GlobalHotkey() { }

    public static synchronized void start() {
        if (!Platform.isWindows() || thread != null || !RuntimeSettings.flag("SnoozeHotkeyEnabled", true)) return;
        thread = new Thread(GlobalHotkey::loop, "ShinobiMate hotkey");
        thread.setDaemon(true);
        thread.start();
    }

    private static void loop() {
        try {
            int modifiers = WinUser.MOD_CONTROL | WinUser.MOD_ALT | 0x4000; // MOD_NOREPEAT
            int key = Character.toUpperCase(RuntimeSettings.text("SnoozeHotkeyKey", "H").charAt(0));
            if (!User32.INSTANCE.RegisterHotKey(null, ID, modifiers, key)) {
                log.warning("Snooze hotkey Ctrl+Alt+" + (char) key + " is used by another app");
                return;
            }
            WinUser.MSG msg = new WinUser.MSG();
            while (User32.INSTANCE.GetMessage(msg, null, 0, 0) > 0) {
                if (msg.message == WM_HOTKEY && msg.wParam.intValue() == ID) {
                    PresenceService.toggleSnooze();
                    com.group_finity.mascot.brain.Notifier.tray(PresenceService.snoozed()
                            ? com.group_finity.mascot.ui.Theme.t("سيختفي الرفاق مؤقتًا. اضغط Ctrl+Alt+H لإعادتهم.", "Companions are taking a break. Press Ctrl+Alt+H to bring them back.")
                            : com.group_finity.mascot.ui.Theme.t("عاد الرفاق!", "Companions are back!"));
                }
            }
        } catch (LinkageError | RuntimeException ex) {
            log.log(Level.WARNING, "Global hotkey unavailable", ex);
        }
    }
}
