# RAZA PROP FIRM INTELLIGENCE

Premium 3D fintech command centre for five funded prop firm accounts, with an
automated intelligence backend.

| Part | Folder | Technology |
| --- | --- | --- |
| Android app | `android/` | Kotlin, Jetpack Compose, Material 3, WorkManager |
| Backend + automation | `backend/` | Python 3.12, FastAPI, SQLAlchemy, APScheduler |

## The five funded accounts

| Firm | Account | Capital | Reward cycle |
| --- | --- | --- | --- |
| FundingPips | Standard Two Step | $50,000 | Biweekly |
| FundedNext | Stellar Two Step | $50,000 | Biweekly |
| The5ers | High Stakes Two Step Classic | $50,000 | Biweekly |
| Alpha Capital Group | Alpha Pro Two Step, 10% plan | $50,000 | Biweekly |
| Maven | Standard Two Step | $20,000 | Biweekly |

Total funded capital: **$220,000**. All five are funded / master accounts.

## What the system does

1. **Daily official monitoring at 09:00 PKT.** Every official page in the source
   registry is fetched, cleaned into readable text, split into rule blocks and
   compared with the stored history.
2. **Change detection.** New, modified and removed rule blocks are stored with
   the previous text, the new text, the exact changed wording, the source URL,
   a practical impact note and a recommended action. History is never
   overwritten.
3. **Weekly Trustpilot sweep, Monday 10:00 PKT.** Public reviews are parsed,
   tagged (payout, delay, risk, closure, KYC, support), classified by account
   stage, and compared with the previous week to find new patterns.
4. **Payout Protection Centre.** Four documented status levels (GREEN, YELLOW,
   RED, GREY), built only from verified rule coverage, open changes and recent
   reports. It never claims that a payout is guaranteed and never claims live
   trading compliance.
5. **Android app.** Live dashboard, five firm intelligence centres, alerts,
   settings, PDF export, background alert polling.

## Honest limits

- The backend records only what it can fetch. A blocked page is marked
  `SOURCE ACCESS ISSUE` with the last verified date. It never reports "unchanged"
  for a page it could not read.
- No trading history is connected, so every payout status says
  `Trading compliance: not independently verified`.
- Trustpilot and Reddit can block automated access. When that happens the report
  stores `SOURCE UNAVAILABLE` and no review text.
- Rule extraction is text-based. It compares published wording; it does not
  "understand" a rule better than the wording itself.
- Optional AI explanations and Firebase push are disabled until keys are set.
  Basic monitoring works with no paid service.

## Quick start

### Backend

```bash
cd backend
python3 -m venv .venv
.venv/bin/pip install -r requirements.txt
cp .env.example .env
.venv/bin/python -m uvicorn app.main:app --host 0.0.0.0 --port 8000
```

Open `http://localhost:8000/docs` for the API. The first official sweep can be
started from the app (Settings → OFFICIAL NOW) or with:

```bash
curl -X POST "http://localhost:8000/api/v1/monitor/run?kind=official"
```

On a fresh database the first crawl is a **baseline**, so it creates no change
events. The second crawl detects real differences.

### Android app

Open `android/` in Android Studio, or build from the command line:

```bash
cd android
./gradlew :app:assembleDebug      # debug APK
./gradlew :app:assembleRelease    # release APK (debug signing config)
```

The APK lands in `android/app/build/outputs/apk/`. In the app, open Settings and
set the backend URL:

- Android emulator: `http://10.0.2.2:8000/`
- Real phone on the same Wi-Fi: `http://<computer-ip>:8000/`
- Public server: the HTTPS address of your deployment

## Schedules

APScheduler runs inside the FastAPI process, timezone `Asia/Karachi`:

- official sweep: every day at 09:00 PKT
- Trustpilot sweep: every Monday at 10:00 PKT

Keep the backend process alive (systemd, Docker, or a free-tier host) for the
jobs to run. The Android app does not need to be open.

## Push notifications

The Android app polls `/api/v1/notifications` with WorkManager every six hours
and posts local notifications. This needs no Firebase project.

To also send real FCM pushes, add a service account JSON path and project id to
`backend/.env`, install `google-auth`, and store device tokens. App-side code
does not change.

## Tests

```bash
cd backend
.venv/bin/python -m pytest tests -q          # comparison + scoring unit tests
.venv/bin/python -m app.seed                 # account and source seed check
```

See `TESTING.md` for the manual checks that need live sources.

## Repository map

```
backend/
  app/
    config.py      settings and env
    db.py          SQLAlchemy engine and session
    models.py      firms, accounts, sources, versions, rules, changes,
                   reviews, reports, notifications, monitor runs
    firms.py       five accounts + official source registry + rule keywords
    fetcher.py     HTTP, reader and archive fallback, text and block extraction
    analysis.py    wording diff, impact and action text, optional AI
    monitor.py     daily sweep, versioning, change detection
    trustpilot.py  weekly review sweep and pattern comparison
    community.py   optional Reddit public search
    protection.py  payout protection scoring
    router.py      REST API used by the app
    reports.py     weekly PDF export
    notify.py      optional Firebase Cloud Messaging
    main.py        FastAPI app, scheduler, routes
  tests/
android/
  app/src/main/java/com/raza/propfirm/
    data/          models, API client, repository, preferences
    ui/            theme, 3D-style canvas components, screens
    vm/            state and actions
    work/          background alert sync
```

## Disclaimer

This is a personal compliance monitor. It is not financial advice. The app shows
documented official text, detected changes and public reports. It does not
guarantee a payout, does not verify live trading, and does not replace the
official terms of each firm.
