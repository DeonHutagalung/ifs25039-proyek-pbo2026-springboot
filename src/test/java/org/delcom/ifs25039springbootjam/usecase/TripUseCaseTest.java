package org.delcom.ifs25039springbootjam.usecase;

import org.delcom.ifs25039springbootjam.domain.entity.AdaptationStep;
import org.delcom.ifs25039springbootjam.domain.entity.Chronotype;
import org.delcom.ifs25039springbootjam.domain.entity.DashboardSummary;
import org.delcom.ifs25039springbootjam.domain.entity.Role;
import org.delcom.ifs25039springbootjam.domain.entity.ShiftDirection;
import org.delcom.ifs25039springbootjam.domain.entity.StepType;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.entity.TripKind;
import org.delcom.ifs25039springbootjam.domain.entity.TripKindFilter;
import org.delcom.ifs25039springbootjam.domain.entity.TripSortOption;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.support.InMemoryAdaptationStepRepository;
import org.delcom.ifs25039springbootjam.support.InMemoryTripRepository;
import org.delcom.ifs25039springbootjam.support.InMemoryUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Menguji TripUseCase: CRUD Trip, AdaptationStep, filter/sort, dashboard summary, dan seed demo. */
class TripUseCaseTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-03-01T01:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_INSTANT, ZoneId.of("Asia/Jakarta"));

    private InMemoryUserRepository userRepo;
    private InMemoryTripRepository tripRepo;
    private InMemoryAdaptationStepRepository stepRepo;
    private TripUseCase useCase;
    private User owner;
    private User other;

    @BeforeEach
    void setUp() {
        userRepo = new InMemoryUserRepository();
        tripRepo = new InMemoryTripRepository();
        stepRepo = new InMemoryAdaptationStepRepository();
        useCase = new TripUseCase(tripRepo, stepRepo, userRepo, FIXED_CLOCK);
        owner = userRepo.save(new User(null, "owner", "h", "Owner", Role.USER, null,
                Chronotype.MORNING, 16_000_000L, 160));
        other = userRepo.save("other", "h", "Other", Role.USER);
    }

    @Test
    void crudTripAndValidationRules() throws Exception {
        LocalDateTime depart = LocalDateTime.of(2026, 3, 2, 8, 0);
        LocalDateTime arrive = LocalDateTime.of(2026, 3, 2, 17, 0);

        Trip created = useCase.createTrip(owner.getId(), "  Medan ke Seoul  ", TripKind.TRAVEL,
                "Asia/Jakarta", "Asia/Seoul", depart, arrive,
                LocalTime.of(22, 0), LocalTime.of(6, 0), 5, "  trips/t1.png  ");
        assertThat(created.getTitle()).isEqualTo("Medan ke Seoul");
        assertThat(created.getShiftHours()).isNull();
        assertThat(created.getImagePath()).isEqualTo("trips/t1.png");
        assertThat(useCase.calculateTrip(created).direction()).isEqualTo(ShiftDirection.EAST);

        Trip updated = useCase.updateTrip(owner.getId(), created.getId(), "Shift Malam", TripKind.NIGHT_SHIFT,
                "Asia/Jakarta", "Asia/Tokyo", depart, arrive,
                LocalTime.of(23, 0), LocalTime.of(7, 0), -4, "  ");
        assertThat(updated.getDestZone()).isEqualTo("Asia/Jakarta");
        assertThat(updated.getShiftHours()).isEqualTo(-4);
        assertThat(updated.getImagePath()).isNull();

        Trip withImg = useCase.updateTripImage(owner.getId(), created.getId(), "trips/baru.png");
        assertThat(withImg.getImagePath()).isEqualTo("trips/baru.png");

        // Error validasi Trip
        int uid = owner.getId();
        assertThatThrownBy(() -> useCase.createTrip(0, "T", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                depart, arrive, LocalTime.of(22, 0), LocalTime.of(6, 0), null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.createTrip(uid, null, TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                depart, arrive, LocalTime.of(22, 0), LocalTime.of(6, 0), null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.createTrip(uid, "  ", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                depart, arrive, LocalTime.of(22, 0), LocalTime.of(6, 0), null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.createTrip(uid, "a".repeat(201), TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                depart, arrive, LocalTime.of(22, 0), LocalTime.of(6, 0), null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.createTrip(uid, "T", null, "Asia/Jakarta", "Asia/Seoul",
                depart, arrive, LocalTime.of(22, 0), LocalTime.of(6, 0), null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.createTrip(uid, "T", TripKind.NIGHT_SHIFT, "Asia/Jakarta", "Asia/Jakarta",
                depart, arrive, LocalTime.of(22, 0), LocalTime.of(6, 0), null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.createTrip(uid, "T", TripKind.NIGHT_SHIFT, "Asia/Jakarta", "Asia/Jakarta",
                depart, arrive, LocalTime.of(22, 0), LocalTime.of(6, 0), -13, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.createTrip(uid, "T", TripKind.NIGHT_SHIFT, "Asia/Jakarta", "Asia/Jakarta",
                depart, arrive, LocalTime.of(22, 0), LocalTime.of(6, 0), 13, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.createTrip(uid, "T", TripKind.NIGHT_SHIFT, "Asia/Jakarta", "Asia/Jakarta",
                depart, arrive, LocalTime.of(22, 0), LocalTime.of(6, 0), 0, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.createTrip(uid, "T", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                null, arrive, LocalTime.of(22, 0), LocalTime.of(6, 0), null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.createTrip(uid, "T", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                depart, null, LocalTime.of(22, 0), LocalTime.of(6, 0), null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.createTrip(uid, "T", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                arrive, depart, LocalTime.of(22, 0), LocalTime.of(6, 0), null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.createTrip(uid, "T", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                depart, depart.plusHours(51), LocalTime.of(22, 0), LocalTime.of(6, 0), null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.createTrip(uid, "T", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                depart, arrive, null, LocalTime.of(6, 0), null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.createTrip(uid, "T", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                depart, arrive, LocalTime.of(22, 0), null, null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.createTrip(uid, "T", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                depart, arrive, LocalTime.of(22, 0), LocalTime.of(22, 0), null, null))
                .isInstanceOf(ValidationException.class);

        // Kepemilikan dan hapus
        assertThatThrownBy(() -> useCase.getOwnedTrip(uid, 0)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.getOwnedTrip(uid, 999)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> useCase.getOwnedTrip(other.getId(), created.getId()))
                .isInstanceOf(ValidationException.class);

        useCase.addStep(uid, created.getId(), 1, StepType.SLEEP, LocalTime.of(23, 0), "Tidur");
        useCase.deleteTrip(uid, created.getId());
        assertThat(useCase.listSteps(created.getId())).isEmpty();
    }

    @Test
    void filterSortStepsAndDashboardSummary() throws Exception {
        // Summary saat belum ada trip
        DashboardSummary emptySummary = useCase.getDashboardSummary(owner.getId());
        assertThat(emptySummary.totalTrips()).isZero();
        assertThat(emptySummary.nearestCalculation()).isNull();
        assertThat(emptySummary.hourlyValue()).isEqualTo(100_000L);
        assertThat(emptySummary.chronotype()).isEqualTo(Chronotype.MORNING);

        assertThatThrownBy(() -> useCase.getDashboardSummary(999)).isInstanceOf(EntityNotFoundException.class);

        // Trip di masa lalu -> fallback max departAt
        LocalDateTime past = LocalDateTime.of(2026, 2, 10, 8, 0);
        Trip pastTrip = useCase.createTrip(owner.getId(), "Trip Lalu", TripKind.TRAVEL,
                "Asia/Jakarta", "Asia/Tokyo", past, past.plusHours(7),
                LocalTime.of(22, 0), LocalTime.of(6, 0), null, null);
        DashboardSummary pastSummary = useCase.getDashboardSummary(owner.getId());
        assertThat(pastSummary.nearestTripTitle()).isEqualTo("Trip Lalu");

        // Trip mendatang -> memilih yang paling dekat dari clock
        LocalDateTime near = LocalDateTime.of(2026, 3, 2, 9, 0);
        LocalDateTime far = LocalDateTime.of(2026, 3, 10, 9, 0);
        Trip nearTrip = useCase.createTrip(owner.getId(), "Seoul Terdekat", TripKind.TRAVEL,
                "Asia/Jakarta", "Asia/Seoul", near, near.plusHours(8),
                LocalTime.of(22, 0), LocalTime.of(6, 0), null, null);
        useCase.createTrip(owner.getId(), "Tokyo Jauh", TripKind.NIGHT_SHIFT,
                "Asia/Jakarta", "Asia/Jakarta", far, far.plusHours(8),
                LocalTime.of(22, 0), LocalTime.of(6, 0), 3, null);

        AdaptationStep s1 = useCase.addStep(owner.getId(), nearTrip.getId(), 1, StepType.SLEEP, LocalTime.of(21, 0), "Tidur");
        AdaptationStep s2 = useCase.addStep(owner.getId(), nearTrip.getId(), 1, StepType.LIGHT, LocalTime.of(7, 0), "Cahaya");
        useCase.toggleStepDone(owner.getId(), s1.getId(), true);
        useCase.updateStepProof(owner.getId(), s1.getId(), "proof/p1.png");
        assertThat(useCase.listSteps(nearTrip.getId()).get(1).getProofPath()).isEqualTo("proof/p1.png");

        // Step tanpa id pada hari & jam yang sama untuk coverage tie-breaker comparator null-safe
        stepRepo.saveRaw(new AdaptationStep(null, nearTrip.getId(), owner.getId(), 1, StepType.CAFFEINE,
                LocalTime.of(7, 0), "Kopi", false, null, LocalDateTime.now(FIXED_CLOCK)));
        assertThat(useCase.listSteps(nearTrip.getId())).hasSize(3);

        DashboardSummary nearSummary = useCase.getDashboardSummary(owner.getId());
        assertThat(nearSummary.totalTrips()).isEqualTo(3);
        assertThat(nearSummary.nearestTripTitle()).isEqualTo("Seoul Terdekat");
        assertThat(nearSummary.nearestStepsDone()).isEqualTo(1);
        assertThat(nearSummary.nearestStepsTotal()).isEqualTo(3);

        // Filter & sort
        assertThat(useCase.listTrips(owner.getId())).hasSize(3);
        assertThat(useCase.listTrips(owner.getId(), "seoul", null, null)).hasSize(1);
        assertThat(useCase.listTrips(owner.getId(), "jakarta", TripKindFilter.NIGHT_SHIFT, TripSortOption.TITLE_AZ)).hasSize(1);
        assertThat(useCase.listTrips(owner.getId(), "tokyo", TripKindFilter.TRAVEL, TripSortOption.OLDEST_FIRST)).hasSize(1);
        useCase.createTrip(owner.getId(), "Dinas", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Kolkata",
                near, near.plusHours(6), LocalTime.of(22, 0), LocalTime.of(6, 0), null, null);
        assertThat(useCase.listTrips(owner.getId(), "kolkata", TripKindFilter.TRAVEL, TripSortOption.DEPART_SOONEST)).hasSize(1);
        assertThat(useCase.listTrips(owner.getId(), "tidak-ketemu", TripKindFilter.ALL, TripSortOption.DEPART_SOONEST)).isEmpty();

        // Delete & ownership step
        assertThatThrownBy(() -> useCase.toggleStepDone(owner.getId(), 0, true)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.toggleStepDone(owner.getId(), 999, true)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> useCase.toggleStepDone(other.getId(), s2.getId(), true))
                .isInstanceOf(ValidationException.class);
        useCase.deleteStep(owner.getId(), s2.getId());
        assertThat(pastTrip.getId()).isNotNull();
    }

    @Test
    void seedDemoDataCreatesFourTripsIdempotently() throws Exception {
        User admin = userRepo.save("admin", "h", "Admin", Role.ADMIN);
        useCase.seedDemoData(admin.getId());
        useCase.seedDemoData(admin.getId()); // idempoten

        assertThat(useCase.listTrips(admin.getId())).hasSize(4);
        for (Trip trip : useCase.listTrips(admin.getId())) {
            assertThat(useCase.listSteps(trip.getId())).hasSizeBetween(2, 4);
        }
    }
}
