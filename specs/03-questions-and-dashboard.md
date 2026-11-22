# 03 — Saved questions and a dashboard

## Goal
On first start the app already has a few useful "questions" (Data Query query definitions) about
Trailhead Supply and one dashboard that puts them together, like a Metabase home after the setup.

## Requirements
1. Create everything **through the Data Query services** at startup, only when no query definition
   exists yet. Never insert into Data Query's tables directly. Find the services, the data model
   (query definitions, parameters, result columns, charts, categories, dashboards, widgets) and the
   connectors in the documentation.
2. One category: **Sales**.
3. Four questions, all with the **SQL** connector against the application's data source, each with
   declared result columns (types and formats: money as `#,##0.00`, dates as `yyyy-MM-dd`):
   1. **Revenue by month** — month and revenue of `PAID` + `SHIPPED` orders. Parameters: `From` and
      `To` dates, defaulting to the last 12 months (use value generators for "today" if the
      documentation offers one, fixed defaults otherwise). Chart: **line**.
   2. **Top products** — product, category, units, revenue; top 10 by revenue. Parameter:
      `Category` (optional, a combo box with the categories). Chart: **horizontal bar**.
   3. **Revenue by country** — country, orders, revenue. Chart: **donut**.
   4. **Recent orders** — order id, date, customer, country, status, total; newest first. Parameter:
      `Status` (optional). No chart, just the grid.
4. One dashboard, **Sales overview**, with four widgets: revenue by month (line, full width on
   top), top products and revenue by country side by side, recent orders at the bottom. Widgets
   must show data immediately, with no form to fill in.
5. The `Sales overview` sidebar entry (spec 01) opens this dashboard at its published address.
6. Everything is visible to every logged-in user; editing query definitions stays admin-only.
7. Free mode: four questions and one dashboard. Do not create more.

## Out of scope
HQL and REST connectors, chained queries, drill-down links, a printed report template.

## Acceptance criteria
- `/questions` shows the four questions; each opens a report with a grid (and its chart).
- The `Sales overview` dashboard shows the four widgets with data and no errors.
- A restart against the same database does not duplicate questions or the dashboard.
