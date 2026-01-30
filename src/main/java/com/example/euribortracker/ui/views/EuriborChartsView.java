package com.example.euribortracker.ui.views;

import com.example.euribortracker.domain.model.EuriborRate;
import com.example.euribortracker.domain.model.EuriborTenor;
import com.example.euribortracker.service.EuriborService;
import com.example.euribortracker.ui.MainLayout;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.charts.Chart;
import com.vaadin.flow.component.charts.model.AxisType;
import com.vaadin.flow.component.charts.model.ChartType;
import com.vaadin.flow.component.charts.model.Configuration;
import com.vaadin.flow.component.charts.model.DataSeries;
import com.vaadin.flow.component.charts.model.DataSeriesItem;
import com.vaadin.flow.component.charts.model.Legend;
import com.vaadin.flow.component.charts.model.PlotOptionsLine;
import com.vaadin.flow.component.charts.model.Tooltip;
import com.vaadin.flow.component.charts.model.XAxis;
import com.vaadin.flow.component.charts.model.YAxis;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.StreamResource;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.server.auth.AnonymousAllowed;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Route(value = "charts", layout = MainLayout.class)
@PageTitle("Euribor Charts | Euribor Tracker")
@AnonymousAllowed
public class EuriborChartsView extends VerticalLayout {

    private final EuriborService euriborService;

    private Chart chart;
    private Configuration config;
    private final Map<EuriborTenor, DataSeries> seriesMap = new EnumMap<>(EuriborTenor.class);
    private final Map<EuriborTenor, Checkbox> checkboxMap = new EnumMap<>(EuriborTenor.class);

    private LocalDate startDate;
    private LocalDate endDate;
    private String selectedRange = "1Y";
    private ProgressBar loadingIndicator;
    private boolean isLoading = false;

    public EuriborChartsView(EuriborService euriborService) {
        this.euriborService = euriborService;

        addClassName("euribor-charts-view");
        setPadding(true);
        setSizeFull();

        this.endDate = LocalDate.now();
        this.startDate = endDate.minusYears(1);

        add(createHeader());
        add(createControls());
        add(createLoadingIndicator());
        add(createChart());

        loadDataAsync();
    }

    private Component createLoadingIndicator() {
        loadingIndicator = new ProgressBar();
        loadingIndicator.setIndeterminate(true);
        loadingIndicator.setVisible(false);
        loadingIndicator.setWidthFull();
        return loadingIndicator;
    }

    private Component createHeader() {
        H2 title = new H2("Euribor Interest Rates");
        title.addClassNames("mt-0", "mb-m");
        return title;
    }

    private Component createControls() {
        HorizontalLayout tenorToggles = new HorizontalLayout();
        tenorToggles.addClassNames("gap-m", "flex-wrap");

        for (EuriborTenor tenor : EuriborTenor.values()) {
            Checkbox checkbox = new Checkbox("Euribor " + tenor.getDisplayName(), true);
            checkbox.addValueChangeListener(e -> toggleSeries(tenor, e.getValue()));
            checkboxMap.put(tenor, checkbox);
            tenorToggles.add(checkbox);
        }

        HorizontalLayout timeRangeButtons = new HorizontalLayout();
        timeRangeButtons.addClassNames("gap-s");

        String[] ranges = {"1Y", "5Y", "10Y", "All"};
        Map<String, Button> rangeButtons = new HashMap<>();

        for (String range : ranges) {
            Button btn = new Button(range);
            btn.addClickListener(e -> {
                selectedRange = range;
                updateTimeRange(range);
                rangeButtons.values().forEach(b -> b.removeThemeVariants(ButtonVariant.LUMO_PRIMARY));
                btn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            });
            if (range.equals(selectedRange)) {
                btn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            }
            rangeButtons.put(range, btn);
            timeRangeButtons.add(btn);
        }

        Anchor exportLink = createExportLink();

        HorizontalLayout controls = new HorizontalLayout(tenorToggles, timeRangeButtons, exportLink);
        controls.setWidthFull();
        controls.setJustifyContentMode(JustifyContentMode.BETWEEN);
        controls.setAlignItems(Alignment.CENTER);
        controls.addClassNames("flex-wrap", "gap-m", "mb-m");

        return controls;
    }

