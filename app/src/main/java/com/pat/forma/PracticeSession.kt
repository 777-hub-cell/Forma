package com.pat.forma

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pat.forma.questions.ExpectedAnswer
import com.pat.forma.questions.Grading
import com.pat.forma.questions.Question
import com.pat.forma.record.AttachmentEntity
import com.pat.forma.record.AttachmentKind
import com.pat.forma.record.FormaDatabase
import com.pat.forma.record.ItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * One practice session. Everything that matters is read from the database, so rotating the phone
 * or being interrupted never loses an answer: the current question is simply the first one
 * without a recorded response.
 */
@Composable
fun PracticeSessionScreen(sessionId: String, onExit: () -> Unit) {
    val context = LocalContext.current
    val dao = remember { FormaDatabase.get(context).dao() }
    val scope = rememberCoroutineScope()

    androidx.compose.runtime.LaunchedEffect(sessionId) { StudyLog.practised(context) }
    var configJson by remember { mutableStateOf("{}") }
    var items by remember { mutableStateOf<List<ItemEntity>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var problem by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableStateOf(0) }
    var reviewId by rememberSaveable { mutableStateOf(-1L) }
    var attachTick by remember { mutableStateOf(0) }
    var attached by remember { mutableStateOf(0) }

    LaunchedEffect(sessionId, attempt) {
        loading = true
        problem = null
        val session = dao.getSession(sessionId)
        if (session == null) {
            problem = "This session could not be found."
        } else {
            configJson = session.configJson
            items = dao.itemsFor(sessionId)
            if (items.isEmpty()) {
                try {
                    createItems(context, dao, session)
                    items = dao.itemsFor(sessionId)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: InstructorException) {
                    problem = e.message ?: "Something went wrong. Try again."
                } catch (e: Exception) {
                    problem = "Something went wrong. Try again."
                }
            }
        }
        loading = false
    }

    val current = items.firstOrNull { it.id == reviewId } ?: items.firstOrNull { it.responseJson == null }
    val answered = items.count { it.responseJson != null }
    val correct = items.count { it.responseJson != null && (it.marks ?: 0) > 0 }
    val finished = !loading && problem == null && items.isNotEmpty() && current == null

    LaunchedEffect(finished) { if (finished) closeSession(dao, sessionId) }
    LaunchedEffect(current?.id, attachTick) {
        attached = current?.let { dao.attachmentsFor(it.id).size } ?: 0
    }

    fun leave() {
        scope.launch {
            closeSession(dao, sessionId)
            onExit()
        }
    }
    BackHandler(true) { leave() }

    val currentId by rememberUpdatedState(current?.id)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = currentId
        if (uri != null && target != null) scope.launch {
            val saved = withContext(Dispatchers.IO) {
                try {
                    val dir = File(context.filesDir, "working").apply { mkdirs() }
                    val file = File(dir, "$target-${System.currentTimeMillis()}.img")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        file.outputStream().use { input.copyTo(it) }
                    } ?: return@withContext null
                    file
                } catch (e: Exception) {
                    null
                }
            }
            if (saved == null) {
                Toast.makeText(context, "Couldn't attach that photo.", Toast.LENGTH_SHORT).show()
            } else {
                dao.insertAttachment(AttachmentEntity(itemId = target, filePath = saved.path, kind = AttachmentKind.WORKING_PHOTO))
                attachTick++
            }
        }
    }

    val config = remember(configJson) { try { JSONObject(configJson) } catch (e: Exception) { JSONObject() } }
    val difficultyLabel = when (config.optString("difficulty")) {
        "easy" -> "Easy"; "hard" -> "Hard"; "challenge" -> "Challenge"; else -> "Mixed"
    }
    val feedbackOn = remember { PracticePrefs.immediateFeedback(context) }
    val hintsOn = remember { PracticePrefs.hints(context) }
    val timedOn = remember { PracticePrefs.timed(context) }
    val subjectLabel = if (config.optString("subject").isNotEmpty()) config.optString("subject") else ""

    Column(
        Modifier.fillMaxSize().background(Paper).safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable { leave() }.padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SvgIcon(Svg.Back, 20.dp, label = "Back")
                Label("End session", 16, Muted)
            }
            Spacer(Modifier.weight(1f))
            Label("FORMA", 13, Muted)
        }
        val scopeTitle = config.optString("scopeTitle")

        when {
            loading -> {
                Label("PERSONAL PRACTICE", 12, CoralText)
                Label("Getting ready.", 32, weight = FontWeight.Medium)
                Label("Preparing your exercises from your lessons. This can take up to a minute.", 14, Muted)
            }
            problem != null -> {
                Label("PERSONAL PRACTICE", 12, CoralText)
                Label("Couldn't start.", 32, weight = FontWeight.Medium)
                Label(problem.orEmpty(), 14, CoralText)
                ActionButton("Try again") { attempt++ }
                OutlineButton("Leave") { leave() }
            }
            finished -> Summary(items, answered, correct, scopeTitle, !feedbackOn) { leave() }
            current != null -> {
                val question = remember(current.id) { decodeQuestion(current.snapshotJson) }
                Label("PERSONAL PRACTICE${if (subjectLabel.isEmpty()) "" else " · ${subjectLabel.uppercase()}"}", 12, CoralText)
                Label("Let's work.", 32, weight = FontWeight.Medium)
                Label("$scopeTitle · $difficultyLabel difficulty", 14, Muted)
                Row {
                    Label("Question ${current.position + 1} of ${items.size}", 13, Muted, modifier = Modifier.weight(1f))
                    if (timedOn && question.difficulty == "challenge") ChallengeTimer(current.id, current.responseJson == null)
                    else Label("No time limit", 13, Muted)
                }
                ProgressBar((current.position + 1) / items.size.toFloat())
                QuestionCard(
                    item = current, question = question, attached = attached, hintsOn = hintsOn, feedbackOn = feedbackOn,
                    onHint = {
                        if (current.hintsUsed < question.hints.size) scope.launch {
                            dao.updateItem(current.copy(hintsUsed = current.hintsUsed + 1))
                            items = dao.itemsFor(sessionId)
                        }
                    },
                    onAttach = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    onCheck = { response, seconds ->
                        scope.launch {
                            val graded = try {
                                Grading.grade(question, if (question.answer is ExpectedAnswer.Numeric) response.trim().replace(',', '.') else response)
                            } catch (e: Exception) {
                                null
                            }
                            if (graded != null) {
                                dao.updateItem(
                                    current.copy(
                                        responseJson = JSONObject().put("answer", response.trim()).toString(),
                                        marks = graded.marks, gradedBy = graded.gradedBy, timeSpentSeconds = seconds
                                    )
                                )
                                reviewId = current.id
                                items = dao.itemsFor(sessionId)
                            }
                        }
                    },
                    onNext = { reviewId = -1L }
                )
                Row {
                    Label("Session progress", 13, Muted, modifier = Modifier.weight(1f))
                    Label("$answered answered · $correct correct", 13, Muted)
                }
                Label("Exercises are generated from your lessons. Calculations are checked by FORMA.", 12, Muted)
            }
        }
    }
}

