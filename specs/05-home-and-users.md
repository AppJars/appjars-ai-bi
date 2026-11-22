# 05 — Home page and demo users

## Goal
Replace the placeholder `HomeView` with a Metabase-like home, and add a couple of demo users so the
app can be tried as someone who is not an admin.

## Requirements
1. **Home** (`/`):
   - A greeting with the user's first name, for example "Good morning, Ana" (morning / afternoon /
     evening by server time).
   - Three small number cards for the last 30 days: revenue, orders, average order value, each with
     the change against the previous 30 days. Read them with plain SQL from the sample tables.
   - A "Start here" row of cards: the `Sales overview` dashboard and each of the four questions,
     opening them.
   - A "Scheduled reports" card: the `Weekly sales report` process, its schedule in words ("Every
     Monday at 08:00") and its next run, read from Process Manager's services, with a link to the
     Processes view for admins.
   - A box with the demo credentials (see 2) and a one-line note that the app was built with
     AppJars and an AI coding agent, as a starting point to experiment with.
2. **Users**, created through User Manager's services at startup, only if they do not exist,
   password equal to the username: `admin` (exists already), `ana` (Ana Torres, analyst), `leo` (Leo
   Fischer, viewer). `ana` and `leo` can log in, see the home, the dashboard and the questions, but not
   the Admin section. If giving them access to the Data Query report and dashboard views through User
   Manager's roles and access rules gets complicated, keep them as plain logged-in users and write
   down what you found.

## Acceptance criteria
- `/` shows the greeting, the three number cards with values, the "Start here" cards, the scheduled
  report card and the credentials box.
- `ana` / `ana` logs in, sees no Admin section and can open the dashboard and a question.
