package com.campus.lostfound.entity;

public enum ItemStatus {
    LOST("Lost", "badge-lost"),
    POTENTIAL_MATCH("Potential Match", "badge-match"),
    FOUND("Found", "badge-found"),
    CLAIM_PENDING("Claim Pending", "badge-pending"),
    UNDER_REVIEW("Under Review", "badge-review"),
    CLAIMED("Claimed", "badge-claimed"),
    RETURNED("Returned", "badge-returned");

    private final String label;
    private final String cssClass;

    ItemStatus(String label, String cssClass) {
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
