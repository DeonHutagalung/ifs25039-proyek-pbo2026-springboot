package org.delcom.ifs25039springbootjam.domain.entity;

/** Filter daftar rencana berdasarkan jenisnya. */
public enum TripKindFilter {
    ALL("Semua Tipe", null),
    TRAVEL("Perjalanan Lintas Zona", TripKind.TRAVEL),
    NIGHT_SHIFT("Shift Malam", TripKind.NIGHT_SHIFT);

    private final String label;
    private final TripKind target;

    TripKindFilter(String label, TripKind target) {
        this.label = label;
        this.target = target;
    }

    public String label() {
        return label;
    }

    public boolean matches(Trip trip) {
        return target == null || trip.getKind() == target;
    }
}
