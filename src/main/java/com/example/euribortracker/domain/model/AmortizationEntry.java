package com.example.euribortracker.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AmortizationEntry(
        int paymentNumber,
        LocalDate paymentDate,
        BigDecimal principalPayment,
        BigDecimal interestPayment,
        BigDecimal totalPayment,
        BigDecimal remainingBalance
) {
    public AmortizationEntry {
        if (paymentNumber < 0) {
            throw new IllegalArgumentException("Payment number cannot be negative");
        }
        if (principalPayment == null || interestPayment == null ||
            totalPayment == null || remainingBalance == null) {
            throw new IllegalArgumentException("Payment values cannot be null");
        }
    }
}
