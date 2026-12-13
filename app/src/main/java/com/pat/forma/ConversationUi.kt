package com.pat.forma

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * One conversation with the AI partner: turns, a composer that accepts typing or speech, and
 * automatic saving. Used inline in lesson 1.3 and as a full screen for free conversations.
 */
@Composable
internal fun ConversationCard(initial: Conversation) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val speak = rememberSpeak()
    var turns by remember(initial.id) { mutableStateOf(initial.turns) }
    var draft by rememberSaveable(initial.id) { mutableStateOf("") }
    var waiting by remember(initial.id) { mutableStateOf(false) }
    var error by remember(initial.id) { mutableStateOf<String?>(null) }
    var hasKey by remember { mutableStateOf(KeyVault.exists(context)) }
    val dictate = rememberDictation { heard -> draft = if (draft.isBlank()) heard else "$draft $heard" }

    fun save(list: List<Turn>) =
        ConversationStore.save(context, initial.copy(turns = list, updatedAt = System.currentTimeMillis()))

    fun request(history: List<Turn>) {
        waiting = true
        error = null
        scope.launch {
            try {
                val reply = askPartner(context, initial, history)
                val updated = history + reply
                turns = updated
                save(updated)
            } catch (e: CancellationException) {
                throw e
            } catch (e: InstructorException) {
                error = e.message ?: "Something went wrong. Try again."
            } catch (e: Exception) {
                error = "Something went wrong. Try again."
            }
            waiting = false
        }
    }

    fun submit() {
        val text = draft.trim()
        if (text.isEmpty() || waiting) return
        val next = turns + Turn(fromLearner = true, text = text)
        turns = next
        draft = ""
        save(next)
        request(next)
    }

    // A free conversation starts with the partner's opening line.
    LaunchedEffect(initial.id, hasKey) {
        if (turns.isEmpty() && hasKey && !waiting) request(emptyList())
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        turns.forEach { turn ->
            if (turn.fromLearner) LearnerTurn(turn) else InstructorTurn(turn, speak)
        }
        if (waiting) Label("Thinking…", 15, Muted)
        error?.let { Label(it, 14, CoralText) }

        val stalled = turns.isNotEmpty() && turns.last().fromLearner
        if (hasKey && !waiting && (error != null || stalled)) {
            OutlineButton("Try again") { request(turns) }
        }

        if (!hasKey) {
            KeyCard { key ->
                try {
                    KeyVault.save(context, key)
                    hasKey = true
                } catch (e: Exception) {
                    // The key card stays so the learner can try again.
                }
            }
        } else {
            Composer(draft, { draft = it }, canSend = draft.isNotBlank() && !waiting, onSpeak = dictate, onSend = { submit() })
        }
        Label("Conversation saved automatically", 12, Muted)
    }
}

@Composable
private fun LearnerTurn(turn: Turn) {
    Column(
        Modifier.fillMaxWidth().background(SoftTile, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Label("YOUR RESPONSE", 12, CoralText)
        Label(turn.text, 18)
    }
}

@Composable
private fun InstructorTurn(turn: Turn, speak: (String) -> Unit) {
    var showEnglish by remember(turn.text) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(SoftTile, CircleShape), Alignment.Center) {
                SvgIcon(Svg.Chat, 20.dp, CoralText)
            }
            Label("Your instructor", 16, weight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(start = 12.dp))
            Label("Japanese", 13, Muted)
        }
        Label(turn.text, 21)
        if (turn.reading.isNotEmpty()) Label(turn.reading, 13, Muted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { ListenLink("Listen to pronunciation") { speak(turn.text) } }
            if (turn.english.isNotEmpty()) Box(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                    .clickable { showEnglish = !showEnglish }.padding(horizontal = 8.dp),
                Alignment.Center
            ) { Label(if (showEnglish) "Hide English" else "Show English", 14, Muted) }
        }
        if (showEnglish) Label(turn.english, 15, Muted)
        if (turn.feedback.isNotEmpty()) Column(
            Modifier.fillMaxWidth().background(Paper, RoundedCornerShape(14.dp)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Label("ABOUT YOUR LAST MESSAGE", 11, CoralText)
            Label(turn.feedback, 14)
        }
    }
}

@Composable
private fun Composer(
    draft: String, onDraft: (String) -> Unit, canSend: Boolean, onSpeak: () -> Unit, onSend: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth().border(1.dp, Track, RoundedCornerShape(24.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Label("Continue the conversation", 16, weight = FontWeight.Medium)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicTextField(
                draft, { if (it.length <= 300) onDraft(it) },
                Modifier.weight(1f).padding(vertical = 12.dp).semantics { contentDescription = "Your reply" },
                textStyle = TextStyle(color = Ink, fontSize = 17.sp, fontFamily = FontFamily.Serif),
                maxLines = 4,
                decorationBox = { field ->
                    Box {
                        if (draft.isEmpty()) Label("Type your response in Japanese…", 15, Muted)
                        field()
                    }
                }
            )
            RoundButton(Svg.Mic, "Speak your reply", onClick = onSpeak)
            RoundButton(Svg.Send, "Send", enabled = canSend, onClick = onSend)
        }
        Label(
            "You can type or speak. Speech is turned into text so you can check it before sending. " +
                "You can also ask your instructor for help with the button below.",
            12, Muted
        )
    }
}

/** Full-screen conversation, opened from the conversation list. */
@Composable
fun ConversationScreen(id: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val conversation = remember(id) { ConversationStore.get(context, id) }
    var confirmDelete by remember { mutableStateOf(false) }

    JapaneseClassroom(
        title = conversation?.title ?: "Conversation",
        material = "A free conversation with the AI partner. Situation: ${conversation?.situation.orEmpty()}"
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BackRow("Conversations", onBack)
            if (conversation == null) {
                Label("This conversation could not be found.", 16)
            } else {
                Label(conversation.title, 28, weight = FontWeight.Medium)
                Label("${conversation.language}  ·  ${conversation.kind}".uppercase(), 12, CoralText)
                ConversationCard(conversation)
                Rule()
                if (!confirmDelete) {
                    Label("Delete this conversation", 14, Muted, modifier = Modifier.heightIn(min = 48.dp)
                        .clickable { confirmDelete = true }.padding(vertical = 12.dp))
                } else {
                    Label("Delete it from this phone? This can't be undone.", 14, CoralText)
                    OutlineButton("Yes, delete it") {
                        ConversationStore.delete(context, conversation.id)
                        onBack()
                    }
                }
            }
        }
    }
}
