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

## Step 4 - Interviews
- Upcoming tab = status Upcoming AND scheduled today or later (soonest first). Everything else
  (marked done/selected/rejected, or a past day) goes to Past (newest first).
- Only company is required in the interview form. New interviews default to tomorrow 10:00, Technical.
- Status can be changed from the detail screen with chips, without opening the edit form.
- Countdown text: "in 2d 5h" / "in 3h 20m" / "in 12m", "started X ago" once passed; refreshes every 30 s.
