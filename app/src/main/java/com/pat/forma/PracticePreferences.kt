package com.pat.forma

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

/*
 * Settings > Practice preferences. These shape ordinary Practice sessions only; chapter
 * assessments and stage examinations are not affected by anything here.
 *
 * Wired: default difficulty, session length, mixed question types, progressive ordering,
 * challenge questions, immediate feedback, hints, timed practice, revisiting missed questions.
 * Saved but not wired yet: instructor assistance (Practice has no instructor button yet).
 */
internal object PracticePrefs {
    val difficulties = listOf(
        PrefOption("easy", "Easy"), PrefOption("balanced", "Balanced"), PrefOption("challenging", "Challenging")
    )
    val lengths = listOf(5, 10, 15, 20).map { PrefOption(it.toString(), "$it questions") }

    fun difficulty(c: Context) = PrefStore.text(c, "prac_difficulty", "balanced")

    /** The value the Practice setup screen and generator use: easy, mixed or hard. */
    fun sessionDifficulty(c: Context): String = when (difficulty(c)) {
        "easy" -> "easy"
        "challenging" -> "hard"
        else -> "mixed"
    }

    fun length(c: Context) = PrefStore.number(c, "prac_length", 10).coerceIn(5, 20)
    fun mixedTypes(c: Context) = PrefStore.flag(c, "prac_mixed", true)
    fun progressive(c: Context) = PrefStore.flag(c, "prac_progressive", true)
    fun challenge(c: Context) = PrefStore.flag(c, "prac_challenge", true)
    fun immediateFeedback(c: Context) = PrefStore.flag(c, "prac_feedback", true)
    fun hints(c: Context) = PrefStore.flag(c, "prac_hints", true)
    fun instructorHelp(c: Context) = PrefStore.flag(c, "prac_instructor", true)
    fun timed(c: Context) = PrefStore.flag(c, "prac_timed", true)
    fun revisit(c: Context) = PrefStore.flag(c, "prac_revisit", true)
}

@Composable
fun PracticePreferencesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var difficulty by remember { mutableStateOf(PracticePrefs.difficulty(context)) }
    var length by remember { mutableStateOf(PracticePrefs.length(context).toString()) }
    var mixed by remember { mutableStateOf(PracticePrefs.mixedTypes(context)) }
    var progressive by remember { mutableStateOf(PracticePrefs.progressive(context)) }
    var challenge by remember { mutableStateOf(PracticePrefs.challenge(context)) }
    var feedback by remember { mutableStateOf(PracticePrefs.immediateFeedback(context)) }
    var hints by remember { mutableStateOf(PracticePrefs.hints(context)) }
    var help by remember { mutableStateOf(PracticePrefs.instructorHelp(context)) }
    var timed by remember { mutableStateOf(PracticePrefs.timed(context)) }
    var revisit by remember { mutableStateOf(PracticePrefs.revisit(context)) }

    PrefPage("Practice preferences", "Customise your exercises, challenges and feedback.", onBack) {
        PrefHeading("Difficulty")
        Label("Default difficulty", 16)
        PrefSegmented(PracticePrefs.difficulties, difficulty) {
            difficulty = it; PrefStore.setText(context, "prac_difficulty", it)
        }
        Label("You can still change difficulty for individual practice sessions.", 12, Muted)
        Rule()

        PrefHeading("Question experience")
        PrefToggle("Mixed question types", "Combine calculations, multiple choice, written answers and more.", mixed) {
            mixed = it; PrefStore.setFlag(context, "prac_mixed", it)
        }
        Rule()
        PrefToggle("Progressive difficulty", "Increase difficulty as you demonstrate understanding.", progressive) {
            progressive = it; PrefStore.setFlag(context, "prac_progressive", it)
        }
        Rule()
        PrefToggle("Challenge questions", "Include demanding problems beyond routine exercises.", challenge) {
            challenge = it; PrefStore.setFlag(context, "prac_challenge", it)
        }
        Rule()

        PrefHeading("Feedback and assistance")
        PrefToggle("Immediate feedback", "Explain answers after each question.", feedback) {
            feedback = it; PrefStore.setFlag(context, "prac_feedback", it)
        }
        Rule()
        PrefToggle("Hints", "Allow hints when you get stuck.", hints) {
            hints = it; PrefStore.setFlag(context, "prac_hints", it)
        }
        Rule()
        PrefToggle("Instructor assistance", "Ask the AI instructor about a question.", help) {
            help = it; PrefStore.setFlag(context, "prac_instructor", it)
        }
        Rule()

        PrefHeading("Practice sessions")
        PrefSelect("Default session length", "Number of questions per session.", PracticePrefs.lengths, length) {
            length = it; PrefStore.setNumber(context, "prac_length", it.toInt())
        }
        Rule()
        PrefToggle("Timed practice", "Enable optional time limits for challenges.", timed) {
            timed = it; PrefStore.setFlag(context, "prac_timed", it)
        }
        Rule()
        PrefToggle("Revisit incorrect answers", "Include previously missed questions in future practice.", revisit) {
            revisit = it; PrefStore.setFlag(context, "prac_revisit", it)
        }

        Label(
            "These apply to ordinary practice sessions only. Chapter assessments and stage examinations " +
                "follow their own fixed rules and are never changed by these settings.",
            12, Muted
        )
    }
}
