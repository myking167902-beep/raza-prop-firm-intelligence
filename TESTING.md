# Testing documentation

All checks below were run in this build environment. Results are reported as
seen; anything not run is listed in "Not verified here".

## Automated checks that were run

| Check | Command | Result |
| --- | --- | --- |
| Backend unit tests | `cd backend && .venv/bin/python -m pytest tests -q` | 7 passed |
| Debug APK build | `cd android && gradle :app:assembleDebug` | BUILD SUCCESSFUL |
| Release APK build | `cd android && gradle :app:assembleRelease` | BUILD SUCCESSFUL |
| API health | `curl localhost:8021/health` | 200, service version 1.0.0 |
| API dashboard | `curl localhost:8021/api/v1/dashboard` | 200, total funded capital 220000.0, 5 accounts |
| Live official sweep | `run_official_monitoring("test")` | 21 document versions, 644 rule blocks stored |
| Live Trustpilot sweep | `run_trustpilot("test")` | see the run output; blocked sources stored as SOURCE UNAVAILABLE |

Unit tests cover: rule classification, rule block splitting, wording diff,
number extraction, severity rules, protection scoring with empty data, and
stable hashing.

## What the live sweep showed

- Real official pages were fetched and stored, including pages that needed the
  reader or archive fallback because the firm returned 403/429.
- A missing page (`HTTP 404`) is recorded as an access issue and is **not**
  replaced with a fallback page, so no wrong rule can be stored.
- The first crawl is a baseline and creates no change events. A second crawl is
  what detects added, modified and deleted rules.

## Manual checks (do these after deployment)

1. **Rule change detection.** Run the official sweep twice. Edit nothing. The
  second run should report 0 changes. Then change one tracked page (or wait for
  the firm to change it) and confirm one `modified` change appears with previous
  text, new text, impact and source URL.
2. **Access issue path.** Point one source URL at a blocked page and confirm the
  dashboard shows a `SOURCE ACCESS ISSUE`, the last verified date stays, and the
  Protection Centre turns YELLOW/GREY, never GREEN.
3. **Weekly Trustpilot comparison.** Run the review sweep, then insert a test
  review row with a negative payout tag. The next sweep must count it and set a
  pattern only when the count rises by 2 or more.
4. **Notification with the app closed.** Install the APK, allow notifications,
  wait for a fresh alert, then close the app. WorkManager posts the alert within
  six hours. To test immediately: `adb shell cmd jobscheduler run -f com.raza.propfirm.debug 0`.
5. **APK on a device.** Install `app-release.apk`, set the backend URL, confirm
  the dashboard totals, open each of the five firm pages, run each monitor kind
  from Settings, and open the PDF export.
6. **Performance.** On a mid-range phone, enable "Reduce motion" if the sphere
  stutters. The sphere is a canvas drawing, not OpenGL, and it stops when the
  setting is on.

## Not verified here

- No Android device or emulator was available, so the UI was not opened. The APK
  compiles and packages, but the screens were not viewed.
- No Firebase project exists, so FCM delivery was not tested. WorkManager alert
  polling is the active path.
- The GitHub repository is private and was created through the connected GitHub
  account.
