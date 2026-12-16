package com.pat.forma

import android.content.Context

/** What was studied and when, so reminders have something real to go on. */
internal object StudyLog {
    private fun p(c: Context) = c.getSharedPreferences("forma_log", Context.MODE_PRIVATE)
    private fun today() = System.currentTimeMillis() / 86_400_000L
    fun started(c: Context, id: String) = p(c).edit().putLong("start_$id", today()).putString("last_lesson", id).apply()
    fun lastLesson(c: Context): String? = p(c).getString("last_lesson", null)
    fun completed(c: Context, id: String) = p(c).edit().putLong("done_$id", today()).apply()
    fun practised(c: Context) = p(c).edit().putLong("practice", today()).apply()

    /** The most useful reminder for today, or null if nothing is due. */
    fun message(c: Context): String? {
        val all = p(c).all
        val done = all.keys.filter { it.startsWith("done_") }
        if (ReminderPrefs.revision(c) && done.any { today() - (all[it] as Long) in listOf(1L, 3L, 7L) })
            return "A lesson is due for revision."
        if (ReminderPrefs.unfinished(c) && all.keys.any { it.startsWith("start_") && "done_" + it.drop(6) !in all })
            return "You have an unfinished lesson."
        val last = all["practice"] as? Long
        if (ReminderPrefs.practice(c) && last != null && today() - last >= 3)
            return "You haven't practised in ${today() - last} days."
        return if (ReminderPrefs.daily(c)) "A few quiet minutes with FORMA keeps your progress moving." else null
    }
}
