# Decisions

Choices not covered by CLAUDE.md. Simplest option picked each time.

## Step 3 - Library
- Subject detail sort options: Least confident (default), Most confident, A-Z.
- Status and confidence are edited on the topic detail screen, not in the add/edit form,
  so the form stays to title, one-liner, short notes, Drive link.
- Template notes for Projects/Research are pre-filled in the form only. If the user clears
  them, the topic is saved without notes (the repository no longer re-inserts the template).
- Confidence slider saves when the finger is lifted, not on every tick.
  (Reversed: see "Confidence saves only on Save" below.)
- Detail screens (subject, topic, forms) keep the bottom bar visible; the owning tab stays highlighted.

## Step 4 - Interviews (superseded by "Multi-round interview process" below)
- Upcoming tab = status Upcoming AND scheduled today or later (soonest first). Everything else
  (marked done/selected/rejected, or a past day) goes to Past (newest first).
- Only company is required in the interview form. New interviews default to tomorrow 10:00, Technical.
- Status can be changed from the detail screen with chips, without opening the edit form.
- Countdown text: "in 2d 5h" / "in 3h 20m" / "in 12m", "started X ago" once passed; refreshes every 30 s.

## Step 5 - DSA
- Only title is required for a problem. "Solved" is a checkbox, ticked by default (you usually log
  problems after solving them). Solved count per pattern = solved / total in that pattern.
- Pattern field is free text with a dropdown button listing a fixed preset list plus any custom
  patterns already used. Problems with a blank pattern are grouped under "No pattern".
- Tapping a problem opens the same sheet in edit mode (with Delete). The link icon opens the URL.
- The add/edit problem sheet opens fully expanded (half-height state skipped).
  Fixed in 1.3: the first implementation passed the wrong state set to rememberBottomSheetState and
  crashed every add/edit sheet (problem, round, reminder) on open. All use rememberExpandedSheetState().
- By-pattern groups are ordered by problem count, largest first.

## Step 6 - Revise
- Sources: "Everything due" (due topics then due problems), an upcoming interview, or a subject.
  A subject session pulls ALL its topics in revision order (same rule as interviews), and the DSA
  subject also pulls all problems.
- Rapid card = title + one-liner (topics) or title + insight (problems). Deep adds short notes.
  The mode can also be flipped from the session top bar.
- The queue is a snapshot taken when the session opens. Each card can be answered once; answering
  auto-advances. Swiping past a card without answering counts as skipped.
- Problems have no confidence field, so Got it / Shaky only changes their stage and dates.
  (Superseded in 1.3 by "DSA problem confidence" below.)
- The session hides the bottom bar (full screen). Close returns to where it was opened from.
- Problem cards show an "Open problem" button for the problem link; topic cards show "Open in Drive".

## Step 7 - Notifications (daily/DSA scheduling superseded by "Custom reminders" below)
- Daily one-liner and DSA reminder use 24 h PeriodicWork with an initial delay to the chosen time
  (no exact alarms, no extra permission). WorkManager may run them a little late under Doze, and
  they can drift slowly; changing a time in Settings re-aligns them.
- Scheduled with KEEP on every app start, so opening the app never resets them.
- Interview alerts: one-time unique work named interview_<id>_<kind>. Saving an interview replaces all
  three; alerts whose time already passed are skipped; changing status away from Upcoming or deleting
  cancels them. The worker also re-checks the interview still exists and is upcoming.
- Notification times are kept in SharedPreferences (no DataStore, to stay inside the stack list).
- POST_NOTIFICATIONS is requested on app start (Android 13+) whenever it isn't granted. Android stops
  showing the prompt after two denials.
- Hidden debug screen: long-press the "Revise" header. Each button queues a one-time worker 1 minute out.
  Debug variants post even when nothing is due (with a note), and the interview alert uses the next
  upcoming interview (or the closest past one).
- Notification taps open on top of Home, so Back goes to Home. Daily -> topic detail,
  DSA -> DSA tab on Due, interview -> Revise session for that interview.