@Composable
private fun QuestionCard(
    item: ItemEntity,
    question: Question,
    attached: Int,
    hintsOn: Boolean,
    feedbackOn: Boolean,
    onHint: () -> Unit,
    onAttach: () -> Unit,
    onCheck: (String, Int) -> Unit,
    onNext: () -> Unit
) {
    val checked = item.responseJson != null
    val storedAnswer = remember(item.responseJson) {
        item.responseJson?.let { try { JSONObject(it).optString("answer") } catch (e: Exception) { "" } } ?: ""
    }
    var draft by rememberSaveable(item.id) { mutableStateOf("") }
    val numeric = question.answer as? ExpectedAnswer.Numeric
    val choice = question.answer as? ExpectedAnswer.MultipleChoice
    val options = remember(item.id) { choice?.let { Grading.shuffledOptions(it.options, item.id) } }
    val shownHints = item.hintsUsed.coerceAtMost(question.hints.size)
    val right = checked && (item.marks ?: 0) > 0
    val response = if (checked) storedAnswer else draft
    val shownAt = remember(item.id) { System.currentTimeMillis() }

    Column(
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(24.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Label(question.category.name.replace('_', ' '), 12, CoralText)
        Label(fillText(question.prompt, question), 21)
        AskInstructor(item.id, fillText(question.prompt, question), checked && !right)

        Column(
            Modifier.fillMaxWidth().background(Paper, RoundedCornerShape(20.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Label(if (numeric != null) "Your working" else "Your answer", 17, weight = FontWeight.Medium)
            if (numeric != null) {
                Label("Work through the calculation on paper or enter your answer below.", 13, Muted)
                Column(
                    Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(16.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Label("Your answer", 12, Muted)
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.width(150.dp)) {
                            BasicTextField(
                                response, { if (!checked && it.length <= 16) draft = it },
                                Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics { contentDescription = "Your answer" },
                                enabled = !checked, singleLine = true,
                                textStyle = TextStyle(color = Ink, fontSize = 24.sp, fontFamily = FontFamily.Serif)
                            )
                            Box(Modifier.fillMaxWidth().height(1.5.dp).background(Muted))
                        }
                        if (!numeric.unit.isNullOrEmpty()) Label(numeric.unit, 22, modifier = Modifier.padding(bottom = 6.dp))
                    }
                }
            } else if (options != null) {
                Label("Choose the best answer.", 13, Muted)
                options.forEach { option ->
                    val shape = RoundedCornerShape(14.dp)
                    val border = when {
                        checked && option.id == choice?.correctOptionId -> Green
                        checked && option.id == response -> Coral
                        !checked && option.id == draft -> Coral
                        else -> Track
                    }
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(shape).background(CardColor)
                            .border(2.dp, border, shape).clickable(enabled = !checked) { draft = option.id }
                            .padding(14.dp),
                        Alignment.CenterStart
                    ) { Label(option.text, 15) }
                }
            }
        }

        if (!checked) {
            Row(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onAttach),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SvgIcon(Svg.Camera, 22.dp, CoralText)
                Label(if (attached == 0) "Attach handwritten solution" else "Photo attached · add another", 15, CoralText)
            }
        } else if (attached > 0) {
            Label("$attached photo${if (attached == 1) "" else "s"} of your working saved with this question.", 13, Muted)
        }

        for (i in 0 until shownHints) {
            Label("Hint ${i + 1}: ${fillText(question.hints[i], question)}", 14, modifier = Modifier.background(Paper, RoundedCornerShape(12.dp)).padding(12.dp).fillMaxWidth())
        }
        if (!checked && hintsOn) Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Label("Need help?", 15, Muted, modifier = Modifier.weight(1f))
            if (shownHints < question.hints.size) Box(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onHint).padding(horizontal = 8.dp),
                Alignment.Center
            ) { Label(if (shownHints == 0) "Show hint" else "Show another hint", 15, CoralText) }
            else Label("No more hints", 14, Muted)
        }

        if (!checked) {
            ActionButton("Check answer", enabled = draft.isNotBlank()) {
                onCheck(draft, ((System.currentTimeMillis() - shownAt) / 1000).toInt())
            }
        } else if (!feedbackOn) {
            Label("Answer saved. Explanations come at the end of the session.", 14, Muted)
            ActionButton("Next question", onClick = onNext)
        } else {
            val expected = expectedValue(question)
            Label(if (right) "Correct." else "Not quite.", 18, if (right) Green else CoralText, FontWeight.Medium)
            if (!right) {
                if (numeric != null && expected != null) {
                    Label("The answer is ${fmtNum(expected)}${numeric.unit?.let { " $it" } ?: ""}.", 15)
                } else if (choice != null) {
                    Label("The correct answer is: ${choice.options.first { it.id == choice.correctOptionId }.text}", 15)
                }
            }
            Label("How to get there", 15, weight = FontWeight.Medium)
            question.solution.forEachIndexed { i, step -> Label("${i + 1}.  ${fillText(step, question)}", 14, Muted) }
            ActionButton("Next question", onClick = onNext)
        }
    }
}

