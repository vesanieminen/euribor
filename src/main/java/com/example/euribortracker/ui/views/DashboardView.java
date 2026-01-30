package com.example.euribortracker.ui.views;

import com.example.euribortracker.domain.model.EuriborRate;
import com.example.euribortracker.domain.model.EuriborTenor;
import com.example.euribortracker.domain.model.Mortgage;
import com.example.euribortracker.service.EuriborService;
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
import com.vaadin.flow.component.charts.model.PlotOptionsSpline;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import com.vaadin.flow.server.auth.AnonymousAllowed;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Route(value = "dashboard", layout = MainLayout.class)
@RouteAlias(value = "", layout = MainLayout.class)
@PageTitle("Dashboard | Euribor Tracker")
@AnonymousAllowed
public class DashboardView extends VerticalLayout {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final EuriborService euriborService;
    private final MortgageService mortgageService;

    public DashboardView(EuriborService euriborService, MortgageService mortgageService) {
        this.euriborService = euriborService;
        this.mortgageService = mortgageService;

        addClassName("dashboard-view");
        setPadding(true);
        setSpacing(true);

        add(createHeader());
        add(createRateCards());
        add(createQuickActions());
        add(createSavedMortgages());
    }

    private Component createHeader() {
        H2 title = new H2("Euribor Dashboard");
        title.addClassNames("mt-0", "mb-m");

        String dateText = euriborService.getLatestRateDate()
                .map(date -> "Last updated: " + date.format(DATE_FORMAT))
                .orElse("No data available");

        Paragraph subtitle = new Paragraph(dateText);
        subtitle.addClassNames("text-secondary", "mt-0");

        VerticalLayout header = new VerticalLayout(title, subtitle);
        header.setSpacing(false);
        header.setPadding(false);
        return header;
    }

    private Component createRateCards() {
        FlexLayout cards = new FlexLayout();
        cards.addClassNames("gap-m", "flex-wrap");
        cards.setWidthFull();

        Map<EuriborTenor, EuriborRate> latestRates = euriborService.getLatestRates();

        for (EuriborTenor tenor : EuriborTenor.values()) {
            EuriborRate rate = latestRates.get(tenor);
            cards.add(createRateCard(tenor, rate));
        }

        return cards;
    }

    private Component createRateCard(EuriborTenor tenor, EuriborRate rate) {
        Div card = new Div();
        card.addClassNames("bg-contrast-5", "rounded-l", "p-m", "flex-grow");
        card.getStyle()
                .set("min-width", "200px")
                .set("flex", "1 1 200px");

        H3 tenorLabel = new H3("Euribor " + tenor.getDisplayName());
        tenorLabel.addClassNames("mt-0", "mb-s", "text-m");

        String rateValue = rate != null ?
                String.format("%.3f%%", rate.getRate()) : "N/A";

        Span rateDisplay = new Span(rateValue);
        rateDisplay.addClassNames("text-2xl", "font-bold");

        if (rate != null) {
            rateDisplay.getStyle().set("color", getRateColor(rate.getRate()));
        }

        String dateText = rate != null ?
                rate.getDate().format(DATE_FORMAT) : "";
        Span dateLabel = new Span(dateText);
        dateLabel.addClassNames("text-s", "text-secondary");

        Chart sparkline = createSparkline(tenor);

        VerticalLayout content = new VerticalLayout(tenorLabel, rateDisplay, dateLabel, sparkline);
        content.setSpacing(false);
        content.setPadding(false);
        content.setAlignItems(Alignment.START);

        card.add(content);
        return card;
    }

    private String getRateColor(BigDecimal rate) {
        double value = rate.doubleValue();
        if (value < 2.0) return "var(--lumo-success-color)";
        if (value < 3.0) return "var(--lumo-primary-color)";
        if (value < 4.0) return "var(--lumo-warning-color)";
        return "var(--lumo-error-color)";
    }

