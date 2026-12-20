package org.delcom.ifs25039springbootjam.domain.time;

import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.domain.time.MeetingZoneAligner.AlignmentReport;
import org.delcom.ifs25039springbootjam.domain.time.ReverseTimeCalculator.PrepItem;
import org.delcom.ifs25039springbootjam.domain.time.ReverseTimeCalculator.ReversePlan;
import org.delcom.ifs25039springbootjam.domain.time.SleepCycleCalculator.SleepOption;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Menguji SleepCycleCalculator, MeetingZoneAligner, dan ReverseTimeCalculator. */
class SleepCycleAndZoneTest {

    @Test
    void sleepCycleRecommendsFourBedtimesFrom90MinuteCyclesPlus15Minutes() throws Exception {
        List<SleepOption> options = SleepCycleCalculator.recommendBedtimes(LocalTime.of(6, 0));
        assertThat(options).hasSize(4);
        assertThat(options.get(0).bedtime()).isEqualTo(LocalTime.of(20, 45)); // 6 siklus = 9j + 15m
        assertThat(options.get(1).bedtime()).isEqualTo(LocalTime.of(22, 15)); // 5 siklus = 7j30m + 15m
        assertThat(options.get(2).bedtime()).isEqualTo(LocalTime.of(23, 45)); // 4 siklus = 6j + 15m
        assertThat(options.get(3).bedtime()).isEqualTo(LocalTime.of(1, 15));  // 3 siklus = 4j30m + 15m

        assertThatThrownBy(() -> SleepCycleCalculator.recommendBedtimes(null))
                .isInstanceOf(ValidationException.class);

        List<SleepOption> wakeOptions = SleepCycleCalculator.recommendWakeTimes(LocalTime.of(22, 0));
        assertThat(wakeOptions).hasSize(4);
        assertThat(wakeOptions.get(1).bedtime()).isEqualTo(LocalTime.of(5, 45)); // 22:00 + 7j45m = 05:45
        assertThatThrownBy(() -> SleepCycleCalculator.recommendWakeTimes(null))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void meetingZoneAlignerComparesZonesAndFindsGoldenHours() throws Exception {
        assertThat(MeetingZoneAligner.friendlyName("Asia/Jakarta")).contains("WIB");
        assertThat(MeetingZoneAligner.friendlyName("Custom/Zone")).isEqualTo("Custom/Zone");

        // Jakarta 10:00 + Makassar + Jayapura -> Golden Hours 09:00-14:00 WIB
        AlignmentReport indonesia = MeetingZoneAligner.align(
                "Asia/Jakarta",
                LocalDateTime.of(2026, 5, 10, 10, 0),
                List.of("Asia/Makassar", "Asia/Jayapura"));
        assertThat(indonesia.comparisons()).hasSize(3);
        assertThat(indonesia.comparisons().get(0).inWorkHours()).isTrue();
        assertThat(indonesia.goldenRanges()).hasSize(1);
        assertThat(indonesia.goldenRanges().get(0).startInBase()).isEqualTo(LocalTime.of(9, 0));
        assertThat(indonesia.goldenRanges().get(0).endInBase()).isEqualTo(LocalTime.of(14, 0));

        // Jakarta 22:00 vs New York -> + / - hari berbeda, golden ranges kosong
        AlignmentReport global = MeetingZoneAligner.align(
                "Asia/Jakarta",
                LocalDateTime.of(2026, 5, 10, 2, 0),
                List.of("America/New_York", "Asia/Tokyo"));
        assertThat(global.comparisons().get(1).dayShiftLabel()).isEqualTo("-1 hari");
        assertThat(global.goldenRanges()).isEmpty();

        // Jakarta 23:00 vs Tokyo -> Tokyo +1 hari
        AlignmentReport nextDay = MeetingZoneAligner.align(
                "Asia/Jakarta",
                LocalDateTime.of(2026, 5, 10, 23, 0),
                null);
        assertThat(nextDay.comparisons()).hasSize(1);

        AlignmentReport tokyoNextDay = MeetingZoneAligner.align(
                "Asia/Jakarta",
                LocalDateTime.of(2026, 5, 10, 23, 0),
                List.of("Asia/Tokyo"));
        assertThat(tokyoNextDay.comparisons().get(1).dayShiftLabel()).isEqualTo("+1 hari");

        assertThatThrownBy(() -> MeetingZoneAligner.align("Asia/Jakarta", null, List.of()))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void reverseTimeCalculatorPlansBackwardWithDynamicPrepItems() throws Exception {
        List<PrepItem> items = List.of(
                new PrepItem("Mandi", 20),
                new PrepItem("Makan", 30),
                new PrepItem("Perjalanan", 45));
        ReversePlan plan = ReverseTimeCalculator.planBackward(LocalTime.of(13, 0), items, 15);
        assertThat(plan.startPrepAt()).isEqualTo(LocalTime.of(11, 10));
        assertThat(plan.eventStartAt()).isEqualTo(LocalTime.of(13, 0));
        assertThat(plan.totalMinutes()).isEqualTo(110);
        assertThat(plan.timeline()).hasSize(4);
        assertThat(plan.timeline().get(0).startAt()).isEqualTo(LocalTime.of(11, 10));
        assertThat(plan.timeline().get(3).endAt()).isEqualTo(LocalTime.of(13, 0));

        // Tanpa toleransi macet (0 menit)
        ReversePlan noBuffer = ReverseTimeCalculator.planBackward(
                LocalTime.of(13, 0), List.of(new PrepItem("Siap", 30)), 0);
        assertThat(noBuffer.startPrepAt()).isEqualTo(LocalTime.of(12, 30));
        assertThat(noBuffer.timeline()).hasSize(1);

        assertThatThrownBy(() -> ReverseTimeCalculator.planBackward(null, items, 10))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ReverseTimeCalculator.planBackward(LocalTime.of(13, 0), items, -1))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ReverseTimeCalculator.planBackward(LocalTime.of(13, 0), items, 721))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ReverseTimeCalculator.planBackward(LocalTime.of(13, 0), null, 0))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ReverseTimeCalculator.planBackward(LocalTime.of(13, 0), List.of(), 0))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ReverseTimeCalculator.planBackward(
                LocalTime.of(13, 0), Arrays.asList((PrepItem) null), 0))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ReverseTimeCalculator.planBackward(
                LocalTime.of(13, 0), List.of(new PrepItem(null, 10)), 0))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ReverseTimeCalculator.planBackward(
                LocalTime.of(13, 0), List.of(new PrepItem("  ", 10)), 0))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ReverseTimeCalculator.planBackward(
                LocalTime.of(13, 0), List.of(new PrepItem("Mandi", 0)), 0))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ReverseTimeCalculator.planBackward(
                LocalTime.of(13, 0), List.of(new PrepItem("Mandi", 721)), 0))
                .isInstanceOf(ValidationException.class);
    }
}
