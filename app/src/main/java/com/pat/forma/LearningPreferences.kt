package com.pat.forma

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

/*
 * Settings > Learning preferences.
 *
 * What is real: every choice is saved, and each one is written into the instructor's instructions
 * (lesson instructor, Japanese instructor, drawing critique), so answers change with them.
 * "Visual explanations" off also drops any visual the instructor sends.
 * What is not: the written lessons themselves are fixed text and do not change.
 */
internal object LearningPrefs {
    val approaches = listOf(
        PrefOption("conceptual", "Concept-first", "Ideas and intuition before formulas"),
        PrefOption("balanced", "Balanced", "Ideas and methods together"),
        PrefOption("practical", "Method-first", "Methods and examples before theory")
    )
    val depths = listOf(
        PrefOption("brief", "Brief", "Short, to the point"),
        PrefOption("standard", "Standard", "A clear explanation"),
        PrefOption("detailed", "Detailed", "The reasoning shown in full")
    )
    val paces = listOf(
        PrefOption("steady", "Steady", "One new idea at a time"),
        PrefOption("self", "Self-paced", "You decide when to move on"),
        PrefOption("fast", "Faster", "New topics introduced quickly")
    )
    val corrections = listOf(
        PrefOption("gentle", "Gentle", "What you got right first, then the fix"),
        PrefOption("direct", "Direct & constructive", "Says what is wrong and how to fix it"),
        PrefOption("brief", "Brief", "Just the correction")
    )

    fun approach(c: Context) = PrefStore.text(c, "learn_approach", "balanced")
    fun depth(c: Context) = PrefStore.text(c, "learn_depth", "detailed")
    fun pace(c: Context) = PrefStore.text(c, "learn_pace", "self")
    fun correction(c: Context) = PrefStore.text(c, "learn_correction", "direct")
    fun workedExamples(c: Context) = PrefStore.flag(c, "learn_worked", true)
    fun visuals(c: Context) = PrefStore.flag(c, "learn_visuals", true)
    fun mathDetail(c: Context) = PrefStore.flag(c, "learn_math", true)
    fun askAutomatically(c: Context) = PrefStore.flag(c, "learn_auto_ask", false)

    /** How the instructor handles a mistake, as one line for its instructions. */
    fun correctionLine(c: Context): String = when (correction(c)) {
        "gentle" -> "When the learner makes a mistake, be gentle: say what they got right first, then guide them to the fix."
        "brief" -> "When the learner makes a mistake, state the correction in one or two sentences, without extra commentary."
        else -> "When the learner makes a mistake, say so directly and constructively, and show how to fix it."
    }

    /** The learner's teaching style, as a block to add to the instructor's instructions. */
    fun promptLines(c: Context): String {
        val lines = ArrayList<String>()
        lines += when (approach(c)) {
            "conceptual" -> "Start from the idea and the intuition; bring in formulas once the idea is clear."
            "practical" -> "Start from the method and a concrete example; give the theory after the learner has seen it work."
            else -> "Balance the idea and the method: explain why, then show how."
        }
        lines += when (depth(c)) {
            "brief" -> "Keep the answer short: under about 70 words."
            "standard" -> "Keep the answer under about 150 words."
            else -> "Explain in depth and show the reasoning, but stay under about 250 words."
        }
        lines += when (pace(c)) {
            "steady" -> "Introduce one new idea at a time, and check understanding before adding more."
            "fast" -> "The learner wants to move quickly: introduce new ideas promptly and skip repetition."
            else -> "Let the learner set the pace; do not rush ahead of what they asked."
        }
        lines += if (workedExamples(c)) "Where a method is involved, include a short worked example, step by step."
        else "Do not include worked examples unless the learner asks for one."
        lines += if (visuals(c)) "Prefer a visual where one helps."
        else "Do not use visuals: leave \"visuals\" as an empty list."
        lines += if (mathDetail(c)) "Show derivations and intermediate steps."
        else "Give results and key steps only; skip full derivations."
        lines += correctionLine(c)
        return "\nTEACHING STYLE (chosen by the learner):\n" + lines.joinToString("\n") { "- $it" }
    }
}

@Composable
fun LearningPreferencesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var approach by remember { mutableStateOf(LearningPrefs.approach(context)) }
    var depth by remember { mutableStateOf(LearningPrefs.depth(context)) }
    var pace by remember { mutableStateOf(LearningPrefs.pace(context)) }
    var worked by remember { mutableStateOf(LearningPrefs.workedExamples(context)) }
    var visuals by remember { mutableStateOf(LearningPrefs.visuals(context)) }
    var math by remember { mutableStateOf(LearningPrefs.mathDetail(context)) }
    var correction by remember { mutableStateOf(LearningPrefs.correction(context)) }
    var auto by remember { mutableStateOf(LearningPrefs.askAutomatically(context)) }

    PrefPage("Learning preferences", "Shape how FORMA teaches you and how you experience your lessons.", onBack) {
        PrefHeading("Learning experience")
        PrefSelect("Teaching approach", "How explanations are presented", LearningPrefs.approaches, approach) {
            approach = it; PrefStore.setText(context, "learn_approach", it)
        }
        Rule()
        PrefSelect("Explanation depth", "How deeply concepts are explained", LearningPrefs.depths, depth) {
            depth = it; PrefStore.setText(context, "learn_depth", it)
        }
        Rule()
        PrefSelect("Learning pace", "How quickly new topics are introduced", LearningPrefs.paces, pace) {
            pace = it; PrefStore.setText(context, "learn_pace", it)
        }
        Rule()

        PrefHeading("Lesson presentation")
        PrefToggle("Worked examples", "Include step-by-step demonstrations", worked) {
            worked = it; PrefStore.setFlag(context, "learn_worked", it)
        }
        Rule()
        PrefToggle("Visual explanations", "Diagrams and visual demonstrations", visuals) {
            visuals = it; PrefStore.setFlag(context, "learn_visuals", it)
        }
        Rule()
        PrefToggle("Mathematical detail", "Show derivations and intermediate steps", math) {
            math = it; PrefStore.setFlag(context, "learn_math", it)
        }
        Rule()

        PrefHeading("Instructor preferences")
        PrefSelect("Correction style", "How the instructor handles mistakes", LearningPrefs.corrections, correction) {
            correction = it; PrefStore.setText(context, "learn_correction", it)
        }
        Rule()
        PrefToggle("Ask instructor automatically", "Offer help when you appear to be having difficulty", auto) {
            auto = it; PrefStore.setFlag(context, "learn_auto_ask", it)
        }

        Label(
            "These choices shape how your instructor answers. The written lessons stay the same. " +
                "They don't change practice sessions, chapter assessments or stage examinations.",
            12, Muted
        )
    }
}
