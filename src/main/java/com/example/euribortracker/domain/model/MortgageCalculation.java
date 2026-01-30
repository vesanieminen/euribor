package com.example.euribortracker.domain.model;

import java.math.BigDecimal;
import java.util.List;

public record MortgageCalculation(
        Mortgage mortgage,
        BigDecimal euriborRate,
        BigDecimal totalRate,
        BigDecimal monthlyPayment,
        BigDecimal totalInterest,
        BigDecimal totalCost,
        List<AmortizationEntry> amortizationSchedule,
        List<SensitivityResult> sensitivity
) {
    public MortgageCalculation {
        if (mortgage == null) {
            throw new IllegalArgumentException("Mortgage cannot be null");
        }
        if (amortizationSchedule == null) {
            amortizationSchedule = List.of();
        }
        if (sensitivity == null) {
            sensitivity = List.of();
        }
    }

    public BigDecimal getTotalPrincipal() {
        return mortgage.getPrincipal();
    }

    public BigDecimal getInterestPercentage() {
        if (totalCost == null || totalCost.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return totalInterest.multiply(BigDecimal.valueOf(100))
                .divide(totalCost, 2, java.math.RoundingMode.HALF_UP);
    }

    public BigDecimal getPrincipalPercentage() {
        if (totalCost == null || totalCost.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return mortgage.getPrincipal().multiply(BigDecimal.valueOf(100))
                .divide(totalCost, 2, java.math.RoundingMode.HALF_UP);
    }
}
