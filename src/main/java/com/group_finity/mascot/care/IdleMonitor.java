package com.group_finity.mascot.care;

import com.sun.jna.Platform;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinUser;

/** How long since the user last touched mouse or keyboard (Windows GetLastInputInfo). 0 when unknown. */
public final class IdleMonitor {
    private static boolean failed;

    private IdleMonitor() { }

    public static long idleMillis() {
        if (!Platform.isWindows() || failed) return 0;
        try {
            WinUser.LASTINPUTINFO info = new WinUser.LASTINPUTINFO();
            if (!User32.INSTANCE.GetLastInputInfo(info)) return 0;
            long tick = Kernel32.INSTANCE.GetTickCount() & 0xffffffffL;
            long last = info.dwTime & 0xffffffffL;
            return Math.max(0, (tick - last) & 0xffffffffL);
        } catch (LinkageError | RuntimeException ex) {
            failed = true;
            return 0;
        }
    }
}
