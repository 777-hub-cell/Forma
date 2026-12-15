package com.pat.forma

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pat.forma.record.FormaDatabase
import kotlinx.coroutines.delay

// ---------------------------------------------------------------- Drawing home

@Composable
fun DrawingScreen(onBack: () -> Unit, onFoundations: () -> Unit, onReview: () -> Unit = {}) {
    LanguagePage {
        BackRow("Home", onBack)
        Label("FORMA / DRAWING", 12, CoralText)
        Label("Learn to draw.", 28, weight = FontWeight.Medium)
        Label("Train your eye, understand form, and bring what you imagine onto paper or screen.", 14, Muted)
        FormsStudy(Modifier.fillMaxWidth())

        Spacer(Modifier.height(4.dp))
        Label("Your drawing journey", 22, weight = FontWeight.Medium)
        Column {
            drawingJourney.forEachIndexed { index, stage ->
                if (index > 0) Rule()
                JourneyRow(index + 1, stage, if (stage.open) onFoundations else null)
            }
        }

        Spacer(Modifier.height(4.dp))
        Label("Two ways to create", 22, weight = FontWeight.Medium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ArtCaption("Traditional", "Pencil, paper, charcoal, ink and physical materials.", Modifier.weight(1f)) {
                TraditionalArt(Modifier.fillMaxWidth())
            }
            ArtCaption("Digital", "Tablet, stylus, layers, brushes and digital workflows.", Modifier.weight(1f)) {
                DigitalArt(Modifier.fillMaxWidth())
            }
        }

        NoteCard(
            "The principle",
            "Learn the skill first. Learn how different tools help you apply it second."
        )
        OutlineButton("Review your work", Svg.ImagePlus, onReview)
        PrimaryButton("Begin drawing foundations", onFoundations)
    }
}

/** A step on the journey. A row with no [onClick] has no screen yet: no chevron, not tappable. */
@Composable
private fun JourneyRow(number: Int, stage: DrawStage, onClick: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(stage.icon, stage.filled)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Label("$number.  ${stage.title}", 17, if (onClick != null) Ink else Muted, FontWeight.Medium)
            Label(stage.summary, 12, Muted)
        }
        if (onClick != null) SvgIcon(Svg.Chevron, 20.dp, Muted) else Label("Coming soon", 12, Muted)
    }
}

// ---------------------------------------------------------------- Foundations (stage 01)

private enum class PathState { Done, Current, UpNext, Locked }

@Composable
fun DrawingFoundationsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val done by remember { FormaDatabase.get(context).dao().completedLessonIds() }.collectAsState(emptyList())
    val total = drawingFoundations.size
    val finished = drawingFoundations.count { it.id in done }
    // The first lesson not yet completed, or -1 once all six are done.
    val current = drawingFoundations.indexOfFirst { it.id !in done }
    var notice by rememberSaveable { mutableStateOf<String?>(null) }

    fun showUnavailable(lesson: DrawLesson) {
        notice = "${lesson.title} is still being written. It will open here as soon as it's ready."
    }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(4000)
            notice = null
        }
    }

    Box(Modifier.fillMaxSize().background(Paper)) {
        LanguagePage {
            BackRow("Drawing", onBack)
            Label("FORMA / DRAWING", 12, CoralText)
            Label("FOUNDATIONS  ·  STAGE 01", 12, CoralText)
            Label("Learn to See.", 28, weight = FontWeight.Medium)
            Label("Before you draw what you imagine, learn to really see what is in front of you.", 14, Muted)
            ObservationSheet(Modifier.fillMaxWidth())

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Label("FOUNDATION PROGRESS", 12, Muted, modifier = Modifier.weight(1f))
                Label("$finished / $total lessons", 12, Muted)
            }
            ProgressBar(finished / total.toFloat())

            Spacer(Modifier.height(4.dp))
            Label("Your learning path", 22, weight = FontWeight.Medium)
            Column {
                drawingFoundations.forEachIndexed { index, lesson ->
                    if (index > 0) Rule()
                    val state = when {
                        lesson.id in done -> PathState.Done
                        index == current -> PathState.Current
                        current >= 0 && index == current + 1 -> PathState.UpNext
                        else -> PathState.Locked
                    }
                    LessonPathRow(lesson, state, started = finished > 0) { showUnavailable(lesson) }
                }
            }

            Spacer(Modifier.height(4.dp))
            Label("What you'll develop", 22, weight = FontWeight.Medium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ArtCaption("Observation", "Notice shape, edges and details.", Modifier.weight(1f)) {
                    ObservationStudy(Modifier.fillMaxWidth())
                }
                ArtCaption("Construction", "Understand how objects are built.", Modifier.weight(1f)) {
                    FormsStudy(Modifier.fillMaxWidth(), ratio = 1.3f)
                }
            }

            NoteCard(
                "Your tools",
                "A pencil and paper are enough to begin. Digital drawing exercises will also be introduced where they make sense."
            )
            if (current >= 0) {
                PrimaryButton(if (finished == 0) "Start first lesson" else "Continue learning") {
                    showUnavailable(drawingFoundations[current])
                }
            }
        }

        notice?.let { message ->
            Box(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(16.dp)) {
                Label(
                    message, 14, Color.White,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Coral)
                        .clickable { notice = null }
                        .padding(16.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }
    }
}

/** Only the current and completed lessons can be opened. The rest show a lock. */
@Composable
private fun LessonPathRow(lesson: DrawLesson, state: PathState, started: Boolean, onClick: () -> Unit) {
    val openable = state == PathState.Done || state == PathState.Current
    val status = when (state) {
        PathState.Done -> "Completed"
        PathState.Current -> if (started) "Continue here" else "Start here"
        PathState.UpNext -> "Up next"
        PathState.Locked -> "Locked"
    }
    Row(
        Modifier.fillMaxWidth()
            .then(if (openable) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(lesson.icon, lesson.filled)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Label("${lesson.number}.  ${lesson.title}", 17, weight = FontWeight.Medium)
            Label(lesson.summary, 12, Muted)
            Label(
                status, 12,
                when (state) {
                    PathState.Done -> Green
                    PathState.Current -> CoralText
                    else -> Muted
                }
            )
        }
        when (state) {
            PathState.Done -> SvgIcon(Svg.Check, 22.dp, Green, "Completed")
            PathState.Current -> SvgIcon(Svg.Chevron, 20.dp, Muted)
            else -> SvgIcon(Svg.Lock, 20.dp, Muted, "Locked")
        }
    }
}

// ---------------------------------------------------------------- shared pieces

@Composable
private fun IconTile(path: String, filled: Boolean) {
    Box(Modifier.size(56.dp).background(SoftTile, RoundedCornerShape(16.dp)), Alignment.Center) {
        SvgIcon(path, 26.dp, CoralText, filled = filled)
    }
}

/** An illustration with a title and a line of text under it. */
@Composable
private fun ArtCaption(title: String, text: String, modifier: Modifier, art: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        art()
        Spacer(Modifier.height(2.dp))
        Label(title, 17, weight = FontWeight.Medium)
        Label(text, 12, Muted)
    }
}

@Composable
private fun NoteCard(title: String, text: String) {
    Column(
        Modifier.fillMaxWidth().background(SoftTile, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Label(title, 15, CoralText, FontWeight.Medium)
        Label(text, 14, Ink)
    }
}