    private Anchor createExportLink() {
        StreamResource resource = new StreamResource("euribor-rates.csv", () -> {
            StringBuilder csv = new StringBuilder();
            csv.append("Date,Tenor,Rate\n");

            for (EuriborTenor tenor : EuriborTenor.values()) {
                List<EuriborRate> rates = euriborService.getRateHistory(tenor, startDate, endDate);
                for (EuriborRate rate : rates) {
                    csv.append(String.format("%s,%s,%.6f%n",
                            rate.getDate(),
                            tenor.getDisplayName(),
                            rate.getRate().doubleValue()
                    ));
                }
            }

            return new ByteArrayInputStream(csv.toString().getBytes(StandardCharsets.UTF_8));
        });

        Anchor anchor = new Anchor(resource, "Export CSV");
        anchor.getElement().setAttribute("download", true);
        Button exportBtn = new Button("Export CSV");
        exportBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        anchor.add(exportBtn);
        anchor.removeAll();
        anchor.add(exportBtn);

        return anchor;
    }

    private Component createChart() {
        chart = new Chart(ChartType.LINE);
        chart.setSizeFull();
        chart.setHeight("500px");

        config = chart.getConfiguration();
        config.setTitle("Euribor Rates Over Time");

        XAxis xAxis = config.getxAxis();
        xAxis.setType(AxisType.DATETIME);
        xAxis.setTitle("Date");

        YAxis yAxis = config.getyAxis();
        yAxis.setTitle("Interest Rate (%)");
        yAxis.setMin(0);

        Tooltip tooltip = config.getTooltip();
        tooltip.setShared(true);
        tooltip.setValueDecimals(3);
        tooltip.setValueSuffix("%");

        Legend legend = config.getLegend();
        legend.setEnabled(true);

        for (EuriborTenor tenor : EuriborTenor.values()) {
            DataSeries series = new DataSeries("Euribor " + tenor.getDisplayName());
            PlotOptionsLine plotOptions = new PlotOptionsLine();
            plotOptions.setLineWidth(2);
            series.setPlotOptions(plotOptions);
            seriesMap.put(tenor, series);
            config.addSeries(series);
        }

        return chart;
    }

    private void loadDataAsync() {
        if (isLoading) {
            return;
        }

        isLoading = true;
        loadingIndicator.setVisible(true);
        UI ui = UI.getCurrent();

        LocalDate queryStartDate = startDate;
        LocalDate queryEndDate = endDate;

        CompletableFuture.supplyAsync(() -> {
            Map<EuriborTenor, List<EuriborRate>> ratesMap = new EnumMap<>(EuriborTenor.class);
            for (EuriborTenor tenor : EuriborTenor.values()) {
                ratesMap.put(tenor, euriborService.getRateHistory(tenor, queryStartDate, queryEndDate));
            }
            return ratesMap;
        }).thenAccept(ratesMap -> {
            ui.access(() -> {
                for (EuriborTenor tenor : EuriborTenor.values()) {
                    List<EuriborRate> rates = ratesMap.get(tenor);
                    DataSeries series = seriesMap.get(tenor);
                    series.clear();

                    for (EuriborRate rate : rates) {
                        long timestamp = rate.getDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
                        series.add(new DataSeriesItem(timestamp, rate.getRate().doubleValue()));
                    }
                }

                chart.drawChart();
                loadingIndicator.setVisible(false);
                isLoading = false;
            });
        }).exceptionally(ex -> {
            ui.access(() -> {
                Notification.show("Error loading data: " + ex.getMessage(), 3000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                loadingIndicator.setVisible(false);
                isLoading = false;
            });
            return null;
        });
    }

    private void toggleSeries(EuriborTenor tenor, boolean visible) {
        DataSeries series = seriesMap.get(tenor);
        if (series != null) {
            series.setVisible(visible);
        }
    }

    private void updateTimeRange(String range) {
        endDate = LocalDate.now();
        startDate = switch (range) {
            case "1Y" -> endDate.minusYears(1);
            case "5Y" -> endDate.minusYears(5);
            case "10Y" -> endDate.minusYears(10);
            case "All" -> LocalDate.of(1999, 1, 1);
            default -> endDate.minusYears(1);
        };

        loadDataAsync();
    }
}
