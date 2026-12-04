# CLAUDE.md

ShipItCon HQ is the event-management app for ShipItCon, Phorest's engineering conference. It covers the run-up plan, venue and suppliers, speakers, schedule, budget, sponsors, registration, swag and lessons learned. Its users are John, his EA and Tom, behind a Google allow-list. `README.md` covers running it and its configuration.

## Stack

The stack is copied from `phorest/xmas-moist-maker-index`:

- Java 21, Spring Boot 3.5, Gradle.
- Thymeleaf with the layout dialect, server-rendered. Scripts only add to the page; every form works without JavaScript.
- Spring Security: Google OIDC (`GoogleSignInConfig`, on only when both keys are set) behind `PeopleAllowList`, plus form login for local dev (`LOCAL_USERS`).
- JPA with `ddl-auto: validate`. Liquibase SQL changesets own the schema.
- H2 in MySQL mode by default. MySQL when `DB_URL` is set or a Heroku add-on URL is present (`HerokuDatabaseUrl`).
- Nothing is loaded from another host. The CSP is `'self'`, and the only addition is that forms may post to `accounts.google.com`.

## Shape of the code

- `domain/`: the enums for statuses, categories, tiers and areas. Each implements `Labelled`, and templates call `.label()`.
- `entity/`: one per table. Rows that belong to one edition implement `EventScoped`. `SwagItem` and `Lesson` are global, because stock and lessons carry over between editions.
- `service/`: the pure rules, each with a parameterised test. Keep logic here, not in controllers or templates.
  - `RunUp`: the milestone plan, in days before the event. Adding it to an edition is idempotent, matched by title.
  - `BudgetSummary`: expected cost per line is committed, else quoted, never below paid. Sponsor income counts only agreed, invoiced and paid sponsors; prospects and contacted ones are pipeline. Ticket income is paid tickets × ticket price.
  - `ScheduleCheck`: flags a slot that ends before it starts, two slots overlapping in a room (a blank room is "Main stage"), the same speaker double-booked, and an unconfirmed speaker on a talk, keynote or panel. Slots that only touch are fine.
  - `EventStatus`: everything the dashboard shows.
- `controller/`:
  - `CrudController` / `ScopedCrudController` give each module list, new, edit and delete under `/events/{eventId}/<module>`.
  - **Every `event` and `item` handler parameter is `@ModelAttribute(binding = false)`.** Without that, request parameters and the `{id}` path variable bind onto the edition, and a POSTed `id=` could move a row to another edition. `AppTest` pins this; keep it when adding a module.
  - The InitBinder also disallows `id` and `event`.
- `templates/fragments.html`: the form-field fragments. Don't name a fragment after an HTML tag (`input`, `select`); Thymeleaf reads that as a markup selector.

## Rules

- A rule change ships with its test change. Unit tests sit beside the rule; `AppTest` is the integration suite (MockMvc, whole app, H2).
- Colours are `:root` tokens in `static/css/style.css`, redefined for dark mode. Never hardcode a hex.
- No inline `<script>` and no `on*=` attributes (CSP). Put script in `static/js/app.js`.
- New schema goes in a new changeset. Never edit an applied one. SQL must run on both H2 (MySQL mode) and MySQL.
- `DataSeeder` (local profile) seeds every module, so new UI should get seed data too.
- Data from Notion pages about people stays out of this repo. The lessons in changeset 002 are from the ShipItCon 2022 retro notes.
