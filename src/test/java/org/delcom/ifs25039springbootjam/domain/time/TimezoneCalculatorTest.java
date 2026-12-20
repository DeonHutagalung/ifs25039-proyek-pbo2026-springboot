package org.delcom.ifs25039springbootjam.domain.time;

import org.delcom.ifs25039springbootjam.domain.entity.SeverityLevel;
import org.delcom.ifs25039springbootjam.domain.entity.ShiftDirection;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.entity.TripKind;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Menguji whitelist zona waktu, aritmetika integer, DST, dan contoh uji wajib. */
class TimezoneCalculatorTest {

    @Test
    void whitelistValidatesAllowedZones() throws Exception {
        assertThat(TimezoneWhitelist.zones()).contains("Asia/Jakarta", "Asia/Seoul", "Asia/Kolkata", "Europe/London");
        assertThat(TimezoneWhitelist.isAllowed("Asia/Jakarta")).isTrue();
        assertThat(TimezoneWhitelist.isAllowed("Mars/Olympus")).isFalse();
        assertThat(TimezoneWhitelist.isAllowed(null)).isFalse();
        assertThat(TimezoneWhitelist.requireAllowed("Asia/Tokyo", "Asal").getId()).isEqualTo("Asia/Tokyo");
        assertThatThrownBy(() -> TimezoneWhitelist.requireAllowed("Invalid/Zone", "Tujuan"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Tujuan");
    }

    @Test
    void requiredExamplesMatchExactSpecification() {
        LocalDateTime winterDepart = LocalDateTime.of(2026, 1, 15, 8, 0);
        LocalDateTime winterArrive = LocalDateTime.of(2026, 1, 15, 18, 0);

        // 1. Medan (Asia/Jakarta) ke Seoul (Asia/Seoul) = +2 jam, EAST, LOW, 2 hari
        Trip medanSeoul = travel("Asia/Jakarta", "Asia/Seoul", winterDepart, winterArrive);
        TimezoneCalculation c1 = TimezoneCalculator.calculate(medanSeoul);
        assertThat(c1.offsetMinutes()).isEqualTo(120);
        assertThat(c1.direction()).isEqualTo(ShiftDirection.EAST);
        assertThat(c1.hoursCeil()).isEqualTo(2);
        assertThat(c1.severity()).isEqualTo(SeverityLevel.LOW);
        assertThat(c1.recoveryDays()).isEqualTo(2);

        // 2. London ke Kolkata (musim dingin, GMT+0 -> IST+5:30) = +5,5 jam jadi 6, EAST, HIGH, 6 hari
        Trip londonKolkata = travel("Europe/London", "Asia/Kolkata", winterDepart, winterArrive);
        TimezoneCalculation c2 = TimezoneCalculator.calculate(londonKolkata);
        assertThat(c2.offsetMinutes()).isEqualTo(330);
        assertThat(c2.direction()).isEqualTo(ShiftDirection.EAST);
        assertThat(c2.hoursCeil()).isEqualTo(6);
        assertThat(c2.severity()).isEqualTo(SeverityLevel.HIGH);
        assertThat(c2.recoveryDays()).isEqualTo(6);

        // 3. Jakarta ke Kolkata = -1,5 jam jadi 2, WEST, LOW, 2 hari
        Trip jakartaKolkata = travel("Asia/Jakarta", "Asia/Kolkata", winterDepart, winterArrive);
        TimezoneCalculation c3 = TimezoneCalculator.calculate(jakartaKolkata);
        assertThat(c3.offsetMinutes()).isEqualTo(-90);
        assertThat(c3.direction()).isEqualTo(ShiftDirection.WEST);
        assertThat(c3.hoursCeil()).isEqualTo(2);
        assertThat(c3.severity()).isEqualTo(SeverityLevel.LOW);
        assertThat(c3.recoveryDays()).isEqualTo(2);
    }

    @Test
    void respectsDstAtArrivalInstantAndHandlesNightShiftAndCap() {
        // Musim panas: London BST (+01:00) ke Kolkata (+05:30) = +4,5 jam -> ceil 5 -> MEDIUM, 5 hari
        Trip summerLondonKolkata = travel("Europe/London", "Asia/Kolkata",
                LocalDateTime.of(2026, 7, 15, 8, 0),
                LocalDateTime.of(2026, 7, 15, 20, 0));
        TimezoneCalculation summerCalc = TimezoneCalculator.calculate(summerLondonKolkata);
        assertThat(summerCalc.offsetMinutes()).isEqualTo(270);
        assertThat(summerCalc.hoursCeil()).isEqualTo(5);
        assertThat(summerCalc.severity()).isEqualTo(SeverityLevel.MEDIUM);
        assertThat(summerCalc.recoveryDays()).isEqualTo(5);

        // Night shift negatif -6 jam: WEST, HIGH, ceil(6*67/100) = 5 hari
        Trip nightShift = new Trip(1, 1, "Shift", TripKind.NIGHT_SHIFT, "Asia/Jakarta", "Asia/Jakarta",
                LocalDateTime.of(2026, 1, 15, 22, 0), LocalDateTime.of(2026, 1, 16, 6, 0),
                LocalTime.of(22, 0), LocalTime.of(6, 0), -6, null, LocalDateTime.now());
        TimezoneCalculation shiftCalc = TimezoneCalculator.calculate(nightShift);
        assertThat(shiftCalc.offsetMinutes()).isEqualTo(-360);
        assertThat(shiftCalc.direction()).isEqualTo(ShiftDirection.WEST);
        assertThat(shiftCalc.severity()).isEqualTo(SeverityLevel.HIGH);
        assertThat(shiftCalc.recoveryDays()).isEqualTo(5);

        // Zero offset dan batas maksimum 14 hari
        TimezoneCalculation zero = TimezoneCalculator.fromOffsetMinutes(0);
        assertThat(zero.direction()).isEqualTo(ShiftDirection.NONE);
        assertThat(zero.hoursCeil()).isEqualTo(0);
        assertThat(zero.severity()).isEqualTo(SeverityLevel.LOW);
        assertThat(zero.recoveryDays()).isEqualTo(0);

        TimezoneCalculation eastCap = TimezoneCalculator.fromOffsetMinutes(18 * 60);
        assertThat(eastCap.recoveryDays()).isEqualTo(14);
        TimezoneCalculation westCap = TimezoneCalculator.fromOffsetMinutes(-24 * 60);
        assertThat(westCap.recoveryDays()).isEqualTo(14);
    }

    private static Trip travel(String origin, String dest, LocalDateTime depart, LocalDateTime arrive) {
        return new Trip(1, 1, "Rencana", TripKind.TRAVEL, origin, dest, depart, arrive,
                LocalTime.of(22, 0), LocalTime.of(6, 0), null, null, depart);
    }
}
