package com.pat.forma

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun SubjectScreen(
    subject: Subject,
    onBack: () -> Unit,
    progress: Float = 0f,
    onBegin: () -> Unit = {},
    onTopic: (Topic) -> Unit = {}
) {
    LazyColumn(
        Modifier.fillMaxSize().background(Paper).safeDrawingPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onBack)
                        .semantics { contentDescription = "Back" },
                    contentAlignment = Alignment.Center
                ) { Label("←", 24) }
                Label(subject.name, 26)
            }
            Spacer(Modifier.height(20.dp))
            Column(
                Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(24.dp)).padding(16.dp)
            ) {
                Label(subject.headline, 22, weight = FontWeight.Medium)
                Spacer(Modifier.height(14.dp))
                Label(subject.description, 13, Muted)
                Spacer(Modifier.height(22.dp))
                Row {
                    Label("Overall progress", 15, modifier = Modifier.weight(1f))
                    Label(if (progress <= 0f) "Not started" else "${(progress * 100).toInt()}%", 13, Muted)
                }
                Spacer(Modifier.height(14.dp))
                ProgressBar(progress)
                Spacer(Modifier.height(14.dp))
                PrimaryButton(if (progress <= 0f) "Begin learning" else "Continue learning", onBegin)
            }
            Spacer(Modifier.height(24.dp))
            Label("Learning path", 16, weight = FontWeight.Medium)
            Spacer(Modifier.height(16.dp))
            Label(subject.pathIntro, 13, Muted)
            Spacer(Modifier.height(8.dp))
        }
        itemsIndexed(subject.topics, key = { _, t -> t.id }) { index, topic ->
            TopicRow(index + 1, topic) { onTopic(topic) }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Track))
        }
    }
}

@Composable
private fun TopicRow(number: Int, topic: Topic, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Label(number.toString().padStart(2, '0'), 14, CoralText, modifier = Modifier.width(30.dp))
        Box(
            Modifier.size(48.dp).background(CardColor, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) { TopicGlyph(topic.icon) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Label(topic.title, 15, weight = FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
            Label(topic.summary, 12, Muted)
        }
        Label("›", 24, Muted)
    }
}

@Composable
private fun TopicGlyph(icon: TopicIcon) {
    when (icon) {
        TopicIcon.Algebra -> Label("(×)", 18, Coral)
        TopicIcon.Powers -> Label("×²", 20, Coral)
        TopicIcon.Infinity -> Label("∞", 26, Coral)
        else -> Canvas(Modifier.size(20.dp)) { topicShape(icon) }
    }
}

/** Points are on a 20 x 20 grid. */
private fun DrawScope.topicShape(icon: TopicIcon) {
    val u = size.width / 20f
    fun path(vararg p: Int) {
        for (i in 0 until p.size - 3 step 2) drawLine(
            Coral, Offset(p[i] * u, p[i + 1] * u), Offset(p[i + 2] * u, p[i + 3] * u),
            2.dp.toPx(), StrokeCap.Round
        )
    }
    fun box(l: Int, t: Int, r: Int, b: Int) = path(l, t, r, t, r, b, l, b, l, t)
    fun dot(x: Int, y: Int, r: Int = 1) = drawCircle(Coral, r * u, Offset(x * u, y * u), style = line())
    when (icon) {
        TopicIcon.Calculator -> {
            box(3, 1, 17, 19); path(6, 5, 14, 5)
            for (x in listOf(7, 10, 13)) for (y in listOf(10, 14)) path(x, y, x, y)
        }
        TopicIcon.Shapes -> { path(10, 1, 14, 8, 6, 8, 10, 1); dot(5, 15, 3); box(12, 12, 18, 18) }
        TopicIcon.Triangle -> path(10, 2, 19, 17, 1, 17, 10, 2)
        TopicIcon.Axes -> { path(3, 2, 3, 17, 18, 17); path(3, 17, 9, 11) }
        TopicIcon.Vectors -> {
            path(3, 2, 3, 17, 18, 17); path(1, 5, 3, 2, 6, 5); path(15, 14, 18, 17, 15, 19)
            path(3, 17, 9, 11)
        }
        TopicIcon.Graph -> { box(2, 2, 18, 18); path(2, 13, 7, 8, 11, 12, 18, 6) }
        TopicIcon.Matrix -> {
            box(2, 2, 18, 18); path(2, 7, 18, 7); path(2, 13, 18, 13)
            path(7, 2, 7, 18); path(13, 2, 13, 18)
        }
        TopicIcon.Trend -> {
            path(2, 10, 8, 5, 11, 8, 18, 1)
            path(3, 19, 3, 15); path(8, 19, 8, 11); path(13, 19, 13, 13); path(18, 19, 18, 8)
        }
        TopicIcon.Bars -> { box(2, 10, 7, 18); box(7, 2, 13, 18); box(13, 7, 18, 18) }
        TopicIcon.Ruler -> {
            path(2, 6, 6, 2, 18, 14, 14, 18, 2, 6)
            path(6, 10, 8, 8); path(9, 13, 11, 11); path(12, 16, 14, 14)
        }
        TopicIcon.Orbit -> { dot(10, 10, 2); dot(10, 10, 8); dot(16, 4, 2); dot(4, 16, 2) }
        TopicIcon.Waves -> for (y in listOf(4, 10, 16)) path(2, y, 6, y - 2, 10, y, 14, y - 2, 18, y)
        TopicIcon.Bolt -> path(12, 1, 3, 12, 9, 12, 8, 19, 17, 8, 11, 8, 12, 1)
        TopicIcon.Thermometer -> { path(8, 12, 8, 3, 10, 1, 12, 3, 12, 12); dot(10, 15, 4); path(10, 7, 10, 14) }
        TopicIcon.Atom -> atom()
        TopicIcon.Tree -> {
            dot(10, 4, 2); dot(4, 16, 2); dot(16, 16, 2)
            path(10, 6, 10, 10); path(4, 14, 4, 10, 16, 10, 16, 14)
        }
        else -> Unit
    }
}