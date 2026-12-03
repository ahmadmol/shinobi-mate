package com.group_finity.mascot.seasons;

import com.group_finity.mascot.settings.RuntimeSettings;
import java.time.LocalDate;
import java.time.MonthDay;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;

/**
 * Seasonal events. Islamic dates use Java's Umm al-Qura Hijri calendar (HijrahChronology), so
 * Ramadan and Eid follow the calendar automatically; local moon sighting may differ by a day.
 */
public final class SeasonService {
    public enum Season {
        NONE("", ""), RAMADAN("رمضان", "Ramadan"), EID_AL_FITR("عيد الفطر", "Eid al-Fitr"), EID_AL_ADHA("عيد الأضحى", "Eid al-Adha"),
        HANAMI("موسم الساكورا", "Hanami"), SUMMER_MATSURI("مهرجان الصيف", "Summer matsuri"), HALLOWEEN("الهالوين", "Halloween"), WINTER("الشتاء ورأس السنة", "Winter & New Year");
        public final String ar, en;
        Season(String ar, String en) { this.ar = ar; this.en = en; }
        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
        public String label() { return com.group_finity.mascot.ui.Theme.t(ar, en); }
    }

    private static LocalDate cachedDay;
    private static Season cached = Season.NONE;

    private SeasonService() { }

    public static synchronized Season current() {
        LocalDate today = LocalDate.now();
        if (!today.equals(cachedDay)) { cachedDay = today; cached = compute(today); }
        String forced = RuntimeSettings.text("ForceSeason", "");
        if (!forced.isBlank()) {
            try { return Season.valueOf(forced.toUpperCase(java.util.Locale.ROOT)); } catch (IllegalArgumentException ignored) { }
        }
        return cached;
    }

    static Season compute(LocalDate day) {
        boolean islamic = RuntimeSettings.flag("IslamicSeasons", true);
        if (islamic) {
            try {
                HijrahDate h = HijrahDate.from(day).plus((long) RuntimeSettings.number("HijriAdjustDays", 0, -2, 2), java.time.temporal.ChronoUnit.DAYS);
                int month = h.get(ChronoField.MONTH_OF_YEAR), d = h.get(ChronoField.DAY_OF_MONTH);
                if (month == 9) return Season.RAMADAN;
                if (month == 10 && d <= 3) return Season.EID_AL_FITR;
                if (month == 12 && d >= 10 && d <= 13) return Season.EID_AL_ADHA;
            } catch (RuntimeException outOfRange) {
                // HijrahChronology covers 1300-1600 AH; outside that range Islamic seasons are skipped.
            }
        }
        if (!RuntimeSettings.flag("WorldSeasons", true)) return Season.NONE;
        MonthDay md = MonthDay.from(day);
        if (between(md, MonthDay.of(3, 25), MonthDay.of(4, 20))) return Season.HANAMI;
        if (between(md, MonthDay.of(7, 20), MonthDay.of(8, 20))) return Season.SUMMER_MATSURI;
        if (between(md, MonthDay.of(10, 24), MonthDay.of(10, 31))) return Season.HALLOWEEN;
        if (!md.isBefore(MonthDay.of(12, 18)) || !md.isAfter(MonthDay.of(1, 6))) return Season.WINTER;
        return Season.NONE;
    }

    private static boolean between(MonthDay md, MonthDay from, MonthDay to) { return !md.isBefore(from) && !md.isAfter(to); }

    /** Today's Hijri date as text, e.g. "12 رمضان 1448". */
    public static String hijriToday() {
        try {
            HijrahDate h = HijrahDate.from(LocalDate.now()).plus((long) RuntimeSettings.number("HijriAdjustDays", 0, -2, 2), java.time.temporal.ChronoUnit.DAYS);
            int month = h.get(ChronoField.MONTH_OF_YEAR);
            String[] ar = {"محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"};
            String[] en = {"Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhu al-Qadah", "Dhu al-Hijjah"};
            return h.get(ChronoField.DAY_OF_MONTH) + " " + com.group_finity.mascot.ui.Theme.t(ar[month - 1], en[month - 1]) + " " + h.get(ChronoField.YEAR);
        } catch (RuntimeException ex) {
            return "";
        }
    }

    public static boolean ramadan() { return current() == Season.RAMADAN; }
}
