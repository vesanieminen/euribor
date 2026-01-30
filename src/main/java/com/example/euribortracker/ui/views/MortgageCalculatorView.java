package com.example.euribortracker.ui.views;

import com.example.euribortracker.domain.model.AmortizationEntry;
import com.example.euribortracker.domain.model.EuriborRate;
import com.example.euribortracker.domain.model.EuriborTenor;
import com.example.euribortracker.domain.model.LoanType;
import com.example.euribortracker.domain.model.Mortgage;
import com.example.euribortracker.domain.model.MortgageCalculation;
import com.example.euribortracker.domain.model.PaymentFrequency;
import com.example.euribortracker.domain.model.SensitivityResult;
import com.example.euribortracker.service.EuriborService;
import com.example.euribortracker.service.MortgageCalculatorService;
import com.example.euribortracker.service.MortgageService;
import com.example.euribortracker.ui.MainLayout;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.charts.Chart;
import com.vaadin.flow.component.charts.model.ChartType;
import com.vaadin.flow.component.charts.model.Configuration;
import com.vaadin.flow.component.charts.model.DataSeries;
import com.vaadin.flow.component.charts.model.DataSeriesItem;
import com.vaadin.flow.component.charts.model.PlotOptionsPie;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.binder.ValidationException;
import com.vaadin.flow.data.renderer.NumberRenderer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

@Route(value = "calculator", layout = MainLayout.class)
@PageTitle("Mortgage Calculator | Euribor Tracker")
@AnonymousAllowed
public class MortgageCalculatorView extends VerticalLayout {

    private static final NumberFormat CURRENCY_FORMAT = NumberFormat.getCurrencyInstance(Locale.GERMANY);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final EuriborService euriborService;
    private final MortgageCalculatorService calculatorService;
    private final MortgageService mortgageService;

    private final Binder<Mortgage> binder = new Binder<>(Mortgage.class);
    private Mortgage currentMortgage;

    private TextField nameField;
    private BigDecimalField principalField;
    private IntegerField termField;
    private ComboBox<LoanType> loanTypeCombo;
    private ComboBox<EuriborTenor> tenorCombo;
    private Span currentRateLabel;
    private BigDecimalField marginField;
    private DatePicker startDatePicker;
    private ComboBox<PaymentFrequency> frequencyCombo;
    private IntegerField gracePeriodField;

    private VerticalLayout resultsSection;
    private Span monthlyPaymentDisplay;
    private Span totalInterestDisplay;
    private Span totalCostDisplay;
    private Chart pieChart;
    private Grid<SensitivityResult> sensitivityGrid;
    private Grid<AmortizationEntry> amortizationGrid;

    public MortgageCalculatorView(EuriborService euriborService,
                                   MortgageCalculatorService calculatorService,
                                   MortgageService mortgageService) {
        this.euriborService = euriborService;
        this.calculatorService = calculatorService;
        this.mortgageService = mortgageService;

        addClassName("mortgage-calculator-view");
        setPadding(true);
        setSizeFull();

        initializeMortgage();

        add(createHeader());

        HorizontalLayout mainContent = new HorizontalLayout();
        mainContent.setWidthFull();
        mainContent.addClassNames("gap-l");

        VerticalLayout formColumn = new VerticalLayout(createForm(), createButtons());
        formColumn.setWidth("400px");
        formColumn.setPadding(false);

        resultsSection = createResultsSection();
        resultsSection.setVisible(false);

        mainContent.add(formColumn, resultsSection);
        mainContent.setFlexGrow(1, resultsSection);

        add(mainContent);
    }

    private void initializeMortgage() {
        currentMortgage = new Mortgage(
                "My Mortgage",
                new BigDecimal("200000"),
                25,
                LoanType.ANNUITY,
                EuriborTenor.TWELVE_MONTH,
                new BigDecimal("1.00"),
                LocalDate.now(),
                PaymentFrequency.MONTHLY
        );
    }

    private Component createHeader() {
        H2 title = new H2("Mortgage Calculator");
        title.addClassNames("mt-0", "mb-m");
        return title;
    }

    private Component createForm() {
        FormLayout form = new FormLayout();
        form.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("500px", 2)
        );

