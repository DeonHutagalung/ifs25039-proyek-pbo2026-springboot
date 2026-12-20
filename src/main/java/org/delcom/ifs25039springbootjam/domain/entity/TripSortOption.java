package org.delcom.ifs25039springbootjam.domain.entity;

import java.time.LocalDateTime;
import java.util.Comparator;

/** Opsi pengurutan rencana Trip. Default dashboard: NEWEST_FIRST. */
public enum TripSortOption {
    NEWEST_FIRST("Terbaru", (a, b) -> compareTime(b.getUpdatedAt(), a.getUpdatedAt(), b.getId(), a.getId())),
    OLDEST_FIRST("Terlama", (a, b) -> compareTime(a.getUpdatedAt(), b.getUpdatedAt(), a.getId(), b.getId())),
    DEPART_SOONEST("Berangkat terdekat", (a, b) -> compareTime(a.getDepartAt(), b.getDepartAt(), a.getId(), b.getId())),
    TITLE_AZ("Judul A-Z", (a, b) -> a.getTitle().compareToIgnoreCase(b.getTitle()));

    private final String label;
    private final Comparator<Trip> comparator;

    TripSortOption(String label, Comparator<Trip> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public String label() {
        return label;
    }

    public Comparator<Trip> comparator() {
        return comparator;
    }

    private static int compareTime(LocalDateTime first, LocalDateTime second, Integer firstId, Integer secondId) {
        int c = first.compareTo(second);
        return c != 0 ? c : Integer.compare(idOf(firstId), idOf(secondId));
    }

    private static int idOf(Integer id) {
        return id == null ? 0 : id;
    }
}
