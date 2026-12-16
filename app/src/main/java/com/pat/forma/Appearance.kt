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
import androidx.compose.ui.text.font.FontFamily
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

internal class FontChoice(val name: String, val family: FontFamily)

/** System fonts only, so nothing has to be downloaded or bundled. */
internal val fontChoices = listOf(
    FontChoice("Serif", FontFamily.Serif),
    FontChoice("Sans", FontFamily.SansSerif),
    FontChoice("Mono", FontFamily.Monospace),
    FontChoice("Phone", FontFamily.Default)
)

/** The look of the app. Held in Compose state, so changing it redraws every screen at once. */
internal object Appearance {
    var accentIndex by mutableIntStateOf(0)
    var dark by mutableStateOf(false)
    var textIndex by mutableIntStateOf(1)
    var fontIndex by mutableIntStateOf(0)
    val font: FontFamily get() = fontChoices[fontIndex].family
    val accent: Accent get() = accents[accentIndex]
    val textScale: Float get() = textSizes[textIndex].scale

    private fun prefs(context: Context) = context.getSharedPreferences("forma_appearance", Context.MODE_PRIVATE)

    fun load(context: Context) {
        dark = prefs(context).getBoolean("dark", false)
        fontIndex = prefs(context).getInt("font", 0).coerceIn(fontChoices.indices)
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

    fun chooseFont(context: Context, index: Int) {
        fontIndex = index
        prefs(context).edit().putInt("font", index).apply()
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

        Label("Theme", 16, weight = FontWeight.Medium)
        PrefSegmented(
            listOf(PrefOption("light", "Light"), PrefOption("dark", "Dark")),
            if (Appearance.dark) "dark" else "light"
        ) { Appearance.chooseDark(context, it == "dark") }

        Row(Modifier.fillMaxWidth()) {
            Label("Accent colour", 16, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Label(Appearance.accent.name, 14, Muted)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            accents.forEachIndexed { index, accent ->
                val on = index == Appearance.accentIndex
                Box(
                    Modifier.size(48.dp).selectable(on, role = Role.RadioButton) { Appearance.chooseAccent(context, index) }
                        .semantics { contentDescription = accent.name },
                    Alignment.Center
                ) {
                    Box(Modifier.size(40.dp).background(accent.main, CircleShape), Alignment.Center) {
                        if (on) SvgIcon(Svg.Check, 22.dp, Color.White)
                    }
                }
            }
        }

        Label("Font", 16, weight = FontWeight.Medium)
        PrefSegmented(
            fontChoices.mapIndexed { index, font -> PrefOption("$index", font.name) },
            "${Appearance.fontIndex}"
        ) { Appearance.chooseFont(context, it.toInt()) }

        Label("Text size", 16, weight = FontWeight.Medium)
        PrefSegmented(
            textSizes.mapIndexed { index, size -> PrefOption("$index", size.name) },
            "${Appearance.textIndex}"
        ) { Appearance.chooseText(context, it.toInt()) }

        SoftCard {
            Label("PREVIEW", 12, Muted)
            Label("Learn to see before you draw.", 18, weight = FontWeight.Medium)
            Label("This is how lesson text and descriptions will read.", 14, Muted)
        }
    }
}
