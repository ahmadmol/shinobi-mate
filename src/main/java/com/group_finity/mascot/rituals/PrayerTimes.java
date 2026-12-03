package com.group_finity.mascot.rituals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.Map;

/**
 * Offline prayer-time calculation (standard astronomical method, as used by PrayTimes.org).
 * No network and no location service: the user picks a city or enters coordinates.
 */
public final class PrayerTimes {
    public enum Prayer {
        FAJR("الفجر", "Fajr"), SUNRISE("الشروق", "Sunrise"), DHUHR("الظهر", "Dhuhr"), ASR("العصر", "Asr"), MAGHRIB("المغرب", "Maghrib"), ISHA("العشاء", "Isha");
        public final String ar, en;
        Prayer(String ar, String en) { this.ar = ar; this.en = en; }
        public String label() { return com.group_finity.mascot.ui.Theme.t(ar, en); }
        public boolean isPrayer() { return this != SUNRISE; }
    }

    /** fajr angle; isha angle or (ishaMinutes &gt; 0) minutes after maghrib. */
    public enum Method {
        UMM_AL_QURA("أم القرى (مكة)", "Umm al-Qura (Makkah)", 18.5, 0, 90),
        EGYPT("الهيئة المصرية العامة للمساحة", "Egyptian General Authority", 19.5, 17.5, 0),
        MWL("رابطة العالم الإسلامي", "Muslim World League", 18, 17, 0),
        ISNA("أمريكا الشمالية (ISNA)", "North America (ISNA)", 15, 15, 0),
        KARACHI("جامعة العلوم الإسلامية، كراتشي", "Univ. of Islamic Sciences, Karachi", 18, 18, 0),
        DUBAI("دبي", "Dubai", 18.2, 18.2, 0),
        KUWAIT("الكويت", "Kuwait", 18, 17.5, 0),
        QATAR("قطر", "Qatar", 18, 0, 90),
        TURKEY("رئاسة الشؤون الدينية التركية", "Turkey (Diyanet)", 18, 17, 0),
        JORDAN("الأردن", "Jordan", 18, 18, 0),
        MOROCCO("المغرب", "Morocco", 19, 17, 0),
        ALGERIA("الجزائر", "Algeria", 18, 17, 0),
        TUNISIA("تونس", "Tunisia", 18, 18, 0),
        SINGAPORE("سنغافورة وماليزيا وإندونيسيا", "Singapore / Malaysia / Indonesia", 20, 18, 0),
        FRANCE("فرنسا (UOIF)", "France (UOIF)", 12, 12, 0);
        public final String ar, en; public final double fajr, isha; public final int ishaMinutes;
        Method(String ar, String en, double fajr, double isha, int ishaMinutes) { this.ar = ar; this.en = en; this.fajr = fajr; this.isha = isha; this.ishaMinutes = ishaMinutes; }
        public String label() { return com.group_finity.mascot.ui.Theme.t(ar, en); }
    }

    public enum Asr { STANDARD, HANAFI }
    public enum HighLatitude { ANGLE_BASED, MIDDLE_OF_NIGHT, ONE_SEVENTH, NONE }

    private PrayerTimes() { }

    /** Local times for the date at the given place. Values may be null when the sun never reaches the angle. */
    public static Map<Prayer, LocalTime> compute(LocalDate date, double lat, double lng, ZoneId zone, Method method, Asr asr,
                                                 HighLatitude rule, boolean ramadan, Map<Prayer, Integer> offsets) {
        double tz = zone.getRules().getOffset(LocalDateTime.of(date, LocalTime.NOON)).getTotalSeconds() / 3600.0;
        double jd = julian(date.getYear(), date.getMonthValue(), date.getDayOfMonth()) - lng / (15 * 24.0);
        double[] t = {5, 6, 12, 13, 18, 18, 18}; // fajr, sunrise, dhuhr, asr, sunset, maghrib, isha (hours)
        for (int i = 0; i < 2; i++) t = computeTimes(t, jd, lat, method, asr);
        for (int i = 0; i < t.length; i++) t[i] += tz - lng / 15;
        if (rule != HighLatitude.NONE) t = adjustHighLatitudes(t, method, rule);
        int ishaMinutes = method.ishaMinutes > 0 && ramadan && method == Method.UMM_AL_QURA ? 120 : method.ishaMinutes;
        if (ishaMinutes > 0) t[6] = t[5] + ishaMinutes / 60.0;
        t[2] += 1 / 60.0; // dhuhr: one minute after zenith (standard safety margin)
        Map<Prayer, LocalTime> out = new EnumMap<>(Prayer.class);
        int[] map = {0, 1, 2, 3, 5, 6};
        Prayer[] prayers = Prayer.values();
        for (int i = 0; i < prayers.length; i++) {
            double hours = t[map[i]];
            if (Double.isNaN(hours)) { out.put(prayers[i], null); continue; }
            int offset = offsets == null ? 0 : offsets.getOrDefault(prayers[i], 0);
            out.put(prayers[i], toTime(hours + offset / 60.0));
        }
        return out;
    }

