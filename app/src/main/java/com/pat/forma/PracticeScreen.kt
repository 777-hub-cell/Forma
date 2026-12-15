package com.pat.forma

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pat.forma.record.FormaDatabase
import com.pat.forma.record.ScopeType
import com.pat.forma.record.SessionEntity
import com.pat.forma.record.SessionKind
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

private val PeachChip: Color get() = if (Appearance.dark) Color(0xFF45332C) else Color(0xFFF1DDD3)
private val RadioOff = Color(0xFFBFB3A8)

/** A full-width coral button that greys out when it can't be used. */
@Composable
internal fun ActionButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp))
            .background(if (enabled) Coral else Track)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        Alignment.Center
    ) { Label(text, 16, if (enabled) Color.White else Muted, FontWeight.Medium) }
}

private class Resumable(val session: SessionEntity, val answered: Int, val total: Int, val title: String)

@Composable
fun PracticeScreen(onBack: () -> Unit, onStart: (String) -> Unit) {
    val context = LocalContext.current
    val dao = remember { FormaDatabase.get(context).dao() }
    val scope = rememberCoroutineScope()
    val completed by remember { dao.completedLessonIds() }.collectAsState(emptyList())

    var subjectId by rememberSaveable { mutableStateOf("physics") }
    var scopeName by rememberSaveable { mutableStateOf("EVERYTHING") }
    var stageId by rememberSaveable { mutableStateOf("") }
    var chapterId by rememberSaveable { mutableStateOf("") }
    var difficulty by rememberSaveable { mutableStateOf(PracticePrefs.sessionDifficulty(context)) }
    var resume by remember { mutableStateOf<Resumable?>(null) }

    // Tidy up sessions that were interrupted before they had any questions, and offer to resume one that has.
    LaunchedEffect(Unit) {
        var found: Resumable? = null
        for (session in dao.practiceInProgress()) {
            val items = dao.itemsFor(session.id)
            if (items.isEmpty()) {
                dao.deleteSession(session.id)
            } else if (found == null) {
                val title = try { JSONObject(session.configJson).optString("scopeTitle") } catch (e: Exception) { "" }
                found = Resumable(session, items.count { it.responseJson != null }, items.size, title)
            }
        }
        resume = found
    }

    val subject = remember(subjectId) { loadCurriculumSubject(context, subjectId) }
    val done = completed.toSet()
    val subjectName = if (subjectId == "physics") "Physics" else "Mathematics"
    val stages = subject?.stages.orEmpty().filter { s -> s.chapters.any { it.availableCount > 0 } }
    val chapters = stages.flatMap { s -> s.chapters.filter { it.availableCount > 0 }.map { s to it } }
    val effectiveStage = stageId.ifEmpty { stages.firstOrNull()?.id.orEmpty() }
    val effectiveChapter = chapterId.ifEmpty { chapters.firstOrNull()?.second?.id.orEmpty() }

    val chosen: PracticeScope? = subject?.let {
        when (scopeName) {
            "EVERYTHING" -> resolveScope(it, ScopeType.EVERYTHING, null, done)
            "STAGE" -> resolveScope(it, ScopeType.STAGE, effectiveStage, done)
            "CHAPTER" -> resolveScope(it, ScopeType.CHAPTER, effectiveChapter, done)
            else -> null
        }
    }
    val doneInSubject = subject?.let { resolveScope(it, ScopeType.EVERYTHING, null, done)?.lessonIds?.size } ?: 0

    LanguagePage {
        BackRow("Home", onBack)
        Label("Practice.", 32, weight = FontWeight.Medium)
        Label("Your learning. Your pace.", 14, Muted)

        resume?.let { r ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(SoftTile)
                    .clickable { onStart(r.session.id) }.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Label("RESUME YOUR SESSION", 12, CoralText)
                Label(r.title.ifEmpty { "Practice session" }, 20, weight = FontWeight.Medium)
                Label("${r.answered} of ${r.total} answered", 13, Muted)
            }
        }

        SoftCard {
            SvgIcon(Svg.Dumbbell, 30.dp, Coral)
            Label("Create an exercise session", 20, weight = FontWeight.Medium)
            Label("Choose what you want to work on.", 14, Muted)
            Rule()

            Label("SUBJECT", 12, Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Chip("Physics", subjectId == "physics", Modifier.weight(1f)) { subjectId = "physics" }
                Chip("Mathematics", subjectId == "mathematics", Modifier.weight(1f)) { subjectId = "mathematics" }
            }

            Spacer(Modifier.height(4.dp))
            Label("PRACTICE SCOPE", 12, Muted)
            ScopeRow(
                "Everything I've learned",
                if (doneInSubject > 0) "Based on $doneInSubject completed lesson${if (doneInSubject == 1) "" else "s"}"
                else "Mark a lesson complete first",
                scopeName == "EVERYTHING", doneInSubject > 0
            ) { scopeName = "EVERYTHING" }
            ScopeRow("A particular stage", if (stages.isEmpty()) "No lessons available yet" else null,
                scopeName == "STAGE", stages.isNotEmpty()) { scopeName = "STAGE" }
            if (scopeName == "STAGE") stages.forEach { s ->
                SubRow(s.title, effectiveStage == s.id) { stageId = s.id }
            }
            ScopeRow("A particular chapter", if (chapters.isEmpty()) "No lessons available yet" else null,
                scopeName == "CHAPTER", chapters.isNotEmpty()) { scopeName = "CHAPTER" }
            if (scopeName == "CHAPTER") chapters.forEach { (s, c) ->
                SubRow("${c.title}  ·  ${s.title}", effectiveChapter == c.id) { chapterId = c.id }
            }
            ScopeRow("My weak areas", "Available once you have enough practice evidence", false, false) {}

            Rule()
            Label("DIFFICULTY", 12, Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("easy" to "Easy", "mixed" to "Mixed", "hard" to "Hard", "challenge" to "Challenge").forEach { (id, text) ->
                    val selected = difficulty == id
                    Box(
                        Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
                            .background(if (selected) Coral else SoftTile)
                            .clickable { difficulty = id },
                        Alignment.Center
                    ) { Label(text, 13, if (selected) Color.White else Muted) }
                }
            }

            ActionButton("Generate exercises", enabled = chosen != null) {
                val picked = chosen ?: return@ActionButton
                val session = SessionEntity(
                    id = UUID.randomUUID().toString(), kind = SessionKind.PRACTICE, subjectId = subjectId,
                    scopeType = picked.type, scopeId = picked.scopeId, startedAt = System.currentTimeMillis(),
                    configJson = JSONObject().put("subject", subjectName).put("difficulty", difficulty).put("count", PracticePrefs.length(context))
                        .put("scopeTitle", picked.title).put("lessonIds", org.json.JSONArray(picked.lessonIds)).toString()
                )
                scope.launch {
                    dao.insertSession(session)
                    onStart(session.id)
                }
            }
            if (chosen == null) Label(
                if (subject == null) "$subjectName has no lessons yet, so there is nothing to practise."
                else "Pick a scope that has lessons to practise.",
                13, CoralText
            )
        }
        Label(
            "Exercises are written for you from the lessons in your chosen scope. FORMA works out the answers to calculations itself.",
            12, Muted
        )
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp))
            .background(if (selected) PeachChip else SoftTile).clickable(onClick = onClick),
        Alignment.Center
    ) { Label(text, 16, if (selected) CoralText else Muted) }
}

@Composable
private fun ScopeRow(title: String, note: String?, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Label(title, 16, if (enabled) Ink else Muted)
            if (note != null) Label(note, 12, Muted)
        }
        Radio(selected && enabled)
    }
}

@Composable
private fun SubRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 16.dp).clip(RoundedCornerShape(12.dp))
            .background(if (selected) PeachChip else Color.Transparent).clickable(onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) { Label(text, 14, if (selected) CoralText else Ink) }
}

@Composable
private fun Radio(selected: Boolean) {
    Box(Modifier.size(28.dp).background(if (selected) Coral else RadioOff, CircleShape), Alignment.Center) {
        if (selected) Box(Modifier.size(10.dp).background(Color.White, CircleShape))
    }
}
