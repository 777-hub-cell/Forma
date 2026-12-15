package com.pat.forma

import android.content.Context
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser
import org.json.JSONObject

/** One hiragana character with how it sounds. Authored content, not generated. */
class Kana(val char: String, val romaji: String, val hint: String)

val vowelKana = listOf(
    Kana("あ", "a", "Like the ‘a’ in father"),
    Kana("い", "i", "Like the ‘ee’ in see"),
    Kana("う", "u", "A short, soft ‘oo’ sound"),
    Kana("え", "e", "Like the ‘e’ in met"),
    Kana("お", "o", "Like the ‘o’ in more")
)

/** A lesson in the Japanese course. The id is permanent: lesson completions are stored against it. */
class JaLesson(
    val id: String,
    val number: String,
    val title: String,
    val tag: String,
    val courseNote: String,
    val summary: String
)

val japaneseFoundations = listOf(
    JaLesson(
        "ja-sounds", "1.1", "Japanese sounds", "LISTENING & PRONUNCIATION",
        "Listening and pronunciation", "Hear the five vowel sounds and tell them apart."
    ),
    JaLesson(
        "ja-hiragana-vowels", "1.2", "Meet Hiragana", "READING & WRITING",
        "Reading and writing", "Your first five Japanese characters."
    ),
    JaLesson(
        "ja-introducing", "1.3", "Introducing yourself", "SPEAKING",
        "Build and speak your own sentences", "Greet someone, say your name and have a first conversation."
    )
)

class JaUnit(val number: String, val title: String, val summary: String, val lessons: List<JaLesson>)

/** Only unit 01 has lessons. The others are planned: no invented lesson titles. */
val japaneseUnits = listOf(
    JaUnit("01", "Foundations", "Sounds, writing systems and essential expressions.", japaneseFoundations),
    JaUnit(
        "02", "Everyday communication",
        "Questions, conversations, everyday situations and expressing your thoughts.", emptyList()
    ),
    JaUnit(
        "03", "Building fluency",
        "Longer conversations, stories, opinions and more natural expression.", emptyList()
    )
)

/** Name shown in the academic records for a completed lesson id. */
internal fun lessonTitle(id: String): String = when (id) {
    "motion" -> "What is motion?"
    "position" -> "Position and reference points"
    "distance" -> "Distance and displacement"
    "speed" -> "Speed"
    "velocity" -> "Velocity"
    "motion-graphs" -> "Motion graphs"
    "acceleration-intro" -> "What is acceleration?"
    "calculating-acceleration" -> "Calculating uniform acceleration"
    "sign-of-acceleration" -> "Positive and negative acceleration"
    "acceleration-graphs" -> "Acceleration in motion graphs"
    "free-fall-acceleration" -> "Acceleration due to gravity"
    else -> japaneseFoundations.firstOrNull { it.id == id }?.title ?: id
}

/** Real-life situations the learner can pick for a free conversation. */
class Situation(val title: String, val brief: String)

val situations = listOf(
    Situation("Meeting someone", "Two people meet for the first time and introduce themselves."),
    Situation("Ordering food", "The learner is at a restaurant and the partner is the waiter."),
    Situation("Shopping", "The learner is in a shop and the partner is the shop assistant."),
    Situation("Asking directions", "The learner is lost and asks the partner, a passer-by, for directions."),
    Situation("Talking about interests", "Two people chat about hobbies and things they like."),
    Situation("Anything you like", "An open, relaxed chat. Let the learner choose the topic.")
)

/**
 * Stroke paths for the five vowel characters, in stroke order, on KanjiVG's 109 x 109 grid.
 * KanjiVG is (c) Ulrich Apel, licensed CC BY-SA 3.0: http://kanjivg.tagaini.net
 */
internal object Hiragana {
    private var cache: Map<String, List<Path>>? = null

    fun strokes(context: Context, char: String): List<Path> {
        val loaded = cache ?: load(context).also { cache = it }
        return loaded[char].orEmpty()
    }

    private fun load(context: Context): Map<String, List<Path>> {
        val text = context.assets.open("languages/hiragana_vowels.json").bufferedReader().use { it.readText() }
        val chars = JSONObject(text).getJSONObject("characters")
        val out = HashMap<String, List<Path>>()
        for (key in chars.keys()) {
            val array = chars.getJSONArray(key)
            out[key] = List(array.length()) { PathParser().parsePathString(array.getString(it)).toPath() }
        }
        return out
    }
}
