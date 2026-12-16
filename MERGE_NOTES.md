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

# Momentum & Collisions chapter (16 December 2026)

Six new lessons in `assets/lessons/` (all `AVAILABLE` in `curriculum/physics.json`, objectives `obj-mom-1` to `obj-mom-6`):

| Lesson id | Title | Prose words | Quiz questions |
|---|---|---|---|
| `what-is-momentum` | What is momentum? | 488 | 9 |
| `change-in-momentum` | Change in momentum | 483 | 7 |
| `impulse-and-force` | Impulse and force | 478 | 7 |
| `conservation-of-momentum` | Conservation of momentum | 525 | 6 |
| `collisions-in-one-dimension` | Collisions in one dimension | 493 | 7 |
| `explosions-and-recoil` | Explosions and recoil | 497 | 7 |

New chapter assessment: `assets/assessments/momentum.json` (12 questions, pass mark 9, same layout as `work-energy.json`).
The chapter's `assessment.status` stays `PLANNED`, matching the other chapters.

Checked with a script (curriculum rules, equation grammar, block ids, answer indexes, every numeric
answer re-computed). Not compiled or run in the app: please run the CI build.

---

# Circular & Rotational Motion chapter, and a longer efficiency lesson (16 December 2026)

Eight new lessons in `assets/lessons/` (all `AVAILABLE` in `curriculum/physics.json`, objectives `obj-rot-1` to `obj-rot-8`):

| Lesson id | Title | Prose words | Quiz questions |
|---|---|---|---|
| `angular-displacement-and-velocity` | Angles and angular velocity | 457 | 7 |
| `period-frequency-and-speed-in-a-circle` | Period, frequency and speed in a circle | 491 | 7 |
| `centripetal-acceleration` | Centripetal acceleration | 456 | 7 |
| `centripetal-force` | Centripetal force | 481 | 8 |
| `angular-acceleration` | Angular acceleration | 471 | 8 |
| `torque` | Torque | 463 | 7 |
| `moment-of-inertia` | Moment of inertia and rotational dynamics | 464 | 7 |
| `angular-momentum-and-rotational-energy` | Angular momentum and rotational energy | 457 | 7 |

New chapter assessment: `assets/assessments/rotation.json` (12 questions, pass mark 9). Chapter assessment status stays `PLANNED`.

Equation cards use the Unicode symbols ω, α, θ and τ directly, because `\omega`, `\alpha` and `\tau` are not in the `simpleMath` allowlist.
Please check on the phone that they render in the serif equation font.

`energy-losses-and-efficiency` now has two new sections (finding the friction force; efficiency from power, with a lamp and a lift motor),
about 600 words of prose and 10 quiz questions. Its later section ids were renumbered (`we7.s3`/`we7.s4` are now `we7.s5`/`we7.s6`).

Checked with a script (curriculum rules, equation grammar, block ids, answer indexes, numeric answers re-computed). Not compiled: please run the CI build.

---

# Gravitation chapter (16 December 2026)

Seven new lessons in `assets/lessons/` (all `AVAILABLE` in `curriculum/physics.json`, objectives `obj-grav-1` to `obj-grav-7`):

| Lesson id | Title | Prose words | Quiz questions |
|---|---|---|---|
| `universal-gravitation` | Newton's law of universal gravitation | 484 | 6 |
| `inverse-square-law` | The inverse-square law | 469 | 7 |
| `gravitational-field-strength` | Gravitational field strength | 474 | 7 |
| `gravity-with-height-and-weightlessness` | Gravity with height and weightlessness | 491 | 6 |
| `circular-orbits` | Circular orbits and orbital speed | 456 | 7 |
| `orbital-period-and-keplers-third-law` | Orbital period and Kepler's third law | 451 | 7 |
| `gravitational-potential-energy-and-escape-speed` | Gravitational potential energy and escape speed | 482 | 6 |

New chapter assessment: `assets/assessments/gravitation.json` (12 questions, pass mark 9). Chapter assessment status stays `PLANNED`.

Constants used throughout: G = 6.67 × 10⁻¹¹ N·m²·kg⁻², Earth M = 5.97 × 10²⁴ kg and R = 6.37 × 10⁶ m.
Equation cards avoid `\sqrt` (squared forms such as v² = G × M / r are used instead) so nothing depends on how `\sqrt` renders.
All Physics chapters now have lessons; Biology is still empty.

Checked with a script (curriculum rules, equation grammar, block ids, answer indexes, numeric answers re-computed). Not compiled: please run the CI build.
