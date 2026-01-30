package com.example.euribortracker.domain.model;

public enum LoanType {
    ANNUITY("Annuity", "Equal total payments (most common)"),
    LINEAR("Linear", "Equal principal payments (decreasing total)"),
    BULLET("Bullet", "Interest only, principal at end"),
    INTEREST_ONLY("Interest Only", "Interest only, principal paid separately");

    private final String displayName;
    private final String description;

    LoanType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
