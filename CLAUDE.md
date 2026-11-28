# PrepVault - Personal Interview Prep Android App

## What this is
A personal, single-user, fully offline Android app for interview preparation.
It tracks upcoming company interviews, DSA practice, CS fundamentals, projects,
research paper and any other subject I learn, with quick revision and reminders.
Weekend project: keep everything simple. No login, no backend, no cloud.

## Core concept
Everything I learn is a Topic card with three levels:
- oneLiner (required): one sentence to remember; used in notifications and Rapid mode
- shortNotes (optional): 5-10 bullets stored in the app; used in Deep mode
- driveLink (optional): Google Drive URL to detailed notes, opened via Intent in the Drive app

Topics belong to Subjects. Seed these subjects on first launch:
DSA, OS, DBMS, CN, OOP, System Design, Projects, Research, AI/ML, DevOps.
Projects and Research are "templated": new topics get this pre-filled shortNotes:
Pitch: / Architecture: / Stack: / Hardest problem and fix: / Why X over Y: / Numbers / results: / Likely questions:

## Tech stack (do not add anything outside this without asking)
- Kotlin, Jetpack Compose, Material 3
- Navigation Compose, bottom bar: Home, Library, DSA, Interviews, Revise
- Room with KSP; dates stored as epoch millis (Long), no type converters.
  Schema version 3; every version bump needs a real Migration (no destructive fallback)
  and a check that the generated schemas/<n>.json createSql matches the migration SQL
- WorkManager for all notifications
- kotlinx-serialization for JSON backup (export/import via Storage Access Framework)
- Simple MVVM: Screen -> ViewModel -> Repository -> DAO
- No Hilt. One AppContainer singleton in the Application class holds the DB and repository
- Gradle version catalog (libs.versions.toml), latest stable compatible versions
- minSdk 26, request POST_NOTIFICATIONS on Android 13+. No exact alarms, no extra permissions
- JUnit 4 for JVM unit tests (testImplementation only): ./gradlew testDebugUnitTest
- Package: com.prashant.prepvault

## Package structure
com.prashant.prepvault/
  MainActivity.kt, PrepVaultApp.kt
  data/   Entities.kt, Daos.kt, AppDatabase.kt, Migrations.kt, Repository.kt, Spaced.kt, RoundFlow.kt,
          ReminderSchedule.kt
  ui/     home/, library/, dsa/, interviews/, revise/, components/, theme/
  notify/ NotificationHelper.kt, NotifyPrefs.kt, Reminders.kt (all scheduling), ReminderWorker.kt,
          InterviewAlertWorker.kt
  backup/ BackupManager.kt (BackupCodec = pure encode/decode)
  test:   data/ReminderScheduleTest.kt, backup/BackupCodecTest.kt

## Data model
- Subject(id, name, isTemplated)
- Topic(id, subjectId, title, oneLiner, shortNotes, driveLink, status 0/1/2 = not started/learning/done,
  confidence 1..5 default 3, targetDate?, stage, nextReview?, lastReviewed?)
- Problem(id, title, link, platform default "LeetCode", pattern, difficulty 0/1/2, insight,
  solved, stage, nextReview?, lastReviewed?)
- Application(id, company, role, status 0..3 = IN_PROGRESS/OFFER/REJECTED/WITHDRAWN,
  jdLink, notes, createdAt): one per company
- Round(id, applicationId FK cascade, position 0..n-1, name, dateTime?, status 0..4 =
  NOT_SCHEDULED/SCHEDULED/CLEARED/NOT_CLEARED/SKIPPED, notes)
- ApplicationFocus(applicationId, subjectId) composite primary key
- New applications get rounds OA, Technical 1, Technical 2, HR. Rounds can be added (quick picks:
  OA, Technical, System Design, Managerial, HR, Group Discussion, Final, or Custom), renamed,
  removed and reordered.
- v1 -> v2 migration: each old Interview became one Application + one Round (same id).
  Old status upcoming/done/selected/rejected -> app IN_PROGRESS/IN_PROGRESS/OFFER/REJECTED,
  round SCHEDULED/CLEARED/CLEARED/NOT_CLEARED. v1 backups are converted with the same mapping.
