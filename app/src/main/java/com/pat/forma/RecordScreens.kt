package com.pat.forma

import java.util.Locale
import java.text.SimpleDateFormat
import java.io.File
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.shape.CircleShape
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.compose.rememberLauncherForActivityResult
import android.graphics.BitmapFactory
import android.widget.Toast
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

private val Peach: Color get() = androidx.compose.ui.graphics.lerp(Paper, Appearance.accent.main, 0.2f)
private val Tile: Color get() = if (Appearance.dark) Color(0xFF332C27) else Color(0xFFEFE3D9)
private val Brown: Color get() = AccentOnPaper

private const val USER = "M12 4a4 4 0 1 0 0 8a4 4 0 1 0 0 -8zM5 21v-1c0-7 14-7 14 0v1"
private const val PALETTE = "M12 3a9 9 0 1 0 0 18c1.6 0 2-1 1.5-2s0-2 1.5-2h2a4 4 0 0 0 4-4c0-5-4-10-9-10zM7 11h.01M10 7h.01M15 7h.01"
private const val CAP = "M2 9l10-5 10 5-10 5zM6 11v6c3 3 9 3 12 0v-6M22 9v6"
private const val TARGET = "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 7a5 5 0 1 0 0 10a5 5 0 1 0 0-10M12 11v2"
private const val BELL = "M6 17V11a6 6 0 0 1 12 0v6l2 1H4zM10 21h4"
private const val DATA = "M5 6c0-4 14-4 14 0s-14 4-14 0v12c0 4 14 4 14 0V6M5 12c0 4 14 4 14 0"
private const val DOWNLOAD = "M12 4v11M7 11l5 5 5-5M4 17v3h16v-3"
private const val SHIELD = "M12 3l8 3v6c0 5-4 8-8 9-4-1-8-4-8-9V6zM9 12l2 2 4-4"
private const val INFO = "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 11v6M12 7h.01"
private const val BOOK = "M12 6C9 4 5 4 3 5v14c2-1 6-1 9 1 3-2 7-2 9-1V5c-2-1-6-1-9 1zM12 6v14"
private const val DUMBBELL = "M7 6v12M4 8v8M17 6v12M20 8v8M7 12h10"
private const val CLIPBOARD = "M8 5H5v16h14V5h-3M8 3h8v4H8zM9 14l2 2 4-4"
private const val BRAIN = "M12 5c-3-4-8 0-6 3-4 1-3 7 0 7 0 5 5 5 6 3 1 2 6 2 6-3 3 0 4-6 0-7 2-3-3-7-6-3zM12 5v13"

private fun profile(context: Context) = context.getSharedPreferences("forma_profile", Context.MODE_PRIVATE)
private fun photo(context: Context) = File(context.filesDir, "profile_photo")

@Composable
private fun soon(): () -> Unit {
    val context = LocalContext.current
    return { Toast.makeText(context, "Coming soon", Toast.LENGTH_SHORT).show() }
}

@Composable
private fun Page(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Paper).safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack), Alignment.CenterStart) {
                SvgIcon(Svg.Back, 22.dp, Brown, "Back")
            }
            Label(title, 24, weight = FontWeight.Bold)
        }
        content()
    }
}

@Composable
private fun Divider() = Box(Modifier.padding(vertical = 6.dp).fillMaxWidth().height(1.dp).background(Track))

@Composable
private fun Heading(text: String) = Label(text, 17, weight = FontWeight.Bold)