@Composable
private fun Summary(
    items: List<ItemEntity>, answered: Int, correct: Int, scopeTitle: String, showSolutions: Boolean, onDone: () -> Unit
) {
    Label("PERSONAL PRACTICE", 12, CoralText)
    Label("Session complete.", 32, weight = FontWeight.Medium)
    Label(scopeTitle, 14, Muted)
    SoftCard {
        Label("$correct of $answered correct", 24, weight = FontWeight.Medium)
        val hints = items.sumOf { it.hintsUsed }
        Label(if (hints == 0) "No hints used." else "$hints hint${if (hints == 1) "" else "s"} used.", 14, Muted)
        Rule()
        items.forEach { item ->
            val q = remember(item.id) { decodeQuestion(item.snapshotJson) }
            val ok = (item.marks ?: 0) > 0
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(24.dp).background(if (ok) Green else Coral, CircleShape), Alignment.Center) {
                    SvgIcon(if (ok) Svg.Check else Svg.Close, 14.dp, Color.White, if (ok) "Correct" else "Incorrect")
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Label(fillText(q.prompt, q), 14)
                    if (showSolutions && !ok) q.solution.forEachIndexed { i, step -> Label("${i + 1}.  ${fillText(step, q)}", 12, Muted) }
                }
            }
        }
    }
    Label("This session is saved in your practice history.", 12, Muted)
    ActionButton("Done", onClick = onDone)
}

/** An optional, not enforced, suggested time for challenge questions. Counts up and turns coral once it is passed. */
@Composable
private fun ChallengeTimer(key: Long, running: Boolean, suggestedSeconds: Int = 180) {
    var seconds by remember(key) { mutableStateOf(0) }
    LaunchedEffect(key, running) {
        while (running) {
            delay(1000)
            seconds++
        }
    }
    val clock = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
    Label("Suggested ${suggestedSeconds / 60} min · $clock", 13, if (seconds > suggestedSeconds) CoralText else Muted)
}
