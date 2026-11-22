# 00 — Principles

These rules apply to every spec in this folder. When a spec and a principle disagree, the principle wins.

1. **Reuse before you write.** Data Query already turns stored queries into parameter forms, grids,
   charts, dashboards and PDF reports. Process Manager already schedules `Runnable` beans with cron
   expressions and keeps an execution history. User Manager already does users, roles and login.
   Use their views and services. Never re-implement something an AppJar already does. Look it up in
   the AppJars documentation (the `appjars-docs` MCP server) before writing code.
2. **Small and running beats complete.** This is a starter to play with, not a product. If a feature
   gets complicated, drop it and note it under "Not done" in `specs/STATUS.md`.
3. **Follow `AGENTS.md`.** Its "Rules that are easy to break" are hard constraints (Vaadin 25: plain
   CSS, no `@Theme`; keep `@PermitAll` on the layout; keep `vaadin.allowed-packages`; Maven only).
4. **Plain CSS for the look.** Styling goes in `src/main/resources/META-INF/resources/styles.css`.
   No new frontend dependencies, no npm packages, no web fonts.
5. **Respect free mode.** No license key is configured. Free mode allows **five queries a user can
   open and one dashboard** (Data Query), **one process** (Process Manager) and **five users**
   (User Manager). Demo data must stay inside those limits and leave room to play: at most four
   queries, one dashboard, one process, three users.
6. **No secrets, nothing external.** Email goes to a local SMTP catcher (Mailpit). No API keys, no
   cloud services, no real addresses (use `@example.com`).
7. **Done means verified.** `mvn -q -DskipTests package` passes and the application boots with
   `mvn spring-boot:run` without errors in the log.
