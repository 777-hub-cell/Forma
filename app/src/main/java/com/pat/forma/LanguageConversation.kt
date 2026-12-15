package com.pat.forma

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

/*
 * Conversation practice with the AI partner.
 *
 * The partner is DeepSeek, through the same key and daily limit as the lesson instructor. It
 * answers with JSON; only the four text fields below are read and length-limited. Nothing the
 * model sends is ever executed or drawn as anything but text.
 */

data class Turn(
    val fromLearner: Boolean,
    val text: String,
    val reading: String = "",
    val english: String = "",
    val feedback: String = ""
)

data class Conversation(
    val id: String,
    val title: String,
    val language: String,
    val kind: String,
    val lessonId: String?,
    val situation: String,
    val updatedAt: Long,
    val turns: List<Turn>
)

/** Saved conversations, kept on this phone only. */
internal object ConversationStore {
    private const val PREFS = "forma_conversations"
    private const val KEY = "all"

    fun all(context: Context): List<Conversation> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            List(array.length()) { fromJson(array.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun get(context: Context, id: String): Conversation? = all(context).firstOrNull { it.id == id }

    fun save(context: Context, conversation: Conversation) =
        write(context, all(context).filter { it.id != conversation.id } + conversation)

    fun delete(context: Context, id: String) = write(context, all(context).filter { it.id != id })

    private fun write(context: Context, list: List<Conversation>) {
        val array = JSONArray()
        list.forEach { array.put(toJson(it)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    private fun toJson(c: Conversation): JSONObject {
        val turns = JSONArray()
        c.turns.forEach {
            turns.put(
                JSONObject().put("l", it.fromLearner).put("t", it.text)
                    .put("r", it.reading).put("e", it.english).put("f", it.feedback)
            )
        }
        return JSONObject().put("id", c.id).put("title", c.title).put("language", c.language)
            .put("kind", c.kind).put("lesson", c.lessonId ?: "").put("situation", c.situation)
            .put("updated", c.updatedAt).put("turns", turns)
    }

    private fun fromJson(o: JSONObject): Conversation {
        val turns = o.getJSONArray("turns")
        return Conversation(
            id = o.getString("id"), title = o.getString("title"), language = o.getString("language"),
            kind = o.getString("kind"), lessonId = o.optString("lesson").ifEmpty { null },
            situation = o.optString("situation"), updatedAt = o.optLong("updated"),
            turns = List(turns.length()) {
                val t = turns.getJSONObject(it)
                Turn(t.getBoolean("l"), t.getString("t"), t.optString("r"), t.optString("e"), t.optString("f"))
            }
        )
    }
}

internal const val LESSON_CONVERSATION_ID = "lesson-ja-introducing"

/** The instructor's opening line for the lesson activity. Authored, so it needs no network call. */
private val lessonOpener = Turn(
    fromLearner = false,
    text = "こんにちは！はじめまして。おなまえは なんですか？",
    reading = "Konnichiwa! Hajimemashite. Onamae wa nan desu ka?",
    english = "Hello! Nice to meet you. What's your name?"
)

/** The saved lesson conversation, or a fresh one that is only saved once the learner replies. */
internal fun lessonConversation(context: Context): Conversation =
    ConversationStore.get(context, LESSON_CONVERSATION_ID) ?: Conversation(
        id = LESSON_CONVERSATION_ID, title = "Introducing yourself", language = "Japanese",
        kind = "Lesson 1.3", lessonId = "ja-introducing",
        situation = "lesson", updatedAt = System.currentTimeMillis(), turns = listOf(lessonOpener)
    )

private val partnerRules = """
You are the conversation partner inside FORMA, a personal learning app. The learner is an English speaker practising Japanese.
The learner is a beginner. They recognise some spoken Japanese and a few memorised phrases, but cannot read Japanese comfortably and find speaking on their own difficult.

How to behave:
- Use only simple, natural Japanese: one or two short sentences, then one easy question that keeps the conversation going.
- Write Japanese in hiragana (and katakana where a word is normally written that way). Do not use kanji.
- Respond to what the learner meant, even if their Japanese is imperfect. If they write English or romaji, understand it, and in "feedback" show the Japanese they could say.
- Correct a mistake only when it matters for being understood or sounding natural. Keep it to one or two kind, plain English sentences and give the natural version. If there is nothing to correct, leave "feedback" empty. Never lecture.
- The app shows the English translation separately, so do not mix English into "japanese".

Reply with ONE JSON object and nothing else:
{"japanese":"your reply in Japanese","reading":"the same reply in romaji","english":"a natural English translation","feedback":"a short English note about the learner's last message, or an empty string"}
""".trimIndent()

private fun partnerPrompt(c: Conversation): String {
    val setting = if (c.lessonId != null) {
        "This is the speaking activity of the lesson \"Introducing yourself\". The learner has just practised: " +
            "こんにちは, はじめまして, わたしのなまえは＿＿です, おなまえはなんですか, よろしくおねがいします. " +
            "Stay with introductions: greetings, names and one or two simple facts about themselves. " +
            "Your first message, already shown to the learner, was: こんにちは！はじめまして。おなまえは なんですか？"
    } else {
        "Situation: ${c.situation}"
    }
    return "$partnerRules\n\n$setting"
}

private const val PARTNER_HISTORY = 12

/**
 * Asks the partner for its next turn. [turns] ends with a learner turn, or is empty to ask for
 * the opening line. Throws [InstructorException] with a message that is safe to show.
 */
internal suspend fun askPartner(context: Context, conversation: Conversation, turns: List<Turn>): Turn =
    withContext(Dispatchers.IO) {
        val key = KeyVault.load(context) ?: throw InstructorException("Add your DeepSeek key in Settings > AI & API usage to start.")
        Usage.spend(context)

        val chat = JSONArray().put(message("system", partnerPrompt(conversation)))
        val window = turns.takeLast(PARTNER_HISTORY)
        if (window.isEmpty()) {
            chat.put(message("user", "Begin the conversation: greet the learner and start with one very simple question about the situation."))
        }
        for (t in window) chat.put(message(if (t.fromLearner) "user" else "assistant", t.text))
        val content = requestJson(key, chat, 500)

        val reply = try {
            JSONObject(content)
        } catch (e: Exception) {
            throw InstructorException("The reply was empty or cut off. Try again.")
        }
        val japanese = reply.optString("japanese").trim().take(400)
        if (japanese.isEmpty()) throw InstructorException("The reply was empty. Try again.")
        Turn(
            fromLearner = false,
            text = japanese,
            reading = reply.optString("reading").trim().take(400),
            english = reply.optString("english").trim().take(400),
            feedback = reply.optString("feedback").trim().take(400)
        )
    }

private fun instructorRules(title: String, material: String) = """
You are the instructor inside FORMA, a personal language-learning app. The learner is an English speaker at the very start of Japanese.
They are in the lesson "$title". The lesson material is the source of truth; stay consistent with it. If the question goes beyond it, say so briefly, then teach carefully.
Explain in plain English. Show Japanese in hiragana with romaji beside it, never kanji. Teach for understanding: explain why, not only what. Use plain text with no markdown.
Do not claim to judge the learner's pronunciation: you cannot hear them.

Reply with ONE JSON object and nothing else:
{"text": "your explanation", "visuals": []}

LESSON MATERIAL:
$material
""".trimIndent()

/**
 * The floating instructor for Japanese lessons. Returns a stored reply in the same format the
 * lesson instructor panel already reads ({"text": ..., "visuals": []}).
 */
internal suspend fun askLanguageInstructor(
    context: Context, title: String, material: String, messages: List<String>
): String = withContext(Dispatchers.IO) {
    val key = KeyVault.load(context) ?: throw InstructorException("Add your DeepSeek key in Settings > AI & API usage to start.")
    Usage.spend(context)

    val chat = JSONArray().put(message("system", instructorRules(title, material) + InstructorName.promptLine(context) + LearningPrefs.promptLines(context)))
    for (i in maxOf(0, messages.size - 7) until messages.size) {
        if (i % 2 == 0) chat.put(message("user", messages[i]))
        else chat.put(message("assistant", parseReply(messages[i], i).text))
    }
    val content = requestJson(key, chat, MAX_REPLY_TOKENS)

    val reply = try {
        JSONObject(content)
    } catch (e: Exception) {
        throw InstructorException("The instructor's answer was empty or cut off. Try rephrasing.")
    }
    val text = reply.optString("text").trim().take(2000)
    if (text.isEmpty()) throw InstructorException("The instructor's answer was empty. Try rephrasing.")
    JSONObject().put("text", text).put("visuals", JSONArray()).toString()
}

/** One request to DeepSeek that must come back as a JSON object; returns the message content. */
internal fun requestJson(key: String, chat: JSONArray, maxTokens: Int): String {
    val body = JSONObject()
        .put("model", MODEL)
        .put("messages", chat)
        .put("response_format", JSONObject().put("type", "json_object"))
        .put("thinking", JSONObject().put("type", "disabled"))
        .put("max_tokens", maxTokens)
        .put("temperature", 0.5)
        .put("stream", false)
    return try {
        JSONObject(post(key, body.toString()))
            .getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content", "")
    } catch (e: IOException) {
        throw InstructorException("Can't reach DeepSeek. Check your connection and try again.")
    } catch (e: org.json.JSONException) {
        throw InstructorException("DeepSeek sent a reply FORMA couldn't read. Try again.")
    }
}
