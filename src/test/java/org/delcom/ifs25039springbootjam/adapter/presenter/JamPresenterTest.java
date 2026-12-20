package org.delcom.ifs25039springbootjam.adapter.presenter;

import org.delcom.ifs25039springbootjam.domain.entity.Chronotype;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.entity.TripKind;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneCalculator;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Menguji pemformatan seluruh teks kartu, selisih zona, waktu, dan pesan di JamPresenter. */
class JamPresenterTest {

    private final JamPresenter presenter = new JamPresenter();

    @Test
    void formatsCalculationsValuesTimesAndMessages() {
        assertThat(presenter.formatOffsetAndDirection(null)).isEqualTo("-");
        assertThat(presenter.formatOffsetAndDirection(TimezoneCalculator.fromOffsetMinutes(120)))
                .isEqualTo("+2 jam, timur");
        assertThat(presenter.formatOffsetAndDirection(TimezoneCalculator.fromOffsetMinutes(330)))
                .isEqualTo("+5,5 jam, timur");
        assertThat(presenter.formatOffsetAndDirection(TimezoneCalculator.fromOffsetMinutes(-90)))
                .isEqualTo("-1,5 jam, barat");
        assertThat(presenter.formatOffsetAndDirection(TimezoneCalculator.fromOffsetMinutes(0)))
                .isEqualTo("0 jam, tetap");
        assertThat(presenter.formatOffsetAndDirection(TimezoneCalculator.fromOffsetMinutes(195)))
                .isEqualTo("+3j 15m, timur");

        assertThat(presenter.formatRecovery(null)).isEqualTo("-");
        assertThat(presenter.formatRecovery(TimezoneCalculator.fromOffsetMinutes(120)))
                .isEqualTo("Estimasi 2 hari (Rendah)");

        assertThat(presenter.formatStepsProgress(2, 5)).isEqualTo("2/5");
        assertThat(presenter.formatHourlyValue(null)).isEqualTo("-");
        assertThat(presenter.formatHourlyValue(75_000L)).isEqualTo("Rp 75,000/jam");
        assertThat(presenter.formatGoldenHours(null)).isEqualTo("-");
        assertThat(presenter.formatGoldenHours(Chronotype.MORNING)).isEqualTo("08:00-11:00");
        assertThat(presenter.formatGoldenHours(Chronotype.NIGHT)).isEqualTo("20:00-23:00");

        LocalDateTime dt = LocalDateTime.of(2026, 7, 15, 14, 30);
        assertThat(presenter.formatDateTime(null)).isEqualTo("-");
        assertThat(presenter.formatDateTime(dt)).isEqualTo("15/07/2026 14:30");
        assertThat(presenter.formatTime(null)).isEqualTo("-");
        assertThat(presenter.formatTime(LocalTime.of(8, 5))).isEqualTo("08:05");

        Trip trip = new Trip(1, 1, "Medan - Seoul", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                dt, dt.plusHours(7), LocalTime.of(22, 0), LocalTime.of(6, 0), null, null, dt);
        assertThat(presenter.tripAddedMessage(trip)).contains("Medan - Seoul");
        assertThat(presenter.tripUpdatedMessage(trip)).contains("Medan - Seoul");
        assertThat(presenter.tripDeletedMessage(trip)).contains("Medan - Seoul");
        assertThat(presenter.aiAppliedMessage(3)).isEqualTo("3 langkah adaptasi dari AI berhasil diterapkan");
    }
}
