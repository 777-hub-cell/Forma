package com.pat.forma

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeScreen(
    onOpenMath: () -> Unit,
    onOpenPhysics: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLanguages: () -> Unit = {},
    onOpenPractice: () -> Unit = {},
    onOpenBiology: () -> Unit = {},
    onOpenDrawing: () -> Unit = {}
) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000)
        }
    }
    val hour = Calendar.getInstance().apply { time = now }.get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 12 -> "Good morning."
        hour < 17 -> "Good afternoon."
        else -> "Good evening."
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Paper)
            .verticalScroll(rememberScrollState())
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Label("FORMA", 26, modifier = Modifier.weight(1f))
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(CardColor)
                    .clickable(onClick = onOpenSettings)
                    .semantics { contentDescription = "Settings" },
                contentAlignment = Alignment.Center
            ) { SvgIcon(Svg.Gear, 24.dp) }
        }

        Spacer(Modifier.height(24.dp))
        Label(greeting, 27)
        Spacer(Modifier.height(10.dp))
        Label(SimpleDateFormat("h:mm a", Locale.UK).format(now).uppercase(), 24)
        Spacer(Modifier.height(10.dp))
        Label(SimpleDateFormat("EEEE · d MMMM", Locale.UK).format(now).uppercase(), 13, Muted)

        Spacer(Modifier.height(24.dp))
        LessonCard(progress = 0.35f)

        Spacer(Modifier.height(24.dp))
        Label("Explore your subjects", 23)
        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SubjectCard("Mathematics", "Build your foundations", Modifier.weight(1f), onClick = onOpenMath) {
                SvgIcon(Svg.Sigma, 28.dp, Coral)
            }
            SubjectCard("Physics", "Explore the universe", Modifier.weight(1f), onClick = onOpenPhysics) {
                SvgIcon(Svg.Atom, 28.dp, Coral)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SubjectCard("Biology", "Understand living things", Modifier.weight(1f), onClick = onOpenBiology) {
                SvgIcon(Svg.Leaf, 28.dp, Coral)
            }
            SubjectCard("Languages", "Learn to communicate", Modifier.weight(1f), onClick = onOpenLanguages) {
                SvgIcon(Svg.Globe, 28.dp, Coral)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SubjectCard("Drawing", "Practise your art", Modifier.weight(1f), onClick = onOpenDrawing) {
                SvgIcon(Svg.Pencil, 28.dp, Coral)
            }
            SubjectCard("Practice", "Work at your own pace", Modifier.weight(1f), onClick = onOpenPractice) {
                SvgIcon(Svg.Dumbbell, 28.dp, Coral)
            }
        }
    }
}

@Composable
private fun LessonCard(progress: Float) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CardColor)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Label("YOUR CURRENT LESSON", 13, CoralText, modifier = Modifier.weight(1f))
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { /* TODO: lesson menu */ }
                    .semantics { contentDescription = "Lesson options" },
                contentAlignment = Alignment.Center
            ) { SvgIcon(Svg.More, 22.dp, Muted) }
        }
        Spacer(Modifier.height(10.dp))
        Label("Classical Mechanics", 23)
        Spacer(Modifier.height(16.dp))
        Label("Physics · Chapter 02", 13, Muted)
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth()) {
            Label("Your progress", 13, Muted, modifier = Modifier.weight(1f))
            Label("${(progress * 100).toInt()}%", 15)
        }
        Spacer(Modifier.height(12.dp))
        ProgressBar(progress)
        Spacer(Modifier.height(12.dp))
        PrimaryButton("Resume lesson") { /* lesson screen not built yet */ }
    }
}

@Composable
private fun SubjectCard(
    title: String,
    subtitle: String,
    modifier: Modifier,
    outlined: Boolean = false,
    onClick: () -> Unit = {},
    icon: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .heightIn(min = 148.dp)
            .clip(shape)
            .background(CardColor)
            .then(if (outlined) Modifier.border(1.dp, Coral, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Box(Modifier.height(40.dp), contentAlignment = Alignment.CenterStart) { icon() }
        Spacer(Modifier.height(14.dp))
        Label(title, 16, weight = FontWeight.Medium)
        Spacer(Modifier.height(18.dp))
        Label(subtitle, 12, Muted)
    }
}
