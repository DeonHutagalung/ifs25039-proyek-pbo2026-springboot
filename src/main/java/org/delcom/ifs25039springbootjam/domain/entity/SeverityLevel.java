package org.delcom.ifs25039springbootjam.domain.entity;

/** Tingkat keparahan estimasi jet lag / pergeseran sirkadian. */
public enum SeverityLevel {
    LOW("Rendah"),
    MEDIUM("Sedang"),
    HIGH("Tinggi");

    private final String label;

    SeverityLevel(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
