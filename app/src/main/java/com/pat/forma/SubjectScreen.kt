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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun LevelBadge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(Paper, RoundedCornerShape(999.dp))
            .border(1.dp, Track, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Label(text, 11, AccentOnPaper, FontWeight.Medium)
    }
}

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
                ) { SvgIcon(Svg.Back, 24.dp) }
                Label(subject.name, 26)
            }
            Spacer(Modifier.height(20.dp))
            Column(
                Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(24.dp)).padding(16.dp)
            ) {
                subject.level?.let { levelText ->
                    LevelBadge(levelText)
                    Spacer(Modifier.height(12.dp))
                }
                Label(subject.headline, 22, weight = FontWeight.Medium)
                Spacer(Modifier.height(14.dp))
                Label(subject.description, 13, Muted)
                Spacer(Modifier.height(22.dp))
                Row {
                    Label("Overall progress", 15, modifier = Modifier.weight(1f))
                    Label(if (subject.topics.isEmpty()) "Coming soon" else if (progress <= 0f) "Not started" else "${(progress * 100).toInt()}%", 13, Muted)
                }
                Spacer(Modifier.height(14.dp))
                ProgressBar(progress)
                Spacer(Modifier.height(14.dp))
                if (subject.topics.isNotEmpty()) PrimaryButton(if (progress <= 0f) "Begin learning" else "Continue learning", onBegin)
                else Label("Lessons will appear here once the curriculum is ready.", 13, CoralText)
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
        ) { SvgIcon(topic.icon.svg(), 24.dp, Coral) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Label(topic.title, 15, weight = FontWeight.Medium)
            topic.level?.let { levelText ->
                Spacer(Modifier.height(4.dp))
                Label(levelText, 11, AccentOnPaper, FontWeight.Medium)
            }
            Spacer(Modifier.height(8.dp))
            Label(topic.summary, 12, Muted)
        }
        SvgIcon(Svg.Chevron, 20.dp, Muted)
    }
}

private fun TopicIcon.svg() = when (this) {
    TopicIcon.Atom -> Svg.Atom
    TopicIcon.Calculator -> Svg.Calculator
    TopicIcon.Algebra -> Svg.Algebra
    TopicIcon.Powers -> Svg.Powers
    TopicIcon.Shapes -> Svg.Shapes
    TopicIcon.Triangle -> Svg.Triangle
    TopicIcon.Axes -> Svg.Axes
    TopicIcon.Vectors -> Svg.Vectors
    TopicIcon.Graph -> Svg.Graph
    TopicIcon.Matrix -> Svg.Matrix
    TopicIcon.Trend -> Svg.Trend
    TopicIcon.Bars -> Svg.Bars
    TopicIcon.Tree -> Svg.Tree
    TopicIcon.Infinity -> Svg.Infinity
    TopicIcon.Ruler -> Svg.Ruler
    TopicIcon.Orbit -> Svg.Orbit
    TopicIcon.Waves -> Svg.Waves
    TopicIcon.Bolt -> Svg.Bolt
    TopicIcon.Cube -> Svg.Cube
    TopicIcon.Thermometer -> Svg.Thermometer
}
