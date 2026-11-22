package com.example.bi.views;

import static com.example.bi.Insights.*;

import com.appjars.dataquery.service.QueryDefinitionService;
import com.appjars.processmanager.model.ProcessDto;
import com.appjars.processmanager.model.ScheduleStatus;
import com.appjars.processmanager.service.ProcessService;
import com.example.bi.security.CurrentUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import jakarta.annotation.security.PermitAll;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.support.CronExpression;

/**
 * A Metabase-like home: greeting, three number cards for the last 30 days, shortcuts to the
 * dashboard and the questions, the scheduled report and the demo credentials.
 */
@SuppressWarnings("serial")
@Route("")
// "home" is an alias so menu systems that need a non-empty path (Dynamic Menu) can point at this view.
@RouteAlias("home")
@PageTitle("Home")
@PermitAll
public class HomeView extends VerticalLayout {

    private static final Logger log = LoggerFactory.getLogger(HomeView.class);

    private static final List<String> QUESTION_KEYS =
            List.of(Q_REVENUE_BY_MONTH, Q_TOP_PRODUCTS, Q_REVENUE_BY_COUNTRY, Q_RECENT_ORDERS);

    private final JdbcTemplate jdbc;

    public HomeView(CurrentUser currentUser, JdbcTemplate jdbc, QueryDefinitionService queryDefinitionService,
            ProcessService processService) {
        this.jdbc = jdbc;
        addClassName("page");
        setPadding(false);
        setSpacing(false);

        H1 greeting = new H1(greeting() + ", " + currentUser.firstName());
        greeting.addClassName("greeting");
        Paragraph intro = new Paragraph("Here is how Trailhead Supply is doing.");
        intro.addClassName("card-text");
        add(greeting, intro);

        add(sectionTitle("Last 30 days"), stats());
        add(sectionTitle("Start here"), startHere(queryDefinitionService));
        add(sectionTitle("Scheduled reports"), scheduledReports(currentUser, processService));
        add(credentials());
    }

    private static String greeting() {
        int hour = LocalTime.now().getHour();
        return hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening";
    }

    private static H2 sectionTitle(String text) {
        H2 h2 = new H2(text);
        h2.addClassName("section-title");
        return h2;
    }

    // --- Number cards -------------------------------------------------------------------------

    private Component stats() {
        Div grid = new Div();
        grid.addClassName("card-grid");
        try {
            LocalDate today = LocalDate.now();
            double[] current = period(today.minusDays(30), today);
            double[] previous = period(today.minusDays(60), today.minusDays(30));
            double aov = current[1] == 0 ? 0 : current[0] / current[1];
            double prevAov = previous[1] == 0 ? 0 : previous[0] / previous[1];
            DecimalFormat money = new DecimalFormat("$#,##0");
            DecimalFormat money2 = new DecimalFormat("$#,##0.00");
            grid.add(stat("Revenue", money.format(current[0]), current[0], previous[0]));
            grid.add(stat("Orders", new DecimalFormat("#,##0").format(current[1]), current[1], previous[1]));
            grid.add(stat("Average order value", money2.format(aov), aov, prevAov));
        } catch (RuntimeException e) {
            log.warn("Could not read the sales figures", e);
            grid.add(new Span("Sales figures are not available."));
        }
        return grid;
    }

    /** Revenue and order count of paid and shipped orders in (from, to]. */
    private double[] period(LocalDate fromExclusive, LocalDate toInclusive) {
        Map<String, Object> row = jdbc.queryForMap("""
                SELECT COALESCE(SUM(total), 0) AS revenue, COUNT(*) AS orders
                FROM orders
                WHERE status IN ('PAID', 'SHIPPED') AND order_date > ? AND order_date <= ?
                """, fromExclusive, toInclusive);
        return new double[] {((BigDecimal) row.get("REVENUE")).doubleValue(), ((Number) row.get("ORDERS")).doubleValue()};
    }

    private static Component stat(String label, String value, double current, double previous) {
        Div card = new Div();
        card.addClassName("card");
        Span l = new Span(label);
        l.addClassName("stat-label");
        Span v = new Span(value);
        v.addClassName("stat-value");
        Span delta;
        if (previous == 0) {
            delta = new Span("no previous data");
            delta.addClassName("card-text");
        } else {
            double pct = (current - previous) / previous * 100;
            delta = new Span((pct >= 0 ? "▲ " : "▼ ") + String.format(Locale.ENGLISH, "%.1f%%", Math.abs(pct))
                    + " vs previous 30 days");
            delta.addClassName(pct >= 0 ? "delta-up" : "delta-down");
        }
        card.add(l, v, delta);
        return card;
    }

