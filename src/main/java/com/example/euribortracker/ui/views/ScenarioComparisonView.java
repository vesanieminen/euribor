package com.example.euribortracker.ui.views;

import com.example.euribortracker.domain.model.EuriborTenor;
import com.example.euribortracker.domain.model.LoanType;
import com.example.euribortracker.domain.model.Mortgage;
import com.example.euribortracker.domain.model.MortgageCalculation;
import com.example.euribortracker.domain.model.PaymentFrequency;
import com.example.euribortracker.service.EuriborService;
import com.example.euribortracker.service.MortgageService;
import com.example.euribortracker.service.ScenarioService;
import com.example.euribortracker.ui.MainLayout;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.charts.Chart;
import com.vaadin.flow.component.charts.model.ChartType;
import com.vaadin.flow.component.charts.model.Configuration;
import com.vaadin.flow.component.charts.model.DataSeries;
import com.vaadin.flow.component.charts.model.DataSeriesItem;
import com.vaadin.flow.component.charts.model.Legend;
import com.vaadin.flow.component.charts.model.PlotOptionsColumn;
import com.vaadin.flow.component.charts.model.XAxis;
import com.vaadin.flow.component.charts.model.YAxis;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Route(value = "scenarios", layout = MainLayout.class)
@PageTitle("Scenario Comparison | Euribor Tracker")
@AnonymousAllowed
public class ScenarioComparisonView extends VerticalLayout {

    private static final NumberFormat CURRENCY_FORMAT = NumberFormat.getCurrencyInstance(Locale.GERMANY);
    private static final int MAX_SCENARIOS = 4;

    private final EuriborService euriborService;
    private final MortgageService mortgageService;
    private final ScenarioService scenarioService;

    private final List<ScenarioPanel> scenarioPanels = new ArrayList<>();
    private FlexLayout scenarioContainer;
    private VerticalLayout resultsSection;
    private Chart comparisonChart;
    private FlexLayout comparisonCards;
    private NumberField whatIfSlider;
    private BigDecimal currentWhatIfRate;

    public ScenarioComparisonView(EuriborService euriborService,
                                   MortgageService mortgageService,
                                   ScenarioService scenarioService) {
        this.euriborService = euriborService;
        this.mortgageService = mortgageService;
        this.scenarioService = scenarioService;

        addClassName("scenario-comparison-view");
        setPadding(true);
        setSizeFull();

        BigDecimal currentRate = euriborService.getCurrentRate(EuriborTenor.TWELVE_MONTH);
        this.currentWhatIfRate = currentRate.compareTo(BigDecimal.ZERO) > 0 ? currentRate : new BigDecimal("2.5");

        add(createHeader());
        add(createWhatIfControl());
        add(createScenarioContainer());
        add(createButtons());
        add(createResultsSection());

        addScenario();
    }

    private Component createHeader() {
        H2 title = new H2("Scenario Comparison");
        title.addClassNames("mt-0", "mb-m");

        Span subtitle = new Span("Compare up to 4 different mortgage configurations side by side");
        subtitle.addClassNames("text-secondary");

        VerticalLayout header = new VerticalLayout(title, subtitle);
        header.setSpacing(false);
        header.setPadding(false);
        return header;
    }

    private Component createWhatIfControl() {
        H3 title = new H3("What if Euribor was...");
        title.addClassNames("mt-m", "mb-s");

        whatIfSlider = new NumberField();
        whatIfSlider.setMin(0);
        whatIfSlider.setMax(10);
        whatIfSlider.setStep(0.1);
        whatIfSlider.setValue(currentWhatIfRate.doubleValue());
        whatIfSlider.setSuffixComponent(new Span("%"));
        whatIfSlider.setWidth("200px");
        whatIfSlider.addValueChangeListener(e -> {
            if (e.getValue() != null) {
                currentWhatIfRate = BigDecimal.valueOf(e.getValue());
                if (resultsSection.isVisible()) {
                    calculateAndDisplay();
                }
            }
        });

        Button resetBtn = new Button("Reset to Current", e -> {
            BigDecimal current = euriborService.getCurrentRate(EuriborTenor.TWELVE_MONTH);
            currentWhatIfRate = current.compareTo(BigDecimal.ZERO) > 0 ? current : new BigDecimal("2.5");
            whatIfSlider.setValue(currentWhatIfRate.doubleValue());
        });
        resetBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);

        HorizontalLayout control = new HorizontalLayout(title, whatIfSlider, resetBtn);
        control.setAlignItems(Alignment.BASELINE);
        control.addClassNames("mb-m");

