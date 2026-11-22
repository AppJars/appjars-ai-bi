package com.example.bi.report;

import static com.example.bi.Insights.*;

import com.appjars.dataquery.model.QueryExecutionResult;
import com.appjars.dataquery.service.QueryExecutionService;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/**
 * The weekly sales report. Process Manager schedules it (see {@code ProcessSeeder}) and can run it
 * on demand from the Processes view. It executes the saved Data Query questions through
 * {@link QueryExecutionService}, builds an HTML summary with a CSV of the top products and mails
 * it. Any failure is logged, never thrown.
 */
@Component
public class WeeklySalesReportTask implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(WeeklySalesReportTask.class);

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);

    private final QueryExecutionService queryExecutionService;
    private final JavaMailSender mailSender;
    private final String[] recipients;
    private final String from;
    private final String baseUrl;

    public WeeklySalesReportTask(QueryExecutionService queryExecutionService, JavaMailSender mailSender,
            @Value("${insights.report.recipients:team@example.com}") String[] recipients,
            @Value("${insights.report.from:insights@example.com}") String from,
            @Value("${insights.base-url:http://localhost:8080}") String baseUrl) {
        this.queryExecutionService = queryExecutionService;
        this.mailSender = mailSender;
        this.recipients = recipients;
        this.from = from;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    private record Week(LocalDate start, LocalDate end, long orders, double revenue) {}

    @Override
    public void run() {
        String to = String.join(", ", recipients);
        try {
            // The last full Monday-to-Sunday week.
            LocalDate lastMonday = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(1);
            Week week = week(lastMonday);
            Week previous = week(lastMonday.minusWeeks(1));
            List<Map<String, Object>> topProducts = queryExecutionService.executeAll(Q_TOP_PRODUCTS, range(week)).getRows();
            List<Map<String, Object>> countries = queryExecutionService.executeAll(Q_REVENUE_BY_COUNTRY, range(week)).getRows();

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            helper.setTo(recipients);
            helper.setSubject("Trailhead Supply — weekly sales, " + DAY.format(week.start()) + " to " + DAY.format(week.end()));
            helper.setText(html(week, previous, topProducts, countries), true);
            helper.addAttachment("top-products.csv",
                    new ByteArrayResource(csv(topProducts).getBytes(StandardCharsets.UTF_8)), "text/csv");
            mailSender.send(message);
            log.info("Weekly sales report sent to {}: OK", to);
        } catch (Exception e) {
            log.error("Weekly sales report to {} failed: {}", to, e.getMessage());
            log.debug("Weekly sales report failure", e);
        }
    }

    /** The date_from/date_to parameters for a Monday-to-Sunday week. */
    private static Map<String, Object> range(LocalDate monday, LocalDate sunday) {
        Map<String, Object> params = new HashMap<>();
        params.put("date_from", monday);
        params.put("date_to", sunday);
        return params;
    }

    private static Map<String, Object> range(Week week) {
        return range(week.start(), week.end());
    }

    /** One week's orders and revenue, from the Revenue by month question run over that week. */
    private Week week(LocalDate monday) {
        LocalDate sunday = monday.plusDays(6);
        QueryExecutionResult result = queryExecutionService.executeAll(Q_REVENUE_BY_MONTH, range(monday, sunday));
        long orders = 0;
        double revenue = 0;
        for (Map<String, Object> row : result.getRows()) {
            orders += number(row.get("orders")).longValue();
            revenue += number(row.get("revenue")).doubleValue();
        }
        return new Week(monday, sunday, orders, revenue);
    }

    // --- HTML -------------------------------------------------------------------------------------

    private String html(Week week, Week previous, List<Map<String, Object>> products,
            List<Map<String, Object>> countries) {
        DecimalFormat money = new DecimalFormat("$#,##0.00");
        StringBuilder sb = new StringBuilder();
        sb.append("<div style=\"font-family:-apple-system,Segoe UI,Roboto,Arial,sans-serif;color:#4C5773;max-width:640px;margin:0 auto;\">");
        sb.append("<div style=\"display:flex;align-items:center;gap:8px;margin-bottom:4px;\">")
          .append("<span style=\"display:inline-block;width:16px;height:16px;border-radius:4px;background:#509EE3;\"></span>")
          .append("<span style=\"font-weight:700;color:#2E353B;\">Insights</span></div>");
        sb.append("<h1 style=\"color:#2E353B;font-size:22px;margin:8px 0 4px;\">Trailhead Supply — weekly sales</h1>");
        sb.append("<p style=\"color:#949AAB;margin:0 0 20px;\">")
          .append(DAY.format(week.start())).append(" – ").append(DAY.format(week.end())).append(", ")
          .append(week.end().getYear()).append(", compared with the week before</p>");

        sb.append("<table role=\"presentation\" style=\"width:100%;border-collapse:separate;border-spacing:12px 0;margin:0 -12px 24px;\"><tr>");
        sb.append(stat("Revenue", money.format(week.revenue()), week.revenue(), previous.revenue()));
        sb.append(stat("Orders", String.valueOf(week.orders()), week.orders(), previous.orders()));
        sb.append("</tr></table>");

        sb.append(section("Top 5 products"));
        sb.append(tableStart("Product", "Category", "Units", "Revenue"));
        products.stream().limit(5).forEach(r -> sb.append(row(
                text(r.get("product")), text(r.get("category")),
                String.valueOf(number(r.get("units")).longValue()), money.format(number(r.get("revenue")).doubleValue()))));
        sb.append("</table>");

        sb.append(section("Revenue by country"));
        sb.append(tableStart("Country", "Orders", "Revenue"));
        countries.forEach(r -> sb.append(row(
                text(r.get("country")), String.valueOf(number(r.get("orders")).longValue()),
                money.format(number(r.get("revenue")).doubleValue()))));
        sb.append("</table>");

        sb.append("<p style=\"margin:28px 0;\"><a href=\"").append(baseUrl).append('/').append(DASHBOARD_ROUTE)
          .append("\" style=\"background:#509EE3;color:#fff;text-decoration:none;padding:10px 18px;border-radius:6px;font-weight:600;\">")
          .append("Open the Sales overview dashboard</a></p>");
        sb.append("<p style=\"color:#949AAB;font-size:12px;\">The full top products list is attached as CSV. ")
          .append("Sent by the “Weekly sales report” process; an admin can pause it or change its schedule in Admin › Scheduled reports.</p>");
        sb.append("</div>");
        return sb.toString();
    }

    private static String stat(String label, String value, double current, double previous) {
        String delta;
        if (previous == 0) {
            delta = "<span style=\"color:#949AAB;\">no data for the previous week</span>";
        } else {
            double pct = (current - previous) / previous * 100;
            boolean up = pct >= 0;
            delta = "<span style=\"color:" + (up ? "#84BB4C" : "#ED6E6E") + ";font-weight:700;\">"
                    + (up ? "▲ " : "▼ ") + String.format(Locale.ENGLISH, "%.1f%%", Math.abs(pct)) + "</span>"
                    + " <span style=\"color:#949AAB;\">vs previous week</span>";
        }
        return "<td style=\"border:1px solid #EEECEC;border-radius:8px;padding:14px 16px;width:50%;vertical-align:top;\">"
                + "<div style=\"font-size:11px;font-weight:700;letter-spacing:.04em;text-transform:uppercase;color:#949AAB;\">" + label + "</div>"
                + "<div style=\"font-size:24px;font-weight:700;color:#2E353B;margin:4px 0;\">" + value + "</div>"
                + "<div style=\"font-size:13px;\">" + delta + "</div></td>";
    }

    private static String section(String title) {
        return "<h2 style=\"color:#2E353B;font-size:15px;margin:20px 0 8px;\">" + title + "</h2>";
    }

    private static String tableStart(String... headers) {
        StringBuilder sb = new StringBuilder("<table style=\"width:100%;border-collapse:collapse;font-size:13px;\"><tr>");
        for (int i = 0; i < headers.length; i++) {
            sb.append("<th style=\"text-align:").append(i == 0 || i == 1 && headers.length == 4 ? "left" : "right")
              .append(";padding:8px 6px;border-bottom:1px solid #EEECEC;color:#949AAB;font-size:11px;text-transform:uppercase;letter-spacing:.04em;\">")
              .append(headers[i]).append("</th>");
        }
        return sb.append("</tr>").toString();
    }

    private static String row(String... cells) {
        StringBuilder sb = new StringBuilder("<tr>");
        for (int i = 0; i < cells.length; i++) {
            sb.append("<td style=\"text-align:").append(i == 0 || i == 1 && cells.length == 4 ? "left" : "right")
              .append(";padding:8px 6px;border-bottom:1px solid #F0F0F0;\">").append(HtmlUtils.htmlEscape(cells[i])).append("</td>");
        }
        return sb.append("</tr>").toString();
    }

    // --- CSV and helpers --------------------------------------------------------------------------

    private static String csv(List<Map<String, Object>> rows) {
        StringBuilder sb = new StringBuilder("product,category,units,revenue\n");
        for (Map<String, Object> r : rows) {
            sb.append(csvCell(text(r.get("product")))).append(',')
              .append(csvCell(text(r.get("category")))).append(',')
              .append(number(r.get("units")).longValue()).append(',')
              .append(String.format(Locale.ROOT, "%.2f", number(r.get("revenue")).doubleValue())).append('\n');
        }
        return sb.toString();
    }

    private static String csvCell(String value) {
        return value.contains(",") || value.contains("\"") ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    private static Number number(Object value) {
        return value instanceof Number n ? n : 0;
    }
}