    private static double[] computeTimes(double[] t, double jd, double lat, Method m, Asr asr) {
        double[] p = new double[7];
        for (int i = 0; i < 7; i++) p[i] = t[i] / 24;
        double fajr = sunAngleTime(m.fajr, p[0], true, jd, lat);
        double sunrise = sunAngleTime(0.833, p[1], true, jd, lat);
        double dhuhr = midDay(p[2], jd);
        double asrTime = asrTime(asr == Asr.HANAFI ? 2 : 1, p[3], jd, lat);
        double sunset = sunAngleTime(0.833, p[4], false, jd, lat);
        double maghrib = sunset;
        double isha = m.ishaMinutes > 0 ? sunset : sunAngleTime(m.isha, p[6], false, jd, lat);
        return new double[]{fajr, sunrise, dhuhr, asrTime, sunset, maghrib, isha};
    }

    private static double[] adjustHighLatitudes(double[] t, Method m, HighLatitude rule) {
        double night = timeDiff(t[4], t[1]); // sunset to next sunrise
        t[0] = adjustHL(t[0], t[1], m.fajr, night, true, rule);
        if (m.ishaMinutes == 0) t[6] = adjustHL(t[6], t[4], m.isha, night, false, rule);
        return t;
    }

    private static double adjustHL(double time, double base, double angle, double night, boolean ccw, HighLatitude rule) {
        double portion = switch (rule) { case MIDDLE_OF_NIGHT -> 0.5; case ONE_SEVENTH -> 1 / 7.0; default -> angle / 60.0; } * night;
        double diff = ccw ? timeDiff(time, base) : timeDiff(base, time);
        if (Double.isNaN(time) || diff > portion) time = base + (ccw ? -portion : portion);
        return time;
    }

    private static double timeDiff(double a, double b) { return fixHour(b - a); }

    private static double midDay(double time, double jd) {
        double eqt = sunPosition(jd + time)[1];
        return fixHour(12 - eqt);
    }

    private static double sunAngleTime(double angle, double time, boolean ccw, double jd, double lat) {
        double decl = sunPosition(jd + time)[0];
        double noon = midDay(time, jd);
        double cos = (-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat));
        if (cos < -1 || cos > 1) return Double.NaN;
        double t = darccos(cos) / 15.0;
        return noon + (ccw ? -t : t);
    }

    private static double asrTime(int factor, double time, double jd, double lat) {
        double decl = sunPosition(jd + time)[0];
        double angle = -darccot(factor + dtan(Math.abs(lat - decl)));
        return sunAngleTime(angle, time, false, jd, lat);
    }

    /** {declination, equation of time} */
    private static double[] sunPosition(double jd) {
        double d = jd - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * d);
        double q = fixAngle(280.459 + 0.98564736 * d);
        double l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g));
        double e = 23.439 - 0.00000036 * d;
        double ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0;
        double eqt = q / 15.0 - fixHour(ra);
        double decl = darcsin(dsin(e) * dsin(l));
        return new double[]{decl, eqt};
    }

    private static double julian(int year, int month, int day) {
        if (month <= 2) { year -= 1; month += 12; }
        double a = Math.floor(year / 100.0);
        double b = 2 - a + Math.floor(a / 4.0);
        return Math.floor(365.25 * (year + 4716)) + Math.floor(30.6001 * (month + 1)) + day + b - 1524.5;
    }

    private static LocalTime toTime(double hours) {
        double h = fixHour(hours + 0.5 / 60.0); // round to nearest minute
        int hh = (int) Math.floor(h), mm = (int) Math.floor((h - hh) * 60);
        return LocalTime.of(hh % 24, Math.min(59, mm));
    }

    private static double dsin(double d) { return Math.sin(Math.toRadians(d)); }
    private static double dcos(double d) { return Math.cos(Math.toRadians(d)); }
    private static double dtan(double d) { return Math.tan(Math.toRadians(d)); }
    private static double darcsin(double x) { return Math.toDegrees(Math.asin(x)); }
    private static double darccos(double x) { return Math.toDegrees(Math.acos(x)); }
    private static double darctan2(double y, double x) { return Math.toDegrees(Math.atan2(y, x)); }
    private static double darccot(double x) { return Math.toDegrees(Math.atan(1 / x)); }
    private static double fixAngle(double a) { a = a - 360 * Math.floor(a / 360.0); return a < 0 ? a + 360 : a; }
    private static double fixHour(double a) { a = a - 24 * Math.floor(a / 24.0); return a < 0 ? a + 24 : a; }

    /** Convenience: zoned date-time for a computed local time on the given date. */
    public static ZonedDateTime at(LocalDate date, LocalTime time, ZoneId zone) { return ZonedDateTime.of(date, time, zone); }
}