- MainActivity is singleTop; a tap while the app is open is delivered via onNewIntent.

## Step 8 - Home
- "Today's one-liner" on Home is picked from due or low-confidence topics (any topic if none),
  seeded by today's date so it stays the same all day. It is independent of the notification's pick.
- Progress bar per subject = topics with status Done / total topics. Subjects with no topics are hidden.
- Tapping "Topics due" opens a Revise session for everything due; "Problems due" opens DSA on Due.
- Tapping the interview card opens its detail; the Revise button starts Revise for that interview.

## Step 9 - Settings and backup
- Configurable times: daily one-liner and DSA reminder. Interview alert times stay fixed as in
  CLAUDE.md and are shown as text only.
- Backup is one pretty-printed JSON file: {version, exportedAt, subjects, topics, problems,
  interviews, interviewFocus}. Entities are annotated @Serializable directly; ids are preserved.
- Import REPLACES all data (after a confirm dialog) in one Room transaction, then re-schedules
  interview alerts from the imported interviews. Unknown JSON keys are ignored; a backup with no
  subjects or from a newer version is rejected. Orphan rows (bad foreign keys) are dropped.
- Notification time prefs are NOT part of the backup (device settings, not data).
- The hidden debug screen is also reachable by tapping "Version" in Settings 5 times.

## Multi-round interview process (Room v2, app 1.1)
Replaces the step 4 interview decisions above: one Application per company with ordered Rounds.
- Migration: old "done" -> round CLEARED, application IN_PROGRESS (no automatic OFFER; add the next
  round by hand). Old notes go to application notes; round notes start empty; createdAt = migration
  time; application id = round id = old interview id.
- NOT_CLEARED: later rounds still NOT_SCHEDULED/SCHEDULED become SKIPPED (dates kept). No separate
  CANCELLED status.
- RoundFlow rules apply on every round status change (buttons and the round edit sheet). The
  "Schedule <next>?" prompt only follows the Cleared button, and only when the next round is
  NOT_SCHEDULED. A mistaken Cleared is fixed with Undo, or by hand afterwards.
- Undo: snackbar for 5 s (Indefinite + timeout; Short is 4 s, Long 10 s). Undo saves the snapshot
  taken before RoundFlow ran, so application and rounds come back exactly, then re-syncs alerts.
  The schedule prompt appears only after the Undo window closes without Undo, because a dialog
  would block the snackbar.
- Result pending: SCHEDULED round whose dateTime is past. Display only. The Interviews list shows
  Cleared / Not cleared on the card when the current round is pending.
- Home: next round = first SCHEDULED round (in-progress applications) with dateTime >= now, checked
  every 30 s on screen. If only past ones exist: "Result pending: <Company> <Round>".
- Only IN_PROGRESS applications get alerts. Setting OFFER/REJECTED/WITHDRAWN by hand cancels them.
- Reorder with up/down arrows in the round sheet (no drag-and-drop library).
- New applications start with OA, Technical 1, Technical 2, HR, all NOT_SCHEDULED. Saving a new
  application opens its detail screen. Status chips show only when editing an existing one.
- Setting a date on a NOT_SCHEDULED round makes it SCHEDULED; clearing the date of a SCHEDULED
  round makes it NOT_SCHEDULED.
- Old v1 interview alerts are cancelled and round alerts scheduled once after the upgrade
  (NotifyPrefs.alertsVersion = 2). The bulk cancel is awaited before re-enqueueing.
- Round writes, Undo and deletes run on an app-wide scope so they finish even if the screen closes.
- versionCode 2 / versionName 1.1. Tab label stays "Interviews"; code stays in ui/interviews and
  notify/InterviewAlertWorker.kt (now one alert per round).
