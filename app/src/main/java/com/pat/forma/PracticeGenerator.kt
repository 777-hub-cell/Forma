package com.pat.forma

import android.content.Context
import com.pat.forma.curriculum.CurriculumLoader
import com.pat.forma.curriculum.LessonStatus
import com.pat.forma.curriculum.Subject as CurriculumSubject
import com.pat.forma.questions.*
import com.pat.forma.record.FormaDao
import com.pat.forma.record.ItemEntity
import com.pat.forma.record.ScopeType
import com.pat.forma.record.SessionEntity
import com.pat.forma.record.SessionStatus
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.math.BigDecimal
import java.math.MathContext

/*
 * Practice exercises.
 *
 * DeepSeek writes the exercises from the lesson text the learner is practising. FORMA keeps the
 * parts that must be right under its own control:
 *   - every number in a numeric exercise is a named parameter that FORMA fills in;
 *   - the correct answer is computed by FORMA's safe expression evaluator, never taken from the model;
 *   - anything that fails validation is dropped.
 * Multiple-choice answers do come from the model, so the screen says exercises are generated.
 */

internal const val QUESTION_COUNT = 10
private const val BATCH = 5

private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

// ---------------------------------------------------------------- curriculum helpers

/** The subject's curriculum, or null if it has none yet (Mathematics has no lessons so far). */
internal fun loadCurriculumSubject(context: Context, id: String): CurriculumSubject? = try {
    CurriculumLoader.loadSubject(context.assets.open("curriculum/$id.json").bufferedReader().use { it.readText() })
} catch (e: IOException) {
    null
}

/** The lessons a practice session draws from, and what to call that scope. */
internal class PracticeScope(val type: ScopeType, val scopeId: String?, val title: String, val lessonIds: List<String>)

/**
 * Only lessons that exist are used. "Everything I've learned" is limited to lessons the learner
 * has marked complete; a stage or chapter uses every available lesson inside it.
 */
internal fun resolveScope(subject: CurriculumSubject, type: ScopeType, id: String?, completed: Set<String>): PracticeScope? {
    fun available(lessons: List<com.pat.forma.curriculum.LessonEntry>) =
        lessons.filter { it.status == LessonStatus.AVAILABLE }.map { it.id }
    val scope = when (type) {
        ScopeType.EVERYTHING -> PracticeScope(
            type, null, "Everything I've learned",
            subject.stages.flatMap { s -> s.chapters.flatMap { available(it.lessons) } }.filter { it in completed }
        )
        ScopeType.STAGE -> subject.stages.firstOrNull { it.id == id }?.let { stage ->
            PracticeScope(type, stage.id, stage.title, stage.chapters.flatMap { available(it.lessons) })
        }
        ScopeType.CHAPTER -> subject.stages.flatMap { it.chapters }.firstOrNull { it.id == id }?.let { chapter ->
            PracticeScope(type, chapter.id, chapter.title, available(chapter.lessons))
        }
        else -> null
    }
    return scope?.takeIf { it.lessonIds.isNotEmpty() }
}

/** The lesson text the generator is told the learner has studied. */
private fun materialFor(context: Context, lessonIds: List<String>): String =
    lessonIds.joinToString("\n\n") { id ->
        try {
            val lesson = loadLesson(context, id)
            "LESSON: ${lesson.title}\n" + lesson.blocks.joinToString("\n") {
                if (it is Block.Section) "## ${it.text}" else it.quote
            }.take(5000)
        } catch (e: Exception) {
            ""
        }
    }.take(9000)

// ---------------------------------------------------------------- numbers and placeholders

internal fun fmtNum(v: Double): String =
    if (v.isNaN() || v.isInfinite()) v.toString()
    else BigDecimal(v).round(MathContext(4)).stripTrailingZeros().toPlainString()

private val placeholder = Regex("\\{([A-Za-z_][A-Za-z0-9_]*)\\}")

internal fun expectedValue(q: Question): Double? {
    val answer = q.answer as? ExpectedAnswer.Numeric ?: return null
    return try {
        ExpressionEvaluator.evaluate(answer.valueExpression, q.params)
    } catch (e: Exception) {
        null
    }
}

