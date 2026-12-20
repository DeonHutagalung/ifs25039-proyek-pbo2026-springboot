package org.delcom.ifs25039springbootjam.domain.entity;

/** Jenis langkah adaptasi harian (tidur, paparan cahaya, atau konsumsi kafein). */
public enum StepType {
    SLEEP("Tidur"),
    LIGHT("Cahaya"),
    CAFFEINE("Kafein");

    private final String label;

    StepType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