    // --- Start here ---------------------------------------------------------------------------

    private static Component startHere(QueryDefinitionService queryDefinitionService) {
        Div grid = new Div();
        grid.addClassName("card-grid");
        grid.add(linkCard(VaadinIcon.DASHBOARD, DASHBOARD_TITLE, "The four questions on one page.", DASHBOARD_ROUTE));
        for (String key : QUESTION_KEYS) {
            queryDefinitionService.findByKey(key)
                    .filter(q -> Boolean.TRUE.equals(q.getEnabled()))
                    .ifPresent(q -> grid.add(QuestionsView.questionCard(q)));
        }
        return grid;
    }

    private static Anchor linkCard(VaadinIcon icon, String title, String text, String route) {
        Anchor card = new Anchor(route);
        card.addClassNames("card", "card-link");
        var i = icon.create();
        i.addClassName("card-icon");
        Span t = new Span(title);
        t.addClassName("card-title");
        Span d = new Span(text);
        d.addClassName("card-text");
        card.add(i, t, d);
        return card;
    }

    // --- Scheduled reports --------------------------------------------------------------------

    private static Component scheduledReports(CurrentUser currentUser, ProcessService processService) {
        Div grid = new Div();
        grid.addClassName("card-grid");
        Div card = new Div();
        card.addClassName("card");
        try {
            ProcessDto process = processService.findAll().stream()
                    .filter(p -> PROCESS_NAME.equals(p.getName()))
                    .findFirst().orElse(null);
            if (process == null) {
                card.add(new Span("No scheduled report yet."));
            } else {
                var icon = VaadinIcon.ENVELOPE_O.create();
                icon.addClassName("card-icon");
                Span title = new Span(process.getName());
                title.addClassName("card-title");
                Span schedule = new Span(describe(process.getSchedule()));
                Span next = new Span(nextRun(process));
                next.addClassName("card-text");
                card.add(icon, title, schedule, next);
                if (currentUser.canAccess(PROCESSES_ROUTE)) {
                    card.add(new Anchor(PROCESSES_ROUTE, "Manage in Scheduled reports →"));
                }
            }
        } catch (RuntimeException e) {
            log.warn("Could not read the scheduled report", e);
            card.add(new Span("Scheduled reports are not available."));
        }
        grid.add(card);
        return grid;
    }

    private static String describe(String cron) {
        if (cron == null || cron.isBlank()) {
            return "Not scheduled";
        }
        return PROCESS_SCHEDULE.equals(cron.trim()) ? "Every Monday at 08:00" : "Schedule: " + cron;
    }

    private static String nextRun(ProcessDto process) {
        if (process.getScheduleStatus() != ScheduleStatus.ENABLED || process.getSchedule() == null) {
            return "Paused — status " + process.getScheduleStatus();
        }
        try {
            LocalDateTime next = CronExpression.parse(process.getSchedule()).next(LocalDateTime.now());
            return next == null ? "No upcoming run"
                    : "Next run: " + next.format(DateTimeFormatter.ofPattern("EEEE, MMM d 'at' HH:mm", Locale.ENGLISH));
        } catch (IllegalArgumentException e) {
            return "Next run: unknown";
        }
    }

    // --- Credentials --------------------------------------------------------------------------

    private static Component credentials() {
        Div box = new Div();
        box.addClassName("note-box");
        box.add(new Html("""
                <div>
                  <div class="card-title">Demo accounts</div>
                  <p class="card-text" style="margin:6px 0 10px">
                    <code>admin</code> / <code>admin</code> — administrator &nbsp;·&nbsp;
                    <code>ana</code> / <code>ana</code> — analyst &nbsp;·&nbsp;
                    <code>leo</code> / <code>leo</code> — viewer
                  </p>
                  <p class="card-text" style="margin:0">
                    Built with AppJars (Data Query, Process Manager, User Manager) and an AI coding agent,
                    as a starting point to experiment with.
                  </p>
                </div>
                """));
        return box;
    }
}
