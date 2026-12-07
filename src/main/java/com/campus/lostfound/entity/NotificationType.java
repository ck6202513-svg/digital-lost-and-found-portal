package com.campus.lostfound.entity;

public enum NotificationType {
    MATCH("Potential Match", "bi-stars"),
    CLAIM_APPROVED("Claim Approved", "bi-check-circle-fill"),
    CLAIM_REJECTED("Claim Rejected", "bi-x-circle-fill"),
    STATUS_UPDATE("Status Update", "bi-arrow-repeat"),
    ADMIN_ALERT("Admin Update", "bi-megaphone-fill"),
    SYSTEM("System Notice", "bi-bell-fill");

    private final String label;
    private final String iconClass;

    NotificationType(String label, String iconClass) {
        this.label = label;
        this.iconClass = iconClass;
    }

    public String getLabel() {
        return label;
    }

    public String getIconClass() {
        return iconClass;
    }
}
