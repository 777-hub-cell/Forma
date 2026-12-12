package com.pat.forma.curriculum

/**
 * Progress is always derived, never stored as a typed percentage.
 *
 * Rule: progress = completed ÷ available, never ÷ planned. A student can reach 100%
 * of everything currently available without waiting for unwritten lessons. Planned
 * and coming-soon counts are reported alongside progress, never folded into it.
 */
object Progress {

    data class ChapterProgress(
        val planned: Int,
        val available: Int,
        val completed: Int,
        val comingSoon: Int,
        /** Null means "nothing available yet" — show "Coming soon", never 0%. */
        val percent: Float?
    )

    data class StageProgress(
        val planned: Int,
        val available: Int,
        val completed: Int,
        val comingSoon: Int,
        val percent: Float?
    )

    fun chapter(chapter: Chapter, completedLessonIds: Set<String>): ChapterProgress {
        val available = chapter.availableCount
        val completed = chapter.availableLessons.count { it.id in completedLessonIds }
        val planned = chapter.plannedCount
        val comingSoon = chapter.comingSoonCount
        val percent = if (available == 0) null else completed.toFloat() / available.toFloat()
        return ChapterProgress(planned, available, completed, comingSoon, percent)
    }

    fun stage(stage: Stage, completedLessonIds: Set<String>): StageProgress {
        var planned = 0
        var available = 0
        var completed = 0
        var comingSoon = 0
        for (chapter in stage.chapters) {
            val cp = chapter(chapter, completedLessonIds)
            planned += cp.planned
            available += cp.available
            completed += cp.completed
            comingSoon += cp.comingSoon
        }
        val percent = if (available == 0) null else completed.toFloat() / available.toFloat()
        return StageProgress(planned, available, completed, comingSoon, percent)
    }

    /** "1 of 6 lessons available" / "6 lessons" when every planned lesson is available. */
    fun availabilityLabel(chapter: Chapter): String {
        val p = chapter.plannedCount
        val a = chapter.availableCount
        return if (a == p) "$p lesson${if (p == 1) "" else "s"}" else "$a of $p lessons available"
    }

    /** "0 of 1 available lessons completed · 5 coming soon" */
    fun chapterSummaryLabel(progress: ChapterProgress): String {
        val completedPart = "${progress.completed} of ${progress.available} available " +
            "lesson${if (progress.available == 1) "" else "s"} completed"
        return if (progress.comingSoon > 0) {
            "$completedPart · ${progress.comingSoon} coming soon"
        } else {
            completedPart
        }
    }
}
