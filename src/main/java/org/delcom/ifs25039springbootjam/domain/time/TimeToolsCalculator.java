package org.delcom.ifs25039springbootjam.domain.time;

import org.delcom.ifs25039springbootjam.domain.entity.Chronotype;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Kalkulator alat waktu harian: Time-to-Money, evaluasi delegasi, Jam Balik anti-telat,
 * konverter prime-time lintas zona, dan penilaian status energi harian.
 */
public final class TimeToolsCalculator {

    private static final int MINUTES_PER_HOUR = 60;
    private static final int WORK_HOURS_PER_DAY = 8;
    private static final int MAX_PLANNER_MINUTES = 720;

    public record PurchaseCostResult(long totalMinutes, long hours, long remainingMinutes, long workDays) {
    }

    public record MonthlyPurchaseBreakdown(
            long hourlyRate,
            long hours,
            long remainingMinutes,
            long percentOfMonthlyIncome,
            long actualWorkDays) {
    }

    public record DelegationResult(long selfOpportunityCost, boolean worthDelegating, long differenceRupiah) {
    }

    public record ReverseScheduleResult(
            LocalTime startPrep,
            LocalTime mustDepart,
            LocalTime safeArrival,
            int totalLeadMinutes) {
    }

    public record EnergyAssessment(
            String phaseLabel,
            int recommendedFocusMinutes,
            boolean caffeineAllowed,
            String advice) {
    }

    public record DailyFreeTimeResult(
            int freeMinutes,
            int overloadMinutes,
            int sleepMinutes,
            int workMinutes,
            int routineMinutes,
            int loggedMinutes,
            int freePercentOfDay,
            long potentialValueRupiah,
            int pomodoroCapacity,
            int productiveSplitMinutes,
            int leisureSplitMinutes) {
    }

    private TimeToolsCalculator() {
    }

    public static long hourlyRateFromMonthly(long monthlyIncome, int workHoursPerMonth)
            throws ValidationException {
        if (monthlyIncome <= 0) {
            throw new ValidationException("Penghasilan / uang saku bulanan harus lebih dari 0");
        }
        if (workHoursPerMonth <= 0 || workHoursPerMonth > 744) {
            throw new ValidationException("Total jam kerja/belajar per bulan harus antara 1 sampai 744");
        }
        long rate = monthlyIncome / workHoursPerMonth;
        if (rate <= 0) {
            throw new ValidationException("Tarif per jam terlalu kecil (kurang dari Rp 1/jam)");
        }
        return rate;
    }

    public static PurchaseCostResult calculatePurchaseCost(long priceRupiah, Long hourlyValue)
            throws ValidationException {
        if (hourlyValue == null || hourlyValue <= 0) {
            throw new ValidationException("Isi Target Bulanan dan Jam Kerja di Profil terlebih dahulu");
        }
        if (priceRupiah < 0) {
            throw new ValidationException("Harga barang tidak boleh negatif");
        }
        long totalMinutes = priceRupiah == 0 ? 0 : (priceRupiah * MINUTES_PER_HOUR + hourlyValue - 1) / hourlyValue;
        long hours = totalMinutes / MINUTES_PER_HOUR;
        long rem = totalMinutes % MINUTES_PER_HOUR;
        long workDays = hours == 0 ? 0 : (hours + WORK_HOURS_PER_DAY - 1) / WORK_HOURS_PER_DAY;
        return new PurchaseCostResult(totalMinutes, hours, rem, workDays);
    }

    public static MonthlyPurchaseBreakdown calculateMonthlyPurchaseBreakdown(
            long priceRupiah, long monthlyIncome, int workHoursPerMonth) throws ValidationException {
        long rate = hourlyRateFromMonthly(monthlyIncome, workHoursPerMonth);
        PurchaseCostResult cost = calculatePurchaseCost(priceRupiah, rate);
        long percentOfIncome = priceRupiah == 0 ? 0 : (priceRupiah * 100 + monthlyIncome - 1) / monthlyIncome;
        long monthlyMinutes = (long) workHoursPerMonth * MINUTES_PER_HOUR;
        long actualWorkDays = priceRupiah == 0 ? 0 : (cost.totalMinutes() * 22L + monthlyMinutes - 1) / monthlyMinutes;
        return new MonthlyPurchaseBreakdown(rate, cost.hours(), cost.remainingMinutes(),
                percentOfIncome, actualWorkDays);
    }

    /** Menghitung nilai waktu berjalan (rupiah) berdasarkan detik berlalu, tarif per jam, dan jumlah orang. */
    public static long elapsedTimeValue(long elapsedSeconds, long hourlyRate, int participants)
            throws ValidationException {
        if (elapsedSeconds < 0) {
            throw new ValidationException("Durasi detik tidak boleh negatif");
        }
        if (hourlyRate <= 0) {
            throw new ValidationException("Tarif per jam harus lebih dari 0");
        }
        if (participants <= 0) {
            throw new ValidationException("Jumlah peserta minimal 1");
        }
        return (elapsedSeconds * hourlyRate * participants) / 3600L;
    }

