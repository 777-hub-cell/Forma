package com.pat.forma

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** A one-off hint or explanation for the current question. */
@Composable
internal fun AskInstructor(itemId: Long, question: String, struggling: Boolean) {
    val context = LocalContext.current
    if (!PracticePrefs.instructorHelp(context)) return
    val scope = rememberCoroutineScope()
    var answer by remember(itemId) { mutableStateOf("") }
    var waiting by remember(itemId) { mutableStateOf(false) }

    fun ask() {
        if (waiting) return
        waiting = true
        val request = if (struggling) "I got this wrong. Explain how to solve it: $question"
        else "Give me a hint without revealing the answer: $question"
        scope.launch {
            answer = try {
                parseReply(askInstructor(context, Lesson("Practice", "", emptyList()), "", listOf(request)), 0).text
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.message ?: "Something went wrong. Try again."
            }
            waiting = false
        }
    }
    LaunchedEffect(itemId, struggling) {
        if (struggling && LearningPrefs.askAutomatically(context)) ask()
    }
    Label(
        if (waiting) "Thinking…" else InstructorName.askHint(context),
        15, CoralText, modifier = Modifier.clickable { ask() }.padding(vertical = 12.dp)
    )
    if (answer.isNotEmpty()) Label(answer, 15)
}
