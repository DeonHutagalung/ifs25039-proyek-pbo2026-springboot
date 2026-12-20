package org.delcom.ifs25039springbootjam.domain.time;

import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Kalkulator siklus tidur manusia (kelipatan 90 menit + 15 menit waktu mulai terlelap).
 * Menghasilkan pilihan jam tidur ideal agar pengguna bangun di akhir siklus tidur.
 */
public final class SleepCycleCalculator {

    public static final int CYCLE_MINUTES = 90;
    public static final int FALL_ASLEEP_MINUTES = 15;
    private static final int[] RECOMMENDED_CYCLES = {6, 5, 4, 3};

    public record SleepOption(
            int cycles,
            int sleepHours,
            int sleepRemainingMinutes,
            LocalTime bedtime,
            String qualityLabel) {
    }

    private SleepCycleCalculator() {
    }

    public static List<SleepOption> recommendBedtimes(LocalTime wakeTime) throws ValidationException {
        if (wakeTime == null) {
            throw new ValidationException("Jam bangun pagi wajib diisi");
        }
        List<SleepOption> options = new ArrayList<>();
        for (int cycles : RECOMMENDED_CYCLES) {
            int sleepMinutes = cycles * CYCLE_MINUTES;
            LocalTime bedtime = wakeTime.minusMinutes((long) sleepMinutes + FALL_ASLEEP_MINUTES);
            options.add(new SleepOption(
                    cycles,
                    sleepMinutes / 60,
                    sleepMinutes % 60,
                    bedtime,
                    labelFor(cycles)));
        }
        return options;
    }

    /** Menghitung waktu bangun paling segar jika tidur dimulai pada sleepTime (+15m terlelap + N*90m). */
    public static List<SleepOption> recommendWakeTimes(LocalTime sleepTime) throws ValidationException {
        if (sleepTime == null) {
            throw new ValidationException("Jam mulai tidur wajib diisi");
        }
        List<SleepOption> options = new ArrayList<>();
        for (int cycles : RECOMMENDED_CYCLES) {
            int sleepMinutes = cycles * CYCLE_MINUTES;
            LocalTime wakeAt = sleepTime.plusMinutes((long) sleepMinutes + FALL_ASLEEP_MINUTES);
            options.add(new SleepOption(
                    cycles,
                    sleepMinutes / 60,
                    sleepMinutes % 60,
                    wakeAt,
                    labelFor(cycles)));
        }
        return options;
    }

    private static String labelFor(int cycles) {
        return switch (cycles) {
            case 6 -> "Optimal (Tidur Panjang)";
            case 5 -> "Paling Ideal (Standar Sehat)";
            case 4 -> "Cukup (Jadwal Padat)";
            default -> "Minimal (Darurat)";
        };
    }
}
