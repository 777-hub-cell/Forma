package com.pat.forma

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/*
 * The AI instructor.
 *
 * Data flow: the student asks -> we send the lesson text plus the conversation to DeepSeek ->
 * DeepSeek answers with JSON {"text": ..., "visuals": [...]} -> every visual is run through the same
 * validators as the lesson files (Lesson.kt) -> only what passes is stored and drawn.
 * The model never supplies code, SVG or HTML. Anything it sends that we don't recognise is dropped.
 */

private const val ENDPOINT = "https://api.deepseek.com/chat/completions"
// Check https://api-docs.deepseek.com for the current model names if this one stops working.
internal const val MODEL = "deepseek-flash"
internal const val MAX_REPLY_TOKENS = 700
internal const val DAILY_LIMIT = 40
private const val HISTORY = 7 // an odd number, so the window always starts with a student message
private const val MAX_VISUALS = 2

class InstructorException(message: String) : Exception(message)

/** What the panel draws: a text answer and any visuals that passed validation. */
class Reply(val text: String, val visuals: List<Block>)

// ---------------------------------------------------------------- visuals from the model

internal fun visualOf(id: String, b: JSONObject): Block = when (b.optString("type")) {
    "vector_components" -> vectorOf(id, b)
    "journey" -> journeyOf(id, b)
    "equation" -> equationOf(id, b, b.optString("caption").takeIf { it.isNotEmpty() })
    else -> throw IllegalArgumentException("Unknown visual type")
}

/** Keeps only the visuals that pass validation, at most [MAX_VISUALS]. */
private fun sanitise(arr: JSONArray?): JSONArray {
    val out = JSONArray()
    if (arr == null) return out
    for (i in 0 until arr.length()) {
        if (out.length() >= MAX_VISUALS) break
        val candidate = arr.optJSONObject(i) ?: continue
        try {
            visualOf("check", candidate)
            out.put(candidate)
        } catch (e: Exception) {
            // Dropped on purpose. The text of the answer is still shown.
        }
    }
    return out
}

/** Turns a stored reply into something drawable. Never throws; plain text is shown as text. */
fun parseReply(stored: String, index: Int): Reply = try {
    val o = JSONObject(stored)
    val visuals = sanitise(o.optJSONArray("visuals"))
    Reply(o.getString("text"), List(visuals.length()) { visualOf("chat$index.$it", visuals.getJSONObject(it)) })
} catch (e: Exception) {
    Reply(stored, emptyList())
}

private fun textOf(stored: String): String = parseReply(stored, 0).text

// ---------------------------------------------------------------- spending control

internal object Usage {
    /** Counts one request for today (UTC) or throws if the daily limit is used up. */
    fun today(context: Context): Int {
        val prefs = context.getSharedPreferences("forma_usage", Context.MODE_PRIVATE)
        return if (prefs.getLong("day", -1) == System.currentTimeMillis() / 86_400_000L) prefs.getInt("count", 0) else 0
    }

    fun spend(context: Context) {
        val prefs = context.getSharedPreferences("forma_usage", Context.MODE_PRIVATE)
        val today = System.currentTimeMillis() / 86_400_000L
        val used = if (prefs.getLong("day", -1) == today) prefs.getInt("count", 0) else 0
        if (used >= DAILY_LIMIT) {
            throw InstructorException("You've used today's $DAILY_LIMIT instructor questions. The limit resets tomorrow.")
        }
        prefs.edit().putLong("day", today).putInt("count", used + 1).apply()
    }
}

// ---------------------------------------------------------------- prompt

