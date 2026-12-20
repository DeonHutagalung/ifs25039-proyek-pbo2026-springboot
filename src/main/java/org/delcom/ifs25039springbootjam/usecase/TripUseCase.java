package org.delcom.ifs25039springbootjam.usecase;

import org.delcom.ifs25039springbootjam.domain.entity.AdaptationStep;
import org.delcom.ifs25039springbootjam.domain.entity.DashboardSummary;
import org.delcom.ifs25039springbootjam.domain.entity.StepType;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.entity.TripKind;
import org.delcom.ifs25039springbootjam.domain.entity.TripKindFilter;
import org.delcom.ifs25039springbootjam.domain.entity.TripSortOption;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.domain.repository.IAdaptationStepRepository;
import org.delcom.ifs25039springbootjam.domain.repository.ITripRepository;
import org.delcom.ifs25039springbootjam.domain.repository.IUserRepository;
import org.delcom.ifs25039springbootjam.domain.time.AdaptationStepValidator;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneCalculation;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneCalculator;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneWhitelist;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Use case pengelolaan rencana Trip, langkah adaptasi, ringkasan dashboard, dan seed demo. */
public class TripUseCase {

    private static final int MAX_TITLE_LENGTH = 200;
    private static final int MAX_TRIP_DURATION_HOURS = 48;
    private static final int MIN_SHIFT_HOURS = -12;
    private static final int MAX_SHIFT_HOURS = 12;

    private final ITripRepository trips;
    private final IAdaptationStepRepository steps;
    private final IUserRepository users;
    private final Clock clock;