@Composable
private fun SettingRow(
    title: String, note: String, icon: String? = null, value: String? = null,
    dot: Boolean = false, onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) Box(Modifier.width(44.dp)) { SvgIcon(icon, 24.dp, Muted) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Label(title, 16, weight = FontWeight.Bold)
            Label(note, 12, Muted)
        }
        if (value != null) Label(value, 14, Brown)
        if (dot) Box(Modifier.size(28.dp).background(Coral, CircleShape))
        Spacer(Modifier.width(12.dp))
        SvgIcon(Svg.Chevron, 20.dp, Muted)
    }
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit, onProfile: () -> Unit, onRecords: () -> Unit, onAppearance: () -> Unit = {},
    onLearning: () -> Unit = {}, onPractice: () -> Unit = {}, onReminders: () -> Unit = {}
) {
    var page by rememberSaveable { mutableStateOf("") }
    if (page.isNotEmpty()) {
        InfoScreen(page) { page = "" }
        return
    }
    val later = soon()
    Page("Settings", onBack) {
        Label("YOUR LEARNING SPACE", 12, Muted)
        Row(Modifier.clickable(onClick = onProfile), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(64.dp).background(CardColor, RoundedCornerShape(18.dp)), Alignment.Center) {
                SvgIcon(USER, 30.dp, Muted)
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp), Arrangement.spacedBy(8.dp)) {
                Label("Your profile", 16, weight = FontWeight.Bold)
                Label("Display name and personal details", 12, Muted)
            }
            SvgIcon(Svg.Chevron, 20.dp, Muted)
        }
        Divider()
        SettingRow("Appearance", "Theme, accent colour and text size", PALETTE, onClick = onAppearance)
        Divider()
        Heading("Learning")
        SettingRow("Learning preferences", "Teaching style and difficulty", CAP, onClick = onLearning)
        SettingRow("Practice preferences", "Exercise defaults and difficulty", TARGET, onClick = onPractice)
        SettingRow("Reminders", "Study reminders and notifications", BELL, onClick = onReminders)
        Divider()
        Heading("Data & privacy")
        SettingRow("Academic records", "Progress, mastery and assessment history", DATA, onClick = onRecords)
        SettingRow("Backup & restore", "Export or restore your learning data", DOWNLOAD, onClick = later)
        SettingRow("AI & API usage", "Provider settings and usage limits", SHIELD, onClick = { page = "ai" })
        Divider()
        Heading("About")
        SettingRow("About FORMA", "Version, credits and information", INFO, onClick = { page = "about" })
        Label("FORMA", 12, Muted, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun Avatar(version: Int = 0) {
    val context = LocalContext.current
    val image = remember(version) { BitmapFactory.decodeFile(photo(context).path)?.asImageBitmap() }
    Box(Modifier.size(132.dp).clip(CircleShape).background(Peach), Alignment.Center) {
        if (image != null) Image(image, "Profile picture", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else SvgIcon(USER, 54.dp, Brown)
    }
}

@Composable
private fun Info(name: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Label(name, 14, Muted, modifier = Modifier.weight(1f))
        Label(value, 15, weight = FontWeight.Bold)
    }
}

@Composable
private fun Stats(vararg stats: Pair<String, String>) {
    stats.toList().chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pair.forEach { (value, name) ->
                Column(
                    Modifier.weight(1f).background(Tile, RoundedCornerShape(16.dp)).padding(16.dp),
                    Arrangement.spacedBy(20.dp)
                ) {
                    Label(value, 28, Brown, FontWeight.Bold)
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
fun ProfileScreen(onBack: () -> Unit, onEdit: () -> Unit) {
    val context = LocalContext.current
    val prefs = profile(context)
    val data = records()
    val since = remember {
        val first = context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
        SimpleDateFormat("MMMM yyyy", Locale.UK).format(Date(first))
    }
    val name = prefs.getString("name", "")!!.ifBlank { "Your name" }
    fun graded(list: List<SessionEntity>) = list.count { it.status == SessionStatus.GRADED }
    Page("Your profile", onBack) {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
            Avatar()
            Label(name, 18, weight = FontWeight.Bold)
            Label("Learner", 12, Muted)
            Label("Edit profile", 14, Brown, modifier = Modifier.clickable(onClick = onEdit).padding(10.dp))
        }
        Divider()
        Heading("Personal information")
        Info("Display name", name)
        Info("About me", prefs.getString("about", "")!!.ifBlank { "Not added" })
        Info("Instructor's name", InstructorName.get(context).ifBlank { "Not named" })
        Divider()
        Heading("Learning overview")
        // "Passed" needs a pass mark, which isn't set yet, so these stay at 0.
        Stats(
            "${data.lessons.size}" to "Lessons completed", "${data.practice.size}" to "Practice sessions",
            "0" to "Assessments passed", "0" to "Examinations passed"
        )
        Divider()
        Heading("Your learning journey")
        Info("Member since", since)
    }
}

@Composable
fun EditProfileScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = profile(context)
    val later = soon()
    var name by rememberSaveable { mutableStateOf(prefs.getString("name", "")!!) }
    var about by rememberSaveable { mutableStateOf(prefs.getString("about", "")!!) }
    var instructor by rememberSaveable { mutableStateOf(InstructorName.get(context)) }
    var version by remember { mutableStateOf(0) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            context.contentResolver.openInputStream(uri)?.use { input ->
                photo(context).outputStream().use { input.copyTo(it) }
            }
            version++
        }
    }
    Page("Edit profile", onBack) {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            Avatar(version)
            Label("Change profile picture", 14, Brown, modifier = Modifier.clickable {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }.padding(10.dp))
        }
        Field("Display name", "Your name", name, 1) { name = it.take(40) }
        Field("About me", "Tell us a little about yourself…", about, 4) { about = it.take(200) }
        Field("Instructor's name", "Your instructor", instructor, 1) { instructor = it.take(InstructorName.MAX_LENGTH) }
        Label("Give your AI instructor a name. It appears wherever your instructor speaks. Leave blank to keep \"Your instructor\".", 12, Muted)
        Label("Preferred learning language", 13, Brown)
        Row(Modifier.fillMaxWidth().outlined().clickable(onClick = later).padding(18.dp)) {
            Label("English", 16, modifier = Modifier.weight(1f))
            SvgIcon("M6 9l6 6 6-6", 20.dp, Muted)
        }
        PrimaryButton("Save changes") {
            prefs.edit().putString("name", name.trim()).putString("about", about.trim()).apply()
            InstructorName.set(context, instructor)
            onBack()
        }
    }
}

