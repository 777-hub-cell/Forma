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

internal fun DrawScope.line() = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

internal fun DrawScope.gear() {
    val path = Path()
    val r = size.minDimension / 2
    for (i in 0 until 32) {
        val a = Math.toRadians(i * 11.25 - 5.6)
        val d = if (i % 4 < 2) r * 0.95f else r * 0.72f
        val x = center.x + d * cos(a).toFloat()
        val y = center.y + d * sin(a).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, Ink, style = line())
    drawCircle(Ink, r * 0.28f, style = line())
}

internal fun DrawScope.atom() {
    for (angle in listOf(45f, -45f)) rotate(angle) {
        drawOval(
            Coral,
            topLeft = Offset(0f, size.height * 0.28f),
            size = Size(size.width, size.height * 0.44f),
            style = line()
        )
    }
}

internal fun DrawScope.pencil() {
    val w = size.width
    val path = Path().apply {
        moveTo(w * 0.08f, w * 0.92f)
        lineTo(w * 0.15f, w * 0.66f)
        lineTo(w * 0.70f, w * 0.11f)
        quadraticBezierTo(w * 0.80f, w * 0.03f, w * 0.89f, w * 0.11f)
        quadraticBezierTo(w * 0.97f, w * 0.20f, w * 0.89f, w * 0.30f)
        lineTo(w * 0.34f, w * 0.85f)
        close()
    }
    drawPath(path, Coral, style = line())
}

internal fun DrawScope.notebook() {
    val w = size.width
    drawRoundRect(
        Coral,
        topLeft = Offset(w * 0.1f, w * 0.14f),
        size = Size(w * 0.65f, w * 0.8f),
        cornerRadius = CornerRadius(w * 0.1f),
        style = line()
    )
    for (x in listOf(0.24f, 0.43f, 0.62f)) {
        drawLine(Coral, Offset(w * x, w * 0.05f), Offset(w * x, w * 0.22f), 2.dp.toPx(), StrokeCap.Round)
    }
    for (y in listOf(0.42f, 0.6f)) {
        drawLine(Coral, Offset(w * 0.27f, w * y), Offset(w * 0.54f, w * y), 2.dp.toPx(), StrokeCap.Round)
    }
    drawCircle(CardColor, w * 0.2f, Offset(w * 0.75f, w * 0.75f))
    drawLine(Coral, Offset(w * 0.64f, w * 0.88f), Offset(w * 0.93f, w * 0.59f), 4.dp.toPx(), StrokeCap.Round)
}