package com.group_finity.mascot.win.jna;

import com.sun.jna.Native;
import com.sun.jna.Structure;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.win32.W32APIOptions;
import java.util.List;

/** Small Win32 bindings used by presence detection. Loaded lazily; callers must catch LinkageError. */
public final class SystemStatus {
    private SystemStatus() { }

    public interface Shell32Ext extends StdCallLibrary {
        Shell32Ext INSTANCE = Native.load("shell32", Shell32Ext.class, W32APIOptions.DEFAULT_OPTIONS);
        /** QUERY_USER_NOTIFICATION_STATE: 2 busy (fullscreen), 3 D3D fullscreen, 4 presentation, 6 quiet time. */
        int SHQueryUserNotificationState(IntByReference state);
    }

    public interface Kernel32Ext extends StdCallLibrary {
        Kernel32Ext INSTANCE = Native.load("kernel32", Kernel32Ext.class, W32APIOptions.DEFAULT_OPTIONS);
        boolean GetSystemPowerStatus(PowerStatus status);
    }

    @Structure.FieldOrder({"ACLineStatus", "BatteryFlag", "BatteryLifePercent", "SystemStatusFlag", "BatteryLifeTime", "BatteryFullLifeTime"})
    public static class PowerStatus extends Structure {
        public byte ACLineStatus;
        public byte BatteryFlag;
        public byte BatteryLifePercent;
        public byte SystemStatusFlag;
        public int BatteryLifeTime;
        public int BatteryFullLifeTime;
        @Override protected List<String> getFieldOrder() { return List.of("ACLineStatus", "BatteryFlag", "BatteryLifePercent", "SystemStatusFlag", "BatteryLifeTime", "BatteryFullLifeTime"); }
    }
}