    public TripUseCase(ITripRepository trips, IAdaptationStepRepository steps, IUserRepository users, Clock clock) {
        this.trips = trips;
        this.steps = steps;
        this.users = users;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ CRUD Trip

    public Trip createTrip(int userId, String title, TripKind kind,
                           String originZone, String destZone,
                           LocalDateTime departAt, LocalDateTime arriveAt,
                           LocalTime usualSleepTime, LocalTime usualWakeTime,
                           Integer shiftHours, String imagePath) throws DomainException {
        Trip prepared = buildValidatedTrip(null, userId, title, kind, originZone, destZone,
                departAt, arriveAt, usualSleepTime, usualWakeTime, shiftHours, imagePath);
        return trips.save(prepared);
    }

    public Trip updateTrip(int userId, int tripId, String title, TripKind kind,
                           String originZone, String destZone,
                           LocalDateTime departAt, LocalDateTime arriveAt,
                           LocalTime usualSleepTime, LocalTime usualWakeTime,
                           Integer shiftHours, String imagePath) throws DomainException {
        getOwnedTrip(userId, tripId);
        Trip prepared = buildValidatedTrip(tripId, userId, title, kind, originZone, destZone,
                departAt, arriveAt, usualSleepTime, usualWakeTime, shiftHours, imagePath);
        return trips.update(prepared);
    }

    public Trip getOwnedTrip(int userId, int tripId) throws DomainException {
        validatePositiveId(userId, "ID pengguna tidak valid");
        validatePositiveId(tripId, "ID rencana tidak valid");
        Trip trip = trips.findById(tripId)
                .orElseThrow(() -> new EntityNotFoundException("Rencana Trip", tripId));
        if (trip.getUserId() != userId) {
            throw new ValidationException("Rencana Trip bukan milik Anda");
        }
        return trip;
    }

    public Trip updateTripImage(int userId, int tripId, String imagePath) throws DomainException {
        Trip trip = getOwnedTrip(userId, tripId);
        trip.setImagePath(normalizeOptionalPath(imagePath));
        trip.setUpdatedAt(LocalDateTime.now(clock));
        return trips.update(trip);
    }

    public void deleteTrip(int userId, int tripId) throws DomainException {
        getOwnedTrip(userId, tripId);
        steps.deleteByTripId(tripId);
        trips.deleteById(tripId);
    }

    public List<Trip> listTrips(int userId) throws DomainException {
        return listTrips(userId, null, TripKindFilter.ALL, TripSortOption.NEWEST_FIRST);
    }

    public List<Trip> listTrips(int userId, String keyword, TripKindFilter filter, TripSortOption sort)
            throws DomainException {
        validatePositiveId(userId, "ID pengguna tidak valid");
        TripKindFilter effectiveFilter = filter == null ? TripKindFilter.ALL : filter;
        TripSortOption effectiveSort = sort == null ? TripSortOption.NEWEST_FIRST : sort;
        String needle = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        return trips.findByUserId(userId).stream()
                .filter(effectiveFilter::matches)
                .filter(t -> matchesKeyword(t, needle))
                .sorted(effectiveSort.comparator())
                .toList();
    }

    public TimezoneCalculation calculateTrip(Trip trip) {
        return TimezoneCalculator.calculate(trip);
    }

    // ------------------------------------------------------------------ AdaptationStep

    public List<AdaptationStep> listSteps(int tripId) throws DomainException {
        validatePositiveId(tripId, "ID rencana tidak valid");
        return steps.findByTripId(tripId).stream()
                .sorted(Comparator.comparingInt(AdaptationStep::getDayNumber)
                        .thenComparing(AdaptationStep::getTime)
                        .thenComparingInt(s -> s.getId() == null ? 0 : s.getId()))
                .toList();
    }

    public AdaptationStep addStep(int userId, int tripId, int dayNumber, StepType type,
                                  LocalTime time, String note) throws DomainException {
        Trip trip = getOwnedTrip(userId, tripId);
        List<AdaptationStep> existing = steps.findByTripId(tripId);
        AdaptationStepValidator.validateStep(trip, existing, dayNumber, type, time);
        String cleanedNote = AdaptationStepValidator.validateAndCleanNote(note, false);
        AdaptationStep step = new AdaptationStep(
                null, tripId, userId, dayNumber, type, time, cleanedNote, false, null, LocalDateTime.now(clock));
        return steps.save(step);
    }

    public AdaptationStep toggleStepDone(int userId, int stepId, boolean done) throws DomainException {
        AdaptationStep step = getOwnedStep(userId, stepId);
        step.setDone(done);
        return steps.update(step);
    }

    public AdaptationStep updateStepProof(int userId, int stepId, String proofPath) throws DomainException {
        AdaptationStep step = getOwnedStep(userId, stepId);
        step.setProofPath(normalizeOptionalPath(proofPath));
        return steps.update(step);
    }

    public void deleteStep(int userId, int stepId) throws DomainException {
        getOwnedStep(userId, stepId);
        steps.deleteById(stepId);
    }

    // ------------------------------------------------------------------ Dashboard & Seed

    public DashboardSummary getDashboardSummary(int userId) throws DomainException {
        validatePositiveId(userId, "ID pengguna tidak valid");
        User user = users.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Pengguna", userId));
        List<Trip> userTrips = trips.findByUserId(userId);
        Trip nearest = findNearestTrip(userTrips);
        if (nearest == null) {
            return new DashboardSummary(0, null, null, 0, 0, user.hourlyValue(), user.getChronotype());
        }
        TimezoneCalculation calc = TimezoneCalculator.calculate(nearest);
        List<AdaptationStep> tripSteps = steps.findByTripId(nearest.getId());
        int done = (int) tripSteps.stream().filter(AdaptationStep::isDone).count();
        return new DashboardSummary(
                userTrips.size(), nearest.getTitle(), calc, done, tripSteps.size(),
                user.hourlyValue(), user.getChronotype());
    }

    /** Seed 4 Trip contoh + langkah adaptasi awal untuk admin secara idempoten memakai Clock. */
    public void seedDemoData(int adminUserId) throws DomainException {
        validatePositiveId(adminUserId, "ID pengguna tidak valid");
        if (!trips.findByUserId(adminUserId).isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now(clock);

        Trip medanSeoul = createTrip(adminUserId, "Medan ke Seoul", TripKind.TRAVEL,
                "Asia/Jakarta", "Asia/Seoul",
                now.plusDays(2).withHour(8).withMinute(0).withSecond(0).withNano(0),
                now.plusDays(2).withHour(17).withMinute(0).withSecond(0).withNano(0),
                LocalTime.of(22, 0), LocalTime.of(6, 0), null, null);
        addStep(adminUserId, medanSeoul.getId(), 1, StepType.CAFFEINE, LocalTime.of(14, 0), "Kopi terakhir sebelum sore");
        addStep(adminUserId, medanSeoul.getId(), 1, StepType.SLEEP, LocalTime.of(21, 0), "Majukan tidur 1 jam");
        addStep(adminUserId, medanSeoul.getId(), 2, StepType.LIGHT, LocalTime.of(6, 30), "Cahaya pagi di Seoul");

        Trip jktLondon = createTrip(adminUserId, "Jakarta ke London", TripKind.TRAVEL,
                "Asia/Jakarta", "Europe/London",
                now.plusDays(5).withHour(23).withMinute(0).withSecond(0).withNano(0),
                now.plusDays(6).withHour(10).withMinute(0).withSecond(0).withNano(0),
                LocalTime.of(22, 30), LocalTime.of(6, 30), null, null);
        addStep(adminUserId, jktLondon.getId(), 1, StepType.LIGHT, LocalTime.of(9, 0), "Berjemur pagi waktu London");
        addStep(adminUserId, jktLondon.getId(), 1, StepType.CAFFEINE, LocalTime.of(13, 0), "Kafein siang untuk tahan kantuk");
        addStep(adminUserId, jktLondon.getId(), 1, StepType.SLEEP, LocalTime.of(23, 0), "Tidur malam sesuai waktu lokal");

        Trip nightShift = createTrip(adminUserId, "Shift Malam Pusat Data", TripKind.NIGHT_SHIFT,
                "Asia/Jakarta", "Asia/Jakarta",
                now.plusDays(1).withHour(22).withMinute(0).withSecond(0).withNano(0),
                now.plusDays(2).withHour(6).withMinute(0).withSecond(0).withNano(0),
                LocalTime.of(23, 0), LocalTime.of(7, 0), -6, null);
        addStep(adminUserId, nightShift.getId(), 1, StepType.LIGHT, LocalTime.of(19, 0), "Lampu terang sebelum shift");
        addStep(adminUserId, nightShift.getId(), 1, StepType.SLEEP, LocalTime.of(8, 0), "Tidur pagi setelah shift selesai");

        Trip sgpMakassar = createTrip(adminUserId, "Singapura ke Makassar", TripKind.TRAVEL,
                "Asia/Singapore", "Asia/Makassar",
                now.plusDays(10).withHour(10).withMinute(0).withSecond(0).withNano(0),
                now.plusDays(10).withHour(13).withMinute(30).withSecond(0).withNano(0),
                LocalTime.of(22, 0), LocalTime.of(6, 0), null, null);
        addStep(adminUserId, sgpMakassar.getId(), 1, StepType.LIGHT, LocalTime.of(7, 0), "Jaga ritme cahaya pagi");
        addStep(adminUserId, sgpMakassar.getId(), 1, StepType.SLEEP, LocalTime.of(22, 0), "Tidur sesuai jadwal normal");
    }

    // ------------------------------------------------------------------ Helpers

    private Trip buildValidatedTrip(Integer id, int userId, String title, TripKind kind,
                                    String originZone, String destZone,
                                    LocalDateTime departAt, LocalDateTime arriveAt,
                                    LocalTime usualSleepTime, LocalTime usualWakeTime,
                                    Integer shiftHours, String imagePath) throws ValidationException {
        validatePositiveId(userId, "ID pengguna tidak valid");
        String cleanedTitle = validateTitle(title);
        if (kind == null) {
            throw new ValidationException("Jenis rencana wajib dipilih");
        }
        TimezoneWhitelist.requireAllowed(originZone, "Zona waktu asal");
        String effectiveDestZone;
        Integer effectiveShiftHours;
        if (kind == TripKind.TRAVEL) {
            TimezoneWhitelist.requireAllowed(destZone, "Zona waktu tujuan");
            effectiveDestZone = destZone;
            effectiveShiftHours = null;
        } else {
            effectiveDestZone = originZone;
            if (shiftHours == null || shiftHours < MIN_SHIFT_HOURS || shiftHours > MAX_SHIFT_HOURS || shiftHours == 0) {
                throw new ValidationException("Pergeseran jam shift harus antara -12 sampai 12 dan tidak boleh 0");
            }
            effectiveShiftHours = shiftHours;
        }
        validateScheduleTimes(originZone, effectiveDestZone, departAt, arriveAt, usualSleepTime, usualWakeTime);
        return new Trip(id, userId, cleanedTitle, kind, originZone, effectiveDestZone,
                departAt, arriveAt, usualSleepTime, usualWakeTime, effectiveShiftHours,
                normalizeOptionalPath(imagePath), LocalDateTime.now(clock));
    }

    private static void validateScheduleTimes(String originZone, String destZone,
                                              LocalDateTime departAt, LocalDateTime arriveAt,
                                              LocalTime usualSleepTime, LocalTime usualWakeTime)
            throws ValidationException {
        if (departAt == null || arriveAt == null) {
            throw new ValidationException("Waktu berangkat dan tiba wajib diisi");
        }
        Instant departInstant = ZonedDateTime.of(departAt, ZoneId.of(originZone)).toInstant();
        Instant arriveInstant = ZonedDateTime.of(arriveAt, ZoneId.of(destZone)).toInstant();
        if (!arriveInstant.isAfter(departInstant)) {
            throw new ValidationException("Waktu tiba harus setelah waktu berangkat");
        }
        if (Duration.between(departInstant, arriveInstant).compareTo(Duration.ofHours(MAX_TRIP_DURATION_HOURS)) > 0) {
            throw new ValidationException("Jarak waktu berangkat dan tiba maksimal 48 jam");
        }
        if (usualSleepTime == null || usualWakeTime == null) {
            throw new ValidationException("Jam tidur dan jam bangun wajib diisi");
        }
        if (usualSleepTime.equals(usualWakeTime)) {
            throw new ValidationException("Jam tidur dan jam bangun tidak boleh sama");
        }
    }

    private AdaptationStep getOwnedStep(int userId, int stepId) throws DomainException {
        validatePositiveId(userId, "ID pengguna tidak valid");
        validatePositiveId(stepId, "ID langkah tidak valid");
        AdaptationStep step = steps.findById(stepId)
                .orElseThrow(() -> new EntityNotFoundException("Langkah Adaptasi", stepId));
        if (step.getUserId() != userId) {
            throw new ValidationException("Langkah adaptasi bukan milik Anda");
        }
        return step;
    }

    private Trip findNearestTrip(List<Trip> userTrips) {
        if (userTrips.isEmpty()) {
            return null;
        }
        Instant now = Instant.now(clock);
        return userTrips.stream()
                .filter(t -> !departInstant(t).isBefore(now))
                .min(Comparator.comparing(TripUseCase::departInstant))
                .orElseGet(() -> userTrips.stream()
                        .max(Comparator.comparing(TripUseCase::departInstant))
                        .orElseThrow());
    }

    private static Instant departInstant(Trip trip) {
        return ZonedDateTime.of(trip.getDepartAt(), ZoneId.of(trip.getOriginZone())).toInstant();
    }

    private static boolean matchesKeyword(Trip trip, String needle) {
        if (needle.isEmpty()) {
            return true;
        }
        return trip.getTitle().toLowerCase(Locale.ROOT).contains(needle)
                || trip.getOriginZone().toLowerCase(Locale.ROOT).contains(needle)
                || trip.getDestZone().toLowerCase(Locale.ROOT).contains(needle);
    }

    private static String validateTitle(String title) throws ValidationException {
        if (title == null || title.isBlank()) {
            throw new ValidationException("Judul rencana tidak boleh kosong");
        }
        String cleaned = title.trim();
        if (cleaned.length() > MAX_TITLE_LENGTH) {
            throw new ValidationException("Judul rencana maksimal " + MAX_TITLE_LENGTH + " karakter");
        }
        return cleaned;
    }

    private static void validatePositiveId(int id, String message) throws ValidationException {
        if (id <= 0) {
            throw new ValidationException(message);
        }
    }

    private static String normalizeOptionalPath(String path) {
        return (path == null || path.isBlank()) ? null : path.trim();
    }
}