/** Fills {name} from the question's parameters and {answer} with FORMA's own computed result. */
internal fun fillText(text: String, q: Question): String {
    val expected = expectedValue(q)
    return placeholder.replace(text) { m ->
        val name = m.groupValues[1]
        when {
            name == "answer" && expected != null -> fmtNum(expected)
            q.params.containsKey(name) -> fmtNum(q.params.getValue(name))
            else -> m.value
        }
    }
}

internal fun encodeQuestion(q: Question): String = json.encodeToString(Question.serializer(), q)

internal fun decodeQuestion(text: String): Question = json.decodeFromString(Question.serializer(), text)

// ---------------------------------------------------------------- validation

private val reservedNames = setOf("sqrt", "abs", "sin", "cos", "tan", "asin", "acos", "atan", "answer")
private val categories = mapOf(
    "CONCEPTUAL_UNDERSTANDING" to QuestionCategory.CONCEPTUAL_UNDERSTANDING,
    "APPLICATION" to QuestionCategory.APPLICATION,
    "CALCULATION" to QuestionCategory.CALCULATION
)
private val difficulties = setOf("easy", "medium", "hard", "challenge")

private fun strings(array: JSONArray?, max: Int, maxLength: Int): List<String> {
    if (array == null) return emptyList()
    val out = ArrayList<String>()
    for (i in 0 until minOf(array.length(), max)) {
        val s = array.optString(i).trim()
        require(s.isNotEmpty() && s.length <= maxLength) { "Bad text" }
        out += s
    }
    return out
}

/** Throws IllegalArgumentException (or a JSON exception) for anything that doesn't pass. */
private fun parseQuestion(o: JSONObject, id: String): Question {
    val category = categories[o.optString("category")] ?: throw IllegalArgumentException("Bad category")
    val prompt = o.getString("prompt").trim()
    require(prompt.length in 10..500) { "Bad prompt length" }
    val difficulty = o.optString("difficulty").takeIf { it in difficulties } ?: "medium"

    val params = LinkedHashMap<String, Double>()
    o.optJSONObject("params")?.let { p ->
        for (name in p.keys()) {
            require(Regex("[a-z][a-z0-9_]{0,15}").matches(name) && name !in reservedNames) { "Bad param name" }
            val value = p.getDouble(name)
            require(value.isFinite() && kotlin.math.abs(value) <= 1e9) { "Bad param value" }
            params[name] = value
        }
    }
    val hints = strings(o.optJSONArray("hints"), 3, 200)
    val solution = strings(o.optJSONArray("solution"), 6, 240)
    require(hints.isNotEmpty() && solution.size >= 2) { "Needs hints and a solution" }

    val format = o.getString("format")
    val answer: ExpectedAnswer
    val answerFormat: AnswerFormat
    when (format) {
        "numeric" -> {
            val expression = o.getString("answer_expression").trim()
            require(expression.length in 1..80) { "Bad expression" }
            val value = ExpressionEvaluator.evaluate(expression, params)
            require(value.isFinite() && kotlin.math.abs(value) <= 1e12) { "Bad result" }
            val unit = o.optString("unit").trim()
            require(unit.length <= 8 && unit.all { it.isLetterOrDigit() || it in "/·°^ " }) { "Bad unit" }
            answer = ExpectedAnswer.Numeric(expression, unit.ifEmpty { null }, Tolerance(relative = 0.01))
            answerFormat = AnswerFormat.NUMERIC
        }
        "multiple_choice" -> {
            val options = strings(o.optJSONArray("options"), 4, 160)
            require(options.size in 3..4 && options.map { it.lowercase() }.distinct().size == options.size) { "Bad options" }
            val correct = o.getInt("correct")
            require(correct in options.indices) { "Bad correct option" }
            val ids = listOf("a", "b", "c", "d")
            answer = ExpectedAnswer.MultipleChoice(
                options.mapIndexed { i, text -> McOption(ids[i], text) }, ids[correct]
            )
            answerFormat = AnswerFormat.MULTIPLE_CHOICE
        }
        else -> throw IllegalArgumentException("Bad format")
    }

    val question = Question(
        id = id, version = 1, objectives = emptyList(), category = category, answerFormat = answerFormat,
        difficulty = difficulty, marks = 1, uses = listOf(AssessmentUse.PRACTICE), prompt = prompt,
        params = params, answer = answer, hints = hints, solution = solution
    )
    // Every placeholder must resolve. The prompt may not use {answer}, which would give it away.
    for (name in placeholder.findAll(prompt).map { it.groupValues[1] }) {
        require(params.containsKey(name)) { "Unknown placeholder $name" }
    }
    for (text in hints + solution) {
        for (name in placeholder.findAll(text).map { it.groupValues[1] }) {
            require(params.containsKey(name) || (name == "answer" && answer is ExpectedAnswer.Numeric)) { "Unknown placeholder $name" }
        }
    }
    return question
}