        nameField = new TextField("Configuration Name");
        nameField.setRequired(true);
        binder.forField(nameField)
                .asRequired("Name is required")
                .bind(Mortgage::getName, Mortgage::setName);

        principalField = new BigDecimalField("Loan Amount (€)");
        principalField.setValue(new BigDecimal("200000"));
        binder.forField(principalField)
                .asRequired("Loan amount is required")
                .withValidator(v -> v != null && v.compareTo(new BigDecimal("1000")) >= 0, "Minimum €1,000")
                .withValidator(v -> v != null && v.compareTo(new BigDecimal("10000000")) <= 0, "Maximum €10,000,000")
                .bind(Mortgage::getPrincipal, Mortgage::setPrincipal);

        termField = new IntegerField("Term (years)");
        termField.setMin(1);
        termField.setMax(40);
        termField.setStepButtonsVisible(true);
        binder.forField(termField)
                .asRequired("Term is required")
                .bind(Mortgage::getTermYears, Mortgage::setTermYears);

        loanTypeCombo = new ComboBox<>("Loan Type");
        loanTypeCombo.setItems(LoanType.values());
        loanTypeCombo.setItemLabelGenerator(LoanType::getDisplayName);
        binder.forField(loanTypeCombo)
                .asRequired("Loan type is required")
                .bind(Mortgage::getLoanType, Mortgage::setLoanType);

        tenorCombo = new ComboBox<>("Euribor Tenor");
        tenorCombo.setItems(EuriborTenor.values());
        tenorCombo.setItemLabelGenerator(t -> "Euribor " + t.getDisplayName());
        tenorCombo.addValueChangeListener(e -> updateCurrentRateLabel(e.getValue()));
        binder.forField(tenorCombo)
                .asRequired("Tenor is required")
                .bind(Mortgage::getTenor, Mortgage::setTenor);

        currentRateLabel = new Span();
        currentRateLabel.addClassNames("text-s", "text-secondary");
        updateCurrentRateLabel(EuriborTenor.TWELVE_MONTH);

        VerticalLayout tenorWithRate = new VerticalLayout(tenorCombo, currentRateLabel);
        tenorWithRate.setSpacing(false);
        tenorWithRate.setPadding(false);

        marginField = new BigDecimalField("Bank Margin (%)");
        binder.forField(marginField)
                .asRequired("Margin is required")
                .withValidator(v -> v != null && v.compareTo(BigDecimal.ZERO) >= 0, "Margin cannot be negative")
                .withValidator(v -> v != null && v.compareTo(new BigDecimal("10")) <= 0, "Maximum 10%")
                .bind(Mortgage::getMargin, Mortgage::setMargin);

        startDatePicker = new DatePicker("Start Date");
        startDatePicker.setValue(LocalDate.now());
        binder.forField(startDatePicker)
                .asRequired("Start date is required")
                .bind(Mortgage::getStartDate, Mortgage::setStartDate);

        frequencyCombo = new ComboBox<>("Payment Frequency");
        frequencyCombo.setItems(PaymentFrequency.values());
        frequencyCombo.setItemLabelGenerator(PaymentFrequency::getDisplayName);
        binder.forField(frequencyCombo)
                .asRequired("Payment frequency is required")
                .bind(Mortgage::getPaymentFrequency, Mortgage::setPaymentFrequency);

        gracePeriodField = new IntegerField("Grace Period (months)");
        gracePeriodField.setMin(0);
        gracePeriodField.setMax(24);
        gracePeriodField.setStepButtonsVisible(true);
        binder.forField(gracePeriodField)
                .bind(Mortgage::getGracePeriod, Mortgage::setGracePeriod);

        form.add(nameField, 2);
        form.add(principalField, termField);
        form.add(loanTypeCombo, tenorWithRate);
        form.add(marginField, startDatePicker);
        form.add(frequencyCombo, gracePeriodField);

        binder.readBean(currentMortgage);

