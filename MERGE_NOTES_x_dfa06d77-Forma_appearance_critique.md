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


---

# Languages screens (added 12 December 2026)

Built from your 13 screenshots, using the latest version of each design (the earlier
four-skills Japanese screen was replaced by the continuous-path one you moved to, and
the "learn the letters first" correction is applied). Everything is Compose Foundation
with the existing `Theme.kt` components, so it matches the rest of FORMA.

**Not compiled.** There is no Android SDK or Maven access in the sandbox, so I could only
check that every file parses and that no names clash. Please run the CI build; if it fails,
send me the first error and I'll fix it.

## Screens and routes

| Route | Screen | File |
|---|---|---|
| `languages` | Languages library (Japanese; French shown as "coming soon") | `LanguagesScreen.kt` |
| `japanese` | Japanese course: continue card, Foundations path, AI partner | `LanguagesScreen.kt` |
| `jalesson/{id}` | Lessons 1.1 Japanese sounds, 1.2 Meet Hiragana, 1.3 Introducing yourself | `JapaneseLessons.kt` |
| `kana/{index}` | Character page: stroke-order animation, writing pad, Previous/Next | `JapaneseLessons.kt` |
| `talk` | Conversation practice: pick a situation, plus saved conversations | `LanguagesScreen.kt` |
| `conversation/{id}` | A saved or new conversation | `ConversationUi.kt` |

Home: the "My Notebook" card is replaced by "Languages" (your spec removed Notebook).
Biology and Practice cards are still missing from Home.

## What is real, and what is not

- Stroke order uses real KanjiVG data (CC BY-SA 3.0, credited on the character page and in
  `assets/languages/hiragana_vowels.json`), not placeholders.
- The writing pad is a real drawing surface. It does not mark handwriting.
- "Listen" buttons use Android text-to-speech. They need a Japanese voice installed on the
  phone and say so if it is missing.
- The mic uses the phone's speech recogniser and shows the text it heard. It cannot judge
  pronunciation, and the screen says so.
- The recognition quizzes are deterministic and local. They are not saved or counted.
- Conversations use DeepSeek via the existing key and the same daily limit, and are saved
  on the phone. Without a key the screen shows the key card.
- Lesson completion uses the existing "Mark lesson complete" record. The course screen only
  shows ticks and counts for lessons that have really been marked complete.
- Unit 02 and 03 have no lessons, so they are shown as "Coming soon" rows with no invented titles.

## Left out on purpose

- The "installed offline" language-pack line and the filter icon (no offline support is
  claimed in the spec, and the icon had no destination).
- French course screens (not designed yet).
- "Save conversation" bookmark (conversations already save automatically).
- Long-press "Ask about this" on Japanese blocks. The floating instructor is there.

## Small edits to existing files

`Instructor.kt` (made `Usage`, `post`, `message`, `MODEL`, `MAX_REPLY_TOKENS` internal),
`LessonScreen.kt` (`InstructorPanel`, `KeyCard` internal), `LessonContent.kt`
(`CompleteButton` internal), `RecordScreens.kt` (lesson names), `Icons.kt` (new icons),
`HomeScreen.kt`, `MainActivity.kt`, `AndroidManifest.xml` (`<queries>` for speech),
`app/build.gradle.kts` (animation-core).

---

# Practice screens (added 12 December 2026)

Built from your two Practice screenshots: the setup screen and the active-session screen.
Same caveat as before: **not compiled here** (no Android SDK or Maven in the sandbox), only
checked for syntax. Please run the CI build.

| Route | Screen | File |
|---|---|---|
| `practice` | Setup: subject, scope, difficulty, Generate exercises | `PracticeScreen.kt` |
| `practice/session/{id}` | Active session, then a results summary | `PracticeSession.kt` |

Home now has a Practice card (Biology is still missing, so the grid has five cards).

## How it works

- "Generate exercises" asks DeepSeek for 10 exercises (two requests of 5, each counting against
  the daily limit) written only from the lesson text in the chosen scope.
- For calculations, FORMA owns the numbers. Every value is a named parameter that FORMA fills
  in, and the correct answer is computed by the safe `ExpressionEvaluator`, never taken from the
  model. Grading uses the existing `Grading.grade`. Anything that fails validation is dropped.
- Multiple-choice answers do come from the model, so the screen says exercises are generated.
- Each session is a real `SessionEntity` (kind PRACTICE) with an `ItemEntity` per question
  (snapshot, response, marks, hints used, time spent). Handwritten photos are copied to
  app storage and saved as `AttachmentEntity` rows (supporting evidence, never marked).
- The session is read from the database, so rotating the phone or an interruption loses nothing.
  An interrupted session shows a "Resume your session" card on the setup screen.
- "End session" (and Back) closes the session with what you actually answered. A session with
  no answers is deleted rather than saved as an empty record.
- Practice history now shows "N of M correct" per session instead of just the status.

## Honest limits