- Backup v2 = {version 2, exportedAt, subjects, topics, problems, applications, rounds,
  applicationFocus}. v1 files are read with the old shape and converted with the migration mapping
  (createdAt = the backup's exportedAt).

## Custom reminders (Room v3, app 1.2)
- Reminders may arrive a few minutes late: plain WorkManager one-time work, no exact alarms and no
  extra permissions. Android batches background work under Doze.
- Next occurrence is always strictly after "now": a time that already passed today (or exactly now)
  moves to the next allowed day. Days before startDate are never used. ONCE in the past = no run.
- EVERY_N_DAYS: N is 1..365. N = 1 is shown as "Every day". Start date defaults to the day the
  reminder is created and can be changed.
- A WEEKDAYS reminder with no day picked can't be saved. All 7 days is shown as "Every day".
- Chaining: the worker enqueues its next run with APPEND_OR_REPLACE (REPLACE would cancel the running
  worker itself). If a run is very late, missed occurrences are skipped, not posted twice.
- Built-in reminders: title and link fixed (content is dynamic); time, repeat and on/off editable;
  can't be deleted. The DSA built-in is titled "DSA revision".
- Old NotifyPrefs times are copied into the built-ins once, only if they were ever customised; the
  legacy keys are then removed. Guarded by NotifyPrefs.remindersVersion = 3, which also cancels the
  retired periodic "daily_one_liner" / "dsa_reminder" work.
- Custom reminder with a deleted link target: the notification falls back to "PrepVault reminder"
  and opens Home.
- Notification ids: 100 + reminder id. Custom reminders use a new "Custom reminders" channel;
  built-ins keep the daily and DSA channels.
- Backup v3 adds `reminders`. Importing v1/v2 keeps the current reminders (those formats have none);
  importing v3 replaces them. Missing built-ins are re-created after any import.
- Debug screen lists one "fire in 1 min" button per reminder; debug runs never reschedule.
- JUnit 4 added as testImplementation only (not shipped). BackupCodec split out of BackupManager so
  v1/v2/v3 decoding is unit-tested too.
- versionCode 3 / versionName 1.2.

## DSA problem confidence (Room v4, app 1.3)
- Default 3, for existing rows (ALTER TABLE ... DEFAULT 3), new problems and v1-v3 backups.
- Queue order for problems: see "Problem queue: due first" below.
- The slider is on the add/edit sheet (the app has no separate problem detail screen).
- A new problem's starting confidence is whatever the add sheet's slider shows (3 unless moved).
- Backup values outside 1..5 are clamped rather than rejecting the whole file.
- The migration unit test checks the SQL and exported schema only. Executing it needs either a device
  test or a new test dependency; it is covered by the phone upgrade test instead.

## Automatic backup (app 1.3)
- No new dependency or permission: framework DocumentsContract with a persisted tree URI.
- The folder picker is limited to on-device storage (EXTRA_LOCAL_ONLY) to keep the app offline.
  Android may refuse the storage root or Downloads itself; make or pick a subfolder.
- File name: prepvault-auto-yyyyMMdd-HHmmss.json (local time). Manual export keeps its
  prepvault-backup-* name and is never touched.
- Retention matches the "prepvault-auto-" prefix only (not folders), newest 7 by name, and always
  keeps the file just written. Any file you name with that prefix in the folder counts as ours.
- "Back up now" files count toward the 7, so pressing it often shortens the history in days.
- Pruning runs only after a successful write; a failed write removes its own partial file. A failed
  delete is ignored and retried at the next backup.
- Schedule: one 24 h PeriodicWork, KEEP on app start. WorkManager runs it once right after it is
  enabled, then about daily (may be late). No constraints, no retry: a failure waits for the next day.
- One notification per run of failures, from background runs only ("Back up now" shows a snackbar).
  It resets after a success, a new folder or toggling the switch. Tapping it opens Settings. If
  notifications are blocked it stays pending.
- Opening Settings checks folder access and shows "access lost" without waiting for a run.
- Turning the switch on with no folder opens the picker; cancelling leaves it off. "Back up now"
  works with the switch off once a folder is chosen.
- One lock covers import, manual export and auto backup; a backup due during an import waits for it.
  Export now reads all tables in one transaction.
- Folder, switch and last-backup status are device settings and are not inside the backup file.
- Auto backup ships in the same 1.3 version as problem confidence (no separate version bump).

## Confidence saves only on Save (reverses save-on-release)
- Why reversed: with save-on-release, Cancel did not cancel. A dialog or sheet with Cancel and Save
  should write nothing until Save.
- Problem sheet: the slider edits local state; Save writes it with the other fields. Cancel, back and
  swipe-down write nothing. The separate confidence-only database write was removed.
- Topics: the topic screen has no Save button, so Save / Cancel appear under the slider while there is
  an unsaved change. Leaving the screen discards it; after switching tabs and coming back an unsaved
  change may still be shown (with Save), but nothing is written. Status chips still apply at once.
- The rule lives in data/ConfidenceDraft (unit-tested).
- Got it / Shaky on revise cards still change confidence immediately.

## Problem queue: due first (reverses lowest-confidence-first)
- Why reversed: weak problems that were not due pushed due ones back, which defeats spaced revision.
- Order: due (today or overdue) before not due; inside each group lowest confidence, then earliest
  due date (unscheduled last); ties on both go to least recently reviewed, then id.
- One entry point, ProblemRules.queue(), used by "Everything due", DSA subject and application
  sessions and the DSA Due tab. Topics keep their SQL due-first order.

## Add subjects
- + in the Library header opens a name-only dialog. Names are trimmed, up to 40 characters and unique
  ignoring case (so a second "DSA", which drives problem revision, can't be created).
- New subjects are not templated and are listed after the seeded ones. They appear everywhere subjects
  do (focus chips, revise picker, reminder links, backup).
- Rename and delete: see "Profile and study features" below.

## Profile and study features (app 1.4)
- Profile: a local welcome screen on first open, not a login. Name required (40 max); college or
  company, target role and goal date optional. Stored in SharedPreferences; edited from Settings.
  Existing installs see the welcome screen once. Notification links wait until it is completed.
- Backup v5 adds `profile` and `studyDays`. Older files keep the current profile and streak.
- Subjects: long-press for Rename / Delete. Delete confirms and removes the subject's topics. DSA is
  locked because problem revision finds it by name. Seeded subjects other than DSA can be removed.
- Quick add: one "Title - one-liner" per line (spaces around the dash or |). Lines without it and
  duplicate titles are counted and skipped.
- Search: every word must appear; title matches first; problems open in their edit sheet.
- Weak spots: confidence 1-2. Home lists five; the revise button runs all of them. Tapping a problem
  row opens the DSA tab.
- Streak: study_days(day, reviews), Room v5; only revise answers count. No history before 1.4.
  A streak that reached yesterday still shows until today ends.
- Readiness: average confidence of focus-subject topics (plus problems when DSA is a focus), mapped
  so all 1s = 0% and all 5s = 100%. Topics without any rating change count as 3.

## Colour design (app 1.5)
- Own palette instead of Android dynamic colour: wallpaper colours made the app dull and different on
  every phone. Light and dark both follow the system setting.
- Quiet surfaces, strong colour only where it means something. One gradient card per screen at most
  (next round, everything due, session summary, welcome).
- Identity: each subject and application gets one of eight hues by id (kept after a rename).
- Meaning: red = trouble (confidence 1-2, Hard, Shaky, not cleared, rejected), amber = in between,
  green = good, orange = due, blue = in progress.
- Colour is never the only signal: every tag keeps its text. Contrast is unit-tested at WCAG AA 4.5.
- All in ui/theme (Color, Accent) and ui/components/Colorful. No new dependency.

## Study content (app 1.6)
- Plain-text packs (format in data/ContentPack). Starter packs ship in assets/content, so the app
  stays offline. Settings can also import a file of the same format.
- Import only adds. Same title in the same subject (problems: same title) is skipped, ignoring case.
- Starter text was written for this app; topic coverage was checked against common interview lists.
  Problem titles and links are the Blind 75 list (a few are LeetCode premium).
- Projects and Research get no starter content: only the user knows that work.
- New topics come due 10 a day, one subject after another, not all tomorrow.
- Imported problems are "to solve" (unsolved, never scheduled or reviewed): not due, left out of
  subject and application revision and out of readiness until marked solved or reviewed.