// ---------------------------------------------------------------- generation

private fun difficultyBrief(d: String) = when (d) {
    "easy" -> "easy: one step, one idea"
    "hard" -> "hard: several steps or careful reasoning"
    "challenge" -> "challenge: demanding multi-step reasoning, still using only ideas from the material"
    else -> "a mix of easy, medium and hard"
}

private fun levelNotes(difficulty: String, progressive: Boolean, challenge: Boolean): String {
    val out = StringBuilder()
    if (difficulty == "mixed" || difficulty == "hard") {
        out.append(if (challenge) " About one exercise in five may be at challenge level." else " Do not write challenge-level exercises.")
    }
    if (progressive) out.append(" Order the exercises from easiest to hardest.")
    return out.toString()
}

private fun typeNote(mixed: Boolean) =
    if (mixed) "Use \"numeric\" for calculations and \"multiple_choice\" for understanding. Include both kinds."
    else "Use \"multiple_choice\" for every exercise."

private fun generatorRules(
    count: Int, difficulty: String, avoid: List<String>, mixed: Boolean, progressive: Boolean, challenge: Boolean
) = """
You write practice exercises for FORMA, a personal physics and mathematics textbook app.
The learner has studied ONLY the material below. Every exercise must be answerable using only ideas that the material teaches. Do not use concepts, formulas or vocabulary it does not cover.
Scope guardrails: keep all exercises strictly algebra-based (Grades 10–12 / AP Physics 1 level). Never introduce calculus (derivatives, integrals, dx/dt) or 3D/unit-vector notation (i-hat, j-hat, k-hat, dot or cross products); restrict vectors to signed 1D values and simple 2D perpendicular components.

Write exactly $count exercises. Difficulty: ${difficultyBrief(difficulty)}.${levelNotes(difficulty, progressive, challenge)}
${typeNote(mixed)}

Each exercise is one JSON object:
{
 "category": "CONCEPTUAL_UNDERSTANDING" or "APPLICATION" or "CALCULATION",
 "format": "numeric" or "multiple_choice",
 "difficulty": "easy" or "medium" or "hard" or "challenge",
 "prompt": "the question",
 "params": {"d": 12, "t": 4},
 "answer_expression": "d / t",
 "unit": "m/s",
 "options": ["...", "...", "..."],
 "correct": 0,
 "hints": ["a gentle nudge", "a stronger hint"],
 "solution": ["short step", "short step"]
}
"answer_expression" and "unit" are for numeric only. "options" (3 or 4) and "correct" (the index of the right option) are for multiple_choice only. "params" may be empty for multiple_choice.

Rules:
- Write every number a numeric exercise depends on as a placeholder such as {d} in the prompt, and give its value in "params". Names are lowercase letters, digits and underscores. FORMA fills the placeholders and computes the correct answer itself from "answer_expression", which may use only the names in "params", numbers, + - * / ^, brackets and sqrt abs sin cos tan asin acos atan (angles in radians). Never write the answer in the prompt.
- In "hints" and "solution", never calculate a number yourself. You may use the placeholders from "params", and write {answer} where the final result belongs. A hint must never give the final answer away.
- For multiple_choice, exactly one option is correct and the others are plausible mistakes.
- Plain text only: no markdown, no LaTeX. Keep the wording short and clear. 1 to 3 hints, 2 to 5 solution steps.
${if (avoid.isEmpty()) "" else "- Do not repeat or closely copy these exercises:\n" + avoid.joinToString("\n") { "  * $it" }}

Reply with ONE JSON object and nothing else: {"questions": [ ... ]}
""".trimIndent()

