package com.pat.forma.questions

import kotlinx.serialization.Serializable

/**
 * What a question tests and how the student answers are separate axes, so the model
 * doesn't get restrictive as the curriculum grows (e.g. a derivation can also test
 * application, and a multiple-choice item can test any category).
 */
@Serializable
enum class QuestionCategory { CONCEPTUAL_UNDERSTANDING, APPLICATION, CALCULATION }

@Serializable
enum class AnswerFormat { MULTIPLE_CHOICE, NUMERIC, WRITTEN, DIAGRAM, PROOF, DERIVATION }

@Serializable
enum class AssessmentUse { PRACTICE, CHAPTER, EXAM }

@Serializable
data class Tolerance(
    val relative: Double? = null,
    val absolute: Double? = null
)

@Serializable
data class McOption(val id: String, val text: String)

/**
 * The expected answer shape depends on [AnswerFormat]. Numeric and multiple-choice are
 * deterministically gradeable; written/diagram/proof/derivation carry a rubric and are
 * self-marked or AI-marked (advisory), never auto-marked.
 */
@Serializable
sealed class ExpectedAnswer {
    @Serializable
    data class Numeric(
        /** A safe-parser expression over `params`, e.g. "d / t". Never executed as code. */
        val valueExpression: String,
        val unit: String? = null,
        val tolerance: Tolerance = Tolerance(relative = 0.01)
    ) : ExpectedAnswer()

    @Serializable
    data class MultipleChoice(
        val options: List<McOption>,
        val correctOptionId: String
    ) : ExpectedAnswer()

    @Serializable
    data class Rubric(
        val markScheme: List<String>
    ) : ExpectedAnswer()
}

/**
 * A question is versioned. When its wording, params or answer are corrected, bump
 * [version] rather than mutating history: every [com.forma.record.ItemEntity] snapshot
 * stores the exact version it was attempted under.
 */
@Serializable
data class Question(
    val id: String,
    val version: Int = 1,
    val objectives: List<String>,
    val category: QuestionCategory,
    val answerFormat: AnswerFormat,
    val difficulty: String, // "easy" | "medium" | "hard" | "challenge" — kept as a string so content can extend it
    val marks: Int,
    val uses: List<AssessmentUse>,
    val prompt: String,
    /** Named values the {placeholder} mechanism and the expression evaluator can fill in. */
    val params: Map<String, Double> = emptyMap(),
    val answer: ExpectedAnswer,
    val hints: List<String> = emptyList(),
    val solution: List<String> = emptyList()
    // visuals: List<VisualBlock> would reuse the same validated lesson-visual engine;
    // omitted here since Visuals.kt already owns that model.
)

@Serializable
data class BlueprintSection(
    val title: String,
    val category: QuestionCategory? = null,
    val count: Int,
    val marksEach: Int
)

/**
 * One blueprint per chapter assessment or stage exam. Pass mark, time limit and
 * question counts are authored content, not defaults — nothing here is invented
 * by the app.
 */
@Serializable
data class AssessmentBlueprint(
    val id: String,
    val scopeType: String, // "chapter" | "stage"
    val scopeId: String,
    val questionCount: Int,
    val timeLimitMinutes: Int? = null, // null = untimed (chapter assessments)
    val passMark: Int,
    val sections: List<BlueprintSection>
)

/**
 * Resolves a practice scope (everything / stage / chapter / lesson / weak areas) to the
 * set of objective IDs its question pool should be drawn from. "Weak areas" needs
 * mastery evidence and should be disabled by the caller until enough exists.
 */
object PracticeScopeResolver {

    fun objectivesForLesson(teaches: List<String>): Set<String> = teaches.toSet()

    fun objectivesForChapter(chapterObjectiveIds: List<String>): Set<String> = chapterObjectiveIds.toSet()

    /** Union of objectives taught by every completed lesson. */
    fun objectivesForEverythingLearned(
        completedLessonTeaches: List<List<String>>
    ): Set<String> = completedLessonTeaches.flatten().toSet()

    /** Objectives whose mastery level is below [threshold], with at least [minEvidence] graded items. */
    fun objectivesForWeakAreas(
        masteryByObjective: Map<String, Pair<Float, Int>>, // objectiveId -> (level, evidenceCount)
        threshold: Float = 0.6f,
        minEvidence: Int = 3
    ): Set<String> = masteryByObjective
        .filterValues { (level, evidence) -> evidence >= minEvidence && level < threshold }
        .keys
}
