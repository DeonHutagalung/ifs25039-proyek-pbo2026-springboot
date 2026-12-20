package org.delcom.ifs25039springbootjam.domain.entity;

/** Jenis catatan pada Time Bank dan pelacak waktu terbuang. */
public enum TimeEntryKind {
    DEPOSIT("Tabungan Fokus (+)"),
    WITHDRAW("Cairkan Hiburan (-)"),
    LOSS("Waktu Terbuang (Boncos)");

    private final String label;

    TimeEntryKind(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