- Only Physics has lessons, and only "What is motion?" is available, so today "Everything I've
  learned" needs that lesson marked complete, and Mathematics shows an empty state.
- "My weak areas" is disabled until there is mastery evidence (nothing writes it yet).
- Generated exercises have no objective IDs, so they don't feed mastery yet.
- The setup screenshot's gear icon is left out (your spec puts Settings on Home only).
- "Change difficulty mid-session" and "request another question" aren't built.

---

# Biology (added 12 December 2026)

Home now shows all six destinations in your spec's order: Mathematics, Physics, Biology,
Languages, Drawing, Practice. Biology opens the same subject screen as Mathematics and Physics.
Its stages, chapters and lessons are not designed yet, so none are invented: the Learning path is
empty, progress says "Coming soon", and there is no Begin button. Biology isn't in the Practice
subject list yet because it has no lessons to practise.


---

# Drawing screens (added 13 December 2026)

Built from your eight Drawing screenshots, using the latest version of each design: the
"Learn to draw" home screen (not the earlier "Explore the curriculum" list) and the
"Learn to See" Foundations screen. Same caveat as before: **not compiled here** (no Android SDK
or Maven in the sandbox), only checked for balanced syntax and name clashes. Please run the CI build.

| Route | Screen | File |
|---|---|---|
| `drawing` | Drawing home: journey, two ways to create, the principle | `DrawingScreens.kt` |
| `drawing/foundations` | Foundations, stage 01: progress, six-lesson path, tools | `DrawingScreens.kt` |

Home's Drawing card now opens `drawing`. New files: `DrawingScreens.kt`, `DrawingData.kt`,
`DrawingArt.kt`. Small edits: `Icons.kt` (Eye, Sun, Person, Lock, Square, Frame, and a `filled`
option on `SvgIcon` for the solid square), `HomeScreen.kt`, `MainActivity.kt`.

## What is real, and what is not

- The pictures in your screenshots are other people's photos and artwork (credited in the
  screenshots), so they are not used. Every picture is drawn in code (`DrawingArt.kt`): a sphere,
  cube and cylinder study, an apple with construction guides, a sketchbook page, paper and pencil,
  and a tablet with a stylus. They are placeholders you can swap for your own artwork later.
- Only "Learn to see" opens. "Understand form", "Understand light" and "Draw the world" show
  "Coming soon" with no chevron, because there is no screen behind them yet.
- None of the six Foundations lessons is written. The path unlocks one lesson at a time from real
  lesson completions (ids `dr-observation`, `dr-lines`, `dr-shapes`, `dr-forms`, `dr-proportion`,
  `dr-contour`), so today it always shows 0 / 6, "Start here" on lesson 01, "Up next" on 02 and
  "Locked" on the rest. Tapping lesson 01 or "Start first lesson" shows a short "still being
  written" message instead of opening anything.
- The six lessons are a proposed opening sequence, not the full Drawing curriculum.
- Icon colour is the app's coral-brown on the existing soft tile, not the slightly different brown
  in the mock-ups, so it matches the other subjects.

## Drawing review (added 13 December 2026)

| Route | Screen | File |
|---|---|---|
| `drawing/review` | Review workspace: upload, what to review | `DrawingReview.kt` |
| `drawing/reviewed/{file}?focus=` | Your uploaded drawing | `DrawingReview.kt` |

Reached from a new "Review your work" button on the Drawing home screen (not in your mock-ups; without it
there was no way in). **Not compiled.**

- Upload is real: the phone's image chooser, then the image is copied into app storage and shown.
  "Take a photo" is not a separate button; the chooser offers a camera on most phones.
- The six "What would you like reviewed?" tiles are real toggles and are passed to the next screen.
- **The critique is real** (`DrawingCritique.kt`): the image (downscaled, JPEG) goes to DeepSeek's
  vision model (`deepseek-flash`, per api-docs.deepseek.com/guides/vision) and the answer is shown as
  "What you did well / What needs improvement / How to improve". It counts against the daily limit, uses
  the saved key (key card shown if none) and is saved next to the image so reopening costs nothing.
  It is an AI opinion and the screen says so. The vision request is untested against the live API.
- "Ask your instructor" is shown as "Coming soon". Uploads are not listed anywhere yet (no history).
- The sample drawing in your screenshot is someone else's work, so it is not used.


## Appearance and text size (13 December 2026)

- Settings now has one **Appearance** row (replacing the separate Theme and Accent colour rows). It opens
  `Appearance.kt`: Theme (Light; Dark is shown as "Coming soon"), Accent colour (5 choices, real and saved) and
  Text size (Standard / Large / Largest, real and saved).
- Text is bigger by default: every `Label` is scaled 1.15x (Large), and the grey `Muted` colour is darker for contrast.
  Anything not drawn through `Label` (text fields, equations) is unchanged.
- `Coral` and `CoralText` now follow the chosen accent, so the whole app recolours at once.
