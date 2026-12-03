package com.group_finity.mascot.presence;

import com.group_finity.mascot.settings.RuntimeSettings;
import com.group_finity.mascot.win.jna.SystemStatus;
import com.sun.jna.Platform;
import com.sun.jna.platform.win32.Advapi32Util;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.platform.win32.WinReg;
import com.sun.jna.platform.win32.WinUser;
import com.sun.jna.ptr.IntByReference;
import java.time.LocalTime;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * "Respectful presence": decides whether companions should be visible, quiet or fully hidden.
 * Sampling runs on the engine thread at most once per second; every probe is best-effort and
 * failing probes simply report "not detected".
 */
public final class PresenceService {
    public enum State { NORMAL, QUIET, HIDDEN }
    public enum Reason { NONE, FULLSCREEN, MEETING, QUIET_HOURS, SNOOZED, PRESENTATION }

    private static final Logger log = Logger.getLogger(PresenceService.class.getName());
    private static final Set<String> MEETING_APPS = Set.of("teams.exe", "ms-teams.exe", "zoom.exe", "cpthost.exe",
            "webexmta.exe", "ciscocollabhost.exe", "gotomeeting.exe", "skype.exe");
    private static final Set<String> SHELL_CLASSES = Set.of("Progman", "WorkerW", "Shell_TrayWnd", "Shell_SecondaryTrayWnd");
    private static final String MIC_STORE = "Software\\Microsoft\\Windows\\CurrentVersion\\CapabilityAccessManager\\ConsentStore\\microphone";

    private static volatile State state = State.NORMAL;
    private static volatile Reason reason = Reason.NONE;
    private static volatile boolean onBattery, batterySaver;
    private static volatile int batteryPercent = -1;
    private static volatile long snoozeUntil;
    private static volatile String foregroundProcess = "";
    private static long nextSample, nextSlowSample;
    private static boolean micInUse;
    private static boolean nativeFailed;
    private static final long OWN_PID = ProcessHandle.current().pid();

    private PresenceService() { }

    private static long now() { return System.nanoTime() / 1_000_000L; }

    public static State state() { return state; }
    public static Reason reason() { return reason; }
    public static boolean hidden() { return state == State.HIDDEN; }
    public static boolean quiet() { return state != State.NORMAL; }
    public static boolean onBattery() { return onBattery; }
    public static int batteryPercent() { return batteryPercent; }
    /** True when the user prefers saving power and the PC is on battery (or Windows battery saver is on). */
    public static boolean lowPower() { return RuntimeSettings.flag("BatterySaverMode", true) && (onBattery || batterySaver); }
    /** Lower-cased image name of the foreground app (e.g. "code.exe"), or "" if unknown. */
    public static String foregroundProcess() { return foregroundProcess; }

    public static void snooze(long minutes) { snoozeUntil = minutes <= 0 ? 0 : now() + minutes * 60_000L; nextSample = 0; }
    public static boolean snoozed() { return now() < snoozeUntil; }
    public static long snoozeRemainingMillis() { return Math.max(0, snoozeUntil - now()); }
    public static void toggleSnooze() { snooze(snoozed() ? 0 : (long) RuntimeSettings.number("SnoozeMinutes", 15, 1, 240)); }

    /** Engine thread. */
    public static void tick() {
        long now = now();
        if (now < nextSample) return;
        nextSample = now + 1000;
        boolean windows = Platform.isWindows() && !nativeFailed;
        boolean fullscreen = false, presentation = false, meeting = false;
        try {
            if (windows) {
                int quns = queryNotificationState();
                presentation = quns == 4;
                fullscreen = quns == 2 || quns == 3 || foregroundCoversMonitor();
                if (now >= nextSlowSample) {
                    nextSlowSample = now + 3000;
                    sampleBattery();
                    micInUse = RuntimeSettings.flag("DndMeetings", true) && microphoneInUse();
                }
                // The microphone is the reliable "in a call" signal; a foreground meeting app is opt-in.
                meeting = RuntimeSettings.flag("DndMeetings", true) && (micInUse || (RuntimeSettings.flag("DndMeetingApps", false) && MEETING_APPS.contains(foregroundProcess)));
            }
        } catch (LinkageError | RuntimeException ex) {
            nativeFailed = true;
            log.log(Level.WARNING, "Presence detection unavailable; companions stay visible", ex);
        }

        State nextState = State.NORMAL;
        Reason nextReason = Reason.NONE;
        if (snoozed()) { nextState = State.HIDDEN; nextReason = Reason.SNOOZED; }
        else if (presentation && RuntimeSettings.flag("DndFullscreen", true)) { nextState = State.HIDDEN; nextReason = Reason.PRESENTATION; }
        else if (fullscreen && RuntimeSettings.flag("DndFullscreen", true)) { nextState = State.HIDDEN; nextReason = Reason.FULLSCREEN; }
        else if (meeting) { nextState = State.HIDDEN; nextReason = Reason.MEETING; }
        else if (inQuietHours()) {
            nextState = "hide".equals(RuntimeSettings.text("QuietHoursMode", "quiet")) ? State.HIDDEN : State.QUIET;
            nextReason = Reason.QUIET_HOURS;
        }
        if (nextState != state || nextReason != reason) {
            log.log(Level.INFO, "Presence {0} ({1})", new Object[]{nextState, nextReason});
            com.group_finity.mascot.RuntimeDiagnostics.event("PRESENCE_" + nextState, nextReason.ordinal());
        }
        state = nextState;
        reason = nextReason;
    }

