package com.pat.forma.questions

import com.pat.forma.record.GradedBy
import kotlin.math.abs

/**
 * Only deterministic Kotlin and self-marking count toward formal results (chapter
 * assessments and stage exams). AI marking is advisory only, and photographed working
 * never decides marks — it's supporting evidence a student can attach alongside a
 * typed numeric or multiple-choice answer.
 */
object Grading {

    data class GradeResult(
        val correct: Boolean?,   // null when grading is pending (written/diagram/proof/derivation)
        val marks: Int,
        val maxMarks: Int,
        val gradedBy: GradedBy?  // null when pending
    )

    fun grade(question: Question, response: String?): GradeResult {
        if (response.isNullOrBlank()) {
            return GradeResult(correct = false, marks = 0, maxMarks = question.marks, gradedBy = GradedBy.AUTO)
        }
        return when (val answer = question.answer) {
            is ExpectedAnswer.Numeric -> gradeNumeric(question, answer, response)
            is ExpectedAnswer.MultipleChoice -> gradeMultipleChoice(question, answer, response)
            is ExpectedAnswer.Rubric -> GradeResult(
                correct = null,
                marks = 0,
                maxMarks = question.marks,
                gradedBy = null // caller routes this to self-marking (or advisory AI marking) UI
            )
        }
    }

    private fun gradeNumeric(question: Question, answer: ExpectedAnswer.Numeric, response: String): GradeResult {
        val expected = try {
            ExpressionEvaluator.evaluate(answer.valueExpression, question.params)
        } catch (e: ExpressionEvaluator.EvaluationException) {
            throw IllegalStateException(
                "Question '${question.id}' v${question.version} has an invalid answer expression: ${e.message}"
            )
        }
        val given = response.trim().toDoubleOrNull()
            ?: return GradeResult(correct = false, marks = 0, maxMarks = question.marks, gradedBy = GradedBy.AUTO)

        val withinTolerance = isWithinTolerance(given, expected, answer.tolerance)
        return GradeResult(
            correct = withinTolerance,
            marks = if (withinTolerance) question.marks else 0,
            maxMarks = question.marks,
            gradedBy = GradedBy.AUTO
        )
    }

    private fun isWithinTolerance(given: Double, expected: Double, tolerance: Tolerance): Boolean {
        val absDiff = abs(given - expected)
        val relOk = tolerance.relative?.let { absDiff <= it * abs(expected).coerceAtLeast(1e-9) } ?: false
        val absOk = tolerance.absolute?.let { absDiff <= it } ?: false
        // If neither is configured, fall back to an exact match.
        if (tolerance.relative == null && tolerance.absolute == null) return absDiff == 0.0
        return relOk || absOk
    }

    private fun gradeMultipleChoice(
        question: Question,
        answer: ExpectedAnswer.MultipleChoice,
        response: String
    ): GradeResult {
        val correct = response.trim() == answer.correctOptionId
        return GradeResult(
            correct = correct,
            marks = if (correct) question.marks else 0,
            maxMarks = question.marks,
            gradedBy = GradedBy.AUTO
        )
    }

    /**
     * Shuffles multiple-choice options into a stable order per question + session, so the
     * correct answer isn't always first and the same session sees a consistent order on
     * re-render (no reshuffle on recomposition / rotation).
     */
    fun shuffledOptions(options: List<McOption>, seed: Long): List<McOption> =
        options.shuffled(java.util.Random(seed))
}
