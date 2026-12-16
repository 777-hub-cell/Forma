package com.pat.forma

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

/** Converging lens on a 100 x 60 grid (1 unit = 1 cm). Drag or tap to move the object. */
@Composable
internal fun LensDiagram(block: Block.Lens) {
    var u by rememberSaveable(block.id) { mutableStateOf(30f) }
    val f = block.focal
    val atFocus = abs(u - f) < 0.5f
    val v = if (atFocus) 0f else u * f / (u - f)
    val m = if (atFocus) 0f else v / u
    val info = "Object ${u.roundToInt()} cm, focal length ${f.roundToInt()} cm. " + when {
        atFocus -> "Rays leave parallel, so no image forms."
        v > 0 -> "Image ${v.roundToInt()} cm beyond the lens: real, inverted, ${"%.1f".format(m)}× the size."
        else -> "Image ${(-v).roundToInt()} cm on the object’s side: virtual, upright, ${"%.1f".format(-m)}× the size."
    }
    val ink = Ink
    val accent = Coral
    Column(
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(
            Modifier.fillMaxWidth().aspectRatio(100f / 60f).clipToBounds()
                .semantics { contentDescription = info }
                .pointerInput(Unit) {
                    detectTapGestures { u = (50f - it.x * 100f / size.width).coerceIn(5f, 45f) }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        u = (50f - change.position.x * 100f / size.width).coerceIn(5f, 45f)
                    }
                }
        ) {
            val s = size.width / 100f
            val w = 2.dp.toPx()
            fun p(x: Float, y: Float) = Offset(x * s, y * s)
            val dash = PathEffect.dashPathEffect(floatArrayOf(2 * s, 2 * s))
            drawLine(ink, p(0f, 30f), p(100f, 30f), w / 2)
            drawLine(ink, p(50f, 6f), p(50f, 54f), w)
            drawCircle(ink, s, p(50f - f, 30f))
            drawCircle(ink, s, p(50f + f, 30f))
            val tip = p(50f - u, 20f)
            drawLine(accent, p(50f - u, 30f), tip, 2 * w)
            // Parallel ray bends through the far focal point; central ray goes straight on.
            drawLine(ink, tip, p(50f, 20f), w / 2)
            drawLine(ink, p(50f, 20f), p(100f, 20f + 500f / f), w / 2)
            drawLine(ink, tip, p(100f, 30f + 500f / u), w / 2)
            if (!atFocus) {
                val image = p(50f + v, 30f + 10f * m)
                drawLine(accent, p(50f + v, 30f), image, 2 * w,
                    pathEffect = if (v < 0) dash else null)
                if (v < 0) {
                    drawLine(ink, p(50f, 20f), image, w / 2, pathEffect = dash)
                    drawLine(ink, tip, image, w / 2, pathEffect = dash)
                }
            }
        }
        Label(info, 14, Muted)
        Label("Drag to move the object. The dots mark the focal points.", 13, CoralText)
    }
}