private val rules = """
You are the instructor inside FORMA, a personal physics and mathematics textbook app.
The textbook text below is the source of truth. Use its definitions, notation and numbers. If the question goes beyond it, say so briefly, then teach carefully.
Scope guardrails: keep all physics and math strictly algebra-based (Grades 10–12 / AP Physics 1 level). Never introduce calculus (derivatives, integrals, dx/dt) or 3D/unit-vector notation (i-hat, j-hat, k-hat, dot or cross products); keep vectors to signed 1D quantities and simple 2D perpendicular components.
Teach the student to understand: explain why, not only what. Use plain text with no markdown.
Do not quote computed numbers you are unsure of. Prefer a visual, because FORMA does the arithmetic exactly.

You may show visuals by describing them. FORMA validates and draws them itself. Never write code, SVG, HTML or image data.

Reply with ONE JSON object and nothing else:
{"text": "your explanation", "visuals": []}
"visuals" holds at most 2 items, each one of:
{"type":"vector_components","magnitude":10,"angle":30,"unit":"m","interactive":true}
  magnitude above 0; angle from 0 to 90 degrees above the horizontal; unit short, such as m, N or m/s.
  Set interactive to true to let the student drag the angle. FORMA computes the components.
{"type":"journey","forward":5,"back":2}
  A walk along a line: out by forward metres, then back by back metres. FORMA computes distance and displacement.
{"type":"equation","latex":"A_x = A\\cos\\theta","caption":"optional short caption"}
  LaTeX limited to: \theta \Delta \times \cdot \pm \approx \circ \sqrt \sin \cos \tan, subscripts such as _x or _{xy}, superscripts such as ^2 or ^{n}. No \frac and no environments.
Do not repeat in "text" the numbers a visual will show; refer to what the student will see.
""".trimIndent()

private fun systemPrompt(context: Context, lesson: Lesson, quote: String): String {
    val book = lesson.blocks.joinToString("\n") {
        if (it is Block.Section) "\n## ${it.text}" else it.quote
    }.take(8000)
    val focus = if (quote.isBlank()) "" else
        "\n\nThe student is asking about this part of the textbook:\n\"$quote\""
    return "$rules${InstructorName.promptLine(context)}${LearningPrefs.promptLines(context)}\n\nTEXTBOOK: ${lesson.title}\n$book$focus"
}

// ---------------------------------------------------------------- request

/**
 * Sends the conversation and returns the reply as a stored string (see [parseReply]).
 * [messages] alternates student, instructor, student, ...; it must end with a student message.
 * Throws [InstructorException] with a message that is safe to show.
 */
suspend fun askInstructor(context: Context, lesson: Lesson, quote: String, messages: List<String>): String =
    withContext(Dispatchers.IO) {
        val key = KeyVault.load(context) ?: throw InstructorException("Add your DeepSeek key in Settings > AI & API usage to start.")
        Usage.spend(context)

        val chat = JSONArray().put(message("system", systemPrompt(context, lesson, quote)))
        for (i in maxOf(0, messages.size - HISTORY) until messages.size) {
            if (i % 2 == 0) chat.put(message("user", messages[i]))
            else chat.put(message("assistant", textOf(messages[i])))
        }
        val body = JSONObject()
            .put("model", MODEL)
            .put("messages", chat)
            .put("response_format", JSONObject().put("type", "json_object"))
            .put("thinking", JSONObject().put("type", "disabled"))
            .put("max_tokens", MAX_REPLY_TOKENS)
            .put("temperature", 0.3)
            .put("stream", false)

        val content = try {
            JSONObject(post(key, body.toString()))
                .getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content", "")
        } catch (e: IOException) {
            throw InstructorException("Can't reach DeepSeek. Check your connection and try again.")
        } catch (e: org.json.JSONException) {
            throw InstructorException("DeepSeek sent a reply FORMA couldn't read. Try again.")
        }

        val reply = try { JSONObject(content) } catch (e: Exception) {
            throw InstructorException("The instructor's answer was empty or cut off. Try rephrasing.")
        }
        val text = reply.optString("text").trim().take(2000)
        if (text.isEmpty()) throw InstructorException("The instructor's answer was empty. Try rephrasing.")
        JSONObject().put("text", text).put("visuals", if (LearningPrefs.visuals(context)) sanitise(reply.optJSONArray("visuals")) else JSONArray()).toString()
    }

internal fun message(role: String, content: String) =
    JSONObject().put("role", role).put("content", content)

internal fun post(key: String, body: String): String {
    val c = URL(ENDPOINT).openConnection() as HttpURLConnection
    try {
        c.requestMethod = "POST"
        c.connectTimeout = 15_000
        c.readTimeout = 60_000
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json")
        c.setRequestProperty("Authorization", "Bearer $key")
        c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = c.responseCode
        if (code !in 200..299) {
            throw InstructorException(
                when (code) {
                    401 -> "DeepSeek rejected the key. Replace it in Settings > AI & API usage."
                    402 -> "Your DeepSeek balance is empty. Top it up and try again."
                    429 -> "DeepSeek says there are too many requests. Wait a moment and try again."
                    else -> "DeepSeek returned an error ($code). Try again later."
                }
            )
        }
        return c.inputStream.bufferedReader().use { it.readText() }
    } finally {
        c.disconnect()
    }
}
