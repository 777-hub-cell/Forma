package com.pat.forma

import android.content.Context
import com.pat.forma.record.FormaDatabase
import com.pat.forma.record.LessonCompletionEntity
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
internal fun LessonContent(
    lessonId: String,
    lesson: Lesson,
    onBack: () -> Unit,
    selected: String,
    onSelect: (String) -> Unit,
    onAsk: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("forma", Context.MODE_PRIVATE)
    var hint by remember { mutableStateOf(!prefs.getBoolean("hint_seen", false)) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.clickable(onClick = onBack).padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SvgIcon(Svg.Back, 20.dp, Muted)
                    Label("Physics", 16, Muted)
                }
                Label(lesson.title, 28, weight = FontWeight.Medium)
                Label(lesson.stage, 13, CoralText)
                if (hint) Label("Tip: press and hold any part to ask about it. Tap to dismiss.", 13, CoralText,
                    modifier = Modifier.clickable {
                        hint = false
                        prefs.edit().putBoolean("hint_seen", true).apply()
                    })
            }
        }
        items(lesson.blocks, key = { it.id }) { block ->
            Askable(block, selected, onSelect, onAsk) {
                when (block) {
                    is Block.Section -> Label(block.text, 22, weight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 14.dp))
                    is Block.Text -> Label(block.text, 16)
                    is Block.Journey -> Journey(block)
                    is Block.VectorComponents -> VectorComponents(block)
                    is Block.Equation -> Equation(block)
                    is Block.Diagram -> Diagram(block)
                    is Block.Lens -> LensDiagram(block)
                    is Block.Exercise -> Exercise(block)
                }
            }
        }
        item(key = "complete") { CompleteButton(lessonId) }
    }
}

@Composable
internal fun CompleteButton(lessonId: String) {
    val context = LocalContext.current
    val dao = remember { FormaDatabase.get(context).dao() }
    val done by remember { dao.completedLessonIds() }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    if (lessonId in done) Label("Lesson completed", 15, Green)
    else PrimaryButton("Mark lesson complete") {
        StudyLog.completed(context, lessonId); scope.launch { dao.markLessonComplete(LessonCompletionEntity(lessonId, System.currentTimeMillis())) }
    }
}

@Composable
private fun Exercise(block: Block.Exercise) {
    var chosen by rememberSaveable(block.id) { mutableStateOf(-1) }
    Column(
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Label("Your turn", 17, weight = FontWeight.Medium)
        Label(block.question, 19)
        block.options.forEachIndexed { i, text ->
            val shape = RoundedCornerShape(12.dp)
            Box(
                Modifier.fillMaxWidth().clip(shape)
                    .border(1.dp, if (chosen == i) Coral else Track, shape)
                    .clickable { chosen = i }.padding(14.dp)
            ) { Label(text, 15) }
        }
        if (chosen == block.answer) Label(block.right, 14, Green)
        else if (chosen >= 0) Label(block.wrong, 14, CoralText)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Askable(
    block: Block,
    selected: String,
    onSelect: (String) -> Unit,
    onAsk: (String) -> Unit,
    content: @Composable () -> Unit
) {
    Column {
        Box(Modifier.fillMaxWidth().combinedClickable(
            onClick = { onSelect("") },
            onLongClick = { onSelect(block.id) },
            onLongClickLabel = "Ask about this"
        )) { content() }
        if (selected == block.id) Label("Ask about this", 15, CoralText, FontWeight.Medium,
            Modifier.padding(top = 8.dp).fillMaxWidth()
                .background(Track, RoundedCornerShape(10.dp))
                .clickable { onAsk(block.quote) }.padding(14.dp))
    }
}
