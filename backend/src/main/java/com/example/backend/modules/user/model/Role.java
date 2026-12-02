package com.example.backend.modules.user.model;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum Role {
    ADMIN("admin"),
    DISTRICT_ADMIN("district_admin"),
    SCHOOL_ADMIN("school_admin"),
    SALES("sales"),
    CHECKING("checking");

    private final String value;

    Role(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static Role fromValue(String value) {
        for (Role role : values()) {
            if (role.value.equals(value)) {
                return role;
            }
        }

        throw new IllegalArgumentException("Unknown role: " + value);
    }
}