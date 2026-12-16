package com.pat.forma

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

/**
 * Draws a diagram on a 100 x 60 grid. Commands are separated by ';':
 * L/D/A x1 y1 x2 y2 (line, dashed, arrow), C x y r, P x y (dot), R x y w h,
 * W x1 x2 y amplitude halfWaves (sine), T x y label.
 */
@Composable
internal fun Diagram(block: Block.Diagram) {
    val measurer = rememberTextMeasurer()
    val ink = Ink
    val accent = Coral
    Column(
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(100f / 60f).semantics { contentDescription = block.caption }) {
            val u = size.width / 100f
            val w = 2.dp.toPx()
            for (cmd in block.shapes.split(';')) {
                val t = cmd.trim().split(' ')
                fun n(i: Int) = t[i].toFloat() * u
                when (t[0]) {
                    "L" -> drawLine(ink, Offset(n(1), n(2)), Offset(n(3), n(4)), w)
                    "D" -> drawLine(ink, Offset(n(1), n(2)), Offset(n(3), n(4)), w / 2,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(2 * u, 2 * u)))
                    "A" -> {
                        val end = Offset(n(3), n(4))
                        drawLine(accent, Offset(n(1), n(2)), end, w)
                        val a = atan2(n(4) - n(2), n(3) - n(1))
                        for (s in floatArrayOf(2.6f, -2.6f))
                            drawLine(accent, end, end + Offset(cos(a + s), sin(a + s)) * (3 * u), w)
                    }
                    "C" -> drawCircle(ink, n(3), Offset(n(1), n(2)), style = Stroke(w))
                    "P" -> drawCircle(accent, 1.2f * u, Offset(n(1), n(2)))
                    "R" -> drawRect(ink, Offset(n(1), n(2)), Size(n(3), n(4)), style = Stroke(w))
                    "W" -> {
                        val path = Path()
                        for (i in 0..120) {
                            val f = i / 120f
                            val x = n(1) + (n(2) - n(1)) * f
                            val y = n(3) - n(4) * sin(f * t[5].toFloat() * PI.toFloat())
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, accent, style = Stroke(w))
                    }
                    "T" -> {
                        val text = measurer.measure(t.drop(3).joinToString(" "), TextStyle(color = ink, fontSize = 12.sp))
                        drawText(text, topLeft = Offset(n(1) - text.size.width / 2f, n(2) - text.size.height / 2f))
                    }
                }
            }
        }
        Label(block.caption, 14, Muted)
    }
}
