package org.delcom.ifs25039springbootjam.domain.time;

import org.delcom.ifs25039springbootjam.domain.entity.AdaptationStep;
import org.delcom.ifs25039springbootjam.domain.entity.StepType;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.entity.TripKind;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Menguji seluruh aturan validasi AdaptationStep (SLEEP, CAFFEINE, LIGHT). */
class AdaptationStepValidatorTest {

    private final Trip trip = new Trip(1, 1, "Medan - Seoul", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
            LocalDateTime.of(2026, 2, 1, 8, 0), LocalDateTime.of(2026, 2, 1, 17, 0),
            LocalTime.of(22, 0), LocalTime.of(6, 0), null, null, LocalDateTime.of(2026, 2, 1, 7, 0));

    @Test
    void noteValidationHandlesOptionalRequiredAndLength() throws Exception {
        assertThat(AdaptationStepValidator.validateAndCleanNote(null, false)).isEmpty();
        assertThat(AdaptationStepValidator.validateAndCleanNote("   ", false)).isEmpty();
        assertThat(AdaptationStepValidator.validateAndCleanNote("  Minum air  ", true)).isEqualTo("Minum air");
        assertThatThrownBy(() -> AdaptationStepValidator.validateAndCleanNote(null, true))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> AdaptationStepValidator.validateAndCleanNote("  ", true))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> AdaptationStepValidator.validateAndCleanNote("a".repeat(501), false))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void rejectsInvalidDayTypeAndTime() {
        assertThatThrownBy(() -> AdaptationStepValidator.validateStep(trip, List.of(), 0, StepType.SLEEP, LocalTime.of(22, 0)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> AdaptationStepValidator.validateStep(trip, List.of(), 8, StepType.SLEEP, LocalTime.of(22, 0)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> AdaptationStepValidator.validateStep(trip, List.of(), 1, null, LocalTime.of(22, 0)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> AdaptationStepValidator.validateStep(trip, List.of(), 1, StepType.SLEEP, null))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void enforcesMaxOneSleepAndChecksExistingCaffeineAndLight() {
        AdaptationStep day1Sleep = step(1, StepType.SLEEP, LocalTime.of(22, 0));
        AdaptationStep day2Light = step(2, StepType.LIGHT, LocalTime.of(23, 0));

        // Duplikat SLEEP di hari 1 ditolak
        assertThatThrownBy(() -> AdaptationStepValidator.validateStep(
                trip, List.of(day1Sleep), 1, StepType.SLEEP, LocalTime.of(23, 0)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Maksimum 1 langkah SLEEP");

        // SLEEP hari 1 ditolak jika sudah ada CAFFEINE < 6 jam sebelumnya
        AdaptationStep day1LateCaffeine = step(1, StepType.CAFFEINE, LocalTime.of(19, 0));
        assertThatThrownBy(() -> AdaptationStepValidator.validateStep(
                trip, List.of(day1LateCaffeine, day2Light), 1, StepType.SLEEP, LocalTime.of(22, 0)))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Kafein terlalu dekat dengan waktu tidur");

        // SLEEP hari 1 ditolak jika sudah ada LIGHT di dalam jendela tidur
        AdaptationStep day1BadLight = step(1, StepType.LIGHT, LocalTime.of(2, 0));
        assertThatThrownBy(() -> AdaptationStepValidator.validateStep(
                trip, List.of(day1BadLight), 1, StepType.SLEEP, LocalTime.of(22, 0)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("jendela tidur");

        // SLEEP hari 1 valid jika CAFFEINE >= 6 jam dan LIGHT di luar jendela tidur (langkah hari 2 tidak memengaruhi)
        AdaptationStep day1EarlyCaffeine = step(1, StepType.CAFFEINE, LocalTime.of(15, 0));
        AdaptationStep day1MorningLight = step(1, StepType.LIGHT, LocalTime.of(7, 0));
        assertThatCode(() -> AdaptationStepValidator.validateStep(
                trip, List.of(day1EarlyCaffeine, day1MorningLight, day2Light), 1, StepType.SLEEP, LocalTime.of(22, 0)))
                .doesNotThrowAnyException();
    }

    @Test
    void enforcesCaffeineSixHourRuleAndLightSleepWindow() {
        AdaptationStep sleepMidnightPlus = step(1, StepType.SLEEP, LocalTime.of(1, 0));

        // CAFFEINE tanpa SLEEP pada hari itu diizinkan
        assertThatCode(() -> AdaptationStepValidator.validateStep(
                trip, List.of(), 1, StepType.CAFFEINE, LocalTime.of(20, 0)))
                .doesNotThrowAnyException();

        // CAFFEINE 20:00 vs SLEEP 01:00 = 5 jam -> ditolak
        assertThatThrownBy(() -> AdaptationStepValidator.validateStep(
                trip, List.of(sleepMidnightPlus), 1, StepType.CAFFEINE, LocalTime.of(20, 0)))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Kafein terlalu dekat dengan waktu tidur");

        // CAFFEINE 19:00 vs SLEEP 01:00 = 6 jam -> diterima
        assertThatCode(() -> AdaptationStepValidator.validateStep(
                trip, List.of(sleepMidnightPlus), 1, StepType.CAFFEINE, LocalTime.of(19, 0)))
                .doesNotThrowAnyException();

        // LIGHT tanpa SLEEP memakai usualSleepTime (22:00..06:00)
        assertThatThrownBy(() -> AdaptationStepValidator.validateStep(
                trip, List.of(), 1, StepType.LIGHT, LocalTime.of(23, 0)))
                .isInstanceOf(ValidationException.class);
        assertThatCode(() -> AdaptationStepValidator.validateStep(
                trip, List.of(), 1, StepType.LIGHT, LocalTime.of(6, 0)))
                .doesNotThrowAnyException();

        // LIGHT dengan SLEEP di 01:00 (jendela 01:00..09:00)
        assertThatThrownBy(() -> AdaptationStepValidator.validateStep(
                trip, List.of(sleepMidnightPlus), 1, StepType.LIGHT, LocalTime.of(4, 0)))
                .isInstanceOf(ValidationException.class);
        assertThatCode(() -> AdaptationStepValidator.validateStep(
                trip, List.of(sleepMidnightPlus), 1, StepType.LIGHT, LocalTime.of(9, 0)))
                .doesNotThrowAnyException();
    }

    private static AdaptationStep step(int day, StepType type, LocalTime time) {
        return new AdaptationStep(1, 1, 1, day, type, time, "catatan", false, null, LocalDateTime.now());
    }
}
