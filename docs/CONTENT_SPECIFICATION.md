# FORMA Content Specification & Textbook Registry Contract

## Core Principle
Textbooks determine **what** is taught (scope, definitions, sign conventions, worked examples). FORMA determines **how** it is taught (block structure, interactive diagrams, safe LaTeX, parameterized practice).

---

## 1. Curriculum Manifest (`app/src/main/assets/curriculum/<subjectId>.json`)
Parsed by `com.pat.forma.curriculum.CurriculumLoader` and verified by `CurriculumValidator`.

- **Hierarchy:** `Subject -> Stage -> Chapter -> LessonEntry`
- **Global ID Uniqueness:** Every `subject.id`, `stage.id`, `chapter.id`, and `lesson.id` must be globally unique across the entire curriculum, permanent, and never derived from list position.
- **Asset Mapping Rule:**
  - Every lesson with `"status": "AVAILABLE"` MUST have a matching file at `assets/lessons/<lesson.id>.json`.
  - Any file in `assets/lessons/` not referenced by a chapter fails orphan validation.
  - Any lesson with `"status": "PLANNED"` must NOT have an existing file in `assets/lessons/`.
- **Assessment & Exam Gates:**
  - `chapter.assessment.status` may only be `"AVAILABLE"` if `chapter.objectives` is non-empty.
  - `stage.exam.status` may only be `"AVAILABLE"` when all chapters in that stage have zero coming-soon lessons.
  - `chapter.planned` (if present) must be `>= chapter.lessons.size`.

---

## 2. Lesson Schema (`app/src/main/assets/lessons/<lessonId>.json`)
Parsed in two passes by `loadLesson()` in `com.pat.forma.Lesson.kt`.

- **Top-Level Fields:** `id` (matches filename), `title`, `stage`, `blocks` (list of block objects with unique `id` and `type`).
- **Supported Block Types:**
  1. `section`: `{ "id", "type": "section", "text" }` — 22sp heading (does not expand `{placeholders}`).
  2. `text`: `{ "id", "type": "text", "text" }` — 16sp prose (expands `{blockId.prop}` placeholders).
  3. `journey`: `{ "id", "type": "journey", "forward", "back" }` — 1D path diagram (`forward > 0`, `back >= 0`, both `<= 1,000,000`). Exposes `{id.forward}`, `{id.back}`, `{id.finish}`, `{id.distance}`.
  4. `vector_components`: `{ "id", "type": "vector_components", "magnitude", "angle", "unit"?, "interactive"? }` — 2D vector decomposition (`0 < magnitude <= 1,000,000`, `angle` in `0..90` deg, `unit.length <= 8` matching `[A-Za-z0-9/·°^ ]`). Exposes `{id.magnitude}`, `{id.angle}`, `{id.fx}`, `{id.fy}`.
  5. `equation`: `{ "id", "type": "equation", "latex", "caption"? }` — centered serif math card (`latex.length <= 120`, `caption.length <= 200`).
  6. `exercise`: `{ "id", "type": "exercise", "question", "options", "answer", "right", "wrong" }` — inline MCQ (`answer` is 0-based index; shuffled deterministically by `blockId.hashCode()`).

---

## 3. Supported Equation Grammar (`simpleMath` in `Visuals.kt`)
`loadLesson()` rejects any equation containing commands outside the `simpleMath` allowlist:
- **Allowed LaTeX Commands:** `\theta`, `\Delta`, `\times`, `\cdot`, `\pm`, `\approx`, `\circ`, `\sqrt`, `\sin`, `\cos`, `\tan`, `\,`
- **Allowed Scripts & Grouping:** `{...}`, `_x`, `_{av}`, `^2`, `^{-1}`, plus standard ASCII/Unicode math characters.
- **Forbidden:** `\frac`, `\vec`, `\left`, `\right`, `\text`, `\mathrm`, `$$`.

---

## 4. Practice & Assessment Engine Contract (`PracticeGenerator.kt`, `QuestionBank.kt`, `Grading.kt`)
- Dynamic practice sessions extract lesson prose and `quote` strings from `AVAILABLE` lessons in scope and require every generated question to be strictly answerable from that lesson text alone.
- `numeric` questions bind named variables in `params` (`[a-z][a-z0-9_]{0,15}`, finite, `|val| <= 1e9`), evaluate `answer_expression` (`+ - * / ^`, parentheses, unary `-`, `sqrt`, `sin`, `cos`, `tan`, `abs` in radians), forbid `{answer}` in `prompt`, and grade with `1%` relative tolerance.
- `multiple_choice` questions require 3–4 distinct plain-text options (no markdown or LaTeX).

---

## 5. Physics Academic Scope & Guardrails
To maintain consistent mathematical rigor and instructional clarity across all lessons, assessments, AI explanations, and generated practice items:

- **Curriculum Baseline:** Core Physics content aligns with *Siyavula Everything Science: Physical Sciences (Grades 10–12)* (`foundations`, linear `mechanics`, `waves`, `electromagnetism`, and `matter`), extending up to an **AP Physics 1 / introductory algebra-based university boundary** for rotational dynamics (`angular-acceleration`, `torque`, `moment-of-inertia`, `angular-momentum-and-rotational-energy`).
- **Stage & Chapter Level Mapping:**
  - `foundations` (`measurement-and-units`): Grade 10
  - `mechanics` (`describing-motion`, `acceleration`, `equations-of-motion`): Grade 10
  - `mechanics` (`newtons-laws`, `work-energy`, `momentum`): Grades 10–11
  - `mechanics` (`gravitation` and circular motion lessons `angular-displacement-and-velocity` through `centripetal-force`): Grades 11–12
  - `mechanics` (rotational dynamics lessons `angular-acceleration` through `angular-momentum-and-rotational-energy`): AP Physics 1 / introductory university level
  - Unbuilt Grade 11–12 stages (`waves`, `electromagnetism`, `matter`): Planned to complete the Siyavula Grades 10–12 sequence.
- **Strict No-Calculus Rule:** All derivations, explanations, and practice problems MUST be strictly algebra- and trigonometry-based. Never use derivatives ($dx/dt$, $dv/dt$, $d\omega/dt$), integrals ($\int$), or differential equations. Express rates of change using finite differences ($\Delta x / \Delta t$, $\Delta v / \Delta t$, $\Delta L / \Delta t$).
- **Vector Constraint (1D & Simple 2D Components Only):** Vectors are restricted to signed 1D quantities along a line or 2D decomposition into perpendicular components ($A_x = A\cos\theta$, $A_y = A\sin\theta$) using standard trigonometry. Never introduce 3D vector notation, unit-vector basis notation ($\hat{i}, \hat{j}, \hat{k}$), dot products ($\vec{A} \cdot \vec{B}$), or cross products ($\vec{r} \times \vec{F}$); write torque magnitude algebraically as $\tau = rF\sin\theta$ or $\tau = r_{\perp}F$.
