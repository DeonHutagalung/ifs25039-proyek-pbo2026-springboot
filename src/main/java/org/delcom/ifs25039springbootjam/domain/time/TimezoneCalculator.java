package org.delcom.ifs25039springbootjam.domain.time;

import org.delcom.ifs25039springbootjam.domain.entity.SeverityLevel;
import org.delcom.ifs25039springbootjam.domain.entity.ShiftDirection;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.entity.TripKind;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

/**
 * Kalkulator zona waktu dan estimasi adaptasi sirkadian berbasis aritmetika integer.
 * Menggunakan java.time (ZoneId, ZonedDateTime, ZoneRules) untuk menghormati DST.
 */
public final class TimezoneCalculator {

    private static final int MINUTES_PER_HOUR = 60;
    private static final int MAX_RECOVERY_DAYS = 14;
    private static final int WEST_FACTOR_PERCENT = 67;

    private TimezoneCalculator() {
    }

    public static TimezoneCalculation calculate(Trip trip) {
        int offsetMinutes;
        if (trip.getKind() == TripKind.NIGHT_SHIFT) {
            offsetMinutes = trip.getShiftHours() * MINUTES_PER_HOUR;
        } else {
            ZoneId originZone = ZoneId.of(trip.getOriginZone());
            ZoneId destZone = ZoneId.of(trip.getDestZone());
            Instant arriveInstant = ZonedDateTime.of(trip.getArriveAt(), destZone).toInstant();
            ZoneOffset originOffset = originZone.getRules().getOffset(arriveInstant);
            ZoneOffset destOffset = destZone.getRules().getOffset(arriveInstant);
            offsetMinutes = (destOffset.getTotalSeconds() - originOffset.getTotalSeconds()) / MINUTES_PER_HOUR;
        }
        return fromOffsetMinutes(offsetMinutes);
    }

    public static TimezoneCalculation fromOffsetMinutes(int offsetMinutes) {
        ShiftDirection direction = directionFor(offsetMinutes);
        int absMinutes = Math.abs(offsetMinutes);
        int hoursCeil = absMinutes == 0 ? 0 : (absMinutes + MINUTES_PER_HOUR - 1) / MINUTES_PER_HOUR;
        SeverityLevel severity = severityFor(hoursCeil);
        int recoveryDays = recoveryDaysFor(hoursCeil, direction);
        return new TimezoneCalculation(offsetMinutes, direction, hoursCeil, severity, recoveryDays);
    }

    private static ShiftDirection directionFor(int offsetMinutes) {
        if (offsetMinutes > 0) {
            return ShiftDirection.EAST;
        }
        if (offsetMinutes < 0) {
            return ShiftDirection.WEST;
        }
        return ShiftDirection.NONE;
    }

    private static SeverityLevel severityFor(int hoursCeil) {
        if (hoursCeil <= 2) {
            return SeverityLevel.LOW;
        }
        if (hoursCeil <= 5) {
            return SeverityLevel.MEDIUM;
        }
        return SeverityLevel.HIGH;
    }

    private static int recoveryDaysFor(int hoursCeil, ShiftDirection direction) {
        if (direction == ShiftDirection.NONE) {
            return 0;
        }
        if (direction == ShiftDirection.EAST) {
            return Math.min(MAX_RECOVERY_DAYS, hoursCeil);
        }
        int westCeil = (hoursCeil * WEST_FACTOR_PERCENT + 99) / 100;
        return Math.min(MAX_RECOVERY_DAYS, westCeil);
    }
}
