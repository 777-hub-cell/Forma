package com.pat.forma

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pat.forma.curriculum.LessonStatus
import com.pat.forma.curriculum.Progress

@Composable
fun ChapterScreen(stageId: String, chapterId: String, onBack: () -> Unit, onLesson: (String) -> Unit) {
    val context = LocalContext.current
    val stage = remember(stageId) { loadStage(context, stageId) }
    val chapter = stage.chapters.first { it.id == chapterId }

    LazyColumn(
        Modifier.fillMaxSize().background(Paper).safeDrawingPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {
        item {
            BackRow(stage.title, onBack)
            chapter.level?.let { levelText ->
                LevelBadge(levelText)
                Spacer(Modifier.height(10.dp))
            }
            Label(chapter.title, 28, weight = FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
            Label(chapter.summary.orEmpty(), 13, Muted)
            Spacer(Modifier.height(10.dp))
            Label(Progress.availabilityLabel(chapter), 13, CoralText)
            Spacer(Modifier.height(20.dp))
            chapter.availableLessons.firstOrNull()?.let { first ->
                PrimaryButton("Start learning") { onLesson(first.id) }
                Spacer(Modifier.height(24.dp))
            }
            Label(if (chapter.lessons.isEmpty()) "Lessons are coming soon." else "Lessons", 16,
                weight = FontWeight.Medium)
        }
        itemsIndexed(chapter.lessons, key = { _, l -> l.id }) { i, lesson ->
            val ready = lesson.status == LessonStatus.AVAILABLE
            val statusLabel = if (ready) "Available" else "Coming soon"
            val note = listOfNotNull(lesson.level, statusLabel).joinToString(" · ")
            NumberedRow(i + 1, lesson.title, "", note,
                if (ready) ({ onLesson(lesson.id) }) else null)
        }
    }
}
