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
fun LessonScreen(lessonId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val lesson = remember(lessonId) { loadLesson(context, lessonId) }
    androidx.compose.runtime.LaunchedEffect(lessonId) { StudyLog.started(context, lessonId) }
    var open by rememberSaveable { mutableStateOf(false) }
    var quote by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf("") }
    // Held here so the chat survives closing the panel. Alternates question, reply.
    var messages by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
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
            LessonContent(lessonId, lesson, onBack, selected, onSelect = { selected = it }) {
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
            quote, messages, waiting, Modifier.weight(0.55f),
            onSend = { messages = ArrayList(messages + it) },
            onClose = { open = false }
        )
    }
}

@Composable
internal fun InstructorPanel(
    quote: String,
    messages: List<String>,
    waiting: Boolean,
    modifier: Modifier,
    onSend: (String) -> Unit,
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
            Label(InstructorName.title(androidx.compose.ui.platform.LocalContext.current), 17, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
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
            Label("What would you like me to explain?", 16)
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
        Row(
            Modifier.fillMaxWidth().border(1.dp, Track, RoundedCornerShape(28.dp)).padding(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            BasicTextField(
                draft, { if (it.length <= 500) draft = it },
                Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)
                    .semantics { contentDescription = "Your question" },
                textStyle = TextStyle(color = Ink, fontSize = 16.sp, fontFamily = Appearance.font),
                maxLines = 4,
                decorationBox = { field ->
                    if (draft.isEmpty()) Label(InstructorName.askHint(androidx.compose.ui.platform.LocalContext.current), 16, Muted)
                    field()
                }
            )
            val canSend = draft.isNotBlank() && !waiting
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(if (canSend) Coral else Track)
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
internal fun KeyEntry(onSave: (String) -> Unit) {
    var key by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BasicTextField(
            key, { key = it },
            Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(12.dp))
                .border(1.dp, Track, RoundedCornerShape(12.dp)).padding(14.dp)
                .semantics { contentDescription = "DeepSeek API key" },
            textStyle = TextStyle(color = Ink, fontSize = 15.sp, fontFamily = FontFamily.Monospace),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            decorationBox = { field ->
                Box {
                    if (key.isEmpty()) Label("Paste your DeepSeek API key", 14, Muted)
                    field()
                }
            }
        )
        Label("Encrypted on this phone and only used when you ask a question.", 12, Muted)
        val canSave = key.isNotBlank()
        Box(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                .background(if (canSave) Coral else Track)
                .clickable(enabled = canSave) { onSave(key); key = "" },
            Alignment.Center
        ) { Label("Save key", 15, if (canSave) Color.White else Muted, FontWeight.Medium) }
    }
}
