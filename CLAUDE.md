# CLAUDE.md

ShipItCon HQ is the event-management app for ShipItCon, Phorest's engineering conference. It covers the run-up plan, venue and suppliers, speakers, schedule, budget, sponsors, charity and community partners, the raffle, registration, swag and lessons learned, plus a timeline of everything dated. Its users are John, his EA and Tom, signing in with a username and password. `README.md` covers running it and its configuration.

## Data model

- **`event` is one ShipItCon in one city on one date** ("ShipItCon Belfast 2027"). A year can have several. `city` is required; a blank name becomes `Event.suggestedName` ("ShipItCon <city> <year>").
- **There is no year table.** The year is `startsOn`'s year (`Event.getYear()`); `Events.byYear` groups by it and `/years/{year}` (`YearController`) shows a year's events side by side, budget summed. Add a year table only when something has to be *stored* per year (a year-wide sponsor deal, say). Until then a sponsor or speaker at two events is a row on each.
- Several venues per event are `supplier` rows with category `VENUE` (and dinner/after-party categories).
- Rows that belong to an event implement `EventScoped` and cascade-delete with it. `swag_item`, `lesson`, `package_benefit` and `run_up_step` belong to no event.

## Stack

The stack is copied from `phorest/xmas-moist-maker-index`:

- Java 21, Spring Boot 3.5, Gradle.
- Thymeleaf with the layout dialect, server-rendered. Scripts only add to the page; every form works without JavaScript.
- Spring Security form login against the `organiser` table (`team/`: `OrganiserUserDetailsService`, bcrypt hashes). `FirstOrganiser` creates the first one from `ADMIN_USERNAME`/`ADMIN_PASSWORD` only while there are none. Any organiser can add people, set anyone's password and remove anyone but themselves (`Team`, rules in `TeamRules`); there are no roles, on purpose. Google sign-in was removed: it's three people, and the setup wasn't worth it.
- JPA with `ddl-auto: validate`. Liquibase SQL changesets own the schema.
- H2 in MySQL mode by default. MySQL when `DB_URL` is set or a Heroku add-on URL is present (`HerokuDatabaseUrl`).
- Nothing is loaded from another host. The CSP is `'self'`.

## Shape of the code

- `domain/`: the enums for statuses, categories, tiers and areas. Each implements `Labelled`, and templates call `.label()`.
- `entity/`: one per table. Rows that belong to one event implement `EventScoped`. `SwagItem` and `Lesson` are global, because stock and lessons carry over between events.
- `service/`: the pure rules, each with a parameterised test. Keep logic here, not in controllers or templates.
  - `RunUp`: a run-up plan, built from the `run_up_step` rows (`RunUpPlan.current()`): each step's title, area, days before the event and who usually does it. Edited on **Standard run-up plan** (`RunUpPlanController`, `/events/{id}/plan`, shared by every event, linked from Run-up). A new event gets it as tasks straight away (`EventController.create`), starting with setting the date and booking the venue; "Add the standard run-up" copies in any steps added since, given to the step's person, idempotent by title. Tasks already added don't change when the plan does. Each step has a Remove button on that page; removing one leaves events that already have its task alone. `RunUp.STARTING` is what changesets 008, 010 and 011 seeded (pinned equal by `RunUpPlanAndRaffleTest`).
  - `Who`: `?who=<username>` on Run-up and Timeline keeps one person's things (any case; blank keeps all). `fragments :: whoFilter` draws the Everyone / per-person buttons.
  - `RafflePrices`: the cheapest mix of an event's `raffle_price` rows for exactly n lines ("5 lines: 3 for €20 + 2 × €10 = €40"), for the desk table on Raffle. Prices are per event (`RafflePriceController`, `/events/{id}/raffle/prices`); "Use the 2026 prices" adds €10 a line and 3 for €20. The raffle's causes are the event's charity partners not declined.
  - `BudgetSummary`: expected cost per line is committed, else quoted, never below paid. Sponsor income counts only agreed, invoiced and paid sponsors; prospects and contacted ones are pipeline. Ticket income is paid tickets × ticket price.
  - `ScheduleCheck`: flags a slot that ends before it starts, two slots overlapping in a room (a blank room is "Main stage"), the same speaker double-booked, and an unconfirmed speaker on a talk, keynote or panel. Slots that only touch are fine.
  - `Outreach`: partners and raffle prizes. Charities agreed, prize value (promised and in hand only), and **to chase**: not settled, with a follow-up date of today or earlier. "Settled" is `OutreachStatus.settled()` (agreed, declined) and `PrizeStatus.settled()` (in hand, declined).
  - `Timeline`: every dated thing on an event (tasks by due date, partners and prizes by follow-up date, the speaker dinner, committed sponsors' benefits by due date, the event's own first and last day), sorted by date. **Late** means not done and before today; the event and the dinner are fixed dates (`Kind.isFixed`), never late or open. Undated things are counted, not shown. `months()` groups the entries and places the today line.
  - `DinnerSummary`: the speaker dinner's guests by answer; dietary needs of those coming or still to answer; **over the booking** when more are coming than `tableFor`; confirmed speakers not on the list, matched by the speaker link, else by name (any case).
  - `SponsorPackages`: the packages, as a value built from the `package_benefit` rows (`PackageCatalogue.current()`): what each level gets and what a named sponsorship adds on top, each with days before the event. Edited on **Sponsor packages** (`PackageController`, `/events/{id}/packages`, shared by every event); a line belongs to exactly one level or one named sponsorship. Added to a sponsor, each benefit becomes its own editable `sponsor_benefit` row, so editing a package never changes what a sponsor was already given. Adding is idempotent, matched by what (any case), and a benefit in both the level and the named sponsorship is added once. Levels and named sponsorships themselves (`SponsorTier`, `NamedSponsorship`, at most one per sponsor, null for none) are enums, from the ShipItCon 2026 rolling slides; the slides don't say what each gets, so changeset 007's lines (`SponsorPackages.STARTING`, pinned equal by `SponsorPackagesPageTest`) are a guess to correct in the app. Changeset 006 moved the old Headline/Silver/Bronze rows to Platinum/Gold.
  - `BenefitSummary`: a benefit is **owed** when its sponsor is committed (`SponsorStatus.committed()`) and it isn't delivered or not needed; **late** is owed and due before today. A prospect's package is never owed. Per sponsor: delivered of everything but not needed.
  - `EventStatus`: everything else the dashboard shows.
