package com.pat.forma

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * FORMA visual engine, first pieces.
 *
 * Each visual is a Block that holds only data (numbers, text). The code here validates nothing
 * and trusts nothing: Lesson.kt has already checked the values, and every drawing is done from
 * those values with our own maths. Nothing here ever runs code or SVG that came from JSON.
 */

internal val Green = androidx.compose.ui.graphics.Color(0xFF5F8273)

private fun DrawScope.arrow(from: Offset, to: Offset, color: Color) {
    val w = 4.dp.toPx()
    val head = 12.dp.toPx()
    drawLine(color, from, to, w, StrokeCap.Round)
    val back = atan2(to.y - from.y, to.x - from.x) + PI.toFloat()
    for (side in listOf(-0.45f, 0.45f)) {
        val t = back + side
        drawLine(color, to, Offset(to.x + head * cos(t), to.y + head * sin(t)), w, StrokeCap.Round)
    }
}

// ---------------------------------------------------------------- journey

@Composable
internal fun Journey(block: Block.Journey) {
    val lo = minOf(0f, block.finish)
    val hi = block.forward
    fun frac(v: Float) = (v - lo) / (hi - lo)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(20.dp)).padding(16.dp)) {
            Canvas(
                Modifier.fillMaxWidth().height(90.dp)
                    .semantics { contentDescription = block.quote }
            ) {
                val left = 8.dp.toPx()
                val right = size.width - left
                fun x(v: Float) = left + (right - left) * frac(v)
                val upper = size.height * 0.3f
                val lower = size.height * 0.75f
                arrow(Offset(x(0f), upper), Offset(x(block.forward), upper), Coral)
                if (block.back > 0f) arrow(Offset(x(block.forward), lower), Offset(x(block.finish), lower), Green)
                drawCircle(Coral, 6.dp.toPx(), Offset(x(0f), upper))
            }
            Box(Modifier.fillMaxWidth()) {
                fun at(v: Float) = Modifier.align(BiasAlignment(2 * frac(v) - 1, 0f))
                val atStart = block.finish == 0f
                val atTurn = block.back == 0f
                Label(if (atStart) "Start and finish\n0 m" else "Start\n0 m", 13, modifier = at(0f))
                if (!atTurn) Label("Turn\n${block.forward.tidy()} m", 13, CoralText, modifier = at(block.forward))
                if (!atStart) Label("Finish\n${block.finish.tidy()} m", 13, Green, modifier = at(block.finish))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Fact("Distance", "${block.distance.tidy()} m", "Total ground covered.", CoralText, Modifier.weight(1f))
            Fact("Displacement", "${block.finish.tidy()} m", "Final position from start.", Green, Modifier.weight(1f))
        }
    }
}

// ---------------------------------------------------------------- vector components

@Composable
internal fun VectorComponents(block: Block.VectorComponents) {
    var angle by rememberSaveable(block.id) { mutableStateOf(block.angle) }
    val rad = Math.toRadians(angle.toDouble())
    val fx = (block.magnitude * cos(rad)).toFloat()
    val fy = (block.magnitude * sin(rad)).toFloat()
    val unit = if (block.unit.isEmpty()) "" else " ${block.unit}"

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(20.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(
                Modifier.fillMaxWidth().height(200.dp).semantics {
                    contentDescription = "Vector of size ${block.magnitude.tidy()}$unit at ${angle.tidy()} degrees. " +
                        "Horizontal component ${fx.tidy()}$unit, vertical component ${fy.tidy()}$unit."
                }
            ) {
                val pad = 16.dp.toPx()
                val origin = Offset(pad, size.height - pad)
                // Drawn length is fixed; the number shown in the cards carries the magnitude.
                val len = minOf(size.width - 2 * pad, size.height - 2 * pad)
                val tip = Offset(origin.x + len * cos(rad).toFloat(), origin.y - len * sin(rad).toFloat())
                val foot = Offset(tip.x, origin.y)

                drawLine(Track, origin, Offset(size.width - pad, origin.y), 2.dp.toPx())
                drawLine(Track, origin, Offset(origin.x, pad), 2.dp.toPx())
                drawLine(Green, origin, foot, 4.dp.toPx(), StrokeCap.Round)
                drawLine(
                    CoralText, foot, tip, 4.dp.toPx(), StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()))
                )
                arrow(origin, tip, Ink)
                val r = 36.dp.toPx()
                drawArc(
                    Muted, startAngle = -angle, sweepAngle = angle, useCenter = false,
                    topLeft = Offset(origin.x - r, origin.y - r), size = Size(2 * r, 2 * r),
                    style = Stroke(2.dp.toPx())
                )
            }
            if (block.interactive) {
                Label("Angle θ = ${angle.roundToInt()}°", 15, Muted)
                AngleSlider(angle) { angle = it }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Fact("Horizontal", "${fx.tidy()}$unit", "A cos θ", Green, Modifier.weight(1f))
            Fact("Vertical", "${fy.tidy()}$unit", "A sin θ", CoralText, Modifier.weight(1f))
        }
    }
}

