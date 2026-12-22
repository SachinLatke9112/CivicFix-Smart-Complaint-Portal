package com.civicfix.entity.enums;

/**
 * User roles supported by CivicFix.
 */
public enum Role {
    CITIZEN("Citizen"),
    OFFICER("Department Officer"),
    ADMIN("Administrator");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
