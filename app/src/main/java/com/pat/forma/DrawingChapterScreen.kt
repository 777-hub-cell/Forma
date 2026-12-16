package com.pat.forma

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Proposed lesson outlines per chapter id. None of the lessons is written yet. */
private val chapterOutlines = mapOf(
    "dr-observation" to listOf(
        "Looking versus seeing" to "Draw what is there, not what you remember.",
        "Edges and outlines" to "Follow where one thing ends and another begins.",
        "Negative space" to "Use the gaps around an object to check its shape.",
        "Observation exercise" to "Study one everyday object with pencil and paper."
    )
)

@Composable
fun DrawingChapterScreen(chapterId: String, onBack: () -> Unit) {
    val chapter = drawingFoundations.firstOrNull { it.id == chapterId } ?: return
    val lessons = chapterOutlines[chapterId].orEmpty()
    LanguagePage {
        BackRow("Foundations", onBack)
        Label("CHAPTER ${chapter.number}", 12, CoralText)
        Label(chapter.title, 28, weight = FontWeight.Medium)
        Label(chapter.summary, 14, Muted)
        ObservationStudy(Modifier.fillMaxWidth(), ratio = 1.6f)
        Label(if (lessons.isEmpty()) "Lessons are coming soon." else "Lessons", 22, weight = FontWeight.Medium)
        Column {
            lessons.forEachIndexed { index, (title, note) ->
                if (index > 0) Rule()
                Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 12.dp), Arrangement.spacedBy(6.dp)) {
                        Label("${index + 1}.  $title", 17, weight = FontWeight.Medium)
                        Label(note, 12, Muted)
                    }
                    Label("Coming soon", 12, Muted)
                }
            }
        }
    }
}