- `controller/`:
  - `CrudController` / `ScopedCrudController` give each module list, new, edit and delete under `/events/{eventId}/<module>`.
  - **Every `event` and `item` handler parameter is `@ModelAttribute(binding = false)`.** Without that, request parameters and the `{id}` path variable bind onto the event, and a POSTed `id=` could move a row to another event. `AppTest` pins this; keep it when adding a module.
  - The InitBinder also disallows `id` and `event`.
- `inbox/`: telling people.
  - **"Who's on it" is an `Organiser`**, not text: entities implementing `Owned` have an EAGER `owner`, sent from the form as `ownerId` (`fragments :: ownerField`) and resolved in `CrudController.pickOwner`; `owner` is never bound directly.
  - `Mentions` (pure) finds @username tags; not after a letter, digit, dot or @, so emails never tag.
  - `Notifications.afterSave` runs after every module save: it tells a new owner ("<who> put you on <what>") and anyone newly tagged in the notes, never the person saving, once each, ignoring unknown names. "Before" is captured when the row is loaded, before the form binds onto it. `EventScoped.describe()` names the row in the message.
  - Every inbox line is also emailed (`Mailer`) to anyone with an `organiser.email` (set on Team, or `ADMIN_EMAIL` for the first person). `Mailer` is ready only when SMTP (`SPRING_MAIL_HOST` etc., Spring Boot's own variables) and `MAIL_FROM` are set; otherwise, and for anyone with no email, it does nothing. It sends after the commit, and a failed send is logged, never failing the save. Links need `APP_URL`.
  - `ReminderJob`: weekday mornings at 8 Dublin (`REMINDERS_CRON`, `-` turns it off; off in tests), each person with an email gets one email of their things that are late or due within 7 days, across events not finished more than 30 days ago. `Reminders` (pure) picks the Timeline entries (narrowed with `Who`) and writes the email. Team has **Send today's reminders now**.
  - Emails must pass `TeamRules.emailProblem`: one address, trimmed, case kept, blank means none.
- The speaker dinner is two controllers on `/events/{id}/dinner`: `DinnerController` (the guest list, a normal module) and `DinnerDetailsController` (`/details` for the one `speaker_dinner` row, `/invite-speakers`). A guest's `speakerId` must be one of this event's speakers.
- `templates/fragments.html`: the form-field fragments. Don't name a fragment after an HTML tag (`input`, `select`); Thymeleaf reads that as a markup selector.

## Rules

- A rule change ships with its test change. Unit tests sit beside the rule; `AppTest` is the integration suite (MockMvc, whole app, H2).
- Colours are `:root` tokens in `static/css/style.css`, redefined for dark mode. Never hardcode a hex.
- No inline `<script>` and no `on*=` attributes (CSP). Put script in `static/js/app.js`.
- New schema goes in a new changeset. Never edit an applied one. SQL must run on both H2 (MySQL mode) and MySQL; mind MySQL reserved words as column names (`raffle_price.line_count`, not `lines`).
- `DataSeeder` (local profile) seeds every module, so new UI should get seed data too.
- Data from Notion pages about people stays out of this repo. The lessons in changeset 002 are from the ShipItCon 2022 retro notes.
- Wording: an event is "an event", never "an edition".
- Later: a Tito integration (ticket set-up and sales per event) is wanted but not started.
