package org.delcom.ifs25039springbootjam.domain.entity;

import java.time.LocalDateTime;

/** Entitas catatan Time Bank (deposit fokus, penarikan hiburan, atau audit waktu terbuang). */
public class TimeEntry {

    private Integer id;
    private final int userId;
    private final TimeEntryKind kind;
    private final String title;
    private final int minutes;
    private final LocalDateTime createdAt;

    public TimeEntry(Integer id, int userId, TimeEntryKind kind, String title, int minutes, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.kind = kind;
        this.title = title;
        this.minutes = minutes;
        this.createdAt = createdAt;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public int getUserId() { return userId; }
    public TimeEntryKind getKind() { return kind; }
    public String getTitle() { return title; }
    public int getMinutes() { return minutes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
