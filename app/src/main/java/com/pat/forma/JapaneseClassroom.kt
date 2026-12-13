package com.pat.forma

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

/**
 * The classroom around every Japanese lesson screen: the same floating coral instructor button
 * and the same instructor panel as the physics lessons, so the app feels like one app.
 * [material] is what the instructor is told the lesson contains.
 */
@Composable
internal fun JapaneseClassroom(title: String, material: String, content: @Composable () -> Unit) {
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf(false) }
    // Alternates question, reply. Held here so the chat survives closing the panel.
    var messages by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var hasKey by remember { mutableStateOf(KeyVault.exists(context)) }
    val waiting = messages.size % 2 == 1
    BackHandler(open) { open = false }

    LaunchedEffect(messages.size) {
        if (waiting) {
            val reply = try {
                askLanguageInstructor(context, title, material, messages)
            } catch (e: InstructorException) {
                e.message ?: "Something went wrong. Try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Something went wrong. Try again."
            }
            messages = ArrayList(messages + reply)
        }
    }

    Column(Modifier.fillMaxSize().background(Paper).safeDrawingPadding()) {
        Box(Modifier.weight(0.45f)) {
            content()
            if (!open) Box(
                Modifier.align(Alignment.BottomEnd).padding(16.dp).size(58.dp)
                    .clip(CircleShape).background(Coral)
                    .clickable { open = true }
                    .semantics { contentDescription = "Ask your instructor" },
                contentAlignment = Alignment.Center
            ) { SvgIcon(Svg.Chat, 26.dp, Color.White) }
        }
        if (open) InstructorPanel(
            "", messages, waiting, hasKey, Modifier.weight(0.55f),
            onSend = { messages = ArrayList(messages + it) },
            onSaveKey = { key ->
                try {
                    KeyVault.save(context, key)
                    hasKey = true
                } catch (e: Exception) {
                    // Leave the key card showing so the learner can try again.
                }
            },
            onForgetKey = { KeyVault.clear(context); hasKey = false },
            onClose = { open = false }
        )
    }
}