    public static DelegationResult evaluateDelegation(int taskMinutes, long serviceCostRupiah, Long hourlyValue)
            throws ValidationException {
        if (hourlyValue == null || hourlyValue <= 0) {
            throw new ValidationException("Isi Target Bulanan dan Jam Kerja di Profil terlebih dahulu");
        }
        if (taskMinutes <= 0) {
            throw new ValidationException("Durasi pekerjaan harus lebih dari 0 menit");
        }
        if (serviceCostRupiah < 0) {
            throw new ValidationException("Biaya jasa tidak boleh negatif");
        }
        long selfCost = (taskMinutes * hourlyValue) / MINUTES_PER_HOUR;
        boolean worth = serviceCostRupiah < selfCost;
        return new DelegationResult(selfCost, worth, Math.abs(selfCost - serviceCostRupiah));
    }

    public static ReverseScheduleResult calculateReverseSchedule(
            LocalTime targetArrival, int prepMinutes, int travelMinutes, int bufferMinutes)
            throws ValidationException {
        if (targetArrival == null) {
            throw new ValidationException("Jam acara/tiba wajib diisi");
        }
        validateDuration(prepMinutes, "Durasi persiapan");
        validateDuration(travelMinutes, "Durasi perjalanan");
        validateDuration(bufferMinutes, "Buffer aman");
        LocalTime safeArrival = targetArrival.minusMinutes(bufferMinutes);
        LocalTime mustDepart = safeArrival.minusMinutes(travelMinutes);
        LocalTime startPrep = mustDepart.minusMinutes(prepMinutes);
        return new ReverseScheduleResult(startPrep, mustDepart, safeArrival,
                prepMinutes + travelMinutes + bufferMinutes);
    }

    public static ZonedDateTime convertZoneTime(LocalDateTime dateTime, String fromZone, String toZone)
            throws ValidationException {
        if (dateTime == null) {
            throw new ValidationException("Tanggal & jam target wajib diisi");
        }
        ZoneId source = TimezoneWhitelist.requireAllowed(fromZone, "Zona asal");
        ZoneId target = TimezoneWhitelist.requireAllowed(toZone, "Zona tujuan");
        return ZonedDateTime.of(dateTime, source).withZoneSameInstant(target);
    }

    public static EnergyAssessment assessEnergy(Chronotype chronotype, LocalTime currentTime, LocalTime sleepTime) {
        boolean caffeineOk = sleepTime == null || !AdaptationStepValidator.isCaffeineTooClose(currentTime, sleepTime);
        if (isGoldenNow(chronotype, currentTime)) {
            return new EnergyAssessment("Jam Emas (Fokus Puncak)", 50, caffeineOk,
                    "Energi puncak! Gunakan untuk tugas tersulit dengan sesi fokus 50 menit.");
        }
        if (!caffeineOk) {
            return new EnergyAssessment("Fase Jelang Tidur", 15, false,
                    "Kurang dari 6 jam sebelum tidur: hindari kafein dan pilih tugas ringan.");
        }
        return new EnergyAssessment("Ritme Normal", 25, true,
                "Cocok untuk sesi fokus 25 menit (Pomodoro) dan pekerjaan rutin.");
    }

    private static boolean isGoldenNow(Chronotype chronotype, LocalTime time) {
        if (chronotype == Chronotype.MORNING) {
            return !time.isBefore(LocalTime.of(8, 0)) && time.isBefore(LocalTime.of(11, 0));
        }
        if (chronotype == Chronotype.NIGHT) {
            return !time.isBefore(LocalTime.of(20, 0)) && time.isBefore(LocalTime.of(23, 0));
        }
        return false;
    }

    private static void validateDuration(int minutes, String label) throws ValidationException {
        if (minutes < 0 || minutes > MAX_PLANNER_MINUTES) {
            throw new ValidationException(label + " harus antara 0 sampai 720 menit");
        }
    }

    /** Menghitung sisa waktu kosong murni dari anggaran 24 jam (1440 menit) beserta nilai produktifnya. */
    public static DailyFreeTimeResult calculateDailyFreeTime(
            int sleepHours, int workHours, int routineMinutes, int loggedTodayMinutes, long hourlyRate)
            throws ValidationException {
        validateRange(sleepHours, 0, 16, "Jam tidur harian");
        validateRange(workHours, 0, 16, "Jam kerja / kuliah harian");
        validateRange(routineMinutes, 0, 480, "Menit rutinitas harian");
        if (loggedTodayMinutes < 0) {
            throw new ValidationException("Catatan aktivitas hari ini tidak boleh negatif");
        }
        if (hourlyRate <= 0) {
            throw new ValidationException("Tarif per jam harus lebih dari 0");
        }
        int sleepMins = sleepHours * MINUTES_PER_HOUR;
        int workMins = workHours * MINUTES_PER_HOUR;
        int used = sleepMins + workMins + routineMinutes + loggedTodayMinutes;
        int free = Math.max(0, 1440 - used);
        int overload = Math.max(0, used - 1440);
        int pct = (free * 100) / 1440;
        long potentialValue = (free * hourlyRate) / MINUTES_PER_HOUR;
        int pomodoros = free / 25;
        int productiveSplit = (free * 70) / 100;
        int leisureSplit = free - productiveSplit;
        return new DailyFreeTimeResult(
                free, overload, sleepMins, workMins, routineMinutes, loggedTodayMinutes,
                pct, potentialValue, pomodoros, productiveSplit, leisureSplit);
    }

    private static void validateRange(int value, int min, int max, String label) throws ValidationException {
        if (value < min || value > max) {
            throw new ValidationException(label + " harus antara " + min + " sampai " + max);
        }
    }
}
