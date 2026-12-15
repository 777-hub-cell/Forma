package com.pat.forma

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

internal class Accent(val name: String, val main: Color, val text: Color)

internal val accents = listOf(
    Accent("Coral", Color(0xFFE97567), Color(0xFFBF6A60)),
    Accent("Clay", Color(0xFFC0703F), Color(0xFF9A552B)),
    Accent("Sage", Color(0xFF4F7A68), Color(0xFF3F6455)),
    Accent("Ocean", Color(0xFF4A7FB0), Color(0xFF3C6A96)),
    Accent("Plum", Color(0xFF8E5E95), Color(0xFF744A7B))
)

internal class TextSize(val name: String, val scale: Float)

/** Every Label is multiplied by this, on top of the phone's own font size setting. */
internal val textSizes = listOf(TextSize("Standard", 1.0f), TextSize("Large", 1.15f), TextSize("Largest", 1.3f))

/** The look of the app. Held in Compose state, so changing it redraws every screen at once. */
internal object Appearance {
    var accentIndex by mutableIntStateOf(0)
    var dark by mutableStateOf(false)
    var textIndex by mutableIntStateOf(1)
    val accent: Accent get() = accents[accentIndex]
    val textScale: Float get() = textSizes[textIndex].scale

    private fun prefs(context: Context) = context.getSharedPreferences("forma_appearance", Context.MODE_PRIVATE)

    fun load(context: Context) {
        dark = prefs(context).getBoolean("dark", false)
        accentIndex = prefs(context).getInt("accent", 0).coerceIn(accents.indices)
        textIndex = prefs(context).getInt("text", 1).coerceIn(textSizes.indices)
    }

    fun chooseAccent(context: Context, index: Int) {
        accentIndex = index
        prefs(context).edit().putInt("accent", index).apply()
    }

    fun chooseDark(context: Context, on: Boolean) {
        dark = on
        prefs(context).edit().putBoolean("dark", on).apply()
    }

    fun chooseText(context: Context, index: Int) {
        textIndex = index
        prefs(context).edit().putInt("text", index).apply()
    }
}

@Composable
fun AppearanceScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    LanguagePage {
        BackRow("Settings", onBack)
        Label("Appearance", 28, weight = FontWeight.Medium)
        Label("Theme, accent colour and text size, all in one place.", 14, Muted)

        Label("Theme", 20, weight = FontWeight.Medium)
        SoftCard {
            ChoiceRow("Light", "Warm paper background", !Appearance.dark, true) { Appearance.chooseDark(context, false) }
            Rule()
            ChoiceRow("Dark", "Easier on the eyes at night", Appearance.dark, true) { Appearance.chooseDark(context, true) }
        }

        Label("Accent colour", 20, weight = FontWeight.Medium)
        SoftCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                accents.forEachIndexed { index, accent ->
                    val on = index == Appearance.accentIndex
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(accent.main)
                            .selectable(on, role = Role.RadioButton) { Appearance.chooseAccent(context, index) }
                            .semantics { contentDescription = accent.name },
                        Alignment.Center
                    ) { if (on) SvgIcon(Svg.Check, 24.dp, Color.White) }
                }
            }
            Label(Appearance.accent.name, 14, Muted)
        }

        Label("Text size", 20, weight = FontWeight.Medium)
        SoftCard {
            textSizes.forEachIndexed { index, size ->
                if (index > 0) Rule()
                ChoiceRow(size.name, "${(size.scale * 100).toInt()}%", index == Appearance.textIndex, true) {
                    Appearance.chooseText(context, index)
                }
            }
        }

        SoftCard {
            Label("PREVIEW", 12, Muted)
            Label("Learn to see before you draw.", 18, weight = FontWeight.Medium)
            Label("This is how lesson text and descriptions will read.", 14, Muted)
        }
    }
}

@Composable
private fun ChoiceRow(title: String, note: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .selectable(selected, enabled, Role.RadioButton, onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Label(title, 16, if (enabled) Ink else Muted, FontWeight.Medium)
            Label(note, 12, Muted)
        }
        Box(
            Modifier.size(24.dp).border(2.dp, if (selected) Coral else Track, CircleShape),
            Alignment.Center
        ) { if (selected) Box(Modifier.size(12.dp).background(Coral, CircleShape)) }
    }
}
