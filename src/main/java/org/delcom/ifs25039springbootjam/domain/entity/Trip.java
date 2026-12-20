package org.delcom.ifs25039springbootjam.domain.entity;

import java.time.LocalDateTime;
import java.time.LocalTime;

/** Entitas rencana perjalanan lintas zona atau jadwal shift malam. */
public class Trip {

    private Integer id;
    private final int userId;
    private String title;
    private TripKind kind;
    private String originZone;
    private String destZone;
    private LocalDateTime departAt;
    private LocalDateTime arriveAt;
    private LocalTime usualSleepTime;
    private LocalTime usualWakeTime;
    private Integer shiftHours;
    private String imagePath;
    private LocalDateTime updatedAt;

    public Trip(Integer id, int userId, String title, TripKind kind,
                String originZone, String destZone,
                LocalDateTime departAt, LocalDateTime arriveAt,
                LocalTime usualSleepTime, LocalTime usualWakeTime,
                Integer shiftHours, String imagePath, LocalDateTime updatedAt) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.kind = kind;
        this.originZone = originZone;
        this.destZone = destZone;
        this.departAt = departAt;
        this.arriveAt = arriveAt;
        this.usualSleepTime = usualSleepTime;
        this.usualWakeTime = usualWakeTime;
        this.shiftHours = shiftHours;
        this.imagePath = imagePath;
        this.updatedAt = updatedAt;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public int getUserId() { return userId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public TripKind getKind() { return kind; }
    public void setKind(TripKind kind) { this.kind = kind; }
    public String getOriginZone() { return originZone; }
    public void setOriginZone(String originZone) { this.originZone = originZone; }
    public String getDestZone() { return destZone; }
    public void setDestZone(String destZone) { this.destZone = destZone; }
    public LocalDateTime getDepartAt() { return departAt; }
    public void setDepartAt(LocalDateTime departAt) { this.departAt = departAt; }
    public LocalDateTime getArriveAt() { return arriveAt; }
    public void setArriveAt(LocalDateTime arriveAt) { this.arriveAt = arriveAt; }
    public LocalTime getUsualSleepTime() { return usualSleepTime; }
    public void setUsualSleepTime(LocalTime usualSleepTime) { this.usualSleepTime = usualSleepTime; }
    public LocalTime getUsualWakeTime() { return usualWakeTime; }
    public void setUsualWakeTime(LocalTime usualWakeTime) { this.usualWakeTime = usualWakeTime; }
    public Integer getShiftHours() { return shiftHours; }
    public void setShiftHours(Integer shiftHours) { this.shiftHours = shiftHours; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public boolean hasImage() {
        return imagePath != null && !imagePath.isBlank();
    }
}
