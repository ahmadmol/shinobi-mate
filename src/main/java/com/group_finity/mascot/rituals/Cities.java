package com.group_finity.mascot.rituals;

import java.util.List;

/** Built-in places for offline prayer times. Users can also enter coordinates manually. */
public final class Cities {
    public record City(String id, String ar, String en, double lat, double lng, String zone, PrayerTimes.Method method) {
        public String label() { return com.group_finity.mascot.ui.Theme.t(ar, en); }
        @Override public String toString() { return label(); }
    }

    private Cities() { }

    public static final List<City> ALL = List.of(
            c("makkah", "مكة المكرمة", "Makkah", 21.4225, 39.8262, "Asia/Riyadh", PrayerTimes.Method.UMM_AL_QURA),
            c("madinah", "المدينة المنورة", "Madinah", 24.4672, 39.6111, "Asia/Riyadh", PrayerTimes.Method.UMM_AL_QURA),
            c("riyadh", "الرياض", "Riyadh", 24.7136, 46.6753, "Asia/Riyadh", PrayerTimes.Method.UMM_AL_QURA),
            c("jeddah", "جدة", "Jeddah", 21.4858, 39.1925, "Asia/Riyadh", PrayerTimes.Method.UMM_AL_QURA),
            c("dammam", "الدمام", "Dammam", 26.4207, 50.0888, "Asia/Riyadh", PrayerTimes.Method.UMM_AL_QURA),
            c("kuwait", "الكويت", "Kuwait City", 29.3759, 47.9774, "Asia/Kuwait", PrayerTimes.Method.KUWAIT),
            c("doha", "الدوحة", "Doha", 25.2854, 51.5310, "Asia/Qatar", PrayerTimes.Method.QATAR),
            c("dubai", "دبي", "Dubai", 25.2048, 55.2708, "Asia/Dubai", PrayerTimes.Method.DUBAI),
            c("abudhabi", "أبوظبي", "Abu Dhabi", 24.4539, 54.3773, "Asia/Dubai", PrayerTimes.Method.DUBAI),
            c("manama", "المنامة", "Manama", 26.2285, 50.5860, "Asia/Bahrain", PrayerTimes.Method.UMM_AL_QURA),
            c("muscat", "مسقط", "Muscat", 23.5880, 58.3829, "Asia/Muscat", PrayerTimes.Method.MWL),
            c("sanaa", "صنعاء", "Sanaa", 15.3694, 44.1910, "Asia/Aden", PrayerTimes.Method.MWL),
            c("aden", "عدن", "Aden", 12.7855, 45.0187, "Asia/Aden", PrayerTimes.Method.MWL),
            c("amman", "عمّان", "Amman", 31.9539, 35.9106, "Asia/Amman", PrayerTimes.Method.JORDAN),
            c("jerusalem", "القدس", "Jerusalem", 31.7683, 35.2137, "Asia/Jerusalem", PrayerTimes.Method.JORDAN),
            c("gaza", "غزة", "Gaza", 31.5017, 34.4668, "Asia/Gaza", PrayerTimes.Method.EGYPT),
            c("ramallah", "رام الله", "Ramallah", 31.9038, 35.2034, "Asia/Hebron", PrayerTimes.Method.JORDAN),
            c("damascus", "دمشق", "Damascus", 33.5138, 36.2765, "Asia/Damascus", PrayerTimes.Method.EGYPT),
            c("aleppo", "حلب", "Aleppo", 36.2021, 37.1343, "Asia/Damascus", PrayerTimes.Method.EGYPT),
            c("beirut", "بيروت", "Beirut", 33.8938, 35.5018, "Asia/Beirut", PrayerTimes.Method.MWL),
            c("baghdad", "بغداد", "Baghdad", 33.3152, 44.3661, "Asia/Baghdad", PrayerTimes.Method.MWL),
            c("basra", "البصرة", "Basra", 30.5085, 47.7804, "Asia/Baghdad", PrayerTimes.Method.MWL),
            c("erbil", "أربيل", "Erbil", 36.1911, 44.0092, "Asia/Baghdad", PrayerTimes.Method.MWL),
            c("cairo", "القاهرة", "Cairo", 30.0444, 31.2357, "Africa/Cairo", PrayerTimes.Method.EGYPT),
            c("alexandria", "الإسكندرية", "Alexandria", 31.2001, 29.9187, "Africa/Cairo", PrayerTimes.Method.EGYPT),
            c("khartoum", "الخرطوم", "Khartoum", 15.5007, 32.5599, "Africa/Khartoum", PrayerTimes.Method.EGYPT),
            c("tripoli", "طرابلس (ليبيا)", "Tripoli (Libya)", 32.8872, 13.1913, "Africa/Tripoli", PrayerTimes.Method.EGYPT),
            c("tunis", "تونس", "Tunis", 36.8065, 10.1815, "Africa/Tunis", PrayerTimes.Method.TUNISIA),
            c("algiers", "الجزائر", "Algiers", 36.7538, 3.0588, "Africa/Algiers", PrayerTimes.Method.ALGERIA),
            c("rabat", "الرباط", "Rabat", 34.0209, -6.8416, "Africa/Casablanca", PrayerTimes.Method.MOROCCO),
            c("casablanca", "الدار البيضاء", "Casablanca", 33.5731, -7.5898, "Africa/Casablanca", PrayerTimes.Method.MOROCCO),
            c("nouakchott", "نواكشوط", "Nouakchott", 18.0735, -15.9582, "Africa/Nouakchott", PrayerTimes.Method.MWL),
            c("mogadishu", "مقديشو", "Mogadishu", 2.0469, 45.3182, "Africa/Mogadishu", PrayerTimes.Method.MWL),
            c("djibouti", "جيبوتي", "Djibouti", 11.5880, 43.1450, "Africa/Djibouti", PrayerTimes.Method.MWL),
            c("istanbul", "إسطنبول", "Istanbul", 41.0082, 28.9784, "Europe/Istanbul", PrayerTimes.Method.TURKEY),
            c("ankara", "أنقرة", "Ankara", 39.9334, 32.8597, "Europe/Istanbul", PrayerTimes.Method.TURKEY),
            c("karachi", "كراتشي", "Karachi", 24.8607, 67.0011, "Asia/Karachi", PrayerTimes.Method.KARACHI),
            c("lahore", "لاهور", "Lahore", 31.5204, 74.3587, "Asia/Karachi", PrayerTimes.Method.KARACHI),
            c("islamabad", "إسلام آباد", "Islamabad", 33.6844, 73.0479, "Asia/Karachi", PrayerTimes.Method.KARACHI),
            c("dhaka", "دكا", "Dhaka", 23.8103, 90.4125, "Asia/Dhaka", PrayerTimes.Method.KARACHI),
            c("delhi", "دلهي", "Delhi", 28.6139, 77.2090, "Asia/Kolkata", PrayerTimes.Method.KARACHI),
            c("jakarta", "جاكرتا", "Jakarta", -6.2088, 106.8456, "Asia/Jakarta", PrayerTimes.Method.SINGAPORE),
            c("kualalumpur", "كوالالمبور", "Kuala Lumpur", 3.1390, 101.6869, "Asia/Kuala_Lumpur", PrayerTimes.Method.SINGAPORE),
            c("singapore", "سنغافورة", "Singapore", 1.3521, 103.8198, "Asia/Singapore", PrayerTimes.Method.SINGAPORE),
            c("london", "لندن", "London", 51.5074, -0.1278, "Europe/London", PrayerTimes.Method.MWL),
            c("paris", "باريس", "Paris", 48.8566, 2.3522, "Europe/Paris", PrayerTimes.Method.FRANCE),
            c("berlin", "برلين", "Berlin", 52.5200, 13.4050, "Europe/Berlin", PrayerTimes.Method.MWL),
            c("amsterdam", "أمستردام", "Amsterdam", 52.3676, 4.9041, "Europe/Amsterdam", PrayerTimes.Method.MWL),
            c("brussels", "بروكسل", "Brussels", 50.8503, 4.3517, "Europe/Brussels", PrayerTimes.Method.MWL),
            c("stockholm", "ستوكهولم", "Stockholm", 59.3293, 18.0686, "Europe/Stockholm", PrayerTimes.Method.MWL),
            c("newyork", "نيويورك", "New York", 40.7128, -74.0060, "America/New_York", PrayerTimes.Method.ISNA),
            c("toronto", "تورونتو", "Toronto", 43.6532, -79.3832, "America/Toronto", PrayerTimes.Method.ISNA),
            c("chicago", "شيكاغو", "Chicago", 41.8781, -87.6298, "America/Chicago", PrayerTimes.Method.ISNA),
            c("losangeles", "لوس أنجلوس", "Los Angeles", 34.0522, -118.2437, "America/Los_Angeles", PrayerTimes.Method.ISNA),
            c("sydney", "سيدني", "Sydney", -33.8688, 151.2093, "Australia/Sydney", PrayerTimes.Method.MWL),
            c("tokyo", "طوكيو", "Tokyo", 35.6762, 139.6503, "Asia/Tokyo", PrayerTimes.Method.MWL));

    private static City c(String id, String ar, String en, double lat, double lng, String zone, PrayerTimes.Method method) {
        return new City(id, ar, en, lat, lng, zone, method);
    }

    public static City byId(String id) {
        for (City c : ALL) if (c.id().equals(id)) return c;
        return null;
    }
}
