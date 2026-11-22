# Build your own Metabase-style BI tool with AI + AppJars

A working, Metabase-flavoured business intelligence app built by an AI coding agent from a handful
of specs, on top of [AppJars](https://www.appjars.com) (Spring Boot + Vaadin). It is a **starting
point to play with**, not a production-ready product.

![Sales overview dashboard](docs/screenshots/dashboard.png)

What you get: saved questions with parameter forms, grids and charts, a dashboard, a **weekly sales
report that is emailed on a schedule**, users with login and access rules, a clean white-and-blue
look, and a small sample business (Trailhead Supply, a fictional outdoor-gear shop with about 2,500
orders) so nothing is empty on first start.

The whole thing is done in a few simple steps. The Git history of this repository follows them,
one commit per step, so you can see exactly what each step changed.

---

## Step 1 — Generate the project with Craft

Open [craft.appjars.com](https://craft.appjars.com) and pick:

| Setting | Value |
|---|---|
| Modules | **Data Query**, **User Manager**, **Process Manager** |
| Application name / artifact | `Insights` / `bi` |
| Java / database | 21 / H2 (in memory) |
| Theme | Lumo, primary `#509EE3`, secondary `#4C5773`, radius `6` |
| Docker | on |

Download the zip, unpack it and `git init`. You now have a Spring Boot 4 + Vaadin 25 app with the
three AppJars already wired in: security, navigation, properties and theme. It also comes with an
`AGENTS.md` that explains the project to coding agents.

Why these three: **Data Query** turns stored SQL into reports, charts and dashboards; **Process
Manager** runs scheduled tasks with a cron expression and keeps their history; **User Manager**
does sign-in, users, roles and access rules.

## Step 2 — Connect your AI to the AppJars documentation (MCP)

The agent writes much better code when it can read the AppJars documentation instead of guessing.
Add the AppJars docs MCP server. With Claude Code:

```bash
claude mcp add appjars-docs -- npx -y @serverless-dna/mkdocs-mcp https://docs.appjars.com/ "Official AppJars documentation"
```

Or commit a project-level [`.mcp.json`](.mcp.json) like the one in this repo, so everybody who
clones it gets the same setup. Configurations for Cursor, VS Code, Windsurf, Codex, Gemini CLI,
JetBrains and others are on [mcp.appjars.com](https://mcp.appjars.com). This repo also has a
one-line [`CLAUDE.md`](CLAUDE.md) that points Claude Code at `AGENTS.md`.

## Step 3 — Write the specs (spec-driven development)

Instead of one giant prompt, describe *what* you want in small Markdown files under
[`specs/`](specs/):

| Spec | What it asks for |
|---|---|
| [`00-principles.md`](specs/00-principles.md) | Rules for every spec: reuse the AppJars, keep it small, follow `AGENTS.md`, respect free-mode limits, no secrets, "done" means it builds and boots |
| [`01-metabase-look.md`](specs/01-metabase-look.md) | A light sidebar, one friendly blue, soft borders, airy grids, cards and a Questions page |
| [`02-sample-data.md`](specs/02-sample-data.md) | A fictional online shop: products, customers and a year of orders, generated with a fixed seed |
| [`03-questions-and-dashboard.md`](specs/03-questions-and-dashboard.md) | Four saved questions (line, bar and donut charts) and a "Sales overview" dashboard, created through the Data Query services |
| [`04-scheduled-report.md`](specs/04-scheduled-report.md) | A weekly sales email, scheduled with Process Manager, sent to a local Mailpit inbox |
| [`05-home-and-users.md`](specs/05-home-and-users.md) | A home page with numbers for the last 30 days, and two demo users who are not admins |
| [`STATUS.md`](specs/STATUS.md) | Where the agent reports what it did and what it dropped |

Each spec has a goal, numbered requirements, what is out of scope, and acceptance criteria you
can check by hand. The principles file matters most: it tells the agent to prefer existing AppJars
features over writing new code, and to drop anything that gets complicated instead of fighting it.

## Step 4 — Run the prompt

The prompt itself is short, because the specs carry the detail: [`PROMPT.md`](PROMPT.md).

```bash
claude "$(cat PROMPT.md)"
```

Any agent that supports MCP works (Cursor, Copilot, Codex…). Paste the contents of `PROMPT.md`.

For this repository the prompt ran in a fresh, non-interactive Claude Code session, with only the
AppJars MCP server and no human input. It took about 12 minutes. Along the way the agent looked up
the Data Query and Process Manager services in the documentation, implemented the five specs,
compiled after each one, booted the app, executed the four questions through the Data Query
services to check them, and wrote [`specs/STATUS.md`](specs/STATUS.md), including what it had not
verified: the email delivery and anything in a browser.

## Step 5 — Test it, then iterate

```bash
docker compose up -d mailpit   # the local inbox for the weekly report
mvn spring-boot:run
```

Open <http://localhost:8080> and log in. Click through every page, as `admin` and as a regular
user. Then go to **Admin › Scheduled reports**, open the ⋮ menu of *Weekly sales report*, choose
**Execute now**, and look at the email in Mailpit at <http://localhost:8025>.

| User | Password | Role |
|---|---|---|
| `admin` | `admin` | administrator |
| `ana` | `ana` | analyst |
| `leo` | `leo` | viewer |

The first pass worked, including the email, but a few things were off: the weekly email showed
all-time tables instead of the week's, the revenue line opened with a dip because its first month
was only partly covered, and the dashboard widgets showed their titles twice:

![Dashboard before the fix](docs/screenshots/dashboard-before-fix.png)

Instead of fixing it by hand, write down what you saw as a new spec:
[`specs/06-test-findings.md`](specs/06-test-findings.md). Then run a short follow-up prompt,
[`PROMPT-2.md`](PROMPT-2.md). It took the agent under three minutes.

That loop is the whole method: **test → write the finding as a spec → prompt → test again.**

| Home | Weekly email | Scheduled reports |
|---|---|---|
| ![Home](docs/screenshots/home.png) | ![Weekly email](docs/screenshots/email.png) | ![Processes](docs/screenshots/processes.png) |

## Step 6 — Deploy

The project ships with a multi-stage `Dockerfile` and a `compose.yaml` that also starts Mailpit.
No Java or Maven is needed on the host:

```bash
docker compose up -d
```

This builds the production bundle and starts the app on port 8080 and Mailpit on port 8025. It
runs anywhere that runs a Docker image or a Dockerfile: a VPS, Railway, Render, Fly.io, Google
Cloud Run, Azure Container Apps…

Before you put it on the internet:

- The database is **in-memory H2**: data is lost on restart. Point `spring.datasource.*` at
  PostgreSQL to keep it (see `application.properties`), and point the questions at your own data.
- Change `com.appjars.usermanager.encoding.secret.key` and the demo passwords, and remove the demo
  credentials box from the home page.
- Replace Mailpit with your SMTP server (`SPRING_MAIL_*` in `.env.example`) and set real
  recipients in `INSIGHTS_REPORT_RECIPIENTS`.
- Set the public URL in `COM_APPJARS_USERMANAGER_EXTERNAL_URL` and `INSIGHTS_BASE_URL`.

---

## Free mode

No license key is needed. In free mode Data Query allows five questions a user can open and one
dashboard, User Manager five users, and Process Manager a small number of processes (its
"Free version" bar shows how many are in use). The demo leaves room for one more question and two
more users. A license key lifts the limits. See
[appjars.com](https://www.appjars.com/).

## Make it yours

Some ideas for your next spec: point the questions at your own database, add a printed PDF report
with Data Query's report designer, drill down from a chart to the orders behind it, per-user
subscriptions, PostgreSQL, single sign-on. Write a spec, run the prompt, test.

## Project notes

- Spring Boot 4.1 + Vaadin 25.2, Java 21, Maven. `mvn clean package -Pproduction` for a
  production jar.
- Logging uses Log4j2 instead of Logback, because Data Query needs it.
- [`AGENTS.md`](AGENTS.md) has the project layout and the rules that are easy to break.
- AppJars documentation: [Data Query](https://docs.appjars.com/data-query/overview/) ·
  [Process Manager](https://docs.appjars.com/process-manager/overview/) ·
  [User Manager](https://docs.appjars.com/user-manager/overview/)

## License

The code in this repository is released under the [Apache License 2.0](LICENSE). The AppJars
modules it depends on are commercial software with a free mode. See
[appjars.com](https://www.appjars.com/).

---

*Metabase is a trademark of its respective owner. This project and AppJars are not affiliated with or endorsed by Metabase.*
