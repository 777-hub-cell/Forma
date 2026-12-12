# Merge notes

Added to this zip, with packages corrected to match `com.pat.forma` (the previous
versions used a placeholder `com.forma.*` package — fixed here):

- `app/src/main/java/com/pat/forma/curriculum/Curriculum.kt`
- `app/src/main/java/com/pat/forma/curriculum/Progress.kt`
- `app/src/main/java/com/pat/forma/record/AcademicRecord.kt`
- `app/src/main/java/com/pat/forma/record/FormaDao.kt`
- `app/src/main/java/com/pat/forma/record/FormaDatabase.kt`
- `app/src/main/java/com/pat/forma/questions/QuestionBank.kt`
- `app/src/main/java/com/pat/forma/questions/ExpressionEvaluator.kt`
- `app/src/main/java/com/pat/forma/questions/Grading.kt`

`build.gradle.kts` (root and `app`) were updated to add the KSP and
kotlinx-serialization plugins, plus the Room and kotlinx-serialization-json
dependencies these files need. Not compiled here — no Android SDK or network in
this sandbox, so please run the CI build to confirm.

## Not added: StageScreen.kt and ChapterScreen.kt

These two are held back out of the zip. They were written against
`androidx.compose.material3` (`Card`, `Button`, `LinearProgressIndicator`,
Material `Icons`), but nothing else in this project uses Material3 — every
existing screen (`HomeScreen.kt`, `SubjectScreen.kt`, `LessonScreen.kt`) is
hand-built on Compose Foundation with the custom `Label`, `ProgressBar` and
`PrimaryButton` components already in `Theme.kt`, matching the warm serif
styling in your screenshots. Dropping Material3 screens in as-is would mix two
different visual languages in one app and add a dependency the rest of the
project deliberately doesn't have.

Two ways to resolve it — let me know which, and I'll do it:
1. Rewrite the two screens on Foundation using your existing `Theme.kt`
   components, so they match the rest of FORMA visually.
2. Keep them as Material3 and add the dependency, accepting that they'll look
   different from the rest of the app until a later pass unifies the style.

## Also still true from before

- `Curriculum.kt` in `com.pat.forma.curriculum` is additive — it is not wired
  into `MainActivity`, `SubjectScreen` or `HomeScreen`, which still use the
  existing flat `Subject`/`Topic` model in `com.pat.forma.Curriculum.kt`.
  Migrating navigation onto the new hierarchy is a separate step.
- Objectives and questions for "Describing Motion" still need authoring before
  its chapter assessment can be marked `AVAILABLE` — the validator refuses that
  with an empty objective list.
- Pass marks, time limits, question counts per blueprint, and the exam retake
  policy are still yours to set; nothing here assumes defaults for them.
