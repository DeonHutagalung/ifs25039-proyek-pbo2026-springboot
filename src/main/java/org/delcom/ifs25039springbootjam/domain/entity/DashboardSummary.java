package org.delcom.ifs25039springbootjam.domain.entity;

import org.delcom.ifs25039springbootjam.domain.time.TimezoneCalculation;

/**
 * Data ringkasan untuk 6 kartu dashboard Jam Saya:
 * 1) totalTrips, 2) nearestCalculation (selisih zona + arah),
 * 3) nearestCalculation (estimasi hari pemulihan + keparahan),
 * 4) nearestStepsDone / nearestStepsTotal, 5) hourlyValue, 6) chronotype (jam emas).
 */
public record DashboardSummary(
        int totalTrips,
        String nearestTripTitle,
        TimezoneCalculation nearestCalculation,
        int nearestStepsDone,
        int nearestStepsTotal,
        Long hourlyValue,
        Chronotype chronotype) {
}
