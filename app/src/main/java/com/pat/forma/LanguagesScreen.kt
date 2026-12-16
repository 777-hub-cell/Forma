package com.pat.forma

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pat.forma.record.FormaDatabase
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.UUID

internal val SoftTile: Color get() = if (Appearance.dark) Color(0xFF332C27) else Color(0xFFEFE3D9)
private val GreenTint = Color(0xFFE3F0E8)

// ---------------------------------------------------------------- shared pieces

@Composable
internal fun LanguagePage(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Paper).safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

@Composable
internal fun SoftCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(24.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
internal fun Rule() = Box(Modifier.fillMaxWidth().height(1.dp).background(Track))

@Composable
internal fun RoundButton(icon: String, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(if (enabled) Coral else Track)
            .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        Alignment.Center
    ) { SvgIcon(icon, 22.dp, Color.White) }
}

@Composable
internal fun OutlineButton(text: String, icon: String? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(shape).border(1.dp, Track, shape)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            SvgIcon(icon, 20.dp, CoralText)
            Spacer(Modifier.width(10.dp))
        }
        Label(text, 15, CoralText, FontWeight.Medium)
    }
}

/** "Listen" link: a speaker icon and a coral label, 48dp tall to be easy to tap. */
@Composable
internal fun ListenLink(text: String, onClick: () -> Unit) {
    Row(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SvgIcon(Svg.Volume, 20.dp, CoralText)
        Label(text, 14, CoralText)
    }
}

@Composable
internal fun Pill(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SvgIcon(Svg.Check, 16.dp, Green)
        Label(text, 12, Green)
    }
}

private fun whenText(timestamp: Long): String {
    val then = Calendar.getInstance().apply { timeInMillis = timestamp }
    val now = Calendar.getInstance()
    fun Calendar.dayKey() = get(Calendar.YEAR) * 1000 + get(Calendar.DAY_OF_YEAR)
    val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    return when (then.dayKey()) {
        now.dayKey() -> "Today"
        yesterday.dayKey() -> "Yesterday"
        else -> SimpleDateFormat("d MMMM", Locale.UK).format(Date(timestamp))
    }
}

// ---------------------------------------------------------------- Languages library

@Composable
fun LanguagesScreen(onBack: () -> Unit, onJapanese: () -> Unit) {
    LanguagePage {
        BackRow("Home", onBack)
        Label("Languages", 28, weight = FontWeight.Medium)
        Label("Your language learning", 13, Muted)
        Spacer(Modifier.height(10.dp))
        Label("Learn to communicate.", 24)
        Label("Build confidence in understanding, speaking, reading and writing.", 14, Muted)
        Spacer(Modifier.height(6.dp))
        Label("YOUR LANGUAGES", 12, Muted)
        LanguageCard("Japanese", "日本語", "日", enabled = true, onClick = onJapanese)
        LanguageCard("French", "Français", "Fr", enabled = false, onClick = {})
    }
}

@Composable
private fun LanguageCard(name: String, native: String, tile: String, enabled: Boolean, onClick: () -> Unit) {
    SoftCard(
        Modifier.clip(RoundedCornerShape(24.dp)).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(64.dp).background(SoftTile, RoundedCornerShape(18.dp)), Alignment.Center) {
                Label(tile, 26, if (enabled) CoralText else Muted)
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Label(name, 20, if (enabled) Ink else Muted, FontWeight.Medium)
                Label("$native · Language course", 13, Muted)
            }
        }
        Rule()
        Label("Listening · Speaking · Reading · Writing", 13, Muted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label(if (enabled) "Open course" else "Course coming soon", 14, if (enabled) CoralText else Muted, modifier = Modifier.weight(1f))
            if (enabled) SvgIcon(Svg.Forward, 20.dp, CoralText)
        }
    }
}

// ---------------------------------------------------------------- Japanese course