    private Chart createSparkline(EuriborTenor tenor) {
        Chart chart = new Chart(ChartType.SPLINE);
        chart.setHeight("60px");
        chart.setWidth("100%");

        Configuration config = chart.getConfiguration();
        config.setTitle("");
        config.getLegend().setEnabled(false);
        config.getTooltip().setEnabled(false);
        config.getChart().setBackgroundColor(new com.vaadin.flow.component.charts.model.style.SolidColor(0, 0, 0, 0));
        config.getChart().setSpacingTop(0);
        config.getChart().setSpacingRight(0);
        config.getChart().setSpacingBottom(0);
        config.getChart().setSpacingLeft(0);

        config.getxAxis().setVisible(false);
        config.getyAxis().setVisible(false);

        List<EuriborRate> rates = euriborService.getRecentRates(tenor, 30);

        DataSeries series = new DataSeries();
        PlotOptionsSpline plotOptions = new PlotOptionsSpline();
        plotOptions.setEnableMouseTracking(false);
        plotOptions.setLineWidth(2);
        series.setPlotOptions(plotOptions);

        for (EuriborRate rate : rates) {
            series.add(new DataSeriesItem(
                    rate.getDate().toEpochDay(),
                    rate.getRate().doubleValue()
            ));
        }

        config.addSeries(series);
        return chart;
    }

    private Component createQuickActions() {
        H3 title = new H3("Quick Actions");
        title.addClassNames("mt-l", "mb-m");

        Button calculatorBtn = new Button("Open Calculator", VaadinIcon.CALC.create());
        calculatorBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        calculatorBtn.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate(MortgageCalculatorView.class)));

        Button chartsBtn = new Button("View Charts", VaadinIcon.CHART.create());
        chartsBtn.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate(EuriborChartsView.class)));

        Button scenariosBtn = new Button("Compare Scenarios", VaadinIcon.SPLIT.create());
        scenariosBtn.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate(ScenarioComparisonView.class)));

        HorizontalLayout buttons = new HorizontalLayout(calculatorBtn, chartsBtn, scenariosBtn);
        buttons.addClassNames("flex-wrap", "gap-m");

        VerticalLayout section = new VerticalLayout(title, buttons);
        section.setPadding(false);
        return section;
    }

    private Component createSavedMortgages() {
        H3 title = new H3("Recent Mortgage Configurations");
        title.addClassNames("mt-l", "mb-m");

        List<Mortgage> mortgages = mortgageService.findRecentlyUpdated(5);

        if (mortgages.isEmpty()) {
            Paragraph empty = new Paragraph("No saved mortgage configurations yet.");
            empty.addClassNames("text-secondary");
            return new VerticalLayout(title, empty);
        }

        VerticalLayout list = new VerticalLayout();
        list.setSpacing(false);
        list.setPadding(false);

        for (Mortgage mortgage : mortgages) {
            list.add(createMortgageItem(mortgage));
        }

        Button viewAllBtn = new Button("View All in Calculator", VaadinIcon.ARROW_RIGHT.create());
        viewAllBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        viewAllBtn.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate(MortgageCalculatorView.class)));

        VerticalLayout section = new VerticalLayout(title, list, viewAllBtn);
        section.setPadding(false);
        return section;
    }

    private Component createMortgageItem(Mortgage mortgage) {
        Div item = new Div();
        item.addClassNames("bg-contrast-5", "rounded-m", "p-s", "mb-s");
        item.setWidthFull();

        Span name = new Span(mortgage.getName());
        name.addClassNames("font-bold");

        String details = String.format("€%,.0f | %d years | %s | Margin: %.2f%%",
                mortgage.getPrincipal().doubleValue(),
                mortgage.getTermYears(),
                mortgage.getTenor().getDisplayName(),
                mortgage.getMargin().doubleValue()
        );

        Span detailsSpan = new Span(details);
        detailsSpan.addClassNames("text-s", "text-secondary");

        VerticalLayout content = new VerticalLayout(name, detailsSpan);
        content.setSpacing(false);
        content.setPadding(false);

        item.add(content);
        return item;
    }
}
