package com.example.euribortracker.domain.model;

import java.math.BigDecimal;

public record SensitivityResult(
        BigDecimal rateDelta,
        BigDecimal effectiveRate,
        BigDecimal monthlyPayment,
        BigDecimal totalCost
) {
    public SensitivityResult {
        if (rateDelta == null || effectiveRate == null ||
            monthlyPayment == null || totalCost == null) {
            throw new IllegalArgumentException("Values cannot be null");
        }
    }
}
