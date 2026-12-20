package org.delcom.ifs25039springbootjam.domain.time;

import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Penyelaras waktu rapat lintas zona (WIB, WITA, WIT, ASEAN, & internasional)
 * serta pencari otomatis rentang "Jam Emas" (09:00-16:00 aktif bersama).
 */
public final class MeetingZoneAligner {

    public static final int WORK_START_HOUR = 9;
    public static final int WORK_END_HOUR = 16;

    private static final Map<String, String> FRIENDLY_LABELS = Map.of(
            "Asia/Jakarta", "Jakarta / Medan (WIB)",
            "Asia/Makassar", "Makassar / Bali (WITA)",
            "Asia/Jayapura", "Jayapura (WIT)",
            "Asia/Singapore", "Singapura / KL (SGT)",
            "Asia/Seoul", "Seoul (KST)",
            "Asia/Tokyo", "Tokyo (JST)",
            "Asia/Kolkata", "Kolkata / India (IST)",
            "Asia/Dubai", "Dubai (GST)",
            "Europe/London", "London (GMT/BST)",
            "America/New_York", "New York (EST/EDT)"
    );

    public record ZoneComparison(
            String zoneId,
            String displayName,
            LocalTime localTime,
            String dayShiftLabel,
            boolean inWorkHours) {
    }

    public record GoldenHourRange(LocalTime startInBase, LocalTime endInBase) {
    }

    public record AlignmentReport(
            List<ZoneComparison> comparisons,
            List<GoldenHourRange> goldenRanges) {
    }

    private MeetingZoneAligner() {
    }

    public static String friendlyName(String zoneId) {
        return FRIENDLY_LABELS.getOrDefault(zoneId, zoneId);
    }

    public static AlignmentReport align(String baseZoneId, LocalDateTime baseDateTime, List<String> targetZoneIds)
            throws ValidationException {
        if (baseDateTime == null) {
            throw new ValidationException("Jam acuan rapat wajib diisi");
        }
        ZoneId baseZone = TimezoneWhitelist.requireAllowed(baseZoneId, "Kota acuan");
        Set<String> uniqueZones = new LinkedHashSet<>();
        uniqueZones.add(baseZoneId);
        if (targetZoneIds != null) {
            for (String z : targetZoneIds) {
                TimezoneWhitelist.requireAllowed(z, "Kota pembanding");
                uniqueZones.add(z);
            }
        }

        ZonedDateTime baseZdt = ZonedDateTime.of(baseDateTime, baseZone);
        LocalDate baseDate = baseDateTime.toLocalDate();
        List<ZoneComparison> comparisons = new ArrayList<>();
        for (String zoneId : uniqueZones) {
            ZonedDateTime converted = baseZdt.withZoneSameInstant(ZoneId.of(zoneId));
            long dayDiff = converted.toLocalDate().toEpochDay() - baseDate.toEpochDay();
            String shiftLabel = dayDiff == 0 ? "Hari sama" : (dayDiff > 0 ? "+" + dayDiff + " hari" : dayDiff + " hari");
            int hour = converted.getHour();
            boolean inWork = hour >= WORK_START_HOUR && hour <= WORK_END_HOUR;
            comparisons.add(new ZoneComparison(zoneId, friendlyName(zoneId), converted.toLocalTime(), shiftLabel, inWork));
        }

        List<GoldenHourRange> goldenRanges = findGoldenHourRanges(baseZone, baseDate, List.copyOf(uniqueZones));
        return new AlignmentReport(comparisons, goldenRanges);
    }

    private static List<GoldenHourRange> findGoldenHourRanges(ZoneId baseZone, LocalDate date, List<String> zones) {
        List<GoldenHourRange> ranges = new ArrayList<>();
        Integer startHour = null;
        for (int h = 0; h < 24; h++) {
            ZonedDateTime candidate = ZonedDateTime.of(date, LocalTime.of(h, 0), baseZone);
            boolean allInWindow = isGoldenForAll(candidate, zones);
            if (allInWindow && startHour == null) {
                startHour = h;
            } else if (!allInWindow && startHour != null) {
                ranges.add(new GoldenHourRange(LocalTime.of(startHour, 0), LocalTime.of(h - 1, 0)));
                startHour = null;
            }
        }
        return ranges;
    }

    private static boolean isGoldenForAll(ZonedDateTime instantInBase, List<String> zones) {
        for (String zoneId : zones) {
            int localHour = instantInBase.withZoneSameInstant(ZoneId.of(zoneId)).getHour();
            if (localHour < WORK_START_HOUR || localHour > WORK_END_HOUR) {
                return false;
            }
        }
        return true;
    }
}
