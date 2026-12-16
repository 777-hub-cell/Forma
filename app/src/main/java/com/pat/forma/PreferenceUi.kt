package com.pat.forma

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/*
 * Shared pieces for the preference screens (Learning, Practice, Reminders) and the store they save to.
 * Everything is kept on the phone in the "forma_settings" preferences file.
 */

internal val PrefBrown: Color get() = AccentOnPaper

internal object PrefStore {
    private fun p(c: Context) = c.getSharedPreferences("forma_settings", Context.MODE_PRIVATE)

    fun flag(c: Context, key: String, default: Boolean): Boolean = p(c).getBoolean(key, default)
    fun setFlag(c: Context, key: String, value: Boolean) = p(c).edit().putBoolean(key, value).apply()

    fun text(c: Context, key: String, default: String): String = p(c).getString(key, default) ?: default
    fun setText(c: Context, key: String, value: String) = p(c).edit().putString(key, value).apply()

    fun number(c: Context, key: String, default: Int): Int = p(c).getInt(key, default)
    fun setNumber(c: Context, key: String, value: Int) = p(c).edit().putInt(key, value).apply()

    fun long(c: Context, key: String, default: Long): Long = p(c).getLong(key, default)
    fun setLong(c: Context, key: String, value: Long) = p(c).edit().putLong(key, value).apply()
}

internal class PrefOption(val id: String, val label: String, val note: String = "")

@Composable
internal fun PrefPage(title: String, subtitle: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    LanguagePage {
        BackRow("Settings", onBack)
        Label(title, 28, weight = FontWeight.Medium)
        Label(subtitle, 14, Muted)
        Rule()
        content()
    }
}

@Composable
internal fun PrefHeading(text: String) =
    Label(text, 17, weight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))

/** A small switch. The row around it handles the tap. */
@Composable
internal fun PrefSwitch(on: Boolean) {
    Box(
        Modifier.size(width = 46.dp, height = 28.dp).background(if (on) Coral else Track, CircleShape).padding(3.dp),
        if (on) Alignment.CenterEnd else Alignment.CenterStart
    ) { Box(Modifier.size(22.dp).background(Color.White, CircleShape)) }
}

/** A row that switches something on or off. The whole row is the switch. */
@Composable
internal fun PrefToggle(title: String, note: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).toggleable(value, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp), Arrangement.spacedBy(4.dp)) {
            Label(title, 16)
            if (note.isNotEmpty()) Label(note, 12, Muted)
        }
        PrefSwitch(value)
    }
}

/** A row that shows its current choice and opens a list of options when tapped. */
@Composable
internal fun PrefSelect(
    title: String, note: String, options: List<PrefOption>, selected: String,
    valueLabel: String? = null, onChange: (String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val current = options.firstOrNull { it.id == selected } ?: options.first()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button) { open = true },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp), Arrangement.spacedBy(4.dp)) {
            Label(title, 16)
            if (note.isNotEmpty()) Label(note, 12, Muted)
        }
        Label(valueLabel ?: current.label, 14, PrefBrown)
    }
    if (open) PrefChoiceDialog(title, options, selected, onDismiss = { open = false }) {
        onChange(it)
        open = false
    }
}

@Composable
internal fun PrefChoiceDialog(
    title: String, options: List<PrefOption>, selected: String, onDismiss: () -> Unit, onPick: (String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(24.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Label(title, 20, weight = FontWeight.Medium, modifier = Modifier.padding(bottom = 8.dp))
            options.forEach { option ->
                val on = option.id == selected
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .selectable(on, role = Role.RadioButton) { onPick(option.id) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp), Arrangement.spacedBy(2.dp)) {
                        Label(option.label, 16, weight = FontWeight.Medium)
                        if (option.note.isNotEmpty()) Label(option.note, 12, Muted)
                    }
                    Box(Modifier.size(24.dp).border(2.dp, if (on) Coral else Track, CircleShape), Alignment.Center) {
                        if (on) Box(Modifier.size(12.dp).background(Coral, CircleShape))
                    }
                }
            }
        }
    }
}

/** Two to four side-by-side choices; the chosen one is outlined in the accent colour. */
@Composable
internal fun PrefSegmented(options: List<PrefOption>, selected: String, onChange: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEach { option ->
            val on = option.id == selected
            val shape = RoundedCornerShape(16.dp)
            Box(
                Modifier.weight(1f).heightIn(min = 56.dp).clip(shape)
                    .background(if (on) Coral.copy(alpha = 0.14f) else CardColor)
                    .border(if (on) 1.5.dp else 1.dp, if (on) Coral else Track, shape)
                    .selectable(on, role = Role.RadioButton) { onChange(option.id) },
                Alignment.Center
            ) { Label(option.label, 14, if (on) CoralText else Muted, FontWeight.Medium) }
        }
    }
}
