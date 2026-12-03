package com.group_finity.mascot.rituals;

import com.group_finity.mascot.brain.CompanionEventBus;
import com.group_finity.mascot.seasons.SeasonService;
import com.group_finity.mascot.settings.RuntimeSettings;
import com.group_finity.mascot.ui.Theme;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

/**
 * Prayer reminders: an optional heads-up before each prayer, a reminder at prayer time
 * (HIGH priority: never deferred by focus sessions), and Ramadan suhoor/iftar messages.
 * Settings keys: PrayerTimesEnabled, PrayerCity, PrayerLat, PrayerLng, PrayerZone, PrayerMethod,
 * PrayerAsr, PrayerHighLatitude, PrayerOffset.&lt;PRAYER&gt;, PrayerPreAlertMinutes, PrayerSound, AdhanSoundFile.
 */
public final class PrayerService {
    public record Place(String label, double lat, double lng, ZoneId zone) { }

    private static final Logger log = Logger.getLogger(PrayerService.class.getName());
    private static final Set<String> fired = new HashSet<>();
    private static LocalDate firedDay;
    private static long nextCheck;
    private static String cacheKey = "";
    private static Map<PrayerTimes.Prayer, LocalTime> cache = Map.of();

    private PrayerService() { }

    public static boolean enabled() { return RuntimeSettings.flag("PrayerTimesEnabled", false); }

    public static Place place() {
        Cities.City city = Cities.byId(RuntimeSettings.text("PrayerCity", "makkah"));
        if (city != null && !"custom".equals(RuntimeSettings.text("PrayerCity", "makkah"))) return new Place(city.label(), city.lat(), city.lng(), ZoneId.of(city.zone()));
        ZoneId zone;
        try { zone = ZoneId.of(RuntimeSettings.text("PrayerZone", ZoneId.systemDefault().getId())); } catch (RuntimeException ex) { zone = ZoneId.systemDefault(); }
        return new Place(Theme.t("موقع مخصص", "Custom location"), RuntimeSettings.number("PrayerLat", 21.4225, -66, 66), RuntimeSettings.number("PrayerLng", 39.8262, -180, 180), zone);
    }

    public static PrayerTimes.Method method() {
        try { return PrayerTimes.Method.valueOf(RuntimeSettings.text("PrayerMethod", defaultMethod().name())); }
        catch (IllegalArgumentException ex) { return defaultMethod(); }
    }

    private static PrayerTimes.Method defaultMethod() {
        Cities.City city = Cities.byId(RuntimeSettings.text("PrayerCity", "makkah"));
        return city == null ? PrayerTimes.Method.MWL : city.method();
    }

    /** Today's times at the configured place, in the place's time zone. Cached per day and settings. */
    public static synchronized Map<PrayerTimes.Prayer, LocalTime> today() {
        Place p = place();
        LocalDate day = LocalDate.now(p.zone());
        PrayerTimes.Method m = method();
        PrayerTimes.Asr asr = "HANAFI".equals(RuntimeSettings.text("PrayerAsr", "STANDARD")) ? PrayerTimes.Asr.HANAFI : PrayerTimes.Asr.STANDARD;
        PrayerTimes.HighLatitude rule;
        try { rule = PrayerTimes.HighLatitude.valueOf(RuntimeSettings.text("PrayerHighLatitude", "ANGLE_BASED")); } catch (IllegalArgumentException ex) { rule = PrayerTimes.HighLatitude.ANGLE_BASED; }
        Map<PrayerTimes.Prayer, Integer> offsets = new EnumMap<>(PrayerTimes.Prayer.class);
        StringBuilder key = new StringBuilder(day + "|" + p + "|" + m + "|" + asr + "|" + rule + "|" + SeasonService.ramadan());
        for (PrayerTimes.Prayer prayer : PrayerTimes.Prayer.values()) {
            int offset = (int) RuntimeSettings.number("PrayerOffset." + prayer.name(), 0, -30, 30);
            offsets.put(prayer, offset);
            key.append('|').append(offset);
        }
        if (!key.toString().equals(cacheKey)) {
            cache = PrayerTimes.compute(day, p.lat(), p.lng(), p.zone(), m, asr, rule, SeasonService.ramadan(), offsets);
            cacheKey = key.toString();
        }
        return cache;
    }

