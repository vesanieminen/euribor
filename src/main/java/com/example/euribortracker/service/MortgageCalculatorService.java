package com.example.euribortracker.service;

import com.example.euribortracker.domain.model.AmortizationEntry;
import com.example.euribortracker.domain.model.Mortgage;
import com.example.euribortracker.domain.model.MortgageCalculation;
import com.example.euribortracker.domain.model.SensitivityResult;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class MortgageCalculatorService {

    private static final MathContext PRECISION = MathContext.DECIMAL128;
    private static final int SCALE = 2;
    private static final int RATE_SCALE = 6;

    private final EuriborService euriborService;

    public MortgageCalculatorService(EuriborService euriborService) {
        this.euriborService = euriborService;
    }

    public MortgageCalculation calculate(Mortgage mortgage) {
        BigDecimal euriborRate = euriborService.getCurrentRate(mortgage.getTenor());
        return calculate(mortgage, euriborRate);
    }

    public MortgageCalculation calculate(Mortgage mortgage, BigDecimal euriborRate) {
        BigDecimal totalRate = euriborRate.add(mortgage.getMargin());
        int paymentsPerYear = mortgage.getPaymentFrequency().getPaymentsPerYear();
        int totalPayments = mortgage.getTermYears() * paymentsPerYear;
        int gracePeriodPayments = mortgage.getGracePeriod() != null ?
                mortgage.getGracePeriod() * paymentsPerYear / 12 : 0;

        BigDecimal periodicRate = totalRate.divide(
                BigDecimal.valueOf(paymentsPerYear * 100),
                RATE_SCALE,
                RoundingMode.HALF_UP
        );

        List<AmortizationEntry> schedule = switch (mortgage.getLoanType()) {
            case ANNUITY -> calculateAnnuity(mortgage, periodicRate, totalPayments, gracePeriodPayments);
            case LINEAR -> calculateLinear(mortgage, periodicRate, totalPayments, gracePeriodPayments);
            case BULLET -> calculateBullet(mortgage, periodicRate, totalPayments);
            case INTEREST_ONLY -> calculateInterestOnly(mortgage, periodicRate, totalPayments);
        };

        BigDecimal totalInterest = schedule.stream()
                .map(AmortizationEntry::interestPayment)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCost = mortgage.getPrincipal().add(totalInterest);

        BigDecimal monthlyPayment = schedule.isEmpty() ? BigDecimal.ZERO :
                schedule.stream()
                        .skip(gracePeriodPayments)
                        .map(AmortizationEntry::totalPayment)
                        .findFirst()
                        .orElse(BigDecimal.ZERO);

        List<SensitivityResult> sensitivity = calculateSensitivity(mortgage, euriborRate);

        return new MortgageCalculation(
                mortgage,
                euriborRate,
                totalRate,
                monthlyPayment,
                totalInterest,
                totalCost,
                schedule,
                sensitivity
        );
    }

    private List<AmortizationEntry> calculateAnnuity(
            Mortgage mortgage,
            BigDecimal periodicRate,
            int totalPayments,
            int gracePeriodPayments
    ) {
        List<AmortizationEntry> schedule = new ArrayList<>();
        BigDecimal principal = mortgage.getPrincipal();
        BigDecimal remainingBalance = principal;
        LocalDate paymentDate = mortgage.getStartDate();
        int monthsPerPayment = 12 / mortgage.getPaymentFrequency().getPaymentsPerYear();

        int regularPayments = totalPayments - gracePeriodPayments;
        BigDecimal annuityPayment = calculateAnnuityPayment(principal, periodicRate, regularPayments);

        for (int i = 1; i <= totalPayments; i++) {
            paymentDate = paymentDate.plusMonths(monthsPerPayment);

            BigDecimal interestPayment = remainingBalance.multiply(periodicRate)
                    .setScale(SCALE, RoundingMode.HALF_UP);

            BigDecimal principalPayment;
            BigDecimal totalPayment;

            if (i <= gracePeriodPayments) {
                principalPayment = BigDecimal.ZERO;
                totalPayment = interestPayment;
            } else {
                totalPayment = annuityPayment;
                principalPayment = totalPayment.subtract(interestPayment);

                if (i == totalPayments) {
                    principalPayment = remainingBalance;
                    totalPayment = principalPayment.add(interestPayment);
                }
            }

            remainingBalance = remainingBalance.subtract(principalPayment)
                    .setScale(SCALE, RoundingMode.HALF_UP);

            if (remainingBalance.compareTo(BigDecimal.ZERO) < 0) {
                remainingBalance = BigDecimal.ZERO;
            }

            schedule.add(new AmortizationEntry(
                    i,
                    paymentDate,
                    principalPayment.setScale(SCALE, RoundingMode.HALF_UP),
                    interestPayment,
                    totalPayment.setScale(SCALE, RoundingMode.HALF_UP),
                    remainingBalance
            ));
        }

        return schedule;
    }

    private BigDecimal calculateAnnuityPayment(BigDecimal principal, BigDecimal periodicRate, int payments) {
        if (periodicRate.compareTo(BigDecimal.ZERO) == 0) {
            return principal.divide(BigDecimal.valueOf(payments), SCALE, RoundingMode.HALF_UP);
        }

        BigDecimal onePlusR = BigDecimal.ONE.add(periodicRate);
        BigDecimal onePlusRPowerN = onePlusR.pow(payments, PRECISION);
        BigDecimal numerator = periodicRate.multiply(onePlusRPowerN, PRECISION);
        BigDecimal denominator = onePlusRPowerN.subtract(BigDecimal.ONE);

        return principal.multiply(numerator, PRECISION)
                .divide(denominator, SCALE, RoundingMode.HALF_UP);
    }

    private List<AmortizationEntry> calculateLinear(
            Mortgage mortgage,
            BigDecimal periodicRate,
            int totalPayments,
            int gracePeriodPayments
    ) {
        List<AmortizationEntry> schedule = new ArrayList<>();
        BigDecimal principal = mortgage.getPrincipal();
        BigDecimal remainingBalance = principal;
        LocalDate paymentDate = mortgage.getStartDate();
        int monthsPerPayment = 12 / mortgage.getPaymentFrequency().getPaymentsPerYear();

        int regularPayments = totalPayments - gracePeriodPayments;
        BigDecimal regularPrincipalPayment = principal.divide(
                BigDecimal.valueOf(regularPayments),
                SCALE,
                RoundingMode.HALF_UP
        );

        for (int i = 1; i <= totalPayments; i++) {
            paymentDate = paymentDate.plusMonths(monthsPerPayment);

            BigDecimal interestPayment = remainingBalance.multiply(periodicRate)
                    .setScale(SCALE, RoundingMode.HALF_UP);

            BigDecimal principalPayment;
            if (i <= gracePeriodPayments) {
                principalPayment = BigDecimal.ZERO;
            } else if (i == totalPayments) {
                principalPayment = remainingBalance;
            } else {
                principalPayment = regularPrincipalPayment;
            }

            BigDecimal totalPayment = principalPayment.add(interestPayment);
            remainingBalance = remainingBalance.subtract(principalPayment)
                    .setScale(SCALE, RoundingMode.HALF_UP);

            if (remainingBalance.compareTo(BigDecimal.ZERO) < 0) {
                remainingBalance = BigDecimal.ZERO;
            }

            schedule.add(new AmortizationEntry(
                    i,
                    paymentDate,
                    principalPayment.setScale(SCALE, RoundingMode.HALF_UP),
                    interestPayment,
                    totalPayment.setScale(SCALE, RoundingMode.HALF_UP),
                    remainingBalance
            ));
        }

        return schedule;
    }

    private List<AmortizationEntry> calculateBullet(
            Mortgage mortgage,
            BigDecimal periodicRate,
            int totalPayments
    ) {
        List<AmortizationEntry> schedule = new ArrayList<>();
        BigDecimal principal = mortgage.getPrincipal();
        LocalDate paymentDate = mortgage.getStartDate();
        int monthsPerPayment = 12 / mortgage.getPaymentFrequency().getPaymentsPerYear();

        BigDecimal interestPayment = principal.multiply(periodicRate)
                .setScale(SCALE, RoundingMode.HALF_UP);

        for (int i = 1; i <= totalPayments; i++) {
            paymentDate = paymentDate.plusMonths(monthsPerPayment);

            BigDecimal principalPayment = (i == totalPayments) ? principal : BigDecimal.ZERO;
            BigDecimal totalPayment = principalPayment.add(interestPayment);
            BigDecimal remainingBalance = (i == totalPayments) ? BigDecimal.ZERO : principal;

            schedule.add(new AmortizationEntry(
                    i,
                    paymentDate,
                    principalPayment.setScale(SCALE, RoundingMode.HALF_UP),
                    interestPayment,
                    totalPayment.setScale(SCALE, RoundingMode.HALF_UP),
                    remainingBalance.setScale(SCALE, RoundingMode.HALF_UP)
            ));
        }

        return schedule;
    }

    private List<AmortizationEntry> calculateInterestOnly(
            Mortgage mortgage,
            BigDecimal periodicRate,
            int totalPayments
    ) {
        List<AmortizationEntry> schedule = new ArrayList<>();
        BigDecimal principal = mortgage.getPrincipal();
        LocalDate paymentDate = mortgage.getStartDate();
        int monthsPerPayment = 12 / mortgage.getPaymentFrequency().getPaymentsPerYear();

        BigDecimal interestPayment = principal.multiply(periodicRate)
                .setScale(SCALE, RoundingMode.HALF_UP);

        for (int i = 1; i <= totalPayments; i++) {
            paymentDate = paymentDate.plusMonths(monthsPerPayment);

            schedule.add(new AmortizationEntry(
                    i,
                    paymentDate,
                    BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP),
                    interestPayment,
                    interestPayment,
                    principal.setScale(SCALE, RoundingMode.HALF_UP)
            ));
        }

        return schedule;
    }

    public List<SensitivityResult> calculateSensitivity(Mortgage mortgage, BigDecimal baseEuriborRate) {
        List<SensitivityResult> results = new ArrayList<>();
        BigDecimal[] deltas = {
                new BigDecimal("-2.0"),
                new BigDecimal("-1.0"),
                new BigDecimal("-0.5"),
                BigDecimal.ZERO,
                new BigDecimal("0.5"),
                new BigDecimal("1.0"),
                new BigDecimal("2.0")
        };

        for (BigDecimal delta : deltas) {
            BigDecimal adjustedEuribor = baseEuriborRate.add(delta);
            if (adjustedEuribor.compareTo(BigDecimal.ZERO) < 0) {
                adjustedEuribor = BigDecimal.ZERO;
            }

            BigDecimal totalRate = adjustedEuribor.add(mortgage.getMargin());
            int paymentsPerYear = mortgage.getPaymentFrequency().getPaymentsPerYear();
            int totalPayments = mortgage.getTermYears() * paymentsPerYear;

            BigDecimal periodicRate = totalRate.divide(
                    BigDecimal.valueOf(paymentsPerYear * 100),
                    RATE_SCALE,
                    RoundingMode.HALF_UP
            );

            BigDecimal monthlyPayment = calculateAnnuityPayment(
                    mortgage.getPrincipal(),
                    periodicRate,
                    totalPayments
            );

            BigDecimal totalCost = monthlyPayment.multiply(BigDecimal.valueOf(totalPayments));

            results.add(new SensitivityResult(
                    delta.setScale(1, RoundingMode.HALF_UP),
                    totalRate.setScale(3, RoundingMode.HALF_UP),
                    monthlyPayment.setScale(SCALE, RoundingMode.HALF_UP),
                    totalCost.setScale(SCALE, RoundingMode.HALF_UP)
            ));
        }

        return results;
    }
}
