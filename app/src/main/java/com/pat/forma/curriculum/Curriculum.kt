package com.pat.forma.curriculum

// NOTE: this is the new Subject -> Stage -> Chapter -> Lesson hierarchy model, living
// in its own package so it doesn't collide with the existing flat Subject/Topic model
// in com.pat.forma.Curriculum.kt. Nothing here is wired into MainActivity, SubjectScreen
// or HomeScreen yet — that migration (replacing Topic-based navigation with this) is a
// separate step, listed as open work in the README.

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Curriculum data model.
 *
 * Content (this file's types) ships inside the app as JSON and is read-only at runtime.
 * It holds only structure, titles and descriptions — never student records.
 * Student records (completions, sessions, mastery) live in Room; see record/AcademicRecord.kt.
 *
 * IDs are permanent, globally unique, never derived from position, and never reused.
 * A lesson's file lives at assets/lessons/<lessonId>.json regardless of where it sits
 * in the hierarchy, so moving a lesson between chapters never touches its file or ID.
 */

enum class LessonStatus { AVAILABLE, PLANNED }

enum class AssessmentStatus { PLANNED, AVAILABLE }

@Serializable
data class Objective(
    val id: String,
    val text: String
)

@Serializable
data class LessonEntry(
    val id: String,
    val title: String,
    val status: LessonStatus,
    val level: String? = null,
    /** Objective IDs this lesson teaches. Empty until objectives are authored. */
    val teaches: List<String> = emptyList()
)

@Serializable
data class ChapterAssessmentInfo(
    val status: AssessmentStatus = AssessmentStatus.PLANNED
)

@Serializable
data class Chapter(
    val id: String,
    val title: String,
    val summary: String? = null,
    val level: String? = null,
    /**
     * Total lessons this chapter will eventually have. If null, it's derived as
     * lessons.size (i.e. only defined lessons count, nothing is assumed).
     */
    val planned: Int? = null,
    val lessons: List<LessonEntry> = emptyList(),
    val objectives: List<Objective> = emptyList(),
    val assessment: ChapterAssessmentInfo = ChapterAssessmentInfo()
) {
    /** Lessons whose content file exists and can be opened today. */
    val availableLessons: List<LessonEntry> get() = lessons.filter { it.status == LessonStatus.AVAILABLE }

    val availableCount: Int get() = availableLessons.size

    /** Planned total — explicit if given, otherwise just what's been defined so far. */
    val plannedCount: Int get() = planned ?: lessons.size

    val comingSoonCount: Int get() = (plannedCount - lessons.size).coerceAtLeast(0) +
        (lessons.size - availableCount)

    /**
     * A chapter assessment may only ever be reported AVAILABLE if it has at least one
     * objective and that status was set deliberately in content — an empty objective
     * list never implies readiness on its own. This is enforced by [CurriculumValidator].
     */
    val hasObjectives: Boolean get() = objectives.isNotEmpty()
}

@Serializable
data class StageExamInfo(
    val status: AssessmentStatus = AssessmentStatus.PLANNED
)

@Serializable
data class Stage(
    val id: String,
    val title: String,
    val summary: String,
    val description: String? = null,
    val level: String? = null,
    val icon: String? = null,
    val chapters: List<Chapter> = emptyList(),
    val exam: StageExamInfo = StageExamInfo()
) {
    /** The chapter shown in the "Your first chapter" card: first one with an available lesson. */
    val featuredChapter: Chapter? get() = chapters.firstOrNull { it.availableCount > 0 }

    val totalAvailable: Int get() = chapters.sumOf { it.availableCount }
    val totalPlanned: Int get() = chapters.sumOf { it.plannedCount }
}

@Serializable
data class Subject(
    val id: String,
    val name: String,
    val headline: String? = null,
    val description: String? = null,
    val pathIntro: String? = null,
    val level: String? = null,
    val stages: List<Stage> = emptyList()
) {
    /** First available lesson across the whole subject, for "Begin learning". */
    fun firstAvailableLesson(): Pair<Stage, LessonEntry>? {
        for (stage in stages) {
            for (chapter in stage.chapters) {
                val lesson = chapter.availableLessons.firstOrNull()
                if (lesson != null) return stage to lesson
            }
        }
        return null
    }
}

object CurriculumLoader {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun loadSubject(jsonText: String): Subject = json.decodeFromString(Subject.serializer(), jsonText)
}

/**
 * Validates a curriculum tree against the rules the FORMA architecture relies on.
 * None of this mutates content — it only reports problems, so loading fails loudly
 * rather than silently showing a broken screen.
 *
 * [lessonFileExists] and [definedLessonFiles] let the caller check against the real
 * assets directory without this module needing to know about Android asset APIs.
 */
object CurriculumValidator {

    data class Issue(val message: String)

    fun validate(
        subjects: List<Subject>,
        lessonFileExists: (lessonId: String) -> Boolean,
        definedLessonFiles: Set<String>
    ): List<Issue> {
        val issues = mutableListOf<Issue>()
        val seenIds = mutableMapOf<String, String>() // id -> where first seen
        val referencedLessonIds = mutableSetOf<String>()

        fun claim(id: String, where: String) {
            val existing = seenIds[id]
            if (existing != null) {
                issues += Issue("Duplicate ID '$id': first seen at $existing, again at $where")
            } else {
                seenIds[id] = where
            }
        }

        for (subject in subjects) {
            claim(subject.id, "subject ${subject.id}")
            for (stage in subject.stages) {
                claim(stage.id, "stage ${subject.id}.${stage.id}")
                for (chapter in stage.chapters) {
                    claim(chapter.id, "chapter ${subject.id}.${stage.id}.${chapter.id}")

                    if (chapter.planned != null && chapter.planned < chapter.lessons.size) {
                        issues += Issue(
                            "Chapter '${chapter.id}' declares planned=${chapter.planned} but " +
                                "already lists ${chapter.lessons.size} lessons"
                        )
                    }

                    // An available assessment with no objectives is never allowed, even
                    // if content set the status that way by mistake.
                    if (chapter.assessment.status == AssessmentStatus.AVAILABLE && !chapter.hasObjectives) {
                        issues += Issue(
                            "Chapter '${chapter.id}' marks its assessment AVAILABLE but has no objectives"
                        )
                    }

                    for (lesson in chapter.lessons) {
                        claim(lesson.id, "lesson ${subject.id}.${stage.id}.${chapter.id}.${lesson.id}")
                        referencedLessonIds += lesson.id
                        when (lesson.status) {
                            LessonStatus.AVAILABLE -> if (!lessonFileExists(lesson.id)) {
                                issues += Issue(
                                    "Lesson '${lesson.id}' is marked AVAILABLE but its file is missing"
                                )
                            }
                            LessonStatus.PLANNED -> if (lessonFileExists(lesson.id)) {
                                issues += Issue(
                                    "Lesson '${lesson.id}' is marked PLANNED but a file already exists for it " +
                                        "— mark it AVAILABLE instead"
                                )
                            }
                        }
                    }
                }

                // A stage exam can only be AVAILABLE once every chapter has no coming-soon lessons.
                if (stage.exam.status == AssessmentStatus.AVAILABLE) {
                    val notReady = stage.chapters.filter { it.comingSoonCount > 0 }
                    if (notReady.isNotEmpty()) {
                        issues += Issue(
                            "Stage '${stage.id}' marks its exam AVAILABLE but chapters still have " +
                                "coming-soon lessons: ${notReady.joinToString { it.id }}"
                        )
                    }
                }
            }
        }

        // Orphan check: a lesson file exists that no chapter references.
        for (fileId in definedLessonFiles) {
            if (fileId !in referencedLessonIds) {
                issues += Issue("Lesson file '$fileId' exists but no chapter in the curriculum lists it")
            }
        }

        return issues
    }
}
