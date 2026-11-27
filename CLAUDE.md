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
- Room with KSP; dates stored as epoch millis (Long), no type converters
- WorkManager for all notifications
- kotlinx-serialization for JSON backup (export/import via Storage Access Framework)
- Simple MVVM: Screen -> ViewModel -> Repository -> DAO
- No Hilt. One AppContainer singleton in the Application class holds the DB and repository
- Gradle version catalog (libs.versions.toml), latest stable compatible versions
- minSdk 26, request POST_NOTIFICATIONS on Android 13+
- Package: com.prashant.prepvault

## Package structure
com.prashant.prepvault/
  MainActivity.kt, PrepVaultApp.kt
  data/   Entities.kt, Daos.kt, AppDatabase.kt, Repository.kt, Spaced.kt
  ui/     home/, library/, dsa/, interviews/, revise/, components/, theme/
  notify/ NotificationHelper.kt, DailyOneLinerWorker.kt, DsaReminderWorker.kt, InterviewAlertWorker.kt
  backup/ BackupManager.kt

## Data model
- Subject(id, name, isTemplated)
- Topic(id, subjectId, title, oneLiner, shortNotes, driveLink, status 0/1/2 = not started/learning/done,
  confidence 1..5 default 3, targetDate?, stage, nextReview?, lastReviewed?)
- Problem(id, title, link, platform default "LeetCode", pattern, difficulty 0/1/2, insight,
  solved, stage, nextReview?, lastReviewed?)
- Interview(id, company, role, dateTime, round (OA/Technical/HR/Managerial),
  status 0..3 = upcoming/done/selected/rejected, jdLink, notes)
- InterviewFocus(interviewId, subjectId) composite primary key

## Spaced revision (topics and problems)
- Intervals by stage: 1, 3, 7, 21, 45 days
- New item: stage 0, nextReview = tomorrow
- "Got it": stage +1 (max 4), nextReview = today + interval, confidence +1 (max 5)
- "Shaky": stage = 0, nextReview = tomorrow, confidence -1 (min 1)
- Order: due first, then lowest confidence, then oldest lastReviewed
- Revise-for-interview pulls ALL topics in its focus subjects (not just due), plus all
  problems if DSA is a focus. Rapid/Deep toggle, Rapid default.

## Notifications
- Daily one-liner 8:30 AM: random oneLiner from due or low-confidence topics; tap opens that topic
- DSA reminder 9:00 PM, only if problems are due; tap opens DSA Due tab
- Interview alerts: 3 days before at 7 PM, day before at 8 PM, 2 hours before.
  One-time work with unique name per interview id, so edit/delete replaces/cancels them.
  Tap opens Revise for that interview.

## Rules for working on this repo
- Build in small steps; the app must compile and run after every step
- Give complete files, not partial snippets
- Keep forms minimal: only title + oneLiner required when adding a topic
- Explain any new dependency before adding it
- Out of scope for v1: login, sync, Drive API, LeetCode import, AI features, widgets

## Git
- All commits are authored by PrashantPatil-2005 only. Never add Co-Authored-By or other attribution lines.