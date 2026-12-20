package org.delcom.ifs25039springbootjam.domain.entity;

/** Peran pengguna dalam sistem. */
public enum Role {
    ADMIN("Admin"),
    USER("User");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
