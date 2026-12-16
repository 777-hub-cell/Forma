# Merge notes: Equations of Motion chapter

Added
- `assets/lessons/`: 8 lessons (uniform-acceleration-and-signs, velocity-time-equation,
  displacement-average-velocity, displacement-time-equation, velocity-displacement-equation,
  choosing-and-combining-equations, vertical-motion-and-free-fall, motion-equations-and-graphs)
- `assets/assessments/equations-of-motion.json` (12 questions, pass mark 9, all 8 objectives covered)
- `assets/curriculum/physics.json`: the `equations-of-motion` stub now has its 8 objectives and
  8 AVAILABLE lessons (planned = 8).

Fixed
- Prose, options and captions used raw LaTeX (`\Delta`, `\times`, `^2`), which only the equation
  block renders. They now use plain Unicode (Δ, ×, ²). Equation `latex` fields are unchanged and
  stay inside the `simpleMath` grammar.
- Assessment question text and hints used "x" for multiplication and `^2`; now × and ².
- Numeric tolerance changed from 0.1% to 1% relative, matching the content spec, so 44 is accepted
  for 44.1 m.
- Difficulty: q-eom-11 and q-eom-12 were "hard" but mirror lesson worked examples; now "medium".
- `unit-conversions.json`: caption showed a literal `10^3`; now `10³`.

Expanded (thin lessons)
- displacement-average-velocity: v_av equations, plus a worked example where velocity changes sign.
- choosing-and-combining-equations: all four equations as cards, a "find the missing variable" section, a two-step worked example.
- vertical-motion-and-free-fall: free-fall forms of the three equations, plus max-height and time-of-flight examples.
- motion-equations-and-graphs: x-t gradient equation, straight lines vs curves, trapezium-area example.

Left as is
- `chapter.assessment.status` stays PLANNED, like the other chapters that already have assessment
  files, because no screen loads assessment files yet.

## Also added: Newton's Laws chapter (lessons only)
- 8 lessons in `assets/lessons/`: forces-and-free-body-diagrams, newtons-first-law, newtons-second-law,
  weight-mass-and-normal-force, newtons-third-law, friction, applying-the-second-law-in-one-dimension,
  inclined-planes-and-components.
- `physics.json`: `newtons-laws` now has objectives obj-nl-1..8 and 8 AVAILABLE lessons (planned = 8).
  Assessment: `assets/assessments/newtons-laws.json` (12 questions: 5 conceptual + 7 calculation, pass mark 9, all 8 objectives covered). Status stays PLANNED like the other chapters.

## Also added: Work, Energy & Power chapter
- 7 lessons: work-done-by-a-force, kinetic-energy, work-energy-theorem, gravitational-potential-energy,
  conservation-of-mechanical-energy, power, energy-losses-and-efficiency.
- `physics.json`: `work-energy` has objectives obj-we-1..7 and 7 AVAILABLE lessons (planned = 7).
- `assets/assessments/work-energy.json`: 12 questions (5 conceptual + 7 calculation), pass mark 9,
  all 7 objectives covered. Assessment status stays PLANNED like the other chapters.
- Expanded kinetic-energy (comparison, km/h conversion, stopping distance), gravitational-potential-energy
  (ramps, work lifting, reference levels) and power (stairs, truck, W = P × t, kilowatt-hours).
