package org.delcom.ifs25039springbootjam.adapter.ai;

import org.delcom.ifs25039springbootjam.domain.entity.AiGeneratedStep;
import org.delcom.ifs25039springbootjam.domain.entity.ShiftDirection;
import org.delcom.ifs25039springbootjam.domain.entity.StepType;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.repository.IJamAiService;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneCalculation;

import java.time.LocalTime;
import java.util.List;

/** Implementasi IJamAiService di memori untuk pengujian atau simulasi tanpa API eksternal. */
public class InMemoryJamAiService implements IJamAiService {

    @Override
    public List<AiGeneratedStep> generatePlan(Trip trip, TimezoneCalculation calculation, String prompt) {
        int shiftPerDay = calculation.direction() == ShiftDirection.EAST ? -1 : 1;
        if (calculation.direction() == ShiftDirection.NONE) {
            shiftPerDay = 0;
        }
        LocalTime day1Sleep = trip.getUsualSleepTime().plusHours(shiftPerDay);
        LocalTime day1Wake = trip.getUsualWakeTime().plusHours(shiftPerDay);
        return List.of(
                new AiGeneratedStep(1, StepType.LIGHT, day1Wake.plusMinutes(30),
                        "Paparan cahaya pagi bertahap (" + calculation.direction().label() + ")"),
                new AiGeneratedStep(1, StepType.CAFFEINE, day1Sleep.minusHours(8),
                        "Batas akhir kafein hari pertama"),
                new AiGeneratedStep(1, StepType.SLEEP, day1Sleep,
                        "Jadwal tidur adaptasi hari pertama")
        );
    }
}
