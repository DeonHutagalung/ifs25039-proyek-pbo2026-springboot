package org.delcom.ifs25039springbootjam.domain.entity;

import java.time.LocalTime;

/** Hasil sementara rekomendasi langkah adaptasi yang dihasilkan AI sebelum diterapkan. */
public record AiGeneratedStep(int dayNumber, StepType type, LocalTime time, String note) {
}
