package org.delcom.ifs25039springbootjam.domain.entity;

import java.time.LocalDateTime;
import java.time.LocalTime;

/** Entitas langkah adaptasi harian untuk sebuah rencana Trip. */
public class AdaptationStep {

    private Integer id;
    private final int tripId;
    private final int userId;
    private int dayNumber;
    private StepType type;
    private LocalTime time;
    private String note;
    private boolean done;
    private String proofPath;
    private final LocalDateTime createdAt;

    public AdaptationStep(Integer id, int tripId, int userId, int dayNumber, StepType type,
                          LocalTime time, String note, boolean done, String proofPath, LocalDateTime createdAt) {
        this.id = id;
        this.tripId = tripId;
        this.userId = userId;
        this.dayNumber = dayNumber;
        this.type = type;
        this.time = time;
        this.note = note;
        this.done = done;
        this.proofPath = proofPath;
        this.createdAt = createdAt;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public int getTripId() { return tripId; }
    public int getUserId() { return userId; }
    public int getDayNumber() { return dayNumber; }
    public void setDayNumber(int dayNumber) { this.dayNumber = dayNumber; }
    public StepType getType() { return type; }
    public void setType(StepType type) { this.type = type; }
    public LocalTime getTime() { return time; }
    public void setTime(LocalTime time) { this.time = time; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public boolean isDone() { return done; }
    public void setDone(boolean done) { this.done = done; }
    public String getProofPath() { return proofPath; }
    public void setProofPath(String proofPath) { this.proofPath = proofPath; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public boolean hasProof() {
        return proofPath != null && !proofPath.isBlank();
    }
}