    /** Next prayer (not sunrise) after now, with its zoned time; null if none today. */
    public static Map.Entry<PrayerTimes.Prayer, ZonedDateTime> next() {
        Place p = place();
        ZonedDateTime now = ZonedDateTime.now(p.zone());
        for (var e : today().entrySet()) {
            if (!e.getKey().isPrayer() || e.getValue() == null) continue;
            ZonedDateTime at = ZonedDateTime.of(now.toLocalDate(), e.getValue(), p.zone());
            if (at.isAfter(now)) return Map.entry(e.getKey(), at);
        }
        return null;
    }

    /** Engine thread; checks twice a minute. */
    public static void tick() {
        long t = System.nanoTime() / 1_000_000L;
        if (t < nextCheck) return;
        nextCheck = t + 20_000;
        if (!enabled()) return;
        Place p = place();
        ZonedDateTime now = ZonedDateTime.now(p.zone());
        if (!now.toLocalDate().equals(firedDay)) { firedDay = now.toLocalDate(); fired.clear(); }
        int pre = (int) RuntimeSettings.number("PrayerPreAlertMinutes", 10, 0, 60);
        boolean ramadan = SeasonService.ramadan() && RuntimeSettings.flag("RamadanMessages", true);
        for (var e : today().entrySet()) {
            PrayerTimes.Prayer prayer = e.getKey();
            if (e.getValue() == null) continue;
            ZonedDateTime at = ZonedDateTime.of(now.toLocalDate(), e.getValue(), p.zone());
            long minutes = java.time.Duration.between(now, at).toMinutes();
            long secondsAfter = java.time.Duration.between(at, now).getSeconds();
            if (prayer.isPrayer() && pre > 0 && minutes >= 0 && minutes < pre && once(prayer + ".pre")) {
                CompanionEventBus.post(Theme.t("بقي " + (minutes + 1) + " دقيقة على صلاة " + prayer.ar, (minutes + 1) + " minutes until " + prayer.en + " prayer"),
                        CompanionEventBus.Priority.HIGH, 9000, null, null, null, true);
            }
            if (prayer.isPrayer() && secondsAfter >= 0 && secondsAfter < 15 * 60 && once(prayer + ".now")) {
                String text = Theme.t("حان الآن موعد صلاة " + prayer.ar + " 🕌", "It's time for " + prayer.en + " prayer 🕌");
                if (ramadan && prayer == PrayerTimes.Prayer.MAGHRIB) text = Theme.t("حان موعد الإفطار! تقبّل الله صيامك 🌙", "It's iftar time! May your fast be accepted 🌙");
                CompanionEventBus.post(text, CompanionEventBus.Priority.URGENT, 12000, null, "HAPPY", null, true);
                playAdhan();
            }
            if (ramadan && prayer == PrayerTimes.Prayer.FAJR) {
                int suhoor = (int) RuntimeSettings.number("SuhoorAlertMinutes", 30, 0, 120);
                if (suhoor > 0 && minutes >= 0 && minutes < suhoor && once("suhoor")) {
                    CompanionEventBus.post(Theme.t("بقي " + (minutes + 1) + " دقيقة على الإمساك. لا تنسَ السحور 🌙", (minutes + 1) + " minutes until Fajr. Don't miss suhoor 🌙"),
                            CompanionEventBus.Priority.HIGH, 10000, null, null, null, true);
                }
            }
        }
    }

    private static boolean once(String key) { return fired.add(key); }

    /** Optional user-chosen adhan/notification sound (WAV). Never during do-not-disturb or mute. */
    private static void playAdhan() {
        if (!RuntimeSettings.flag("PrayerSound", false) || RuntimeSettings.flag("Mute", false) || com.group_finity.mascot.presence.PresenceService.hidden()) return;
        String file = RuntimeSettings.text("AdhanSoundFile", "").trim();
        if (file.isEmpty()) return;
        Thread player = new Thread(() -> {
            try (var stream = AudioSystem.getAudioInputStream(Path.of(file).toFile())) {
                if (!Files.isRegularFile(Path.of(file))) return;
                Clip clip = AudioSystem.getClip();
                clip.open(stream);
                clip.addLineListener(event -> { if (event.getType() == javax.sound.sampled.LineEvent.Type.STOP) clip.close(); });
                clip.start();
            } catch (Exception ex) {
                log.log(Level.WARNING, "Prayer sound could not be played", ex);
            }
        }, "ShinobiMate prayer sound");
        player.setDaemon(true);
        player.start();
    }
}