@Composable
fun JapaneseCourseScreen(onBack: () -> Unit, onLesson: (String) -> Unit, onTalk: () -> Unit) {
    val context = LocalContext.current
    val done by remember { FormaDatabase.get(context).dao().completedLessonIds() }.collectAsState(emptyList())
    val next = japaneseFoundations.firstOrNull { it.id !in done }
    val started = japaneseFoundations.any { it.id in done }

    LanguagePage {
        BackRow("Languages", onBack)
        Label("Japanese", 28, weight = FontWeight.Medium)
        Label("日本語", 20, CoralText)
        Label("Learn it. Understand it. Speak it.", 14, Muted)

        if (next != null) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(SoftTile)
                    .clickable { onLesson(next.id) }.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Label(if (started) "CONTINUE LEARNING" else "START LEARNING", 13, CoralText)
                Label(next.title, 24, weight = FontWeight.Medium)
                Label(next.summary, 14, Muted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label(if (started) "Continue lesson" else "Start lesson", 14, CoralText, modifier = Modifier.weight(1f))
                    Box(Modifier.size(48.dp).background(Coral, CircleShape), Alignment.Center) {
                        SvgIcon(Svg.Forward, 22.dp, Color.White, "Open lesson")
                    }
                }
            }
        } else {
            SoftCard {
                Label("You've completed every lesson available so far.", 16, weight = FontWeight.Medium)
                Label("More lessons are on the way. Meanwhile, keep talking with your AI partner.", 14, Muted)
            }
        }

        Spacer(Modifier.height(6.dp))
        Label("Your Japanese course", 22, weight = FontWeight.Medium)
        Label("A continuous path from the foundations to real conversations.", 14, Muted)

        for (unit in japaneseUnits) {
            if (unit.lessons.isEmpty()) {
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Label("${unit.number}  ·  ${unit.title}", 17, Muted, FontWeight.Medium, Modifier.weight(1f))
                        Label("Coming soon", 12, Muted)
                    }
                    Label(unit.summary, 13, Muted)
                }
            } else {
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Label("${unit.number}  ·  ${unit.title}", 17, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Pill("Available")
                    }
                    Label(unit.summary, 13, Muted)
                    val count = unit.lessons.count { it.id in done }
                    Label(
                        if (count == 0) "Not started" else "$count of ${unit.lessons.size} lessons completed",
                        13, CoralText
                    )
                    Rule()
                    unit.lessons.forEach { lesson -> LessonRow(lesson, lesson.id in done) { onLesson(lesson.id) } }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(CardColor)
                .clickable(onClick = onTalk).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(64.dp).background(SoftTile, RoundedCornerShape(18.dp)), Alignment.Center) {
                SvgIcon(Svg.Talk, 28.dp, CoralText)
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Label("Talk with your AI partner", 17, weight = FontWeight.Medium)
                Label("Start a conversation whenever you feel like speaking Japanese.", 13, Muted)
            }
            SvgIcon(Svg.Chevron, 20.dp, Muted)
        }
    }
}

@Composable
private fun LessonRow(lesson: JaLesson, done: Boolean, onClick: () -> Unit) {
    val icon = when (lesson.id) {
        "ja-sounds" -> Svg.Headphones
        "ja-hiragana-vowels" -> Svg.Book
        else -> Svg.Chat
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(48.dp).background(SoftTile, RoundedCornerShape(14.dp)), Alignment.Center) {
            SvgIcon(if (done) Svg.Check else icon, 22.dp, CoralText, if (done) "Completed" else null)
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Label(lesson.title, 16, weight = FontWeight.Medium)
            Label(lesson.courseNote, 12, Muted)
        }
        SvgIcon(Svg.Chevron, 20.dp, Muted)
    }
}

// ---------------------------------------------------------------- Conversation practice

@Composable
fun TalkScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val saved = remember {
        ConversationStore.all(context).filter { it.turns.any { t -> t.fromLearner } }.sortedByDescending { it.updatedAt }
    }

    LanguagePage {
        BackRow("Japanese", onBack)
        Label("Conversation practice", 28, weight = FontWeight.Medium)
        Label("Talk with your Japanese AI partner about real-life situations. Start whenever you like — you don't need a lesson first.", 14, Muted)
        Spacer(Modifier.height(4.dp))
        Label("Choose a situation", 20, weight = FontWeight.Medium)
        SoftCard {
            situations.forEachIndexed { i, situation ->
                if (i > 0) Rule()
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).clickable {
                        val conversation = Conversation(
                            id = UUID.randomUUID().toString(), title = situation.title, language = "Japanese",
                            kind = "Free conversation", lessonId = null, situation = situation.brief,
                            updatedAt = System.currentTimeMillis(), turns = emptyList()
                        )
                        ConversationStore.save(context, conversation)
                        onOpen(conversation.id)
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Label(situation.title, 16, modifier = Modifier.weight(1f))
                    SvgIcon(Svg.Chevron, 20.dp, Muted)
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Label("Conversations", 20, weight = FontWeight.Medium)
        Label("Your previous conversations with ${InstructorName.inSentence(androidx.compose.ui.platform.LocalContext.current)}.", 13, Muted)
        if (saved.isEmpty()) {
            SoftCard {
                Label("No conversations yet", 16, weight = FontWeight.Medium)
                Label("Once you reply in a conversation, it is saved here so you can come back to it.", 13, Muted)
            }
        } else saved.forEach { c ->
            val last = c.turns.last()
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CardColor)
                    .clickable { onOpen(c.id) }.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label(c.title, 17, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    SvgIcon(Svg.Chevron, 20.dp, Muted)
                }
                Label("${c.language}  ·  ${c.kind}  ·  ${whenText(c.updatedAt)}", 12, Muted)
                Label(last.text.take(60) + if (last.text.length > 60) "…" else "", 15, Muted)
            }
        }
    }
}
