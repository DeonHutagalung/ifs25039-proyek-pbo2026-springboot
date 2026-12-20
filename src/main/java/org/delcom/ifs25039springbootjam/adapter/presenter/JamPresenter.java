package org.delcom.ifs25039springbootjam.adapter.presenter;

import org.delcom.ifs25039springbootjam.domain.entity.Chronotype;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneCalculation;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Format teks angka domain, waktu, dan pesan umpan balik untuk tampilan UI. */
public class JamPresenter {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    /** Contoh: "+2 jam, timur", "+5,5 jam, timur", "-1,5 jam, barat", "0 jam, tetap". */
    public String formatOffsetAndDirection(TimezoneCalculation calc) {
        if (calc == null) {
            return "-";
        }
        int absMin = Math.abs(calc.offsetMinutes());
        int hours = absMin / 60;
        int rem = absMin % 60;
        String sign = calc.offsetMinutes() > 0 ? "+" : (calc.offsetMinutes() < 0 ? "-" : "");
        String hourLabel;
        if (rem == 0) {
            hourLabel = sign + hours + " jam";
        } else if (rem == 30) {
            hourLabel = sign + hours + ",5 jam";
        } else {
            hourLabel = sign + hours + "j " + rem + "m";
        }
        return hourLabel + ", " + calc.direction().label().toLowerCase(Locale.ROOT);
    }

    /** Contoh: "Estimasi 2 hari (Rendah)". */
    public String formatRecovery(TimezoneCalculation calc) {
        if (calc == null) {
            return "-";
        }
        return "Estimasi " + calc.recoveryDays() + " hari (" + calc.severity().label() + ")";
    }

    public String formatStepsProgress(int done, int total) {
        return done + "/" + total;
    }

    public String formatHourlyValue(Long hourlyValue) {
        return hourlyValue == null ? "-" : String.format(Locale.US, "Rp %,d/jam", hourlyValue);
    }

    public String formatGoldenHours(Chronotype chronotype) {
        return chronotype == null ? "-" : chronotype.goldenHours();
    }

    public String formatDateTime(LocalDateTime time) {
        return time == null ? "-" : DATE_TIME.format(time);
    }

    public String formatTime(LocalTime time) {
        return time == null ? "-" : TIME.format(time);
    }

    public String tripAddedMessage(Trip trip) {
        return "Rencana ditambahkan: " + trip.getTitle();
    }

    public String tripUpdatedMessage(Trip trip) {
        return "Rencana diperbarui: " + trip.getTitle();
    }

    public String tripDeletedMessage(Trip trip) {
        return "Rencana dihapus: " + trip.getTitle();
    }

    public String aiAppliedMessage(int count) {
        return count + " langkah adaptasi dari AI berhasil diterapkan";
    }
}
