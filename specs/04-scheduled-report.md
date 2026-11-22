# 04 — A weekly report by email

## Goal
The thing people love in Metabase: "send me this every Monday". A scheduled process builds a short
sales summary from the saved questions and emails it, and an admin can see it, pause it, change its
schedule or run it now from Process Manager's view.

## Requirements
1. A Spring bean `WeeklySalesReportTask implements Runnable` (replace `SampleProcessTask`, delete it).
   When it runs it:
   - Gets the data **by executing the Data Query questions from spec 03 through the Data Query
     services** (Revenue by month for the last full week and the previous one, Top products, Revenue
     by country). Look up in the documentation how to execute a query definition from code. If that
     turns out to be complicated, fall back to running the same SQL with `JdbcTemplate` and note it in
     `STATUS.md`.
   - Builds an HTML email: title "Trailhead Supply — weekly sales", the week's revenue and orders with
     the change against the previous week (▲/▼ and %), a small table of the top 5 products and one of
     revenue by country, styled inline with the same blue and greys as the app, and a link to the
     `Sales overview` dashboard.
   - Attaches the top products as a CSV file.
   - Sends it with Spring's `JavaMailSender` (add `spring-boot-starter-mail`) to the addresses in the
     property `insights.report.recipients` (comma-separated, default `team@example.com`), from
     `insights.report.from` (default `insights@example.com`).
   - Logs one line with the recipients and the result. A failure is logged, never thrown past the task.
2. Register it as a **process** in Process Manager at startup (through its services, only if no
   process exists yet): name **Weekly sales report**, schedule every Monday at 08:00
   (`0 0 8 * * MON`), status **enabled**. Free mode allows one process, so this is the only one.
3. **Mail goes to Mailpit**, a local SMTP catcher with a web inbox:
   - `application.properties`: `spring.mail.host=localhost`, `spring.mail.port=1025`, no auth, no TLS.
   - `compose.yaml`: add a `mailpit` service (`axllent/mailpit`, ports `8025` for the inbox and `1025`
     for SMTP) and point the app at it with `SPRING_MAIL_HOST=mailpit` / `SPRING_MAIL_PORT=1025`.
   - `.env.example`: document the `SPRING_MAIL_*` variables and `INSIGHTS_REPORT_RECIPIENTS`.
4. Running the process by hand from the Processes view ("Run now" or equivalent) sends the email
   right away.

## Out of scope
Per-user subscriptions, choosing the questions from the UI, PDF attachments, Email Manager.

## Acceptance criteria
- With Mailpit running (`docker compose up -d mailpit`), running the process from the Processes view
  delivers one email to `team@example.com`, visible at <http://localhost:8025>, with the summary,
  both tables and the CSV attachment.
- The Processes view lists "Weekly sales report" as enabled with the Monday 08:00 schedule.
- Without Mailpit the task logs the failure and the application keeps running.