    static boolean inQuietHours() {
        if (!RuntimeSettings.flag("QuietHoursEnabled", false)) return false;
        try {
            LocalTime start = LocalTime.parse(RuntimeSettings.text("QuietHoursStart", "22:00"));
            LocalTime end = LocalTime.parse(RuntimeSettings.text("QuietHoursEnd", "07:00"));
            LocalTime t = LocalTime.now();
            return start.isBefore(end) ? !t.isBefore(start) && t.isBefore(end) : !t.isBefore(start) || t.isBefore(end);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private static int queryNotificationState() {
        IntByReference value = new IntByReference();
        return SystemStatus.Shell32Ext.INSTANCE.SHQueryUserNotificationState(value) == 0 ? value.getValue() : 0;
    }

    /** Borderless fullscreen games/videos do not always report QUNS_BUSY. */
    private static boolean foregroundCoversMonitor() {
        WinDef.HWND hwnd = User32.INSTANCE.GetForegroundWindow();
        if (hwnd == null) { foregroundProcess = ""; return false; }
        IntByReference pid = new IntByReference();
        User32.INSTANCE.GetWindowThreadProcessId(hwnd, pid);
        foregroundProcess = processName(pid.getValue());
        if (pid.getValue() == OWN_PID) return false;
        char[] cls = new char[64];
        int length = User32.INSTANCE.GetClassName(hwnd, cls, cls.length);
        if (SHELL_CLASSES.contains(new String(cls, 0, Math.max(0, length)))) return false;
        // Normal (captioned) windows are never "fullscreen", even maximized under an auto-hide taskbar.
        int style = User32.INSTANCE.GetWindowLong(hwnd, WinUser.GWL_STYLE);
        if ((style & WinUser.WS_CAPTION) == WinUser.WS_CAPTION) return false;
        WinDef.RECT window = new WinDef.RECT();
        if (!User32.INSTANCE.GetWindowRect(hwnd, window)) return false;
        WinUser.HMONITOR monitor = User32.INSTANCE.MonitorFromWindow(hwnd, WinUser.MONITOR_DEFAULTTONEAREST);
        WinUser.MONITORINFO info = new WinUser.MONITORINFO();
        if (monitor == null || !User32.INSTANCE.GetMonitorInfo(monitor, info).booleanValue()) return false;
        WinDef.RECT m = info.rcMonitor;
        return window.left <= m.left && window.top <= m.top && window.right >= m.right && window.bottom >= m.bottom;
    }

    private static String processName(int pid) {
        if (pid <= 0) return "";
        return ProcessHandle.of(pid).flatMap(p -> p.info().command()).map(path -> {
            int slash = Math.max(path.lastIndexOf('\\'), path.lastIndexOf('/'));
            return path.substring(slash + 1).toLowerCase(Locale.ROOT);
        }).orElse("");
    }

    private static void sampleBattery() {
        SystemStatus.PowerStatus status = new SystemStatus.PowerStatus();
        if (!SystemStatus.Kernel32Ext.INSTANCE.GetSystemPowerStatus(status)) return;
        int ac = status.ACLineStatus & 0xff;
        int flag = status.BatteryFlag & 0xff;
        boolean hasBattery = flag != 128 && flag != 255;
        onBattery = hasBattery && ac == 0;
        batterySaver = (status.SystemStatusFlag & 0xff) == 1;
        int percent = status.BatteryLifePercent & 0xff;
        batteryPercent = hasBattery && percent <= 100 ? percent : -1;
    }

    /** Windows records LastUsedTimeStop=0 while an app is actively using the microphone. */
    private static boolean microphoneInUse() {
        try {
            if (anyInUse(MIC_STORE)) return true;
            return Advapi32Util.registryKeyExists(WinReg.HKEY_CURRENT_USER, MIC_STORE + "\\NonPackaged") && anyInUse(MIC_STORE + "\\NonPackaged");
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private static boolean anyInUse(String path) {
        if (!Advapi32Util.registryKeyExists(WinReg.HKEY_CURRENT_USER, path)) return false;
        for (String app : Advapi32Util.registryGetKeys(WinReg.HKEY_CURRENT_USER, path)) {
            if (app.equals("NonPackaged")) continue;
            String key = path + "\\" + app;
            try {
                if (!Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, key, "LastUsedTimeStop")) continue;
                long stop = Advapi32Util.registryGetLongValue(WinReg.HKEY_CURRENT_USER, key, "LastUsedTimeStop");
                long start = Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, key, "LastUsedTimeStart")
                        ? Advapi32Util.registryGetLongValue(WinReg.HKEY_CURRENT_USER, key, "LastUsedTimeStart") : 0;
                if (stop == 0 && start != 0) return true;
            } catch (RuntimeException ignored) {
                // Unexpected value types are ignored.
            }
        }
        return false;
    }

    /** Human-readable status for UI (tray tooltip / settings). */
    public static String describe() {
        return switch (reason) {
            case NONE -> com.group_finity.mascot.ui.Theme.t("الرفاق ظاهرون", "Companions visible");
            case FULLSCREEN -> com.group_finity.mascot.ui.Theme.t("مخفيون: تطبيق بملء الشاشة", "Hidden: fullscreen app");
            case PRESENTATION -> com.group_finity.mascot.ui.Theme.t("مخفيون: عرض تقديمي", "Hidden: presentation");
            case MEETING -> com.group_finity.mascot.ui.Theme.t("مخفيون: اجتماع أو ميكروفون قيد الاستخدام", "Hidden: meeting or microphone in use");
            case QUIET_HOURS -> com.group_finity.mascot.ui.Theme.t("الساعات الهادئة", "Quiet hours");
            case SNOOZED -> com.group_finity.mascot.ui.Theme.t("مخفيون مؤقتًا", "Snoozed");
        };
    }
}