private fun angleAt(x: Float, width: Int, pad: Float): Float =
    ((x - pad) / (width - 2 * pad) * 90f).coerceIn(0f, 90f).roundToInt().toFloat()

@Composable
private fun AngleSlider(value: Float, onChange: (Float) -> Unit) {
    val current by rememberUpdatedState(onChange)
    Canvas(
        Modifier.fillMaxWidth().height(44.dp)
            .pointerInput(Unit) {
                val pad = 14.dp.toPx()
                detectTapGestures { current(angleAt(it.x, size.width, pad)) }
            }
            .pointerInput(Unit) {
                val pad = 14.dp.toPx()
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    current(angleAt(change.position.x, size.width, pad))
                }
            }
            .semantics {
                contentDescription = "Angle in degrees"
                progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..90f)
                setProgress { v -> current(v.coerceIn(0f, 90f).roundToInt().toFloat()); true }
            }
    ) {
        val pad = 14.dp.toPx()
        val y = size.height / 2
        val x = pad + (size.width - 2 * pad) * value / 90f
        drawLine(Track, Offset(pad, y), Offset(size.width - pad, y), 6.dp.toPx(), StrokeCap.Round)
        drawLine(Coral, Offset(pad, y), Offset(x, y), 6.dp.toPx(), StrokeCap.Round)
        drawCircle(Coral, 12.dp.toPx(), Offset(x, y))
    }
}

// ---------------------------------------------------------------- equations

private val commands = mapOf(
    "\\theta" to "θ", "\\Delta" to "Δ", "\\times" to "×", "\\cdot" to "·", "\\pm" to "±",
    "\\approx" to "≈", "\\circ" to "°", "\\sqrt" to "√", "\\sin" to "sin", "\\cos" to "cos",
    "\\tan" to "tan", "\\," to " "
)

/**
 * Stand-in equation renderer: handles Greek letters, a few symbols, subscripts and superscripts.
 * It throws on any command it doesn't know, so unsupported LaTeX is caught when the lesson loads.
 * Replace this one function (and `Equation` below) when a real LaTeX renderer is chosen.
 */
internal fun simpleMath(src: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    fun group(): String {
        if (i < src.length && src[i] == '{') {
            val end = src.indexOf('}', i)
            require(end > i) { "Unclosed { in: $src" }
            return src.substring(i + 1, end).also { i = end + 1 }
        }
        return if (i < src.length) src[i++].toString() else ""
    }
    while (i < src.length) {
        val c = src[i]
        when (c) {
            '\\' -> {
                var j = i + 1
                while (j < src.length && src[j].isLetter()) j++
                if (j == i + 1) j = minOf(i + 2, src.length) // a symbol command such as \,
                val cmd = src.substring(i, j)
                append(commands[cmd] ?: error("Unsupported LaTeX command $cmd in: $src"))
                i = j
            }
            '_', '^' -> {
                i++
                val shift = if (c == '_') BaselineShift.Subscript else BaselineShift.Superscript
                withStyle(SpanStyle(baselineShift = shift, fontSize = 0.7.em)) { append(group()) }
            }
            '{', '}' -> i++
            else -> { append(c); i++ }
        }
    }
}

@Composable
internal fun Equation(block: Block.Equation) {
    Column(
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(20.dp)).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BasicText(
            simpleMath(block.latex),
            Modifier.semantics { contentDescription = block.latex },
            TextStyle(
                color = Ink, fontSize = 24.sp, fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Normal, textAlign = TextAlign.Center
            )
        )
        block.caption?.let { Label(it, 13, Muted) }
    }
}

// ---------------------------------------------------------------- shared

@Composable
internal fun Fact(title: String, value: String, note: String, color: Color, modifier: Modifier) {
    Column(modifier.background(color.copy(alpha = 0.12f), RoundedCornerShape(18.dp)).padding(14.dp)) {
        Label(title, 14, color)
        Label(value, 28, weight = FontWeight.Medium)
        Label(note, 12)
    }
}
