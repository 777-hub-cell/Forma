package com.pat.forma

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

internal class Critique(val well: List<String>, val improve: List<String>, val how: String)

private val critiqueRules = """
You are the drawing instructor inside FORMA, a learning app. The student sends a photo or scan of their own drawing.
Look carefully at what is actually visible and comment only on that. Never invent details you cannot see.
If the image is not a drawing, or is too blurry or dark to judge, say so in "how" and leave both lists empty.
Be kind, specific and honest. Give no scores or grades.
Teach the student to see their own mistakes: say what is off, why it looks off, and give one or two short practice exercises.
Plain text, no markdown. Reply with ONE JSON object and nothing else:
{"well":["..."],"improve":["..."],"how":"..."}
"well" and "improve" hold 2 to 4 items each, every item under 25 words. "how" is under 90 words.
""".trimIndent()

private fun critiqueFile(context: Context, file: String) = File(drawingsDir(context), "$file.json")

private fun parseCritique(text: String): Critique? = try {
    val o = JSONObject(text.substring(text.indexOf('{'), text.lastIndexOf('}') + 1))
    fun list(key: String): List<String> {
        val a = o.optJSONArray(key) ?: JSONArray()
        return List(a.length()) { a.optString(it).trim().take(250) }.filter { it.isNotEmpty() }.take(4)
    }
    Critique(list("well"), list("improve"), o.optString("how").trim().take(700))
        .takeIf { it.well.isNotEmpty() || it.improve.isNotEmpty() || it.how.isNotEmpty() }
} catch (e: Exception) {
    null
}

/** Asks DeepSeek to review the drawing. The answer is saved next to the image, so reopening costs nothing. */
internal suspend fun critiqueDrawing(context: Context, file: String, asked: List<String>): Critique =
    withContext(Dispatchers.IO) {
        val saved = critiqueFile(context, file)
        if (saved.exists()) parseCritique(saved.readText())?.let { return@withContext it }

        val key = KeyVault.load(context) ?: throw InstructorException("Add your DeepSeek key in Settings > AI & API usage to get feedback.")
        val bitmap = loadDrawing(context, file) ?: throw InstructorException("The drawing couldn't be read.")
        val jpeg = ByteArrayOutputStream().also { bitmap.asAndroidBitmap().compress(Bitmap.CompressFormat.JPEG, 85, it) }
        Usage.spend(context)

        val focus = if (asked.isEmpty() || "Overall critique" in asked) "Give an overall review."
        else "Focus on: ${asked.joinToString(", ")}."
        val content = JSONArray()
            .put(JSONObject().put("type", "text").put("text", "Please review my drawing. $focus"))
            .put(
                JSONObject().put("type", "image_url").put(
                    "image_url",
                    JSONObject().put("url", "data:image/jpeg;base64," + Base64.encodeToString(jpeg.toByteArray(), Base64.NO_WRAP))
                )
            )
        val body = JSONObject()
            .put("model", MODEL)
            .put(
                "messages",
                JSONArray().put(message("system", critiqueRules + InstructorName.promptLine(context) + "\n" + LearningPrefs.correctionLine(context))).put(JSONObject().put("role", "user").put("content", content))
            )
            .put("thinking", JSONObject().put("type", "disabled"))
            .put("max_tokens", 900)
            .put("temperature", 0.3)
            .put("stream", false)

        val reply = try {
            JSONObject(post(key, body.toString()))
                .getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content", "")
        } catch (e: IOException) {
            throw InstructorException("Can't reach DeepSeek. Check your connection and try again.")
        } catch (e: org.json.JSONException) {
            throw InstructorException("DeepSeek sent a reply FORMA couldn't read. Try again.")
        }
        val critique = parseCritique(reply)
            ?: throw InstructorException("The feedback came back empty or cut off. Try again.")
        saved.writeText(reply)
        critique
    }

private class CritiqueState(val critique: Critique?, val error: String?)

@Composable
internal fun CritiqueSection(file: String, asked: List<String>) {
    val context = LocalContext.current
    var attempt by remember { mutableIntStateOf(0) }
    val state by produceState<CritiqueState?>(null, file, attempt) {
        value = null
        value = try {
            CritiqueState(critiqueDrawing(context, file, asked), null)
        } catch (e: InstructorException) {
            CritiqueState(null, e.message ?: "Something went wrong. Try again.")
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            CritiqueState(null, "Something went wrong. Try again.")
        }
    }

    val current = state
    when {
        current == null -> SoftCard { Label("${InstructorName.title(androidx.compose.ui.platform.LocalContext.current)} is looking at your drawing…", 14, Muted) }
        current.critique == null -> SoftCard {
            Label(current.error ?: "Something went wrong. Try again.", 14, CoralText)
            OutlineButton("Try again") { attempt++ }
        }
        else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val c = current.critique!!
            if (c.well.isNotEmpty()) Points("What you did well", c.well, Green)
            if (c.improve.isNotEmpty()) Points("What needs improvement", c.improve, CoralText)
            if (c.how.isNotEmpty()) SoftCard {
                Label("How to improve", 16, weight = FontWeight.Medium)
                Label(c.how, 14)
            }
            Label("AI feedback can be wrong. Check it against what you see in your own drawing.", 12, Muted)
        }
    }
}

@Composable
private fun Points(title: String, items: List<String>, color: androidx.compose.ui.graphics.Color) {
    SoftCard {
        Label(title, 16, color, FontWeight.Medium)
        items.forEach { item ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Label("•", 14, color)
                Label(item, 14, modifier = Modifier.weight(1f))
            }
        }
    }
}
