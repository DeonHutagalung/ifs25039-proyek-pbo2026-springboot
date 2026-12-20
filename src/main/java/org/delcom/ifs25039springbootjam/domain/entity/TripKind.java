package org.delcom.ifs25039springbootjam.domain.entity;

/** Jenis rencana adaptasi: perjalanan lintas zona atau shift malam. */
public enum TripKind {
    TRAVEL("Perjalanan Lintas Zona"),
    NIGHT_SHIFT("Shift Malam");

    private final String label;

    TripKind(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
