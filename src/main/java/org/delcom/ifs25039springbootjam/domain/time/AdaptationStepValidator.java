package org.delcom.ifs25039springbootjam.domain.time;

import org.delcom.ifs25039springbootjam.domain.entity.AdaptationStep;
import org.delcom.ifs25039springbootjam.domain.entity.StepType;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;

import java.time.LocalTime;
import java.util.List;

/** Validasi aturan domain untuk langkah adaptasi (SLEEP, CAFFEINE, LIGHT). */
public final class AdaptationStepValidator {

    public static final int MIN_DAY = 1;
    public static final int MAX_DAY = 7;
    private static final int MINUTES_PER_DAY = 24 * 60;
    private static final int CAFFEINE_MIN_GAP_MINUTES = 6 * 60;
    private static final int MAX_NOTE_LENGTH = 500;

    private AdaptationStepValidator() {
    }

    public static String validateAndCleanNote(String note, boolean required) throws ValidationException {
        if (note == null || note.isBlank()) {
            if (required) {
                throw new ValidationException("Catatan langkah tidak boleh kosong");
            }
            return "";
        }
        String cleaned = note.trim();
        if (cleaned.length() > MAX_NOTE_LENGTH) {
            throw new ValidationException("Catatan maksimal " + MAX_NOTE_LENGTH + " karakter");
        }
        return cleaned;
    }

    public static void validateStep(Trip trip, List<AdaptationStep> existingSteps,
                                    int dayNumber, StepType type, LocalTime time) throws ValidationException {
        if (dayNumber < MIN_DAY || dayNumber > MAX_DAY) {
            throw new ValidationException("Hari adaptasi harus antara 1 sampai 7");
        }
        if (type == null) {
            throw new ValidationException("Tipe langkah adaptasi wajib dipilih");
        }
        if (time == null) {
            throw new ValidationException("Waktu langkah adaptasi wajib diisi");
        }
        int sleepDuration = sleepDurationMinutes(trip);
        AdaptationStep existingSleep = findSleepForDay(existingSteps, dayNumber);
        if (type == StepType.SLEEP) {
            validateSleepStep(existingSteps, dayNumber, time, sleepDuration, existingSleep);
        } else if (type == StepType.CAFFEINE) {
            if (existingSleep != null && isCaffeineTooClose(time, existingSleep.getTime())) {
                throw new ValidationException("Kafein terlalu dekat dengan waktu tidur");
            }
        } else {
            LocalTime sleepStart = existingSleep != null ? existingSleep.getTime() : trip.getUsualSleepTime();
            if (isInsideSleepWindow(time, sleepStart, sleepDuration)) {
                throw new ValidationException("Paparan cahaya tidak boleh di dalam jendela tidur");
            }
        }
    }

    private static void validateSleepStep(List<AdaptationStep> existingSteps, int dayNumber, LocalTime sleepTime,
                                          int sleepDuration, AdaptationStep existingSleep) throws ValidationException {
        if (existingSleep != null) {
            throw new ValidationException("Maksimum 1 langkah SLEEP per hari untuk satu Trip");
        }
        for (AdaptationStep step : existingSteps) {
            if (step.getDayNumber() != dayNumber) {
                continue;
            }
            if (step.getType() == StepType.CAFFEINE && isCaffeineTooClose(step.getTime(), sleepTime)) {
                throw new ValidationException("Kafein terlalu dekat dengan waktu tidur");
            }
            if (step.getType() == StepType.LIGHT && isInsideSleepWindow(step.getTime(), sleepTime, sleepDuration)) {
                throw new ValidationException("Paparan cahaya tidak boleh di dalam jendela tidur");
            }
        }
    }

    private static AdaptationStep findSleepForDay(List<AdaptationStep> steps, int dayNumber) {
        for (AdaptationStep step : steps) {
            if (step.getDayNumber() == dayNumber && step.getType() == StepType.SLEEP) {
                return step;
            }
        }
        return null;
    }

    static int sleepDurationMinutes(Trip trip) {
        return Math.floorMod(toMinutes(trip.getUsualWakeTime()) - toMinutes(trip.getUsualSleepTime()), MINUTES_PER_DAY);
    }

    static boolean isCaffeineTooClose(LocalTime caffeineTime, LocalTime sleepTime) {
        int minutesBeforeSleep = Math.floorMod(toMinutes(sleepTime) - toMinutes(caffeineTime), MINUTES_PER_DAY);
        return minutesBeforeSleep < CAFFEINE_MIN_GAP_MINUTES;
    }

    static boolean isInsideSleepWindow(LocalTime lightTime, LocalTime sleepStart, int sleepDurationMinutes) {
        int offsetFromSleep = Math.floorMod(toMinutes(lightTime) - toMinutes(sleepStart), MINUTES_PER_DAY);
        return offsetFromSleep < sleepDurationMinutes;
    }

    private static int toMinutes(LocalTime time) {
        return time.getHour() * 60 + time.getMinute();
    }
}
