# ShipItCon HQ

One place for everything it takes to run ShipItCon: the run-up plan, the venue and suppliers, speakers, the schedule, the budget, sponsors, registration, swag stock, and the lessons we keep re-learning each year. It holds what used to live in John's, his EA's and Tom's heads, so anyone can see where the next edition stands.

Each edition (ShipItCon 2027, 2028…) has its own run-up, speakers, schedule, budget, sponsors and attendees. Swag stock and lessons carry over from one edition to the next.

## Running locally

```bash
./gradlew bootRun --args='--spring.profiles.active=local'
```

Open http://localhost:8080 and sign in as `john`, `ea` or `tom` with the password `shipit-local`. The `local` profile seeds a sample edition with suppliers, speakers, a schedule that has a clash on purpose, budget lines, sponsors and attendees. Nothing in it is real.

```bash
./gradlew build                                         # all tests
./gradlew test --tests 'com.shipitcon.service.BudgetSummaryTest'
```

Requires Java 21. The Gradle wrapper is checked in.

## Configuration

| Variable | Needed | What it does |
|---|---|---|
| `SHIPITCON_PEOPLE` | Yes, when deployed | Comma-separated Google emails allowed in. Anyone else is turned away, even with a valid Google account. If it's empty, nobody gets in. |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Yes, when deployed | Credentials for a Google OAuth client (type Web application). Without both, the Google button doesn't appear. |
| `APP_BASE_URL` | Recommended | The public address, e.g. `https://shipitcon.herokuapp.com`. Fixes the Google redirect URI to it. |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | For data that lasts | A MySQL JDBC URL. A Heroku MySQL add-on's own variable (`JAWSDB_URL` etc.) works too. **Without one, the app runs on in-memory H2 and loses everything on restart.** |
| `LOCAL_USERS`, `LOCAL_PASSWORD` | Local only | Form-login usernames and a shared password. Leave unset anywhere deployed. |

### Setting up Google sign-in

1. In Google Cloud Console → APIs & Services → Credentials, create an OAuth client ID of type **Web application**.
2. Add the authorised redirect URI `https://<your host>/login/oauth2/code/google`, plus `http://localhost:8080/login/oauth2/code/google` if you want to use it locally.
3. Set `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` and `SHIPITCON_PEOPLE` (e.g. John's, the EA's and Tom's work emails).

## Deploying to Heroku

The repo is ready for Heroku's Gradle buildpack: there's a `Procfile`, a `system.properties` that sets Java 21, and a `stage` task.

```bash
heroku create shipitcon
heroku addons:create jawsdb:kitefin        # MySQL, so the data survives restarts
heroku config:set SHIPITCON_PEOPLE=... GOOGLE_CLIENT_ID=... GOOGLE_CLIENT_SECRET=... APP_BASE_URL=https://...
git push heroku main
```

Liquibase creates the schema on the first start.
