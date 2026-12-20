package org.delcom.ifs25039springbootjam.usecase;

import org.delcom.ifs25039springbootjam.domain.entity.AdaptationStep;
import org.delcom.ifs25039springbootjam.domain.entity.AiGeneratedStep;
import org.delcom.ifs25039springbootjam.domain.entity.StepType;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.domain.repository.IAdaptationStepRepository;
import org.delcom.ifs25039springbootjam.domain.repository.IJamAiService;
import org.delcom.ifs25039springbootjam.domain.repository.ITripRepository;
import org.delcom.ifs25039springbootjam.domain.time.AdaptationStepValidator;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneCalculation;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneCalculator;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Use case penyusunan jadwal adaptasi bertahap berbasis AI dengan validasi aturan domain. */
public class JamAiUseCase {

    private static final int MAX_PROMPT_LENGTH = 4000;

    private final IJamAiService ai;
    private final ITripRepository trips;
    private final IAdaptationStepRepository steps;
    private final Clock clock;

    public JamAiUseCase(IJamAiService ai, ITripRepository trips, IAdaptationStepRepository steps, Clock clock) {
        this.ai = ai;
        this.trips = trips;
        this.steps = steps;
        this.clock = clock;
    }

    /** Menghasilkan pratinjau jadwal adaptasi valid tanpa langsung menyimpannya ke database. */
    public List<AiGeneratedStep> generateSchedule(int userId, int tripId, String prompt) throws DomainException {
        Trip trip = requireOwnedTrip(userId, tripId);
        if (prompt == null || prompt.isBlank()) {
            throw new ValidationException("Prompt konteks jadwal tidak boleh kosong");
        }
        if (prompt.length() > MAX_PROMPT_LENGTH) {
            throw new ValidationException("Prompt maksimal " + MAX_PROMPT_LENGTH + " karakter");
        }
        TimezoneCalculation calculation = TimezoneCalculator.calculate(trip);
        List<AiGeneratedStep> candidates = ai.generatePlan(trip, calculation, prompt.trim());
        List<AdaptationStep> working = new ArrayList<>(steps.findByTripId(tripId));
        List<AiGeneratedStep> valid = new ArrayList<>();

        filterByPass(trip, candidates, working, valid, true);
        filterByPass(trip, candidates, working, valid, false);

        valid.sort(Comparator.comparingInt(AiGeneratedStep::dayNumber).thenComparing(AiGeneratedStep::time));
        if (valid.isEmpty()) {
            throw new ValidationException("AI tidak menghasilkan jadwal yang valid");
        }
        return valid;
    }

    /** Menerapkan seluruh item pratinjau AI yang valid menjadi AdaptationStep tersimpan. */
    public List<AdaptationStep> applySchedule(int userId, int tripId, List<AiGeneratedStep> items)
            throws DomainException {
        Trip trip = requireOwnedTrip(userId, tripId);
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Tidak ada langkah adaptasi untuk diterapkan");
        }
        for (AiGeneratedStep item : items) {
            if (item == null) {
                throw new ValidationException("Terdapat langkah AI yang kosong");
            }
        }
        List<AdaptationStep> working = new ArrayList<>(steps.findByTripId(tripId));
        List<AdaptationStep> saved = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now(clock);
        for (boolean sleepOnly : new boolean[]{true, false}) {
            for (AiGeneratedStep item : items) {
                if ((item.type() == StepType.SLEEP) != sleepOnly) {
                    continue;
                }
                AdaptationStepValidator.validateStep(trip, working, item.dayNumber(), item.type(), item.time());
                String note = AdaptationStepValidator.validateAndCleanNote(item.note(), true);
                AdaptationStep entity = steps.save(new AdaptationStep(
                        null, tripId, userId, item.dayNumber(), item.type(), item.time(), note, false, null, now));
                working.add(entity);
                saved.add(entity);
            }
        }
        return saved;
    }

    private void filterByPass(Trip trip, List<AiGeneratedStep> candidates,
                              List<AdaptationStep> working, List<AiGeneratedStep> valid, boolean sleepOnly) {
        LocalDateTime now = LocalDateTime.now(clock);
        for (AiGeneratedStep item : candidates) {
            if (item == null) {
                continue;
            }
            boolean isSleep = item.type() == StepType.SLEEP;
            if (isSleep != sleepOnly) {
                continue;
            }
            try {
                AdaptationStepValidator.validateStep(trip, working, item.dayNumber(), item.type(), item.time());
                String cleanedNote = AdaptationStepValidator.validateAndCleanNote(item.note(), true);
                AiGeneratedStep cleaned = new AiGeneratedStep(item.dayNumber(), item.type(), item.time(), cleanedNote);
                valid.add(cleaned);
                working.add(new AdaptationStep(null, trip.getId(), trip.getUserId(),
                        cleaned.dayNumber(), cleaned.type(), cleaned.time(), cleanedNote, false, null, now));
            } catch (ValidationException ignored) {
                // Item AI yang melanggar aturan domain dibuang sesuai spesifikasi.
            }
        }
    }

    private Trip requireOwnedTrip(int userId, int tripId) throws DomainException {
        if (userId <= 0) {
            throw new ValidationException("ID pengguna tidak valid");
        }
        if (tripId <= 0) {
            throw new ValidationException("ID rencana tidak valid");
        }
        Trip trip = trips.findById(tripId)
                .orElseThrow(() -> new EntityNotFoundException("Rencana Trip", tripId));
        if (trip.getUserId() != userId) {
            throw new ValidationException("Rencana Trip bukan milik Anda");
        }
        return trip;
    }
}
