package org.delcom.ifs25039springbootjam.domain.time;

import org.delcom.ifs25039springbootjam.domain.entity.Chronotype;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.domain.time.TimeToolsCalculator.DailyFreeTimeResult;
import org.delcom.ifs25039springbootjam.domain.time.TimeToolsCalculator.DelegationResult;
import org.delcom.ifs25039springbootjam.domain.time.TimeToolsCalculator.EnergyAssessment;
import org.delcom.ifs25039springbootjam.domain.time.TimeToolsCalculator.MonthlyPurchaseBreakdown;
import org.delcom.ifs25039springbootjam.domain.time.TimeToolsCalculator.PurchaseCostResult;
import org.delcom.ifs25039springbootjam.domain.time.TimeToolsCalculator.ReverseScheduleResult;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Menguji kalkulator alat waktu harian: Time-to-Money, Delegasi, Jam Balik, Konverter Zona, dan Energi. */
class TimeToolsCalculatorTest {

    @Test
    void calculatesPurchaseCostAndDelegation() throws Exception {
        assertThat(TimeToolsCalculator.hourlyRateFromMonthly(5_000_000L, 160)).isEqualTo(31_250L);
        assertThatThrownBy(() -> TimeToolsCalculator.hourlyRateFromMonthly(0L, 160))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.hourlyRateFromMonthly(1_000_000L, 0))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.hourlyRateFromMonthly(1_000_000L, 745))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.hourlyRateFromMonthly(10L, 100))
                .isInstanceOf(ValidationException.class);

        PurchaseCostResult zero = TimeToolsCalculator.calculatePurchaseCost(0, 50_000L);
        assertThat(zero.totalMinutes()).isZero();
        assertThat(zero.workDays()).isZero();

        PurchaseCostResult gadget = TimeToolsCalculator.calculatePurchaseCost(5_000_000L, 62_500L);
        assertThat(gadget.hours()).isEqualTo(80);
        assertThat(gadget.remainingMinutes()).isZero();
        assertThat(gadget.workDays()).isEqualTo(10);

        MonthlyPurchaseBreakdown freeItem = TimeToolsCalculator.calculateMonthlyPurchaseBreakdown(0L, 4_000_000L, 32);
        assertThat(freeItem.percentOfMonthlyIncome()).isZero();
        assertThat(freeItem.actualWorkDays()).isZero();

        MonthlyPurchaseBreakdown shoe = TimeToolsCalculator.calculateMonthlyPurchaseBreakdown(5_000_000L, 4_000_000L, 32);
        assertThat(shoe.hourlyRate()).isEqualTo(125_000L);
        assertThat(shoe.hours()).isEqualTo(40);
        assertThat(shoe.percentOfMonthlyIncome()).isEqualTo(125);
        assertThat(shoe.actualWorkDays()).isEqualTo(28);

        assertThat(TimeToolsCalculator.elapsedTimeValue(3600, 60_000L, 2)).isEqualTo(120_000L);
        assertThatThrownBy(() -> TimeToolsCalculator.elapsedTimeValue(-1, 60_000L, 1))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.elapsedTimeValue(60, 0L, 1))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.elapsedTimeValue(60, 60_000L, 0))
                .isInstanceOf(ValidationException.class);

        assertThatThrownBy(() -> TimeToolsCalculator.calculatePurchaseCost(10_000L, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.calculatePurchaseCost(10_000L, 0L))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.calculatePurchaseCost(-1L, 50_000L))
                .isInstanceOf(ValidationException.class);

        DelegationResult worth = TimeToolsCalculator.evaluateDelegation(90, 25_000L, 60_000L);
        assertThat(worth.selfOpportunityCost()).isEqualTo(90_000L);
        assertThat(worth.worthDelegating()).isTrue();
        assertThat(worth.differenceRupiah()).isEqualTo(65_000L);

        DelegationResult doSelf = TimeToolsCalculator.evaluateDelegation(30, 50_000L, 60_000L);
        assertThat(doSelf.worthDelegating()).isFalse();

        assertThatThrownBy(() -> TimeToolsCalculator.evaluateDelegation(30, 10_000L, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.evaluateDelegation(30, 10_000L, 0L))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.evaluateDelegation(0, 10_000L, 50_000L))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.evaluateDelegation(30, -1L, 50_000L))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void calculatesReverseScheduleAndZoneConversion() throws Exception {
        ReverseScheduleResult rev = TimeToolsCalculator.calculateReverseSchedule(
                LocalTime.of(19, 0), 30, 45, 15);
        assertThat(rev.safeArrival()).isEqualTo(LocalTime.of(18, 45));
        assertThat(rev.mustDepart()).isEqualTo(LocalTime.of(18, 0));
        assertThat(rev.startPrep()).isEqualTo(LocalTime.of(17, 30));
        assertThat(rev.totalLeadMinutes()).isEqualTo(90);

        assertThatThrownBy(() -> TimeToolsCalculator.calculateReverseSchedule(null, 10, 10, 10))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.calculateReverseSchedule(LocalTime.of(19, 0), -1, 10, 10))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.calculateReverseSchedule(LocalTime.of(19, 0), 721, 10, 10))
                .isInstanceOf(ValidationException.class);

        ZonedDateTime converted = TimeToolsCalculator.convertZoneTime(
                LocalDateTime.of(2026, 1, 15, 20, 0), "America/New_York", "Asia/Jakarta");
        assertThat(converted.getHour()).isEqualTo(8);
        assertThat(converted.getDayOfMonth()).isEqualTo(16);

        assertThatThrownBy(() -> TimeToolsCalculator.convertZoneTime(null, "America/New_York", "Asia/Jakarta"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void assessesEnergyAcrossChronotypesAndSleepWindow() {
        EnergyAssessment morningPeak = TimeToolsCalculator.assessEnergy(
                Chronotype.MORNING, LocalTime.of(9, 0), LocalTime.of(22, 0));
        assertThat(morningPeak.recommendedFocusMinutes()).isEqualTo(50);
        assertThat(morningPeak.caffeineAllowed()).isTrue();

        EnergyAssessment beforeMorning = TimeToolsCalculator.assessEnergy(
                Chronotype.MORNING, LocalTime.of(7, 30), null);
        assertThat(beforeMorning.recommendedFocusMinutes()).isEqualTo(25);

        EnergyAssessment afterMorning = TimeToolsCalculator.assessEnergy(
                Chronotype.MORNING, LocalTime.of(12, 0), LocalTime.of(22, 0));
        assertThat(afterMorning.recommendedFocusMinutes()).isEqualTo(25);

        EnergyAssessment nightPeak = TimeToolsCalculator.assessEnergy(
                Chronotype.NIGHT, LocalTime.of(21, 0), LocalTime.of(23, 30));
        assertThat(nightPeak.recommendedFocusMinutes()).isEqualTo(50);
        assertThat(nightPeak.caffeineAllowed()).isFalse();

        EnergyAssessment beforeNight = TimeToolsCalculator.assessEnergy(
                Chronotype.NIGHT, LocalTime.of(19, 0), LocalTime.of(23, 30));
        assertThat(beforeNight.recommendedFocusMinutes()).isEqualTo(15);
        assertThat(beforeNight.caffeineAllowed()).isFalse();

        EnergyAssessment afterNight = TimeToolsCalculator.assessEnergy(
                Chronotype.NIGHT, LocalTime.of(23, 30), LocalTime.of(2, 0));
        assertThat(afterNight.recommendedFocusMinutes()).isEqualTo(15);

        EnergyAssessment noChrono = TimeToolsCalculator.assessEnergy(
                null, LocalTime.of(14, 0), LocalTime.of(22, 0));
        assertThat(noChrono.recommendedFocusMinutes()).isEqualTo(25);
    }

    @Test
    void calculatesDailyFreeTimeAndValidation() throws Exception {
        DailyFreeTimeResult normal = TimeToolsCalculator.calculateDailyFreeTime(8, 8, 120, 60, 125_000L);
        assertThat(normal.freeMinutes()).isEqualTo(300);
        assertThat(normal.overloadMinutes()).isZero();
        assertThat(normal.freePercentOfDay()).isEqualTo(20);
        assertThat(normal.potentialValueRupiah()).isEqualTo(625_000L);
        assertThat(normal.pomodoroCapacity()).isEqualTo(12);
        assertThat(normal.productiveSplitMinutes()).isEqualTo(210);
        assertThat(normal.leisureSplitMinutes()).isEqualTo(90);

        DailyFreeTimeResult overloaded = TimeToolsCalculator.calculateDailyFreeTime(10, 14, 120, 0, 50_000L);
        assertThat(overloaded.freeMinutes()).isZero();
        assertThat(overloaded.overloadMinutes()).isEqualTo(120);

        assertThatThrownBy(() -> TimeToolsCalculator.calculateDailyFreeTime(-1, 8, 60, 0, 50_000L))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.calculateDailyFreeTime(17, 8, 60, 0, 50_000L))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.calculateDailyFreeTime(8, -1, 60, 0, 50_000L))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.calculateDailyFreeTime(8, 17, 60, 0, 50_000L))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.calculateDailyFreeTime(8, 8, -1, 0, 50_000L))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.calculateDailyFreeTime(8, 8, 481, 0, 50_000L))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.calculateDailyFreeTime(8, 8, 60, -1, 50_000L))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TimeToolsCalculator.calculateDailyFreeTime(8, 8, 60, 0, 0L))
                .isInstanceOf(ValidationException.class);
    }
}
