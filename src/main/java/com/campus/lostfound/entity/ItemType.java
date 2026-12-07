package com.campus.lostfound.entity;

public enum ItemType {
    LOST("Lost Item"),
    FOUND("Found Item");

    private final String label;

    ItemType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
