package org.delcom.ifs25039springbootjam.domain.time;

import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Kalkulator Waktu Mundur (Reverse Time Planner) dengan daftar aktivitas persiapan dinamis
 * dan toleransi macet/buffer agar pengguna tidak terlambat.
 */
public final class ReverseTimeCalculator {

    private static final int MAX_STEP_MINUTES = 720;

    public record PrepItem(String name, int minutes) {
    }

    public record ScheduledPrepItem(String name, int minutes, LocalTime startAt, LocalTime endAt) {
    }

    public record ReversePlan(
            LocalTime startPrepAt,
            LocalTime eventStartAt,
            int totalMinutes,
            List<ScheduledPrepItem> timeline) {
    }

    private ReverseTimeCalculator() {
    }

    public static ReversePlan planBackward(LocalTime eventStart, List<PrepItem> items, int trafficToleranceMinutes)
            throws ValidationException {
        if (eventStart == null) {
            throw new ValidationException("Jam mulai acara wajib diisi");
        }
        if (trafficToleranceMinutes < 0 || trafficToleranceMinutes > MAX_STEP_MINUTES) {
            throw new ValidationException("Toleransi macet harus antara 0 sampai 720 menit");
        }
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Tambahkan minimal 1 aktivitas persiapan");
        }
        for (PrepItem item : items) {
            if (item == null || item.name() == null || item.name().isBlank()) {
                throw new ValidationException("Nama aktivitas persiapan tidak boleh kosong");
            }
            if (item.minutes() <= 0 || item.minutes() > MAX_STEP_MINUTES) {
                throw new ValidationException("Durasi '" + item.name().trim() + "' harus antara 1 sampai 720 menit");
            }
        }

        LocalTime cursor = eventStart;
        List<ScheduledPrepItem> reversed = new ArrayList<>();
        int totalMinutes = 0;

        if (trafficToleranceMinutes > 0) {
            LocalTime start = cursor.minusMinutes(trafficToleranceMinutes);
            reversed.add(new ScheduledPrepItem("Toleransi Macet / Tiba Lebih Awal",
                    trafficToleranceMinutes, start, cursor));
            cursor = start;
            totalMinutes += trafficToleranceMinutes;
        }

        for (int i = items.size() - 1; i >= 0; i--) {
            PrepItem item = items.get(i);
            LocalTime start = cursor.minusMinutes(item.minutes());
            reversed.add(new ScheduledPrepItem(item.name().trim(), item.minutes(), start, cursor));
            cursor = start;
            totalMinutes += item.minutes();
        }

        Collections.reverse(reversed);
        return new ReversePlan(cursor, eventStart, totalMinutes, List.copyOf(reversed));
    }
}
