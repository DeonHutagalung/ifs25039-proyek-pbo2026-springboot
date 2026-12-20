package org.delcom.ifs25039springbootjam.domain;

import org.delcom.ifs25039springbootjam.domain.entity.AdaptationStep;
import org.delcom.ifs25039springbootjam.domain.entity.AiGeneratedStep;
import org.delcom.ifs25039springbootjam.domain.entity.Chronotype;
import org.delcom.ifs25039springbootjam.domain.entity.DashboardSummary;
import org.delcom.ifs25039springbootjam.domain.entity.Role;
import org.delcom.ifs25039springbootjam.domain.entity.SeverityLevel;
import org.delcom.ifs25039springbootjam.domain.entity.ShiftDirection;
import org.delcom.ifs25039springbootjam.domain.entity.StepType;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.entity.TripKind;
import org.delcom.ifs25039springbootjam.domain.entity.TripKindFilter;
import org.delcom.ifs25039springbootjam.domain.entity.TripSortOption;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneCalculation;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Menguji entitas domain, enum, exception, filter, dan sort option. */
class DomainEntityAndExceptionTest {

    @Test
    void exceptionsPreserveMessageAndCause() {
        RuntimeException root = new RuntimeException("cause");
        DomainException domainEx = new DomainException("gagal", root);
        EntityNotFoundException notFound = new EntityNotFoundException("Trip", 99);
        ValidationException validation = new ValidationException("tidak valid");

        assertThat(domainEx.getMessage()).isEqualTo("gagal");
        assertThat(domainEx.getCause()).isSameAs(root);
        assertThat(notFound.getMessage()).isEqualTo("Trip dengan ID 99 tidak ditemukan");
        assertThat(validation.getMessage()).isEqualTo("tidak valid");
    }

    @Test
    void enumsExposeLabelsAndGoldenHours() {
        assertThat(Role.ADMIN.label()).isEqualTo("Admin");
        assertThat(Role.USER.label()).isEqualTo("User");
        assertThat(Chronotype.MORNING.label()).isEqualTo("Pagi (Morning)");
        assertThat(Chronotype.MORNING.goldenHours()).isEqualTo("08:00-11:00");
        assertThat(Chronotype.NIGHT.goldenHours()).isEqualTo("20:00-23:00");
        assertThat(TripKind.TRAVEL.label()).isNotBlank();
        assertThat(TripKind.NIGHT_SHIFT.label()).isNotBlank();
        assertThat(ShiftDirection.EAST.label()).isEqualTo("Timur");
        assertThat(ShiftDirection.WEST.label()).isEqualTo("Barat");
        assertThat(ShiftDirection.NONE.label()).isEqualTo("Tetap");
        assertThat(SeverityLevel.LOW.label()).isEqualTo("Rendah");
        assertThat(SeverityLevel.MEDIUM.label()).isEqualTo("Sedang");
        assertThat(SeverityLevel.HIGH.label()).isEqualTo("Tinggi");
        assertThat(StepType.SLEEP.label()).isEqualTo("Tidur");
        assertThat(StepType.LIGHT.label()).isEqualTo("Cahaya");
        assertThat(StepType.CAFFEINE.label()).isEqualTo("Kafein");
    }

    @Test
    void userHourlyValueEqualsHashCodeAndSetters() {
        User admin = new User(1, "admin", "hash", "Admin", Role.ADMIN, null);
        assertThat(admin.isAdmin()).isTrue();
        assertThat(admin.hourlyValue()).isNull();

        admin.setMonthlyTarget(10_000_000L);
        assertThat(admin.hourlyValue()).isNull();

        admin.setWorkHoursPerMonth(0);
        assertThat(admin.hourlyValue()).isNull();

        admin.setWorkHoursPerMonth(160);
        assertThat(admin.hourlyValue()).isEqualTo(62_500L);

        admin.setRole(Role.USER);
        admin.setPhotoPath("u/a.png");
        admin.setChronotype(Chronotype.MORNING);
        assertThat(admin.isAdmin()).isFalse();
        assertThat(admin.getPhotoPath()).isEqualTo("u/a.png");
        assertThat(admin.getChronotype()).isEqualTo(Chronotype.MORNING);

        User sameId = new User(1, "other", "h", "Other", Role.USER, null);
        User diffId = new User(2, "other2", "h", "Other2", Role.USER, null);
        User nullId1 = new User(null, "n1", "h", "N1", Role.USER, null);
        User nullId2 = new User(null, "n2", "h", "N2", Role.USER, null);

        assertThat(admin.equals(admin)).isTrue();
        assertThat(admin.equals("bukan-user")).isFalse();
        assertThat(nullId1.equals(admin)).isFalse();
        assertThat(admin.equals(nullId2)).isFalse();
        assertThat(admin.equals(sameId)).isTrue();
        assertThat(admin.equals(diffId)).isFalse();
        assertThat(admin.hashCode()).isEqualTo(sameId.hashCode());
        assertThat(nullId1.hashCode()).isEqualTo(System.identityHashCode(nullId1));

        admin.setId(99);
        assertThat(admin.getId()).isEqualTo(99);
    }

