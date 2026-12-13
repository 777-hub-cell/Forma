package com.pat.forma

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException

@Composable
fun LessonScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lesson = remember { loadLesson(context, "motion") }
    var open by rememberSaveable { mutableStateOf(false) }
    var quote by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf("") }
    // Held here so the chat survives closing the panel. Alternates question, reply.
    var messages by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var hasKey by remember { mutableStateOf(KeyVault.exists(context)) }
    val waiting = messages.size % 2 == 1
    BackHandler(open) { open = false }

    // The request lives here, not in the panel, so closing the panel doesn't cancel it or repeat it.
    LaunchedEffect(messages.size) {
        if (waiting) {
            val reply = try {
                askInstructor(context, lesson, quote, messages)
            } catch (e: InstructorException) {
                e.message ?: "Something went wrong. Try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Something went wrong. Try again."
            }
            messages = ArrayList(messages + reply)
        }
    }

    // The panel takes the lower part of the screen; the lesson above stays visible and scrollable.
    Column(Modifier.fillMaxSize().background(Paper).safeDrawingPadding()) {
        Box(Modifier.weight(0.45f)) {
            LessonContent(lesson, onBack, selected, onSelect = { selected = it }) {
                quote = it
                selected = ""
                open = true
            }
            if (!open) Box(
                Modifier.align(Alignment.BottomEnd).padding(16.dp).size(58.dp)
                    .clip(CircleShape).background(Coral)
                    .clickable { quote = ""; open = true }
                    .semantics { contentDescription = "Ask your instructor" },
                contentAlignment = Alignment.Center
            ) { SvgIcon(Svg.Chat, 26.dp, Color.White) }
        }
        if (open) InstructorPanel(
            quote, messages, waiting, hasKey, Modifier.weight(0.55f),
            onSend = { messages = ArrayList(messages + it) },
            onSaveKey = { key ->
                try {
                    KeyVault.save(context, key)
                    hasKey = true
                } catch (e: Exception) {
                    // Leave the key card showing so the student can try again.
                }
            },
            onForgetKey = { KeyVault.clear(context); hasKey = false },
            onClose = { open = false }
        )
    }
}

@Composable
internal fun InstructorPanel(
    quote: String,
    messages: List<String>,
    waiting: Boolean,
    hasKey: Boolean,
    modifier: Modifier,
    onSend: (String) -> Unit,
    onSaveKey: (String) -> Unit,
    onForgetKey: () -> Unit,
    onClose: () -> Unit
) {
    var draft by rememberSaveable { mutableStateOf("") }
    val scroll = rememberScrollState()
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(scroll.maxValue) { scroll.animateScrollTo(scroll.maxValue) }

    Column(
        modifier.fillMaxWidth()
            .background(CardColor, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("Your instructor", 17, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
            if (hasKey) Box(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onForgetKey).padding(horizontal = 12.dp),
                Alignment.Center
            ) { Label("Forget key", 13, Muted) }
            Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClose), Alignment.Center) {
                SvgIcon(Svg.Close, 22.dp, label = "Close instructor")
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(scroll).padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (quote.isNotEmpty()) Label(
                "“$quote”", 13, Muted,
                modifier = Modifier.background(Paper, RoundedCornerShape(12.dp)).padding(12.dp)
            )
            if (!hasKey) KeyCard(onSaveKey) else Label("What would you like me to explain?", 16)
            messages.forEachIndexed { i, message ->
                if (i % 2 == 0) {
                    // Only the student's messages get a bubble.
                    Box(Modifier.fillMaxWidth().padding(start = 48.dp), Alignment.CenterEnd) {
                        Label(message, 16, modifier = Modifier.background(Track, RoundedCornerShape(20.dp))
                            .padding(horizontal = 16.dp, vertical = 10.dp))
                    }
                } else {
                    val reply = remember(message) { parseReply(message, i) }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SelectionContainer { Label(reply.text, 16) }
                        for (visual in reply.visuals) when (visual) {
                            is Block.VectorComponents -> VectorComponents(visual)
                            is Block.Journey -> Journey(visual)
                            is Block.Equation -> Equation(visual)
                            else -> {}
                        }
                        Box(
                            Modifier.size(40.dp).clip(CircleShape)
                                .clickable { clipboard.setText(AnnotatedString(reply.text)) },
                            Alignment.CenterStart
                        ) { SvgIcon(Svg.Copy, 18.dp, Muted, "Copy reply") }
                    }
                }
            }
            if (waiting) Label("Thinking…", 15, Muted)
        }
        if (hasKey) Row(
            Modifier.fillMaxWidth().border(1.dp, Track, RoundedCornerShape(28.dp)).padding(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            BasicTextField(
                draft, { if (it.length <= 500) draft = it },
                Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)
                    .semantics { contentDescription = "Your question" },
                textStyle = TextStyle(color = Ink, fontSize = 16.sp, fontFamily = FontFamily.Serif),
                maxLines = 4,
                decorationBox = { field ->
                    if (draft.isEmpty()) Label("Ask your instructor", 16, Muted)
                    field()
                }
            )
            val canSend = draft.isNotBlank() && !waiting
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(if (canSend) Ink else Track)
                    .clickable(enabled = canSend) {
                        onSend(draft.trim())
                        draft = ""
                    },
                Alignment.Center
            ) { SvgIcon(Svg.Send, 20.dp, Color.White, "Send") }
        }
    }
}

@Composable
internal fun KeyCard(onSave: (String) -> Unit) {
    var key by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxWidth().background(Paper, RoundedCornerShape(16.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Label("Connect DeepSeek", 16, weight = FontWeight.Medium)
        Label(
            "Paste an API key from your DeepSeek account. It is encrypted on this phone and only used when you ask a question.",
            13, Muted
        )
        BasicTextField(
            key, { key = it },
            Modifier.fillMaxWidth().border(1.dp, Track, RoundedCornerShape(12.dp)).padding(12.dp)
                .semantics { contentDescription = "DeepSeek API key" },
            textStyle = TextStyle(color = Ink, fontSize = 15.sp, fontFamily = FontFamily.Monospace),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        val canSave = key.isNotBlank()
        Box(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                .background(if (canSave) Ink else Track)
                .clickable(enabled = canSave) { onSave(key); key = "" },
            Alignment.Center
        ) { Label("Save key", 15, Color.White, FontWeight.Medium) }
    }
}
