package com.civicfix.entity.enums;

/**
 * Public issue categories a Citizen can choose when submitting a complaint.
 */
public enum ComplaintCategory {
    ROADS("Roads & Potholes"),
    WATER_SUPPLY("Water Supply"),
    STREETLIGHTS("Streetlights"),
    SANITATION("Sanitation & Waste"),
    DRAINAGE("Drainage"),
    PUBLIC_PARKS("Public Parks"),
    OTHER("Other");

    private final String displayName;

    ComplaintCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