    @Test
    void tripStepFilterSortAndRecordsWork() {
        LocalDateTime t1 = LocalDateTime.of(2026, 5, 1, 10, 0);
        LocalDateTime t2 = LocalDateTime.of(2026, 5, 2, 10, 0);
        Trip a = new Trip(null, 1, "Alpha", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                t1, t1.plusHours(7), LocalTime.of(22, 0), LocalTime.of(6, 0), null, null, t1);
        Trip b = new Trip(2, 1, "Beta", TripKind.NIGHT_SHIFT, "Asia/Jakarta", "Asia/Jakarta",
                t2, t2.plusHours(8), LocalTime.of(23, 0), LocalTime.of(7, 0), -6, "  ", t1);

        assertThat(a.hasImage()).isFalse();
        assertThat(b.hasImage()).isFalse();
        a.setId(1);
        a.setTitle("Alpha 2");
        a.setKind(TripKind.TRAVEL);
        a.setOriginZone("Asia/Jakarta");
        a.setDestZone("Asia/Tokyo");
        a.setDepartAt(t1);
        a.setArriveAt(t1.plusHours(8));
        a.setUsualSleepTime(LocalTime.of(22, 30));
        a.setUsualWakeTime(LocalTime.of(6, 30));
        a.setShiftHours(null);
        a.setImagePath("trips/1.png");
        a.setUpdatedAt(t2);
        assertThat(a.hasImage()).isTrue();
        assertThat(a.getShiftHours()).isNull();

        assertThat(TripKindFilter.ALL.label()).isEqualTo("Semua Tipe");
        assertThat(TripKindFilter.ALL.matches(a)).isTrue();
        assertThat(TripKindFilter.TRAVEL.matches(a)).isTrue();
        assertThat(TripKindFilter.TRAVEL.matches(b)).isFalse();
        assertThat(TripKindFilter.NIGHT_SHIFT.matches(b)).isTrue();

        Trip nullId = new Trip(null, 1, "Zeta", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                t1, t1.plusHours(6), LocalTime.of(22, 0), LocalTime.of(6, 0), null, null, t1);
        assertThat(TripSortOption.NEWEST_FIRST.label()).isEqualTo("Terbaru");
        assertThat(TripSortOption.NEWEST_FIRST.comparator().compare(a, b)).isLessThan(0);
        assertThat(TripSortOption.OLDEST_FIRST.comparator().compare(b, nullId)).isGreaterThan(0);
        assertThat(TripSortOption.DEPART_SOONEST.comparator().compare(a, b)).isLessThan(0);
        assertThat(TripSortOption.TITLE_AZ.comparator().compare(a, b)).isLessThan(0);

        AdaptationStep step = new AdaptationStep(null, 1, 1, 1, StepType.SLEEP,
                LocalTime.of(22, 0), "Tidur", false, null, t1);
        assertThat(step.hasProof()).isFalse();
        step.setProofPath("   ");
        assertThat(step.hasProof()).isFalse();
        step.setId(10);
        step.setDayNumber(2);
        step.setType(StepType.LIGHT);
        step.setTime(LocalTime.of(7, 0));
        step.setNote("Cahaya");
        step.setDone(true);
        step.setProofPath("proofs/10.jpg");
        assertThat(step.hasProof()).isTrue();
        assertThat(step.getCreatedAt()).isEqualTo(t1);

        AiGeneratedStep aiStep = new AiGeneratedStep(1, StepType.CAFFEINE, LocalTime.of(9, 0), "Kopi");
        DashboardSummary summary = new DashboardSummary(1, "Alpha",
                new TimezoneCalculation(120, ShiftDirection.EAST, 2, SeverityLevel.LOW, 2),
                1, 2, 50_000L, Chronotype.NIGHT);
        assertThat(aiStep.dayNumber()).isEqualTo(1);
        assertThat(summary.totalTrips()).isEqualTo(1);
    }
}
