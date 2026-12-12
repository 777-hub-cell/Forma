package com.pat.forma

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pat.forma.record.FormaDatabase
import com.pat.forma.record.SessionEntity
import com.pat.forma.record.SessionKind
import com.pat.forma.record.SessionStatus
import kotlinx.coroutines.flow.combine
import java.text.DateFormat
import java.util.Date

private const val PERSON = "M12 4a4 4 0 1 0 0 8a4 4 0 1 0 0 -8zM4 21c0-8 16-8 16 0"

private fun profile(context: Context) = context.getSharedPreferences("forma_profile", Context.MODE_PRIVATE)

@Composable
private fun Page(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Paper).safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BackRow("Back", onBack)
        Label(title, 28, weight = FontWeight.Medium)
        content()
    }
}

/** No [onClick] means the screen isn't built yet: no chevron, not tappable. */
@Composable
private fun Item(title: String, note: String, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Label(title, 16, weight = FontWeight.Medium)
            Label(note, 13, Muted)
        }
        if (onClick != null) SvgIcon(Svg.Chevron, 20.dp, Muted)
    }
}

@Composable
private fun Stats(vararg stats: Pair<String, String>) {
    stats.toList().chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pair.forEach { (value, name) ->
                Column(Modifier.weight(1f).background(Track, RoundedCornerShape(16.dp)).padding(16.dp)) {
                    Label(value, 26, CoralText, FontWeight.Medium)
                    Label(name, 12, Muted)
                }
            }
        }
    }
}

private class Records(
    val lessons: List<String> = emptyList(),
    val practice: List<SessionEntity> = emptyList(),
    val assessments: List<SessionEntity> = emptyList(),
    val exams: List<SessionEntity> = emptyList()
)

@Composable
private fun records(): Records {
    val context = LocalContext.current
    val flow = remember {
        val dao = FormaDatabase.get(context).dao()
        fun sessions(kind: SessionKind) =
            combine(dao.sessionsFor("physics", kind), dao.sessionsFor("mathematics", kind)) { a, b ->
                (a + b).sortedByDescending { it.startedAt }
            }
        combine(
            dao.completedLessonIds(), sessions(SessionKind.PRACTICE),
            sessions(SessionKind.CHAPTER_ASSESSMENT), sessions(SessionKind.STAGE_EXAM)
        ) { l, p, a, e -> Records(l, p, a, e) }
    }
    return flow.collectAsState(Records()).value
}

@Composable
fun SettingsScreen(onBack: () -> Unit, onProfile: () -> Unit, onRecords: () -> Unit) {
    val context = LocalContext.current
    Page("Settings", onBack) {
        Item("Your profile", "Display name and about you", onProfile)
        Item("Academic records", "Progress, mastery and history", onRecords)
        Item("AI & API usage", if (KeyVault.exists(context)) "DeepSeek key saved" else "No key yet. Add it from a lesson.")
        Item("Appearance", "Light theme. More options coming soon.")
        Item("Learning and practice preferences", "Coming soon")
        Item("Reminders", "Coming soon")
        Item("Backup & restore", "Coming soon")
    }
}

@Composable
fun ProfileScreen(onBack: () -> Unit, onEdit: () -> Unit) {
    val context = LocalContext.current
    val prefs = profile(context)
    val data = records()
    val since = remember { context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime }
    fun graded(list: List<SessionEntity>) = list.count { it.status == SessionStatus.GRADED }
    Page("Your profile", onBack) {
        Item(prefs.getString("name", "")!!.ifBlank { "Your name" }, "Edit profile", onEdit)
        Item("About me", prefs.getString("about", "")!!.ifBlank { "Not added" })
        Stats(
            "${data.lessons.size}" to "Lessons completed", "${data.practice.size}" to "Practice sessions",
            "${graded(data.assessments)}" to "Assessments graded", "${graded(data.exams)}" to "Exams graded"
        )
        Item("Member since", DateFormat.getDateInstance(DateFormat.LONG).format(Date(since)))
    }
}

@Composable
fun EditProfileScreen(onBack: () -> Unit) {
    val prefs = profile(LocalContext.current)
    var name by rememberSaveable { mutableStateOf(prefs.getString("name", "")!!) }
    var about by rememberSaveable { mutableStateOf(prefs.getString("about", "")!!) }
    Page("Edit profile", onBack) {
        Field("Display name", name, 1) { name = it.take(40) }
        Field("About me", about, 4) { about = it.take(200) }
        PrimaryButton("Save changes") {
            prefs.edit().putString("name", name.trim()).putString("about", about.trim()).apply()
            onBack()
        }
    }
}

@Composable
private fun Field(name: String, value: String, lines: Int, onChange: (String) -> Unit) {
    Label(name, 13, Muted)
    BasicTextField(
        value, onChange,
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(14.dp)).padding(16.dp),
        textStyle = TextStyle(color = Ink, fontSize = 16.sp, fontFamily = FontFamily.Serif),
        singleLine = lines == 1,
        minLines = lines
    )
}

@Composable
fun RecordsScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val data = records()
    Page("Academic records", onBack) {
        Stats("${data.lessons.size}" to "Lessons completed", "${data.practice.size}" to "Practice sessions")
        Item("Lesson completions", "Every lesson you've completed") { onOpen("lessons") }
        Item("Practice history", "Sessions you've attempted") { onOpen("practice") }
        Item("Chapter assessments", "Attempts and results") { onOpen("assessments") }
        Item("Mastery", "Concepts and their evidence") { onOpen("mastery") }
        Item("Stage examinations", "Formal attempts and results") { onOpen("exams") }
        Label("Your records are stored on this device.", 12, Muted)
    }
}

@Composable
fun RecordScreen(kind: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val data = records()
    val mastery by remember { FormaDatabase.get(context).dao().allMastery() }.collectAsState(emptyList())
    val (title, sessions) = when (kind) {
        "lessons" -> "Lesson completions" to emptyList()
        "practice" -> "Practice history" to data.practice
        "assessments" -> "Chapter assessments" to data.assessments
        "mastery" -> "Mastery" to emptyList()
        else -> "Stage examinations" to data.exams
    }
    val rows: List<Pair<String, String>> = when (kind) {
        "lessons" -> data.lessons.map { id ->
            (if (id == "motion") "What is motion?" else id) to "Completed"
        }
        "mastery" -> mastery.map { it.objectiveId to "${it.evidenceCount} pieces of evidence" }
        else -> sessions.map {
            DateFormat.getDateInstance().format(Date(it.startedAt)) to
                it.status.name.lowercase().replace('_', ' ')
        }
    }
    Page(title, onBack) {
        Stats("${rows.size}" to "Records")
        if (rows.isEmpty()) Item("Nothing here yet", "Records appear here as you learn.")
        rows.forEach { (a, b) -> Item(a, b) }
    }
}
