package com.campus.lostfound.entity;

public enum ClaimStatus {
    PENDING("Pending", "badge-pending"),
    UNDER_REVIEW("Under Review", "badge-review"),
    APPROVED("Approved", "badge-approved"),
    REJECTED("Rejected", "badge-rejected"),
    RETURNED("Returned", "badge-returned");

    private final String label;
    private final String cssClass;

    ClaimStatus(String label, String cssClass) {
        this.label = label;
        this.cssClass = cssClass;
    }

    public String getLabel() {
        return label;
    }

    public String getCssClass() {
        return cssClass;
    }
}
