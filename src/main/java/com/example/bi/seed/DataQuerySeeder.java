package com.example.bi.seed;

import static com.example.bi.Insights.*;

import com.appjars.dataquery.model.AxisRole;
import com.appjars.dataquery.model.ChartAxisMappingDto;
import com.appjars.dataquery.model.ColumnType;
import com.appjars.dataquery.model.ConnectorType;
import com.appjars.dataquery.model.DashboardDto;
import com.appjars.dataquery.model.DashboardWidgetDto;
import com.appjars.dataquery.model.DashboardWidgetParameterDto;
import com.appjars.dataquery.model.ParameterType;
import com.appjars.dataquery.model.QueryCategoryDto;
import com.appjars.dataquery.model.QueryDefinitionDto;
import com.appjars.dataquery.model.QueryParameterDefinitionDto;
import com.appjars.dataquery.model.QueryResultColumnDefinitionDto;
import com.appjars.dataquery.model.QueryVisualizationDefinitionDto;
import com.appjars.dataquery.model.VisualizationType;
import com.appjars.dataquery.model.WidgetDisplayMode;
import com.appjars.dataquery.service.DashboardService;
import com.appjars.dataquery.service.QueryCategoryService;
import com.appjars.dataquery.service.QueryDefinitionService;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Creates the Sales category, the four saved questions and the Sales overview dashboard through
 * the Data Query services, only when no query definition exists yet. Free mode allows five
 * queries and one dashboard; this uses four and one.
 */
