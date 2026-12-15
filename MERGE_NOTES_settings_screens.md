# Settings screens (13 December 2026)

Built from your mock-ups: Learning preferences, Practice preferences, Reminders. Settings now opens all three.
**Not compiled** (no Android SDK here): run the CI build and send me the first error.

New files: `PreferenceUi.kt` (shared rows, dialog, store), `LearningPreferences.kt`, `PracticePreferences.kt`, `Reminders.kt`.
Edited: `RecordScreens.kt`, `MainActivity.kt`, `AndroidManifest.xml` (notification permissions, two receivers),
`Instructor.kt`, `LanguageConversation.kt`, `DrawingCritique.kt`, `PracticeScreen.kt`, `PracticeGenerator.kt`,
`PracticeSession.kt`, `record/FormaDao.kt` (one new query, no schema change).

## What each setting really does
Learning: every choice is written into the instructor's instructions (lesson, Japanese, drawing critique).
Visual explanations off also drops any visual the instructor sends. Lesson text itself is unchanged.
Not wired: "Ask instructor automatically" (saved only).

Practice (ordinary sessions only; never assessments or exams):
- Default difficulty -> Practice setup default (Easy/Balanced/Challenging = easy/mixed/hard). Default is Balanced.
- Default session length (5/10/15/20) -> number of exercises. Each batch of 5 is one request against the daily limit.
- Mixed question types off -> multiple choice only.
- Progressive difficulty -> exercises ordered easiest to hardest (not live adaptation).
- Challenge questions -> about 1 in 5 at challenge level when on; none when off.
- Immediate feedback off -> no explanation after each question; explanations for missed ones show in the summary.
- Hints off -> hint button hidden.
- Timed practice -> challenge-level questions show an optional suggested-time clock (3 min, not enforced).
- Revisit incorrect answers -> up to 1 in 5 questions are earlier misses (same subject, not since answered correctly).
- Not wired: "Instructor assistance" (Practice has no instructor button yet).

Reminders: the daily learning reminder is a real notification, at most once a day. Push notifications default Off
and ask for permission when turned on. Sound/Vibration change the notification channel, quiet hours move the
reminder to the end of the quiet window, and "Pause reminders" (1 day / 1 week) skips it.
Not wired: Revision schedule, Unfinished lessons, Practice reminders (FORMA doesn't track those yet; the screen says so).