        return form;
    }

    private void updateCurrentRateLabel(EuriborTenor tenor) {
        if (tenor == null) {
            currentRateLabel.setText("");
            return;
        }

        Map<EuriborTenor, EuriborRate> rates = euriborService.getLatestRates();
        EuriborRate rate = rates.get(tenor);

        if (rate != null) {
            currentRateLabel.setText(String.format("Current rate: %.3f%% (as of %s)",
                    rate.getRate().doubleValue(),
                    rate.getDate().format(DATE_FORMAT)));
        } else {
            currentRateLabel.setText("Current rate: N/A");
        }
    }

    private Component createButtons() {
        Button calculateBtn = new Button("Calculate", VaadinIcon.CALC.create());
        calculateBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        calculateBtn.addClickListener(e -> calculate());

        Button saveBtn = new Button("Save Configuration", VaadinIcon.DATABASE.create());
        saveBtn.addClickListener(e -> save());

        Button clearBtn = new Button("Clear", VaadinIcon.TRASH.create());
        clearBtn.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
        clearBtn.addClickListener(e -> clear());

        HorizontalLayout buttons = new HorizontalLayout(calculateBtn, saveBtn, clearBtn);
        buttons.addClassNames("mt-m", "gap-m", "flex-wrap");
        return buttons;
    }

    private VerticalLayout createResultsSection() {
        VerticalLayout results = new VerticalLayout();
        results.setPadding(false);
        results.setSpacing(true);

        results.add(createSummaryCards());
        results.add(createPieChart());
        results.add(createSensitivitySection());
        results.add(createAmortizationSection());

        return results;
    }

    private Component createSummaryCards() {
        H3 title = new H3("Calculation Results");
        title.addClassNames("mt-0", "mb-m");

        FlexLayout cards = new FlexLayout();
        cards.addClassNames("gap-m", "flex-wrap");

        monthlyPaymentDisplay = new Span("€0.00");
        cards.add(createResultCard("Monthly Payment", monthlyPaymentDisplay, "var(--lumo-primary-color)"));

        totalInterestDisplay = new Span("€0.00");
        cards.add(createResultCard("Total Interest", totalInterestDisplay, "var(--lumo-warning-color)"));

        totalCostDisplay = new Span("€0.00");
        cards.add(createResultCard("Total Cost", totalCostDisplay, "var(--lumo-error-color)"));

        VerticalLayout section = new VerticalLayout(title, cards);
        section.setPadding(false);
        return section;
    }

    private Component createResultCard(String label, Span valueSpan, String color) {
        Div card = new Div();
        card.addClassNames("bg-contrast-5", "rounded-l", "p-m");
        card.getStyle().set("min-width", "180px");

        Span labelSpan = new Span(label);
        labelSpan.addClassNames("text-s", "text-secondary");

        valueSpan.addClassNames("text-xl", "font-bold");
        valueSpan.getStyle().set("color", color);

        VerticalLayout content = new VerticalLayout(labelSpan, valueSpan);
        content.setSpacing(false);
        content.setPadding(false);

        card.add(content);
        return card;
    }

    private Component createPieChart() {
        pieChart = new Chart(ChartType.PIE);
        pieChart.setHeight("300px");
        pieChart.setWidth("400px");

        Configuration config = pieChart.getConfiguration();
        config.setTitle("Principal vs Interest");

        PlotOptionsPie plotOptions = new PlotOptionsPie();
        plotOptions.setAllowPointSelect(true);
        plotOptions.setCursor(com.vaadin.flow.component.charts.model.Cursor.POINTER);
        plotOptions.setShowInLegend(true);
        config.setPlotOptions(plotOptions);

        return pieChart;
    }

    private Component createSensitivitySection() {
        H3 title = new H3("Interest Rate Sensitivity");
        title.addClassNames("mt-l", "mb-m");

        sensitivityGrid = new Grid<>();
        sensitivityGrid.addThemeVariants(GridVariant.LUMO_COMPACT, GridVariant.LUMO_ROW_STRIPES);
        sensitivityGrid.setHeight("280px");

        sensitivityGrid.addColumn(r -> {
            double delta = r.rateDelta().doubleValue();
            return delta >= 0 ? String.format("+%.1f%%", delta) : String.format("%.1f%%", delta);
        }).setHeader("Rate Change").setWidth("100px");

        sensitivityGrid.addColumn(r -> String.format("%.3f%%", r.effectiveRate().doubleValue()))
                .setHeader("Effective Rate").setWidth("120px");

        sensitivityGrid.addColumn(new NumberRenderer<>(r -> r.monthlyPayment().doubleValue(), CURRENCY_FORMAT))
                .setHeader("Monthly Payment").setWidth("140px");

        sensitivityGrid.addColumn(new NumberRenderer<>(r -> r.totalCost().doubleValue(), CURRENCY_FORMAT))
                .setHeader("Total Cost").setWidth("140px");

        VerticalLayout section = new VerticalLayout(title, sensitivityGrid);
        section.setPadding(false);
        return section;
    }

    private Component createAmortizationSection() {
        H3 title = new H3("Amortization Schedule");
        title.addClassNames("mt-l", "mb-m");

        amortizationGrid = new Grid<>();
        amortizationGrid.addThemeVariants(GridVariant.LUMO_COMPACT, GridVariant.LUMO_ROW_STRIPES);
        amortizationGrid.setHeight("400px");

        amortizationGrid.addColumn(AmortizationEntry::paymentNumber)
                .setHeader("#").setWidth("60px").setFlexGrow(0);

        amortizationGrid.addColumn(e -> e.paymentDate().format(DATE_FORMAT))
                .setHeader("Date").setWidth("120px");

        amortizationGrid.addColumn(new NumberRenderer<>(e -> e.principalPayment().doubleValue(), CURRENCY_FORMAT))
                .setHeader("Principal").setWidth("120px");

        amortizationGrid.addColumn(new NumberRenderer<>(e -> e.interestPayment().doubleValue(), CURRENCY_FORMAT))
                .setHeader("Interest").setWidth("120px");

        amortizationGrid.addColumn(new NumberRenderer<>(e -> e.totalPayment().doubleValue(), CURRENCY_FORMAT))
                .setHeader("Total").setWidth("120px");

        amortizationGrid.addColumn(new NumberRenderer<>(e -> e.remainingBalance().doubleValue(), CURRENCY_FORMAT))
                .setHeader("Balance").setWidth("140px");

        VerticalLayout section = new VerticalLayout(title, amortizationGrid);
        section.setPadding(false);
        return section;
    }

    private void calculate() {
        try {
            binder.writeBean(currentMortgage);

            MortgageCalculation calculation = calculatorService.calculate(currentMortgage);
            displayResults(calculation);

            resultsSection.setVisible(true);
        } catch (ValidationException e) {
            Notification.show("Please fill in all required fields correctly", 3000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    private void displayResults(MortgageCalculation calc) {
        monthlyPaymentDisplay.setText(CURRENCY_FORMAT.format(calc.monthlyPayment().doubleValue()));
        totalInterestDisplay.setText(CURRENCY_FORMAT.format(calc.totalInterest().doubleValue()));
        totalCostDisplay.setText(CURRENCY_FORMAT.format(calc.totalCost().doubleValue()));

        updatePieChart(calc);

        sensitivityGrid.setItems(calc.sensitivity());
        amortizationGrid.setItems(calc.amortizationSchedule());
    }

    private void updatePieChart(MortgageCalculation calc) {
        Configuration config = pieChart.getConfiguration();
        config.setSeries(new DataSeries());

        DataSeries series = new DataSeries();
        series.add(new DataSeriesItem("Principal", calc.getTotalPrincipal().doubleValue()));
        series.add(new DataSeriesItem("Interest", calc.totalInterest().doubleValue()));

        config.setSeries(series);
        pieChart.drawChart();
    }

    private void save() {
        try {
            binder.writeBean(currentMortgage);

            if (mortgageService.existsByName(currentMortgage.getName()) && currentMortgage.getId() == null) {
                Notification.show("A configuration with this name already exists", 3000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_WARNING);
                return;
            }

            Mortgage saved = mortgageService.save(currentMortgage);
            currentMortgage = saved;

            Notification.show("Configuration saved successfully", 3000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        } catch (ValidationException e) {
            Notification.show("Please fill in all required fields correctly", 3000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    private void clear() {
        initializeMortgage();
        binder.readBean(currentMortgage);
        resultsSection.setVisible(false);
        updateCurrentRateLabel(EuriborTenor.TWELVE_MONTH);
    }
}
