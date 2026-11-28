package org.delcom.ifs25039springbootcashflow.domain.entity;

public enum Role {
    ADMIN("Admin"),
    USER("User");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
