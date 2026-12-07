package com.campus.lostfound.entity;

public enum Role {
    ROLE_STUDENT("Student"),
    ROLE_ADMIN("Administrator");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
