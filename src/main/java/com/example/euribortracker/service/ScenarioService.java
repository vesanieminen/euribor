package com.example.euribortracker.service;

import com.example.euribortracker.domain.model.Mortgage;
import com.example.euribortracker.domain.model.MortgageCalculation;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class ScenarioService {

    private final MortgageCalculatorService calculatorService;
    private final EuriborService euriborService;

    public ScenarioService(MortgageCalculatorService calculatorService, EuriborService euriborService) {
        this.calculatorService = calculatorService;
        this.euriborService = euriborService;
    }

    public List<MortgageCalculation> calculateScenarios(List<Mortgage> mortgages) {
        List<MortgageCalculation> calculations = new ArrayList<>();
        for (Mortgage mortgage : mortgages) {
            calculations.add(calculatorService.calculate(mortgage));
        }
        return calculations;
    }

    public List<MortgageCalculation> calculateScenariosWithRate(List<Mortgage> mortgages, BigDecimal euriborRate) {
        List<MortgageCalculation> calculations = new ArrayList<>();
        for (Mortgage mortgage : mortgages) {
            calculations.add(calculatorService.calculate(mortgage, euriborRate));
        }
        return calculations;
    }

    public record ScenarioComparison(
            List<MortgageCalculation> calculations,
            BigDecimal lowestMonthlyPayment,
            BigDecimal highestMonthlyPayment,
            BigDecimal lowestTotalCost,
            BigDecimal highestTotalCost,
            MortgageCalculation bestMonthlyPayment,
            MortgageCalculation bestTotalCost
    ) {}

    public ScenarioComparison compareScenarios(List<Mortgage> mortgages) {
        List<MortgageCalculation> calculations = calculateScenarios(mortgages);
        return createComparison(calculations);
    }

    public ScenarioComparison compareScenarios(List<Mortgage> mortgages, BigDecimal euriborRate) {
        List<MortgageCalculation> calculations = calculateScenariosWithRate(mortgages, euriborRate);
        return createComparison(calculations);
    }

    private ScenarioComparison createComparison(List<MortgageCalculation> calculations) {
        if (calculations.isEmpty()) {
            return new ScenarioComparison(
                    calculations,
                    BigDecimal.ZERO, BigDecimal.ZERO,
                    BigDecimal.ZERO, BigDecimal.ZERO,
                    null, null
            );
        }

        MortgageCalculation bestMonthly = calculations.getFirst();
        MortgageCalculation bestTotal = calculations.getFirst();
        BigDecimal lowestMonthly = bestMonthly.monthlyPayment();
        BigDecimal highestMonthly = bestMonthly.monthlyPayment();
        BigDecimal lowestTotal = bestTotal.totalCost();
        BigDecimal highestTotal = bestTotal.totalCost();

        for (MortgageCalculation calc : calculations) {
            if (calc.monthlyPayment().compareTo(lowestMonthly) < 0) {
                lowestMonthly = calc.monthlyPayment();
                bestMonthly = calc;
            }
            if (calc.monthlyPayment().compareTo(highestMonthly) > 0) {
                highestMonthly = calc.monthlyPayment();
            }
            if (calc.totalCost().compareTo(lowestTotal) < 0) {
                lowestTotal = calc.totalCost();
                bestTotal = calc;
            }
            if (calc.totalCost().compareTo(highestTotal) > 0) {
                highestTotal = calc.totalCost();
            }
        }

        return new ScenarioComparison(
                calculations,
                lowestMonthly, highestMonthly,
                lowestTotal, highestTotal,
                bestMonthly, bestTotal
        );
    }
}
