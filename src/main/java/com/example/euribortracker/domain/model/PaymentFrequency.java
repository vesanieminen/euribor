package com.example.euribortracker.domain.model;

public enum PaymentFrequency {
    MONTHLY("Monthly", 12),
    QUARTERLY("Quarterly", 4),
    SEMI_ANNUAL("Semi-Annual", 2),
    ANNUAL("Annual", 1);

    private final String displayName;
    private final int paymentsPerYear;

    PaymentFrequency(String displayName, int paymentsPerYear) {
        this.displayName = displayName;
        this.paymentsPerYear = paymentsPerYear;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getPaymentsPerYear() {
        return paymentsPerYear;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
