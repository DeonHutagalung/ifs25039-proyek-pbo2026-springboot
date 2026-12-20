package org.delcom.ifs25039springbootjam.domain.time;

import org.delcom.ifs25039springbootjam.domain.entity.SeverityLevel;
import org.delcom.ifs25039springbootjam.domain.entity.ShiftDirection;

/** Hasil perhitungan deterministik selisih zona waktu dan estimasi adaptasi. */
public record TimezoneCalculation(
        int offsetMinutes,
        ShiftDirection direction,
        int hoursCeil,
        SeverityLevel severity,
        int recoveryDays) {
}
