# ShipItCon HQ

One place for everything it takes to run ShipItCon: the run-up plan, the venue and suppliers, speakers, the schedule, the budget, sponsors, charity and community partners, the raffle, registration, swag stock, and the lessons we keep re-learning each year. It holds what used to live in John's, his EA's and Tom's heads, so anyone can see where the next ShipItCon stands.

## How it's organised

- **An event is one ShipItCon in one city**, on one date: *ShipItCon Belfast 2027*, *ShipItCon Dublin 2027*. Each event has its own run-up, venues and suppliers (several venues if needed: main, speaker dinner, after party), speakers, speaker dinner, schedule, budget, sponsors, partners, raffle prizes and attendees.
- **A year groups its events.** `/years/2027` shows that year's events side by side, with the year's budget added up. The year comes from the event's date, so there's nothing extra to set up.
- **Swag stock and lessons are shared** by every event and year.
- **The standard run-up plan** is every step before (and just after) a ShipItCon, when it's due and who usually does it. Agree it together and change it in the app ("Edit the standard plan" on Run-up), adding, editing or removing steps. Every new event starts with it as tasks (choosing the date and booking the venue first), each given to that step's person; "Add the standard run-up" picks up steps added to the plan later. Run-up and the Timeline both have **Show: Everyone / John / Tom / EA** buttons, for "what am I on, and when".
- **The raffle** has its prices per event (2026's €10 a line or 3 for €20 is one button), a "what to charge" table for the desk, the charities the money goes to, and the prizes.
- **The Timeline** (on each event) lists everything with a date, month by month, with a line for today: run-up tasks by due date, partners and raffle prizes by their follow-up date, the speaker dinner, sponsor benefits by due date, and the day itself.
- **Email**: each person's email is on the Team page. Weekday mornings at 8 everyone gets an email of what's theirs and late or due in the next week, and being put on something or @tagged is emailed straight away (once email is set up, see Configuration).
- **Who's on it** is picked from the Team, on tasks, suppliers, speakers, sponsors, partners, raffle prizes and the speaker dinner. Whoever is put on something hears about it in their **Inbox** (top right, with the unread count).
- **Tag someone** in any notes with their @username (`@tom`) and it lands in their Inbox with the words around it. Only new tags and new owners tell anyone, never your own doing, and an unknown @name is ignored. Notifications are in the app only for now.
- **Sponsor benefits**: what each sponsor gets for their money, tracked until delivered. Sponsors uses the levels from the 2026 rolling slides (Platinum, Gold, Community partner, plus In kind) and the named sponsorships (After party, Lunch and Learn, Community Champion Awards, Hospitality, Financial assistance), with a table of what each gets. The packages are edited on the Sponsor packages page ("Edit the packages" on Sponsors); each sponsor's page adds their level's package, plus their named sponsorship's, as benefits, dated back from the event, which you then edit to match what was actually sold. Only sponsors who've said yes are owed anything. Late ones show on the dashboard, and every benefit is on the Timeline.
- **The speaker dinner** (one per event): where, when, booked for how many and who's on it, then a guest list with each answer and dietary needs. "Add every confirmed speaker" fills it from Speakers; the page warns when more are coming than booked and lists dietary needs for the restaurant.

## Running locally

```bash
./gradlew bootRun --args='--spring.profiles.active=local'
```

Open http://localhost:8080 and sign in as `john`, `ea` or `tom` with the password `shipit-local`. The `local` profile seeds a sample ShipItCon Dublin (suppliers, speakers, a speaker dinner, a schedule with a clash on purpose, budget, sponsors, partners, raffle prizes, attendees, and two inbox lines for john) and a smaller ShipItCon Belfast earlier the same year. Nothing in it is real.

```bash
./gradlew build                                         # all tests
./gradlew test --tests 'com.shipitcon.service.BudgetSummaryTest'
```

Requires Java 21. The Gradle wrapper is checked in.

## Signing in

Plain usernames and passwords, stored in the database as bcrypt hashes. On a new database nobody exists yet, so the first person comes from `ADMIN_USERNAME` and `ADMIN_PASSWORD` (used only while there are no organisers; after that they do nothing). Everyone else is added on the **Team** page, where anyone signed in can also set a new password for anyone, or remove someone other than themselves. Passwords need at least 10 characters.

## Configuration

| Variable | Needed | What it does |
|---|---|---|
| `ADMIN_USERNAME`, `ADMIN_PASSWORD` | First deploy | The first organiser. Ignored once anyone exists. |
| `ADMIN_EMAIL` | Optional | The first organiser's email. Everyone else's is set on Team. |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | For email | Any SMTP service (SendGrid, Postmark, Mailgun, Google Workspace…). Port defaults to 587 with STARTTLS. Without them nothing is emailed; the inbox still works. |
| `MAIL_FROM` | For email | The address emails come from, e.g. `shipitcon@phorest.com`. Must be one the SMTP service lets you send from. |
| `APP_URL` | For links in emails | The app's address, e.g. `https://shipitcon.herokuapp.com`. |
| `REMINDERS_CRON` | Optional | When reminder emails go out. Default weekdays 8am Dublin (`0 0 8 * * MON-FRI`); `-` turns them off. |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | For data that lasts | A MySQL JDBC URL. A Heroku MySQL add-on's own variable (`JAWSDB_URL` etc.) works too. **Without one, the app runs on in-memory H2 and loses everything on restart, including the organisers.** |

## Deploying to Heroku

The repo is ready for Heroku's Gradle buildpack: there's a `Procfile`, a `system.properties` that sets Java 21, and a `stage` task.

```bash
heroku create shipitcon
heroku addons:create jawsdb:kitefin        # MySQL, so the data survives restarts
heroku config:set ADMIN_USERNAME=john ADMIN_PASSWORD='a long passphrase'
git push heroku main
```

Liquibase creates the schema on the first start. Sign in as the admin, add everyone else on Team, then unset `ADMIN_PASSWORD`.

## Later

- **Tito**: show the ticket set-up and sales from Tito on each event, in place of typing registrations in.
