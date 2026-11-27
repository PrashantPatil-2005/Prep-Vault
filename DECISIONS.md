# Decisions

Choices not covered by CLAUDE.md. Simplest option picked each time.

## Step 3 - Library
- Subject detail sort options: Least confident (default), Most confident, A-Z.
- Status and confidence are edited on the topic detail screen, not in the add/edit form,
  so the form stays to title, one-liner, short notes, Drive link.
- Template notes for Projects/Research are pre-filled in the form only. If the user clears
  them, the topic is saved without notes (the repository no longer re-inserts the template).
- Confidence slider saves when the finger is lifted, not on every tick.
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
- The session hides the bottom bar (full screen). Close returns to where it was opened from.
- Problem cards show an "Open problem" button for the problem link; topic cards show "Open in Drive".

## Step 7 - Notifications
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
