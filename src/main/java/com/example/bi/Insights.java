package com.example.bi;

/**
 * Names shared by the seeders and the views: query keys, the dashboard slug and the Data Query
 * routes built from them. The routes are the Data Query defaults
 * ({@code com.appjars.dataquery.url.report} and {@code com.appjars.dataquery.url.dashboard});
 * change both places if you override those properties.
 */
public final class Insights {

    public static final String CATEGORY_SALES = "sales";

    public static final String Q_REVENUE_BY_MONTH = "revenue-by-month";
    public static final String Q_TOP_PRODUCTS = "top-products";
    public static final String Q_REVENUE_BY_COUNTRY = "revenue-by-country";
    public static final String Q_RECENT_ORDERS = "recent-orders";

    public static final String DASHBOARD_KEY = "sales-overview";
    public static final String DASHBOARD_SLUG = "sales-overview";
    public static final String DASHBOARD_TITLE = "Sales overview";

    public static final String PROCESS_NAME = "Weekly sales report";
    public static final String PROCESS_SCHEDULE = "0 0 8 * * MON";

    /** Base route of Data Query's report view; the query key is appended. */
    public static final String REPORT_ROUTE = "data-query/report/";
    /** Route of the Sales overview dashboard. */
    public static final String DASHBOARD_ROUTE = "data-query/dashboards/" + DASHBOARD_SLUG;
    /** Route of Process Manager's Processes view. */
    public static final String PROCESSES_ROUTE = "pm/process";

    public static String reportRoute(String queryKey) {
        return REPORT_ROUTE + queryKey;
    }

    private Insights() {
    }
}
