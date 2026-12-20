package org.delcom.ifs25039springbootjam.domain.time;

import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;

import java.time.ZoneId;
import java.util.List;
import java.util.Set;

/** Daftar zona waktu IANA yang diizinkan pada aplikasi Jam Saya. */
public final class TimezoneWhitelist {

    private static final List<String> ALLOWED_LIST = List.of(
            "Asia/Jakarta",
            "Asia/Makassar",
            "Asia/Jayapura",
            "Asia/Singapore",
            "Asia/Seoul",
            "Asia/Tokyo",
            "Asia/Kolkata",
            "Asia/Dubai",
            "Europe/London",
            "America/New_York"
    );

    private static final Set<String> ALLOWED_SET = Set.copyOf(ALLOWED_LIST);

    private TimezoneWhitelist() {
    }

    public static List<String> zones() {
        return ALLOWED_LIST;
    }

    public static boolean isAllowed(String zoneId) {
        return zoneId != null && ALLOWED_SET.contains(zoneId);
    }

    public static ZoneId requireAllowed(String zoneId, String fieldName) throws ValidationException {
        if (!isAllowed(zoneId)) {
            throw new ValidationException(fieldName + " harus dipilih dari daftar zona waktu yang tersedia");
        }
        return ZoneId.of(zoneId);
    }
}
