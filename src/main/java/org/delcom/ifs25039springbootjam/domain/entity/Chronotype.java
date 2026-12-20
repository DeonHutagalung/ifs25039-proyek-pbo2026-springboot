package org.delcom.ifs25039springbootjam.domain.entity;

/** Kronotipe pengguna beserta rekomendasi jam emas (bukan hasil AI). */
public enum Chronotype {
    MORNING("Pagi (Morning)", "08:00-11:00"),
    NIGHT("Malam (Night)", "20:00-23:00");

    private final String label;
    private final String goldenHours;

    Chronotype(String label, String goldenHours) {
        this.label = label;
        this.goldenHours = goldenHours;
    }

    public String label() {
        return label;
    }

    public String goldenHours() {
        return goldenHours;
    }
}