        return control;
    }

    private Component createScenarioContainer() {
        scenarioContainer = new FlexLayout();
        scenarioContainer.addClassNames("gap-m", "flex-wrap");
        scenarioContainer.setWidthFull();
        return scenarioContainer;
    }

    private Component createButtons() {
        Button addBtn = new Button("Add Scenario", VaadinIcon.PLUS.create());
        addBtn.addClickListener(e -> addScenario());

        Button compareBtn = new Button("Compare Scenarios", VaadinIcon.CHART.create());
        compareBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        compareBtn.addClickListener(e -> calculateAndDisplay());

        Button clearAllBtn = new Button("Clear All", VaadinIcon.TRASH.create());
        clearAllBtn.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
        clearAllBtn.addClickListener(e -> clearAll());

        HorizontalLayout buttons = new HorizontalLayout(addBtn, compareBtn, clearAllBtn);
        buttons.addClassNames("mt-m", "mb-l", "gap-m");
        return buttons;
    }

    private Component createResultsSection() {
        resultsSection = new VerticalLayout();
        resultsSection.setPadding(false);
        resultsSection.setVisible(false);

        H3 title = new H3("Comparison Results");
        title.addClassNames("mt-0", "mb-m");

        comparisonCards = new FlexLayout();
        comparisonCards.addClassNames("gap-m", "flex-wrap", "mb-l");

        comparisonChart = createComparisonChart();

        resultsSection.add(title, comparisonCards, comparisonChart);
        return resultsSection;
    }

    private Chart createComparisonChart() {
        Chart chart = new Chart(ChartType.COLUMN);
        chart.setHeight("400px");

        Configuration config = chart.getConfiguration();
        config.setTitle("Monthly Payment & Total Cost Comparison");

        XAxis xAxis = config.getxAxis();
        xAxis.setTitle("Scenario");

        YAxis yAxis = config.getyAxis();
        yAxis.setTitle("Amount (€)");

        Legend legend = config.getLegend();
        legend.setEnabled(true);

        return chart;
    }

    private void addScenario() {
        if (scenarioPanels.size() >= MAX_SCENARIOS) {
            return;
        }

        int number = scenarioPanels.size() + 1;
        ScenarioPanel panel = new ScenarioPanel(number, this::removeScenario);
        scenarioPanels.add(panel);
        scenarioContainer.add(panel);

        resultsSection.setVisible(false);
    }

    private void removeScenario(ScenarioPanel panel) {
        scenarioPanels.remove(panel);
        scenarioContainer.remove(panel);

        int number = 1;
        for (ScenarioPanel p : scenarioPanels) {
            p.setNumber(number++);
        }

        resultsSection.setVisible(false);
    }

    private void clearAll() {
        scenarioPanels.clear();
        scenarioContainer.removeAll();
        resultsSection.setVisible(false);
        addScenario();
    }

    private void calculateAndDisplay() {
        List<Mortgage> mortgages = new ArrayList<>();
        for (ScenarioPanel panel : scenarioPanels) {
            Mortgage mortgage = panel.getMortgage();
            if (mortgage != null) {
                mortgages.add(mortgage);
            }
        }

        if (mortgages.isEmpty()) {
            return;
        }

        ScenarioService.ScenarioComparison comparison =
                scenarioService.compareScenarios(mortgages, currentWhatIfRate);

        displayResults(comparison);
        resultsSection.setVisible(true);
    }

    private void displayResults(ScenarioService.ScenarioComparison comparison) {
        comparisonCards.removeAll();

        comparisonCards.add(createComparisonCard(
                "Lowest Monthly Payment",
                comparison.bestMonthlyPayment() != null ?
                        comparison.bestMonthlyPayment().mortgage().getName() : "N/A",
                CURRENCY_FORMAT.format(comparison.lowestMonthlyPayment().doubleValue()),
                "var(--lumo-success-color)"
        ));

        comparisonCards.add(createComparisonCard(
                "Lowest Total Cost",
                comparison.bestTotalCost() != null ?
                        comparison.bestTotalCost().mortgage().getName() : "N/A",
                CURRENCY_FORMAT.format(comparison.lowestTotalCost().doubleValue()),
                "var(--lumo-primary-color)"
        ));

        comparisonCards.add(createComparisonCard(
                "Highest Monthly Payment",
                "",
                CURRENCY_FORMAT.format(comparison.highestMonthlyPayment().doubleValue()),
                "var(--lumo-error-color)"
        ));

        comparisonCards.add(createComparisonCard(
                "Highest Total Cost",
                "",
                CURRENCY_FORMAT.format(comparison.highestTotalCost().doubleValue()),
                "var(--lumo-warning-color)"
        ));

        updateComparisonChart(comparison.calculations());
    }

    private Component createComparisonCard(String title, String winner, String value, String color) {
        Div card = new Div();
        card.addClassNames("bg-contrast-5", "rounded-l", "p-m");
        card.getStyle().set("min-width", "180px");

        Span titleSpan = new Span(title);
        titleSpan.addClassNames("text-s", "text-secondary");

        Span valueSpan = new Span(value);
        valueSpan.addClassNames("text-xl", "font-bold");
        valueSpan.getStyle().set("color", color);

        VerticalLayout content = new VerticalLayout(titleSpan, valueSpan);

        if (!winner.isEmpty()) {
            Span winnerSpan = new Span(winner);
            winnerSpan.addClassNames("text-s", "font-bold");
            content.add(winnerSpan);
        }

        content.setSpacing(false);
        content.setPadding(false);

        card.add(content);
        return card;
    }

    private void updateComparisonChart(List<MortgageCalculation> calculations) {
        Configuration config = comparisonChart.getConfiguration();
        config.setSeries(new DataSeries());

        String[] categories = calculations.stream()
                .map(c -> c.mortgage().getName())
                .toArray(String[]::new);
        config.getxAxis().setCategories(categories);

        DataSeries monthlySeries = new DataSeries("Monthly Payment");
        PlotOptionsColumn plotOptions = new PlotOptionsColumn();
        monthlySeries.setPlotOptions(plotOptions);

        DataSeries totalSeries = new DataSeries("Total Cost / 100");

        for (MortgageCalculation calc : calculations) {
            monthlySeries.add(new DataSeriesItem(
                    calc.mortgage().getName(),
                    calc.monthlyPayment().doubleValue()
            ));
            totalSeries.add(new DataSeriesItem(
                    calc.mortgage().getName(),
                    calc.totalCost().doubleValue() / 100
            ));
        }

        config.addSeries(monthlySeries);
        config.addSeries(totalSeries);

        comparisonChart.drawChart();
    }

    private class ScenarioPanel extends Div {
        private int number;
        private final java.util.function.Consumer<ScenarioPanel> onRemove;

        private BigDecimalField principalField;
        private IntegerField termField;
        private ComboBox<LoanType> loanTypeCombo;
        private ComboBox<EuriborTenor> tenorCombo;
        private BigDecimalField marginField;

        public ScenarioPanel(int number, java.util.function.Consumer<ScenarioPanel> onRemove) {
            this.number = number;
            this.onRemove = onRemove;

            addClassNames("bg-contrast-5", "rounded-l", "p-m");
            getStyle()
                    .set("min-width", "280px")
                    .set("flex", "1 1 280px")
                    .set("max-width", "350px");

            add(createContent());
        }

        public void setNumber(int number) {
            this.number = number;
        }

        private Component createContent() {
            H4 title = new H4("Scenario " + number);
            title.addClassNames("mt-0", "mb-m");

            Button removeBtn = new Button(VaadinIcon.CLOSE_SMALL.create());
            removeBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
            removeBtn.addClickListener(e -> onRemove.accept(this));

            HorizontalLayout header = new HorizontalLayout(title, removeBtn);
            header.setWidthFull();
            header.setJustifyContentMode(JustifyContentMode.BETWEEN);
            header.setAlignItems(Alignment.CENTER);

            FormLayout form = new FormLayout();
            form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1));

            principalField = new BigDecimalField("Loan Amount (€)");
            principalField.setValue(new BigDecimal("200000"));

            termField = new IntegerField("Term (years)");
            termField.setValue(25);
            termField.setStepButtonsVisible(true);
            termField.setMin(1);
            termField.setMax(40);

            loanTypeCombo = new ComboBox<>("Loan Type");
            loanTypeCombo.setItems(LoanType.values());
            loanTypeCombo.setItemLabelGenerator(LoanType::getDisplayName);
            loanTypeCombo.setValue(LoanType.ANNUITY);

            tenorCombo = new ComboBox<>("Euribor Tenor");
            tenorCombo.setItems(EuriborTenor.values());
            tenorCombo.setItemLabelGenerator(t -> t.getDisplayName());
            tenorCombo.setValue(EuriborTenor.TWELVE_MONTH);

            marginField = new BigDecimalField("Margin (%)");
            marginField.setValue(new BigDecimal("1.00"));

            form.add(principalField, termField, loanTypeCombo, tenorCombo, marginField);

            VerticalLayout content = new VerticalLayout(header, form);
            content.setPadding(false);
            content.setSpacing(false);

            return content;
        }

        public Mortgage getMortgage() {
            if (principalField.getValue() == null || termField.getValue() == null ||
                loanTypeCombo.getValue() == null || tenorCombo.getValue() == null ||
                marginField.getValue() == null) {
                return null;
            }

            return new Mortgage(
                    "Scenario " + number,
                    principalField.getValue(),
                    termField.getValue(),
                    loanTypeCombo.getValue(),
                    tenorCombo.getValue(),
                    marginField.getValue(),
                    LocalDate.now(),
                    PaymentFrequency.MONTHLY
            );
        }
    }
}
