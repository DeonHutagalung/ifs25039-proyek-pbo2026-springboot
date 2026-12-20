package org.delcom.ifs25039springbootjam.domain.entity;

/** Entitas pengguna sistem Jam Saya. */
public class User {

    private Integer id;
    private final String username;
    private String passwordHash;
    private String fullName;
    private Role role;
    private String photoPath;
    private Chronotype chronotype;
    private Long monthlyTarget;
    private Integer workHoursPerMonth;

    public User(Integer id, String username, String passwordHash, String fullName, Role role, String photoPath) {
        this(id, username, passwordHash, fullName, role, photoPath, null, null, null);
    }

    public User(Integer id, String username, String passwordHash, String fullName, Role role, String photoPath,
                Chronotype chronotype, Long monthlyTarget, Integer workHoursPerMonth) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.photoPath = photoPath;
        this.chronotype = chronotype;
        this.monthlyTarget = monthlyTarget;
        this.workHoursPerMonth = workHoursPerMonth;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }
    public Chronotype getChronotype() { return chronotype; }
    public void setChronotype(Chronotype chronotype) { this.chronotype = chronotype; }
    public Long getMonthlyTarget() { return monthlyTarget; }
    public void setMonthlyTarget(Long monthlyTarget) { this.monthlyTarget = monthlyTarget; }
    public Integer getWorkHoursPerMonth() { return workHoursPerMonth; }
    public void setWorkHoursPerMonth(Integer workHoursPerMonth) { this.workHoursPerMonth = workHoursPerMonth; }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    /** Nilai waktu per jam (integer division), atau null jika target/jam kerja belum lengkap. */
    public Long hourlyValue() {
        if (monthlyTarget == null || workHoursPerMonth == null || workHoursPerMonth <= 0) {
            return null;
        }
        return monthlyTarget / workHoursPerMonth;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof User other) || id == null || other.id == null) {
            return false;
        }
        return id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id == null ? System.identityHashCode(this) : id.hashCode();
    }
}
