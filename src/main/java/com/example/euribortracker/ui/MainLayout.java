package com.example.euribortracker.ui;

import com.example.euribortracker.ui.views.DashboardView;
import com.example.euribortracker.ui.views.EuriborChartsView;
import com.example.euribortracker.ui.views.MortgageCalculatorView;
import com.example.euribortracker.ui.views.ScenarioComparisonView;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.Layout;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Layout
@AnonymousAllowed
public class MainLayout extends AppLayout {

    public MainLayout() {
        createHeader();
        createDrawer();
    }

    private void createHeader() {
        H1 logo = new H1("Euribor Tracker");
        logo.addClassNames("text-l", "m-0");

        Header header = new Header(new DrawerToggle(), logo);
        header.addClassNames("bg-base", "border-b", "border-contrast-10", "box-border",
                "flex", "items-center", "w-full", "p-m", "gap-m");

        addToNavbar(header);
    }

    private void createDrawer() {
        SideNav nav = createNavigation();
        Scroller scroller = new Scroller(nav);
        scroller.addClassNames("p-s");

        addToDrawer(scroller);
        setPrimarySection(Section.DRAWER);
    }

    private SideNav createNavigation() {
        SideNav nav = new SideNav();

        SideNavItem dashboard = new SideNavItem("Dashboard", DashboardView.class, VaadinIcon.DASHBOARD.create());
        dashboard.addClassNames("mb-xs");

        SideNavItem charts = new SideNavItem("Euribor Charts", EuriborChartsView.class, VaadinIcon.CHART.create());
        charts.addClassNames("mb-xs");

        SideNavItem calculator = new SideNavItem("Mortgage Calculator", MortgageCalculatorView.class, VaadinIcon.CALC.create());
        calculator.addClassNames("mb-xs");

        SideNavItem scenarios = new SideNavItem("Scenario Comparison", ScenarioComparisonView.class, VaadinIcon.SPLIT.create());
        scenarios.addClassNames("mb-xs");

        nav.addItem(dashboard, charts, calculator, scenarios);

        return nav;
    }
}
