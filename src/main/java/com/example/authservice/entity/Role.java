package com.example.authservice.entity;

import java.util.Arrays;

public enum Role {

    STANDARD_USER("Standard User"),
    ADMINISTRATOR("Administrator");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static Role fromLabel(String label) {
        return Arrays.stream(values())
                .filter(role -> role.label.equalsIgnoreCase(label))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown user type: " + label));
    }
}