/** Asks for [count] exercises. Returns only those that pass validation; may be fewer. */
private suspend fun generateBatch(
    context: Context, material: String, difficulty: String, count: Int, avoid: List<String>, idPrefix: String
): List<Question> {
    val key = KeyVault.load(context) ?: throw InstructorException("Add your DeepSeek key in Settings > AI & API usage to start.")
    Usage.spend(context)
    val chat = JSONArray()
        .put(message("system", generatorRules(
            count, difficulty, avoid,
            PracticePrefs.mixedTypes(context), PracticePrefs.progressive(context), PracticePrefs.challenge(context)
        ) + "\n\nMATERIAL:\n" + material))
        .put(message("user", "Write the exercises now."))
    val content = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { requestJson(key, chat, 3500) }
    val array = try {
        JSONObject(content).getJSONArray("questions")
    } catch (e: Exception) {
        throw InstructorException("The exercises came back unreadable. Try again.")
    }
    val out = ArrayList<Question>()
    for (i in 0 until array.length()) {
        val candidate = array.optJSONObject(i) ?: continue
        try {
            out += parseQuestion(candidate, "$idPrefix-$i")
        } catch (e: Exception) {
            // Dropped on purpose: it didn't pass FORMA's checks.
        }
    }
    return out
}

/** Generates the session's exercises and stores them. Returns how many were stored. */
internal suspend fun createItems(context: Context, dao: FormaDao, session: SessionEntity): Int {
    val config = JSONObject(session.configJson)
    val lessonIds = config.getJSONArray("lessonIds").let { a -> List(a.length()) { a.getString(it) } }
    val difficulty = config.optString("difficulty", "mixed")
    val requested = config.optInt("count", QUESTION_COUNT)
    // "Revisit incorrect answers": bring back a few questions missed before and not since answered correctly.
    val missed = if (PracticePrefs.revisit(context)) dao.missedPracticeItems(session.subjectId, maxOf(1, requested / 5)) else emptyList()
    val total = requested - missed.size
    val material = materialFor(context, lessonIds)
    if (material.isBlank()) throw InstructorException("The lessons for this session couldn't be read.")

    val made = ArrayList<Question>()
    var round = 0
    val maxRounds = (total + BATCH - 1) / BATCH + 1
    while (made.size < total && round < maxRounds) {
        val want = minOf(BATCH, total - made.size)
        try {
            made += generateBatch(context, material, difficulty, want, made.map { it.prompt.take(120) }, "g${session.id.take(6)}r$round")
        } catch (e: InstructorException) {
            if (made.isEmpty()) throw e
            break
        }
        round++
    }
    if (made.isEmpty()) throw InstructorException("Couldn't make valid exercises this time. Try again.")

    made.forEachIndexed { i, q ->
        dao.insertItem(
            ItemEntity(
                sessionId = session.id, position = i, questionId = q.id, questionVersion = q.version,
                seed = 0L, objectiveIdsJson = "[]", snapshotJson = encodeQuestion(q), maxMarks = q.marks
            )
        )
    }
    missed.forEachIndexed { i, old ->
        dao.insertItem(
            ItemEntity(
                sessionId = session.id, position = made.size + i, questionId = old.questionId,
                questionVersion = old.questionVersion, seed = old.seed, objectiveIdsJson = old.objectiveIdsJson,
                snapshotJson = old.snapshotJson, maxMarks = old.maxMarks
            )
        )
    }
    return made.size + missed.size
}

/**
 * Ends a session. A session with no answers is deleted rather than saved as an empty record;
 * otherwise it is closed with what the learner actually did. Safe to call more than once.
 */
internal suspend fun closeSession(dao: FormaDao, sessionId: String) {
    val session = dao.getSession(sessionId) ?: return
    if (session.status != SessionStatus.IN_PROGRESS) return
    val items = dao.itemsFor(sessionId)
    val answered = items.filter { it.responseJson != null }
    if (answered.isEmpty()) {
        dao.deleteSession(sessionId)
        return
    }
    val result = JSONObject()
        .put("answered", answered.size)
        .put("correct", answered.count { (it.marks ?: 0) > 0 })
        .put("total", items.size)
        .put("hints", items.sumOf { it.hintsUsed })
    dao.updateSession(
        session.copy(status = SessionStatus.GRADED, submittedAt = System.currentTimeMillis(), resultJson = result.toString())
    )
}

