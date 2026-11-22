# 01 — A Metabase-style shell and theme

## Goal
Anyone who has used Metabase should recognise the feel at a glance: a clean white app, a light
left sidebar, one friendly blue for everything clickable, lots of white space and soft borders. It
only has to *evoke* Metabase; it does not have to copy it.

## Requirements
1. Keep `MainLayout` with a drawer, but restyle it:
   - **Sidebar** background `#F9FBFC`, right border `1px solid #EEECEC`, width ~260px.
   - The application name "Insights" at the top, with a small blue (`#509EE3`) rounded square as
     the brand mark.
   - Navigation sections, in this order:
     - *(no heading)*: `Home`, `Sales overview` (the dashboard from spec 03), `Questions`
       (the list of saved questions, see 4).
     - *Admin* (only for users who can access the views): `Query definitions`, `Categories`,
       `Dashboards`, `Scheduled reports` (Process Manager's Processes view), `Users`, `Roles`,
       `Groups`, `Access rules`.
   - Selected item: light blue background (`#509EE3` at ~10%) and blue text. Rounded (6px).
   - Remove the other User Manager entries from the menu (the routes stay registered).
2. **Top bar**: white, bottom border `#EEECEC`, current view title on the left; on the right the
   user's avatar with a menu (`Account settings`, `Sign out`).
3. **Colours and type**: primary `#509EE3`, text `#4C5773`, secondary text `#949AAB`, borders
   `#EEECEC`, page background white. Base font size 14px, system sans-serif stack. Headings bold,
   dark (`#2E353B`).
4. **Buttons**: primary buttons filled blue with white text, radius 6px; secondary buttons white
   with a `#EEECEC` border.
5. **Grids**: no vertical lines, row borders `#F0F0F0`, header text small, uppercase, `#949AAB`,
   bold; comfortable row height. Apply it globally through Lumo custom properties and
   `vaadin-grid::part(...)` selectors in `styles.css`.
6. **Cards** (used by the home page): white, 1px `#EEECEC` border, radius 8px, subtle shadow on
   hover. Add a reusable `.card` class.
7. **Questions page** at `/questions`: a list of the saved questions (Data Query query definitions
   a user can open), grouped by category, each one a card with the question's name and
   description that opens the Data Query report view for it. Read them through the Data Query
   services.

## Out of scope
A search box, collections, bookmarks, the "+ New" menu, dark mode, mobile layout.

## Acceptance criteria
- After login the sidebar, top bar and colours look as described; there is no orange or default
  Lumo blue left.
- Every sidebar entry navigates to a working view as `admin`.
- `/questions` lists the questions from spec 03 and each one opens its report.