- Reminder(id, title, kind, repeatType, timeMinutes (after midnight), weekdaysMask (bit 0 = Mon ..
  bit 6 = Sun), intervalDays, startDate (start of a local day), linkType NONE/SUBJECT/TOPIC/APPLICATION,
  linkId, enabled, isBuiltIn). kind: CUSTOM_TEXT, DAILY_ONE_LINER, DSA_DUE.
  repeatType: ONCE, DAILY, WEEKDAYS, EVERY_N_DAYS (from startDate). No monthly; weekly = one weekday.
- Two built-in reminders (daily one-liner 8:30, DSA revision 21:00) are seeded; time, repeat and
  enabled are editable, title/link are not, and they can't be deleted.
- v2 -> v3 migration: reminders table + the built-ins. The old NotifyPrefs times are copied into
  them once at app start. JSON backups are version 3 (with reminders); v1 and v2 still import and
  keep the current reminders.

## Round flow (data/RoundFlow.kt, pure functions)
- Current round = first round by position that is not CLEARED or SKIPPED.
- Round set to CLEARED with no current round left -> application OFFER.
- Round set to NOT_CLEARED -> application REJECTED; later rounds without a result become SKIPPED
  (dates kept) and their alerts are removed.
- These rules run on every round status change. Setting the application status by hand never
  changes rounds.
- Cleared / Not cleared show a 5 s Undo snackbar that restores the exact previous application and
  rounds and re-syncs alerts. If not undone, clearing offers "Schedule <next round>?" (Later allowed).
- "Result pending" = SCHEDULED with dateTime in the past. Display state only, not a status value.

## Spaced revision (topics and problems)
- Intervals by stage: 1, 3, 7, 21, 45 days
- New item: stage 0, nextReview = tomorrow
- "Got it": stage +1 (max 4), nextReview = today + interval, confidence +1 (max 5)
- "Shaky": stage = 0, nextReview = tomorrow, confidence -1 (min 1)
- Order: due first, then lowest confidence, then oldest lastReviewed
- Revise-for-application pulls ALL topics in its focus subjects (not just due), plus all
  problems if DSA is a focus. Rapid/Deep toggle, Rapid default.

## Notifications
- Reminders (Settings > Reminders): one OneTimeWorkRequest per enabled reminder, unique name
  reminder_<id>, tag "reminder". ReminderWorker posts, then computes
  ReminderSchedule.nextOccurrence(reminder, now) (pure, unit-tested) and chains the next run with
  APPEND_OR_REPLACE. ONCE reminders disable themselves after firing.
- Reminders.syncReminder / syncAllReminders decide everything: REPLACE after edit/import/upgrade,
  KEEP on app start (opening the app never resets a pending reminder); delete cancels.
- DAILY_ONE_LINER: random oneLiner from due or low-confidence topics; tap opens that topic.
  DSA_DUE: only if problems are due; tap opens DSA Due tab. CUSTOM_TEXT: tap opens the linked
  subject/topic/application, otherwise Home.
- No exact alarms: reminders may arrive a few minutes late.
- Hidden debug screen (long-press Revise header, or tap Version in Settings 5 times) fires any
  reminder or the next round alert in 1 minute.
- Round alerts: 3 days before at 7 PM, day before at 8 PM, 2 hours before, for every SCHEDULED
  round of an IN_PROGRESS application. One-time work named round_<roundId>_<kind>, tagged
  round_alert and app_<applicationId>. Reminders.syncApplication is idempotent and is called after
  every change: rescheduling replaces, clearing/failing/skipping/deleting cancels.
  Tap opens Revise for that application.

## Rules for working on this repo
- Build in small steps; the app must compile and run after every step
- Give complete files, not partial snippets
- Keep forms minimal: only title + oneLiner required when adding a topic
- Explain any new dependency before adding it
- Out of scope for v1: login, sync, Drive API, LeetCode import, AI features, widgets

## Git
- All commits are authored by PrashantPatil-2005 only. Never add Co-Authored-By or other attribution lines.