# 06 — Findings from the first manual test

Found by logging in as `admin` and `ana`, clicking through every page, opening each question,
and running "Weekly sales report" by hand with Mailpit running.

## What works
- Sidebar, top bar, colours, home page, number cards and the credentials box.
- The `Sales overview` dashboard shows its four widgets with data, also for `ana`.
- Every question opens and runs; `ana` cannot open the Admin pages.
- "Execute now" on the process delivers the email to Mailpit with the summary, both tables and the
  CSV attachment.

## To fix
1. **The weekly email shows all-time tables.** "Top products (all time)" and "Revenue by country
   (all time)" in a *weekly* email are confusing. Give the `Top products` and `Revenue by country`
   questions optional `From` and `To` date parameters with the same defaults as `Revenue by month`,
   and make the email pass the week being reported. Then drop "(all time)" from the email headings.
   The dashboard and the report views keep working with the defaults.
2. **The revenue line starts with a dip.** The first point of `Revenue by month` is a partial month
   (it starts on today's day, a year ago), so the line opens at a quarter of the usual value. Make
   the default `From` the **first day of the month, eleven months ago**, so every point except the
   current month is a full month.
3. **Dashboard widgets show their title twice**: once as the widget title and again as the chart
   title inside it. Keep only one.
4. **Questions are listed alphabetically** on `/questions`. Use the same order as the home page:
   Revenue by month, Top products, Revenue by country, Recent orders.

## Acceptance criteria
- Running the process sends an email whose top products and country tables cover only the reported
  week, without "(all time)".
- The dashboard's revenue line has no dip at the start, and each widget title appears once.
- `/questions` lists the questions in the home page order.
- The seeders still create everything on a fresh database (in-memory H2, so a restart is enough).