@Component
@Order(20)
public class DataQuerySeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataQuerySeeder.class);

    private static final String MONEY = "#,##0.00";
    private static final String DATE = "yyyy-MM-dd";
    private static final String BLUE = "#509EE3";
    private static final String PALETTE = "#509EE3,#88BF4D,#A989C5,#EF8C8C,#F9D45C,#F2A86F,#98D9D9";
    /** Optional From/To filter on o.order_date; an empty bound is open. */
    private static final String DATE_RANGE = """
              AND (CAST(:date_from AS DATE) IS NULL OR o.order_date >= CAST(:date_from AS DATE))
              AND (CAST(:date_to AS DATE) IS NULL OR o.order_date <= CAST(:date_to AS DATE))
            """;

    private final QueryCategoryService categoryService;
    private final QueryDefinitionService queryService;
    private final DashboardService dashboardService;

    public DataQuerySeeder(QueryCategoryService categoryService, QueryDefinitionService queryService,
            DashboardService dashboardService) {
        this.categoryService = categoryService;
        this.queryService = queryService;
        this.dashboardService = dashboardService;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            if (!queryService.findAll().isEmpty()) {
                log.info("Data Query definitions already present, skipping the sample questions");
                return;
            }
            Integer categoryId = categoryService.findByKey(CATEGORY_SALES)
                    .map(QueryCategoryDto::getId)
                    .orElseGet(this::createCategory);

            Integer revenueByMonth = queryService.save(revenueByMonth(categoryId));
            Integer topProducts = queryService.save(topProducts(categoryId));
            Integer revenueByCountry = queryService.save(revenueByCountry(categoryId));
            Integer recentOrders = queryService.save(recentOrders(categoryId));
            log.info("Created 4 sample questions in category Sales");

            if (dashboardService.findBySlug(DASHBOARD_SLUG).isEmpty()) {
                dashboardService.save(dashboard(revenueByMonth, topProducts, revenueByCountry, recentOrders));
                log.info("Created dashboard '{}' at /{}", DASHBOARD_TITLE, DASHBOARD_ROUTE);
            }
        } catch (RuntimeException e) {
            log.warn("Could not create the sample questions and dashboard", e);
        }
    }

    private Integer createCategory() {
        QueryCategoryDto category = new QueryCategoryDto();
        category.setKey(CATEGORY_SALES);
        category.setDisplayName("Sales");
        category.setDescription("Orders, revenue and products of Trailhead Supply");
        category.setDisplayOrder(1);
        category.setInternationalized(false);
        return categoryService.save(category);
    }

    // --- Questions ----------------------------------------------------------------------------

    private QueryDefinitionDto revenueByMonth(Integer categoryId) {
        QueryDefinitionDto q = query(Q_REVENUE_BY_MONTH, "Revenue by month",
                "Monthly revenue and orders of paid and shipped orders.", categoryId, """
                SELECT FORMATDATETIME(o.order_date, 'yyyy-MM') AS order_month,
                       COUNT(*) AS orders,
                       SUM(o.total) AS revenue
                FROM orders o
                WHERE o.status IN ('PAID', 'SHIPPED')
                  AND o.order_date BETWEEN :date_from AND :date_to
                GROUP BY FORMATDATETIME(o.order_date, 'yyyy-MM')
                ORDER BY order_month
                """);
        q.setParameters(List.of(
                param("date_from", "From", ParameterType.DATE, DATE, true, OneYearAgoValueGenerator.KEY, null, 1),
                param("date_to", "To", ParameterType.DATE, DATE, true, "currentDate", null, 2)));
        q.setResultColumns(List.of(
                column("order_month", "Month", ColumnType.STRING, null, 1),
                column("orders", "Orders", ColumnType.LONG, "#,##0", 2),
                column("revenue", "Revenue", ColumnType.DOUBLE, MONEY, 3)));
        q.setVisualization(chart(VisualizationType.LINE_CHART, BLUE, false,
                axis(AxisRole.CATEGORY, "order_month", "Month"),
                axis(AxisRole.VALUE, "revenue", "Revenue")));
        return q;
    }

    private QueryDefinitionDto topProducts(Integer categoryId) {
        QueryDefinitionDto q = query(Q_TOP_PRODUCTS, "Top products",
                "The ten products bringing the most revenue, optionally within one category.", categoryId, """
                SELECT p.name AS product,
                       c.name AS category,
                       SUM(oi.quantity) AS units,
                       SUM(oi.quantity * oi.unit_price) AS revenue
                FROM order_item oi
                JOIN orders o ON o.id = oi.order_id
                JOIN product p ON p.id = oi.product_id
                JOIN product_category c ON c.id = p.category_id
                WHERE o.status IN ('PAID', 'SHIPPED')
                  AND (CAST(:category AS VARCHAR) IS NULL OR CAST(:category AS VARCHAR) = ''
                       OR c.name = CAST(:category AS VARCHAR))
                """ + DATE_RANGE + """
                GROUP BY p.name, c.name
                ORDER BY revenue DESC
                LIMIT 10
                """);
        q.setParameters(List.of(
                param("category", "Category", ParameterType.ENUM, null, false, null,
                        "Tents,Backpacks,Footwear,Apparel,Camp Kitchen,Accessories", 1),
                param("date_from", "From", ParameterType.DATE, DATE, false, OneYearAgoValueGenerator.KEY, null, 2),
                param("date_to", "To", ParameterType.DATE, DATE, false, "currentDate", null, 3)));
        q.setResultColumns(List.of(
                column("product", "Product", ColumnType.STRING, null, 1),
                column("category", "Category", ColumnType.STRING, null, 2),
                column("units", "Units", ColumnType.LONG, "#,##0", 3),
                column("revenue", "Revenue", ColumnType.DOUBLE, MONEY, 4)));
        q.setVisualization(chart(VisualizationType.HORIZONTAL_BAR_CHART, BLUE, false,
                axis(AxisRole.CATEGORY, "product", "Product"),
                axis(AxisRole.VALUE, "revenue", "Revenue")));
        return q;
    }

    private QueryDefinitionDto revenueByCountry(Integer categoryId) {
        QueryDefinitionDto q = query(Q_REVENUE_BY_COUNTRY, "Revenue by country",
                "Orders and revenue per customer country.", categoryId, """
                SELECT cu.country AS country,
                       COUNT(*) AS orders,
                       SUM(o.total) AS revenue
                FROM orders o
                JOIN customer cu ON cu.id = o.customer_id
                WHERE o.status IN ('PAID', 'SHIPPED')
                """ + DATE_RANGE + """
                GROUP BY cu.country
                ORDER BY revenue DESC
                """);
        q.setParameters(List.of(
                param("date_from", "From", ParameterType.DATE, DATE, false, OneYearAgoValueGenerator.KEY, null, 1),
                param("date_to", "To", ParameterType.DATE, DATE, false, "currentDate", null, 2)));
        q.setResultColumns(List.of(
                column("country", "Country", ColumnType.STRING, null, 1),
                column("orders", "Orders", ColumnType.LONG, "#,##0", 2),
                column("revenue", "Revenue", ColumnType.DOUBLE, MONEY, 3)));
        q.setVisualization(chart(VisualizationType.DONUT_CHART, PALETTE, true,
                axis(AxisRole.CATEGORY, "country", "Country"),
                axis(AxisRole.VALUE, "revenue", "Revenue")));
        return q;
    }

    private QueryDefinitionDto recentOrders(Integer categoryId) {
        QueryDefinitionDto q = query(Q_RECENT_ORDERS, "Recent orders",
                "Every order, newest first, optionally filtered by status.", categoryId, """
                SELECT o.id AS order_id,
                       o.order_date AS order_date,
                       cu.name AS customer,
                       cu.country AS country,
                       o.status AS status,
                       o.total AS total
                FROM orders o
                JOIN customer cu ON cu.id = o.customer_id
                WHERE CAST(:status AS VARCHAR) IS NULL OR CAST(:status AS VARCHAR) = ''
                      OR o.status = CAST(:status AS VARCHAR)
                ORDER BY o.order_date DESC, o.id DESC
                """);
        q.setParameters(List.of(
                param("status", "Status", ParameterType.ENUM, null, false, null, "PAID,SHIPPED,REFUNDED", 1)));
        q.setResultColumns(List.of(
                column("order_id", "Order", ColumnType.INTEGER, null, 1),
                column("order_date", "Date", ColumnType.DATE, DATE, 2),
                column("customer", "Customer", ColumnType.STRING, null, 3),
                column("country", "Country", ColumnType.STRING, null, 4),
                column("status", "Status", ColumnType.STRING, null, 5),
                column("total", "Total", ColumnType.DOUBLE, MONEY, 6)));
        return q;
    }

    // --- Dashboard ----------------------------------------------------------------------------

    private DashboardDto dashboard(Integer revenueByMonth, Integer topProducts, Integer revenueByCountry,
            Integer recentOrders) {
        DashboardDto d = new DashboardDto();
        d.setKey(DASHBOARD_KEY);
        d.setSlug(DASHBOARD_SLUG);
        d.setTitle(DASHBOARD_TITLE);
        d.setDescription("Trailhead Supply at a glance: the last twelve months of sales.");
        d.setEnabled(true);
        d.setInternationalized(false);
        d.setGridColumns(12);
        d.setWidgets(List.of(
                widget(revenueByMonth, "Revenue by month", 0, 0, 12, 4, 1,
                        widgetParam("date_from", OneYearAgoValueGenerator.KEY),
                        widgetParam("date_to", "currentDate")),
                widget(topProducts, "Top products", 0, 4, 6, 5, 2,
                        widgetParam("date_from", OneYearAgoValueGenerator.KEY),
                        widgetParam("date_to", "currentDate")),
                widget(revenueByCountry, "Revenue by country", 6, 4, 6, 5, 3,
                        widgetParam("date_from", OneYearAgoValueGenerator.KEY),
                        widgetParam("date_to", "currentDate")),
                widget(recentOrders, "Recent orders", 0, 9, 12, 5, 4)));
        return d;
    }

    private static DashboardWidgetDto widget(Integer queryId, String title, int x, int y, int width, int height,
            int order, DashboardWidgetParameterDto... params) {
        DashboardWidgetDto w = new DashboardWidgetDto();
        w.setQueryDefinitionId(queryId);
        w.setTitle(title);
        w.setDisplayMode(WidgetDisplayMode.AUTO);
        w.setPosX(x);
        w.setPosY(y);
        w.setWidth(width);
        w.setHeight(height);
        w.setDisplayOrder(order);
        w.setParameters(new ArrayList<>(List.of(params)));
        return w;
    }

    private static DashboardWidgetParameterDto widgetParam(String key, String generator) {
        DashboardWidgetParameterDto p = new DashboardWidgetParameterDto();
        p.setParameterKey(key);
        p.setValueGeneratorKey(generator);
        return p;
    }

    // --- Builders -----------------------------------------------------------------------------

    private static QueryDefinitionDto query(String key, String name, String description, Integer categoryId,
            String sql) {
        QueryDefinitionDto q = new QueryDefinitionDto();
        q.setKey(key);
        q.setDisplayName(name);
        q.setDescription(description);
        q.setCategoryId(categoryId);
        q.setConnectorType(ConnectorType.SQL);
        q.setQueryBody(sql.strip());
        q.setStoresInTemporaryTable(false);
        q.setEnabled(true);
        q.setInternationalized(false);
        q.setDependencies(new ArrayList<>());
        return q;
    }

    private static QueryParameterDefinitionDto param(String key, String label, ParameterType type, String format,
            boolean required, String generator, String enumValues, int order) {
        QueryParameterDefinitionDto p = new QueryParameterDefinitionDto();
        p.setKey(key);
        p.setLabel(label);
        p.setDataType(type);
        p.setFormat(format);
        p.setRequired(required);
        p.setValueGeneratorKey(generator);
        p.setMultiselect(false);
        p.setEnumValues(enumValues);
        p.setDisplayOrder(order);
        return p;
    }

    private static QueryResultColumnDefinitionDto column(String key, String label, ColumnType type, String format,
            int order) {
        QueryResultColumnDefinitionDto c = new QueryResultColumnDefinitionDto();
        c.setKey(key);
        c.setLabel(label);
        c.setDataType(type);
        c.setFormat(format);
        c.setSortable(true);
        c.setFilterable(type == ColumnType.STRING);
        c.setVisible(true);
        c.setDisplayOrder(order);
        return c;
    }

    /**
     * No chart title on purpose: the dashboard widget and the report view already show the query's
     * name as their heading, so a chart title would repeat it.
     */
    private static QueryVisualizationDefinitionDto chart(VisualizationType type, String colors,
            boolean legend, ChartAxisMappingDto... axes) {
        QueryVisualizationDefinitionDto v = new QueryVisualizationDefinitionDto();
        v.setVisualizationType(type);
        v.setColorScheme(colors);
        v.setShowLegend(legend);
        v.setStacked(false);
        v.setAxisMappings(new ArrayList<>(List.of(axes)));
        return v;
    }

    private static ChartAxisMappingDto axis(AxisRole role, String column, String label) {
        ChartAxisMappingDto a = new ChartAxisMappingDto();
        a.setAxisRole(role);
        a.setColumnKey(column);
        a.setLabel(label);
        return a;
    }
}
