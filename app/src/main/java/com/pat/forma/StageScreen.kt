package com.pat.forma

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pat.forma.curriculum.CurriculumLoader
import com.pat.forma.curriculum.Progress
import com.pat.forma.curriculum.Stage

fun loadStage(context: Context, id: String): Stage {
    val text = context.assets.open("curriculum/physics.json").bufferedReader().use { it.readText() }
    return CurriculumLoader.loadSubject(text).stages.first { it.id == id }
}

@Composable
fun StageScreen(stageId: String, onBack: () -> Unit, onChapter: (String) -> Unit) {
    val context = LocalContext.current
    val stage = remember(stageId) { loadStage(context, stageId) }

    LazyColumn(
        Modifier.fillMaxSize().background(Paper).safeDrawingPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {
        item {
            BackRow("Physics", onBack)
            stage.level?.let { levelText ->
                LevelBadge(levelText)
                Spacer(Modifier.height(10.dp))
            }
            Label(stage.title, 28, weight = FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
            Label(stage.summary, 13, Muted)
            Spacer(Modifier.height(20.dp))
            stage.featuredChapter?.let { chapter ->
                Column(Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(24.dp)).padding(16.dp)) {
                    Label("Your first chapter", 22, weight = FontWeight.Medium)
                    Spacer(Modifier.height(14.dp))
                    Label(chapter.title, 16, weight = FontWeight.Medium)
                    Spacer(Modifier.height(10.dp))
                    Label(chapter.summary.orEmpty(), 13, Muted)
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton("Start chapter") { onChapter(chapter.id) }
                }
                Spacer(Modifier.height(24.dp))
            }
            Label(if (stage.chapters.isEmpty()) "Chapters are coming soon." else "Course contents", 16,
                weight = FontWeight.Medium)
        }
        itemsIndexed(stage.chapters, key = { _, c -> c.id }) { i, chapter ->
            val note = listOfNotNull(chapter.level, Progress.availabilityLabel(chapter)).joinToString(" · ")
            NumberedRow(i + 1, chapter.title, chapter.summary.orEmpty(), note) {
                onChapter(chapter.id)
            }
        }
    }
}

@Composable
internal fun BackRow(text: String, onBack: () -> Unit) {
    Row(
        Modifier.clickable(onClickLabel = "Back", onClick = onBack).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SvgIcon(Svg.Back, 20.dp, label = "Back")
        Label(text, 16, Muted)
    }
}

/** A row with no [onClick] is not available yet: no chevron, not tappable. */
@Composable
internal fun NumberedRow(number: Int, title: String, summary: String, note: String, onClick: (() -> Unit)?) {
    Column(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier) {
        Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Label(number.toString().padStart(2, '0'), 15, CoralText, modifier = Modifier.width(34.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Label(title, 16, weight = FontWeight.Medium)
                if (summary.isNotEmpty()) Label(summary, 13, Muted)
                Label(note, 12, Muted)
            }
            if (onClick != null) SvgIcon(Svg.Chevron, 20.dp, Muted)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Track))
    }
}