private fun Modifier.outlined() = background(CardColor, RoundedCornerShape(16.dp))
    .border(1.dp, Track, RoundedCornerShape(16.dp))

@Composable
private fun Field(name: String, hint: String, value: String, lines: Int, onChange: (String) -> Unit) {
    Label(name, 13, Brown)
    BasicTextField(
        value, onChange, Modifier.fillMaxWidth().outlined().padding(18.dp),
        textStyle = TextStyle(color = Ink, fontSize = 16.sp, fontFamily = Appearance.font),
        singleLine = lines == 1, minLines = lines,
        decorationBox = { field ->
            if (value.isEmpty()) Label(hint, 16, Muted)
            field()
        }
    )
}

@Composable
private fun HistoryCard(icon: String, title: String, note: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(18.dp),
        Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SvgIcon(icon, 22.dp, Brown)
            Label(title, 16, weight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 12.dp))
            SvgIcon(Svg.Chevron, 20.dp, Muted)
        }
        Label(note, 12, Muted)
    }
}

@Composable
fun RecordsScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val data = records()
    Page("Academic records", onBack) {
        Label("Your learning history, progress and achievements.", 13, Muted)
        Stats("${data.lessons.size}" to "Lessons completed", "${data.practice.size}" to "Practice sessions")
        Heading("Your academic history")
        HistoryCard(BOOK, "Lesson completions", "Every lesson you’ve completed, with dates.") { onOpen("lessons") }
        HistoryCard(DUMBBELL, "Practice history", "Exercises attempted, answers and feedback.") { onOpen("practice") }
        HistoryCard(CLIPBOARD, "Chapter assessments", "Assessment attempts, marks and results.") { onOpen("assessments") }
        HistoryCard(BRAIN, "Mastery", "Concepts understood, developing and needing revision.") { onOpen("mastery") }
        HistoryCard(CAP, "Stage examinations", "Formal examination attempts, scores and passes.") { onOpen("exams") }
        Label("Your records are stored on this device.", 12, Muted,
            modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun Empty(icon: String, title: String, note: String) {
    Column(
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(18.dp)).padding(28.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally
    ) {
        SvgIcon(icon, 40.dp, Color(0xFFC29A84))
        Label(title, 16, weight = FontWeight.Bold)
        BasicText(note, style = TextStyle(color = Muted, fontSize = 13.sp,
            fontFamily = Appearance.font, textAlign = TextAlign.Center))
    }
}

@Composable
private fun Entry(title: String, note: String) {
    Column(Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(16.dp)).padding(16.dp),
        Arrangement.spacedBy(6.dp)) {
        Label(title, 15, weight = FontWeight.Bold)
        Label(note, 12, Muted)
    }
}

private fun resultOf(s: SessionEntity): org.json.JSONObject? =
    try { s.resultJson?.let { org.json.JSONObject(it) } } catch (e: Exception) { null }

private fun answeredIn(s: SessionEntity): Int = resultOf(s)?.optInt("answered") ?: 0

private fun sessionNote(s: SessionEntity): String {
    val result = resultOf(s)
    if (result == null || !result.has("answered")) return s.status.name.lowercase().replace('_', ' ')
    val title = try { org.json.JSONObject(s.configJson).optString("scopeTitle") } catch (e: Exception) { "" }
    val score = "${result.optInt("correct")} of ${result.optInt("answered")} correct"
    return if (title.isEmpty()) score else "$title · $score"
}

@Composable
fun RecordScreen(kind: String, onBack: () -> Unit) {
    val data = records()
    val date = DateFormat.getDateInstance()
    @Composable
    fun sessions(list: List<SessionEntity>, icon: String, title: String, note: String) {
        if (list.isEmpty()) Empty(icon, title, note)
        else list.forEach { Entry(date.format(Date(it.startedAt)), sessionNote(it)) }
    }
    when (kind) {
        "lessons" -> Page("Lesson completions", onBack) {
            Label("A record of every lesson you’ve explicitly marked complete.", 13, Muted)
            Stats("${data.lessons.size}" to "Completed lessons",
                "${if (data.lessons.isEmpty()) 0 else 1}" to "Subjects explored")
            Heading("Completion history")
            if (data.lessons.isEmpty()) Empty(BOOK, "No completed lessons yet",
                "Once you mark a lesson complete, it will be recorded here.")
            data.lessons.forEach { Entry(lessonTitle(it), "Completed") }
        }
        "practice" -> Page("Practice history", onBack) {
            Label("Every exercise session you’ve attempted.", 13, Muted)
            Stats("${data.practice.size}" to "Sessions", "${data.practice.sumOf { answeredIn(it) }}" to "Questions attempted")
            Heading("All sessions")
            sessions(data.practice, CLIPBOARD, "No practice sessions yet",
                "When you practise, your sessions will appear here with their questions, answers and feedback.")
        }
        "assessments" -> Page("Chapter assessments", onBack) {
            Label("Your assessment attempts, marks and results.", 13, Muted)
            Stats("${data.assessments.size}" to "Assessments attempted", "0" to "Average marks")
            Heading("Assessment history")
            sessions(data.assessments, CLIPBOARD, "No assessments yet",
                "Your chapter assessment results will appear here after submission.")
        }
        "mastery" -> Page("Mastery", onBack) {
            Label("Your understanding of individual concepts across Mathematics and Physics.", 13, Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                listOf("Strong" to Green, "Developing" to Color(0xFFD08A4E), "Needs work" to Muted)
                    .forEach { (text, color) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(Modifier.size(10.dp).background(color, CircleShape))
                            Label(text, 13)
                        }
                    }
            }
            Heading("Mathematics")
            Entry("No mastery evidence yet", "Your understanding will be evaluated as you practise and complete assessments.")
            Heading("Physics")
            Entry("No mastery evidence yet", "Concepts will appear here as evidence is collected.")
            Label("Mastery is evidence-based, not simply a reflection of lesson completion.", 12, Muted)
        }
        else -> Page("Stage examinations", onBack) {
            Label("Your formal examination attempts and results.", 13, Muted)
            Stats("${data.exams.size}" to "Exams attempted", "0" to "Stages passed")
            Heading("Examination history")
            sessions(data.exams, CAP, "No examinations yet",
                "Your completed and attempted stage examinations will appear here.")
        }
    }
}
