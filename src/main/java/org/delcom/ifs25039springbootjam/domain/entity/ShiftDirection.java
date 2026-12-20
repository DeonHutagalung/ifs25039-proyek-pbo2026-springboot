package org.delcom.ifs25039springbootjam.domain.entity;

/** Arah pergeseran jam biologis berdasarkan selisih offset zona waktu. */
public enum ShiftDirection {
    EAST("Timur"),
    WEST("Barat"),
    NONE("Tetap");

    private final String label;

    ShiftDirection(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
