package com.pat.forma

import android.content.Context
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

private val Green = Color(0xFF5F8273)
private const val INTRO = "Imagine walking along a straight road. You walk 5 metres forward, then turn around and walk 2 metres back."
private const val DIAGRAM = "Diagram: start at 0 m, walk forward to 5 m, turn around, finish at 3 m."
private const val DEFINITION = "Distance tells us how much ground you covered. Displacement tells us how far and in which direction you ended up from where you started."

@Composable
fun LessonScreen(onBack: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var quote by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf("") }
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
            ) { Label("?", 26, Color.White, FontWeight.Medium) }
        }
        if (open) InstructorPanel(quote, Modifier.weight(0.55f)) { open = false }
    }
}

@Composable
private fun LessonContent(
    onBack: () -> Unit,
    selected: String,
    onSelect: (String) -> Unit,
    onAsk: (String) -> Unit
) {
    val prefs = LocalContext.current.getSharedPreferences("forma", Context.MODE_PRIVATE)
    var hint by remember { mutableStateOf(!prefs.getBoolean("hint_seen", false)) }
    var answer by rememberSaveable { mutableStateOf(-1) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Label("←   Physics", 16, Muted, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 12.dp))
        Label("What is motion?", 28, weight = FontWeight.Medium)
        Label("Foundations of Physics · Section 3 of 4", 13, CoralText)
        Label("Distance and displacement", 22, weight = FontWeight.Medium)
        if (hint) Label("Tip: press and hold any part to ask about it. Tap to dismiss.", 13, CoralText,
            modifier = Modifier.clickable {
                hint = false
                prefs.edit().putBoolean("hint_seen", true).apply()
            })

        Askable(INTRO, selected, onSelect, onAsk) { Label(INTRO, 16) }
        Askable(DIAGRAM, selected, onSelect, onAsk) { Journey() }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Fact("Distance", "7 m", "Total ground covered.", CoralText, Modifier.weight(1f))
            Fact("Displacement", "3 m", "Final position from start, forward.", Green, Modifier.weight(1f))
        }
        Askable(DEFINITION, selected, onSelect, onAsk) { Label(DEFINITION, 16) }

        Column(
            Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(20.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Label("Your turn", 17, weight = FontWeight.Medium)
            Label("You walk 4 m forward, then 1 m backward. What is your displacement?", 19)
            listOf("3 m forward", "5 m forward", "4 m backward").forEachIndexed { i, text ->
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .border(1.dp, if (answer == i) Coral else Track, RoundedCornerShape(12.dp))
                        .clickable { answer = i }.padding(14.dp)
                ) { Label(text, 15) }
            }
            if (answer == 0) Label("Correct. You end 3 m ahead of where you started.", 14, Green)
            if (answer > 0) Label("Not quite. Find where you finish, not how far you walked.", 14, CoralText)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            // Sections 2 and 4 are not written yet.
            Label("Previous section", 15)
            Label("Next section →", 15, CoralText, FontWeight.Medium)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Askable(
    text: String,
    selected: String,
    onSelect: (String) -> Unit,
    onAsk: (String) -> Unit,
    content: @Composable () -> Unit
) {
    Column {
        Box(Modifier.fillMaxWidth().combinedClickable(
            onClick = { onSelect("") },
            onLongClick = { onSelect(text) },
            onLongClickLabel = "Ask about this"
        )) { content() }
        if (selected == text) Label("Ask about this", 15, CoralText, FontWeight.Medium,
            Modifier.padding(top = 8.dp).fillMaxWidth()
                .background(Track, RoundedCornerShape(10.dp))
                .clickable { onAsk(text) }.padding(14.dp))
    }
}

@Composable
private fun Journey() {
    Column(Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(20.dp)).padding(16.dp)) {
        Canvas(Modifier.fillMaxWidth().height(90.dp)) {
            val left = 8.dp.toPx()
            val right = size.width - left
            val three = left + (right - left) * 0.6f
            fun arrow(from: Float, to: Float, y: Float, color: Color) {
                val w = 4.dp.toPx()
                val back = if (to > from) -10.dp.toPx() else 10.dp.toPx()
                drawLine(color, Offset(from, y), Offset(to, y), w, StrokeCap.Round)
                drawLine(color, Offset(to, y), Offset(to + back, y - 8.dp.toPx()), w, StrokeCap.Round)
                drawLine(color, Offset(to, y), Offset(to + back, y + 8.dp.toPx()), w, StrokeCap.Round)
            }
            arrow(left, right, size.height * 0.3f, Coral)
            arrow(right, three, size.height * 0.75f, Green)
            drawCircle(Coral, 6.dp.toPx(), Offset(left, size.height * 0.3f))
        }
        Box(Modifier.fillMaxWidth()) {
            Label("Start\n0 m", 13)
            Label("Finish\n3 m", 13, Green, modifier = Modifier.align(BiasAlignment(0.2f, 0f)))
            Label("Turn\n5 m", 13, CoralText, modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
private fun Fact(title: String, value: String, note: String, color: Color, modifier: Modifier) {
    Column(modifier.background(color.copy(alpha = 0.12f), RoundedCornerShape(18.dp)).padding(14.dp)) {
        Label(title, 14, color)
        Label(value, 28, weight = FontWeight.Medium)
        Label(note, 12)
    }
}

@Composable
private fun InstructorPanel(quote: String, modifier: Modifier, onClose: () -> Unit) {
    var draft by rememberSaveable { mutableStateOf("") }
    // Alternates question, reply.
    var messages by rememberSaveable { mutableStateOf(arrayListOf<String>()) }

    Column(
        modifier.fillMaxWidth()
            .background(CardColor, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("Your instructor", 20, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Label("✕", 20, modifier = Modifier.clickable(onClick = onClose).padding(12.dp)
                .semantics { contentDescription = "Close instructor" })
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (quote.isNotEmpty()) Label("“$quote”", 13, Muted)
            Label("What would you like me to explain?", 15)
            messages.forEachIndexed { i, m ->
                Label(m, 15, modifier = Modifier.align(if (i % 2 == 0) Alignment.End else Alignment.Start)
                    .background(if (i % 2 == 0) Track else Paper, RoundedCornerShape(14.dp))
                    .padding(12.dp))
            }
        }
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                draft, { draft = it },
                Modifier.weight(1f).border(1.dp, Track, RoundedCornerShape(14.dp)).padding(14.dp)
                    .semantics { contentDescription = "Your question" },
                textStyle = TextStyle(color = Ink, fontSize = 15.sp, fontFamily = FontFamily.Serif),
                maxLines = 3,
                decorationBox = { field ->
                    if (draft.isEmpty()) Label("Ask your question…", 15, Muted)
                    field()
                }
            )
            Box(
                Modifier.padding(start = 8.dp).size(48.dp).clip(RoundedCornerShape(14.dp)).background(Coral)
                    .clickable(enabled = draft.isNotBlank()) {
                        messages = ArrayList(messages + draft.trim() + "Sample reply: the real instructor isn't connected yet.")
                        draft = ""
                    }
                    .semantics { contentDescription = "Send" },
                contentAlignment = Alignment.Center
            ) { Label("↑", 22, Color.White) }
        }
    }
}