package com.pat.forma

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.semantics.Role

internal val Paper: Color get() = if (Appearance.dark) Color(0xFF1A1715) else Color(0xFFF5EFE6)
internal val CardColor: Color get() = if (Appearance.dark) Color(0xFF25211E) else Color(0xFFFFFCF7)
internal val Ink: Color get() = if (Appearance.dark) Color(0xFFF2ECE4) else Color(0xFF24211E)
internal val Muted: Color get() = if (Appearance.dark) Color(0xFFABA198) else Color(0xFF6F6760)
/** Follow the accent colour chosen in Settings > Appearance. */
internal val Coral: Color get() = Appearance.accent.main
internal val CoralText: Color get() = Appearance.accent.text
/** Accent for icons and text on the page: lightened in dark mode so it stays readable. */
internal val AccentOnPaper: Color get() = if (Appearance.dark) lerp(Appearance.accent.main, Color.White, 0.25f) else Appearance.accent.text
internal val Track: Color get() = if (Appearance.dark) Color(0xFF3A3430) else Color(0xFFE8E1DA)

@Composable
internal fun Label(
    text: String,
    size: Int,
    color: Color = Ink,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier
) = BasicText(
    text,
    modifier,
    TextStyle(color = color, fontSize = (size * Appearance.textScale).sp, fontWeight = weight, fontFamily = Appearance.font)
)


@Composable
internal fun ProgressBar(progress: Float) {
    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Track)) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(Coral, CircleShape))
    }
}

@Composable
internal fun PrimaryButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp))
            .background(Coral).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Label(text, 16, Color.White, FontWeight.Medium)
            SvgIcon(Svg.Forward, 18.dp, Color.White)
        }
    }
}
