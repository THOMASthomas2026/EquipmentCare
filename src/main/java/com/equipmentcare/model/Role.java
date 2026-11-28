package com.equipmentcare.model;

/**
 * Application user roles for Role-Based Access Control (RBAC).
 */
public enum Role {
    ADMIN("Administrator"),
    TECHNICIAN("Technician"),
    STUDENT("Student");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static Role fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Role is required.");
        }
        return Role.valueOf(value.trim().toUpperCase());
    }
}
