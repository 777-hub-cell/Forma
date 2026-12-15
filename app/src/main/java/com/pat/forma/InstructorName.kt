package com.pat.forma

import android.content.Context

/*
 * The name the learner gives their AI instructor (Settings > Your profile > Edit profile).
 * Stored with the rest of the profile on the device. Blank means "not named": the app then
 * says "Your instructor", exactly as before.
 */
object InstructorName {
    const val MAX_LENGTH = 24
    private const val KEY = "instructor_name"

    private fun prefs(context: Context) = context.getSharedPreferences("forma_profile", Context.MODE_PRIVATE)

    /** Cleans what the learner typed: one line, no quotes or brackets, at most [MAX_LENGTH] characters. */
    fun clean(raw: String): String =
        raw.filter { it.isLetterOrDigit() || it == ' ' || it == '-' || it == '\'' || it == '.' }
            .replace(Regex("\\s+"), " ").trim().take(MAX_LENGTH)

    /** The saved name, or an empty string if the learner hasn't chosen one. */
    fun get(context: Context): String = clean(prefs(context).getString(KEY, "").orEmpty())

    fun set(context: Context, name: String) {
        prefs(context).edit().putString(KEY, clean(name)).apply()
    }

    /** "Your instructor" until named. */
    fun title(context: Context): String = get(context).ifBlank { "Your instructor" }

    /** "Ask your instructor" until named, then "Ask Sensei". */
    fun askHint(context: Context): String = get(context).let { if (it.isBlank()) "Ask your instructor" else "Ask $it" }

    /** "Instructor's critique" until named, then "Sensei's critique". */
    fun critiqueTitle(context: Context): String = get(context).let { if (it.isBlank()) "Instructor's critique" else "$it's critique" }

    /** Wording for a sentence: "your instructor" until named, then the name. */
    fun inSentence(context: Context): String = get(context).ifBlank { "your instructor" }

    /** A line for the AI's instructions, or nothing if unnamed. */
    fun promptLine(context: Context): String = get(context).let {
        if (it.isBlank()) "" else "\nThe learner has named you \"$it\". Use that name if you refer to yourself."
    }
}
