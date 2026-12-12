package com.pat.forma

import android.content.Context
import kotlinx.coroutines.delay
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LessonScreen(onBack: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var quote by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf("") }
    // Held here so the chat survives closing the panel. Alternates question, reply.
    var messages by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    BackHandler(open) { open = false }

    // The panel takes the lower part of the screen; the lesson above stays visible and scrollable.
    Column(Modifier.fillMaxSize().background(Paper).safeDrawingPadding()) {
        Box(Modifier.weight(0.45f)) {
            LessonContent(onBack, selected, onSelect = { selected = it }) {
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
            quote, messages, Modifier.weight(0.55f),
            onMessage = { messages = ArrayList(messages + it) },
            onClose = { open = false }
        )
    }
}

@Composable
private fun InstructorPanel(
    quote: String,
    messages: List<String>,
    modifier: Modifier,
    onMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    var draft by rememberSaveable { mutableStateOf("") }
    val waiting = messages.size % 2 == 1
    val scroll = rememberScrollState()
    val clipboard = LocalClipboardManager.current

    // Stand-in for the real request.
    LaunchedEffect(messages.size) {
        if (waiting) {
            delay(800)
            onMessage("Sample reply: the real instructor isn't connected yet.")
        }
    }
    LaunchedEffect(scroll.maxValue) { scroll.animateScrollTo(scroll.maxValue) }

    Column(
        modifier.fillMaxWidth()
            .background(CardColor, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("Your instructor", 17, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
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
                    Column {
                        SelectionContainer { Label(message, 16) }
                        Box(
                            Modifier.size(40.dp).clip(CircleShape)
                                .clickable { clipboard.setText(AnnotatedString(message)) },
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
                draft, { draft = it },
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
                        onMessage(draft.trim())
                        draft = ""
                    },
                Alignment.Center
            ) { SvgIcon(Svg.Send, 20.dp, Color.White, "Send") }
        }
    }
}
