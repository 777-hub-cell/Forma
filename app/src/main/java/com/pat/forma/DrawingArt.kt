package com.pat.forma

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/*
 * Original pencil-study illustrations for the Drawing screens, drawn with Canvas.
 * They are generic subjects (sphere, cube, cylinder, apple, mug), not copies of anyone's artwork.
 */

private val Graphite = Color(0xFF3A3835)
private fun graphite(alpha: Float) = Graphite.copy(alpha = alpha)
private fun shade(alpha: Float) = Color.Black.copy(alpha = alpha)

private fun polygon(p0: Offset, p1: Offset, p2: Offset, p3: Offset? = null): Path = Path().apply {
    moveTo(p0.x, p0.y)
    lineTo(p1.x, p1.y)
    lineTo(p2.x, p2.y)
    if (p3 != null) lineTo(p3.x, p3.y)
    close()
}

/** A soft, flattened shadow: a radial fade squashed into an ellipse. */
private fun DrawScope.softShadow(cx: Float, cy: Float, rx: Float, ry: Float, alpha: Float) {
    val c = Offset(cx, cy)
    scale(1f, ry / rx, pivot = c) {
        drawCircle(
            Brush.radialGradient(0f to shade(alpha), 1f to shade(0f), center = c, radius = rx),
            radius = rx, center = c
        )
    }
}

private fun DrawScope.hatch(
    face: Path, x0: Float, x1: Float, y0: Float, y1: Float,
    step: Float, slant: Float, alpha: Float, width: Float
) {
    clipPath(face) {
        var x = x0
        while (x < x1) {
            drawLine(graphite(alpha), Offset(x, y0), Offset(x + slant, y1), strokeWidth = width)
            x += step
        }
    }
}

private fun DrawScope.sphere(cx: Float, cy: Float, r: Float) {
    softShadow(cx + 0.3f * r, cy + 0.98f * r, 1.35f * r, 0.3f * r, 0.28f)
    val light = Offset(cx - 0.35f * r, cy - 0.4f * r)
    drawCircle(
        Brush.radialGradient(
            0f to Color(0xFFF7F5F1), 0.5f to Color(0xFFCFCBC4), 1f to Color(0xFF85817C),
            center = light, radius = 1.6f * r
        ),
        radius = r, center = Offset(cx, cy)
    )
    drawCircle(graphite(0.35f), r, Offset(cx, cy), style = Stroke(max(1f, r * 0.02f)))
}

private fun DrawScope.cube(cx: Float, cy: Float, s: Float) {
    val a = 0.5f * s
    val edge = 0.62f * s
    val d = 0.28f * s
    val t = Offset(cx, cy - edge / 2 - d)
    val r = Offset(cx + a, cy - edge / 2)
    val c = Offset(cx, cy - edge / 2 + d)
    val l = Offset(cx - a, cy - edge / 2)
    val bl = Offset(cx - a, cy + edge / 2)
    val bc = Offset(cx, cy + edge / 2 + d)
    val br = Offset(cx + a, cy + edge / 2)
    softShadow(cx + 0.45f * s, cy + edge / 2 + d * 0.9f, 0.95f * s, 0.2f * s, 0.26f)

    val top = polygon(t, r, c, l)
    val left = polygon(l, c, bc, bl)
    val right = polygon(c, r, br, bc)
    drawPath(top, Color(0xFFF2EFEA))
    drawPath(left, Color(0xFFD6D2CB))
    drawPath(right, Color(0xFFA9A49E))

    val lw = max(1f, s * 0.012f)
    hatch(left, l.x - edge, c.x, t.y, bc.y, 0.06f * s, 0.3f * s, 0.28f, lw)
    hatch(right, c.x - edge, r.x, t.y, bc.y, 0.04f * s, 0.3f * s, 0.4f, lw)
    val outline = Stroke(lw * 1.4f, join = StrokeJoin.Round)
    for (face in listOf(top, left, right)) drawPath(face, graphite(0.7f), style = outline)
}

private fun DrawScope.cylinder(cx: Float, baseY: Float, rx: Float, height: Float, bright: Boolean = false) {
    val ry = rx * 0.3f
    val topY = baseY - height
    softShadow(cx + 0.4f * rx, baseY + ry * 0.4f, 1.7f * rx, 0.45f * rx, 0.26f)
    val body = Brush.horizontalGradient(
        0f to if (bright) Color(0xFFF4F1EC) else Color(0xFFE4E0DA),
        0.45f to Color(0xFFC9C5BE), 1f to Color(0xFF7E7A75),
        startX = cx - rx, endX = cx + rx
    )
    drawOval(body, Offset(cx - rx, baseY - ry), Size(2 * rx, 2 * ry))
    drawRect(body, Offset(cx - rx, topY), Size(2 * rx, height))
    val lw = max(1f, rx * 0.03f)
    hatch(
        polygon(Offset(cx - rx, topY), Offset(cx + rx, topY), Offset(cx + rx, baseY), Offset(cx - rx, baseY)),
        cx - rx, cx + rx, topY, baseY + ry, rx * 0.12f, rx * 0.35f, 0.22f, lw
    )
    drawOval(Color(0xFFF5F3EF), Offset(cx - rx, topY - ry), Size(2 * rx, 2 * ry))
    val line = Stroke(lw * 1.3f)
    drawOval(graphite(0.7f), Offset(cx - rx, topY - ry), Size(2 * rx, 2 * ry), style = line)
    drawLine(graphite(0.7f), Offset(cx - rx, topY), Offset(cx - rx, baseY), strokeWidth = lw * 1.3f)
    drawLine(graphite(0.7f), Offset(cx + rx, topY), Offset(cx + rx, baseY), strokeWidth = lw * 1.3f)
    drawArc(graphite(0.7f), 0f, 180f, false, Offset(cx - rx, baseY - ry), Size(2 * rx, 2 * ry), style = line)
}

private fun applePath(cx: Float, cy: Float, r: Float) = Path().apply {
    moveTo(cx, cy - 0.72f * r)
    cubicTo(cx + 0.35f * r, cy - 1.0f * r, cx + 1.05f * r, cy - 0.8f * r, cx + 1.0f * r, cy + 0.1f * r)
    cubicTo(cx + 0.95f * r, cy + 0.75f * r, cx + 0.45f * r, cy + 1.05f * r, cx + 0.1f * r, cy + 0.95f * r)
    cubicTo(cx + 0.05f * r, cy + 0.93f * r, cx - 0.05f * r, cy + 0.93f * r, cx - 0.1f * r, cy + 0.95f * r)
    cubicTo(cx - 0.45f * r, cy + 1.05f * r, cx - 0.95f * r, cy + 0.75f * r, cx - 1.0f * r, cy + 0.1f * r)
    cubicTo(cx - 1.05f * r, cy - 0.8f * r, cx - 0.35f * r, cy - 1.0f * r, cx, cy - 0.72f * r)
    close()
}

/** An apple, with optional construction guides (a bounding circle and a centre cross) around it. */
private fun DrawScope.apple(cx: Float, cy: Float, r: Float, guides: Boolean) {
    val lw = max(1f, r * 0.03f)
    if (guides) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(r * 0.08f, r * 0.07f))
        val guide = graphite(0.28f)
        drawCircle(guide, 1.18f * r, Offset(cx, cy), style = Stroke(lw * 0.8f, pathEffect = dash))
        drawLine(guide, Offset(cx, cy - 1.45f * r), Offset(cx, cy + 1.3f * r), lw * 0.8f, pathEffect = dash)
        drawLine(guide, Offset(cx - 1.45f * r, cy), Offset(cx + 1.45f * r, cy), lw * 0.8f, pathEffect = dash)
    }
    softShadow(cx + 0.25f * r, cy + 1.0f * r, 1.2f * r, 0.22f * r, 0.26f)
    val body = applePath(cx, cy, r)
    val light = Offset(cx - 0.4f * r, cy - 0.4f * r)
    drawPath(
        body,
        Brush.radialGradient(
            0f to Color(0xFFF6F4F0), 0.5f to Color(0xFFCFCBC4), 1f to Color(0xFF7F7B76),
            center = light, radius = 1.6f * r
        )
    )
    clipPath(body) {
        for (i in 0 until 16) {
            val x = cx + 0.1f * r + i * 0.075f * r
            drawLine(
                graphite(0.3f), Offset(x, cy - 0.3f * r + i * 0.02f * r),
                Offset(x - 0.5f * r, cy + 1.2f * r), strokeWidth = lw * 0.8f
            )
        }
    }
    drawPath(body, graphite(0.75f), style = Stroke(lw * 1.3f))

    val stem = Path().apply {
        moveTo(cx, cy - 0.7f * r)
        quadraticBezierTo(cx + 0.02f * r, cy - 1.0f * r, cx + 0.16f * r, cy - 1.2f * r)
    }
    drawPath(stem, graphite(0.75f), style = Stroke(lw * 2f, cap = StrokeCap.Round))
    val sx = cx + 0.05f * r
    val sy = cy - 1.0f * r
    val leaf = Path().apply {
        moveTo(sx, sy)
        quadraticBezierTo(sx - 0.15f * r, sy - 0.4f * r, sx - 0.6f * r, sy - 0.36f * r)
        quadraticBezierTo(sx - 0.4f * r, sy + 0.04f * r, sx, sy)
        close()
    }
    drawPath(leaf, Color(0xFF8B8782))
    drawPath(leaf, graphite(0.75f), style = Stroke(lw, join = StrokeJoin.Round))
}

/** A pencil with its tip at ([x], [y]), pointing up before rotating by [degrees]. */
private fun DrawScope.pencil(x: Float, y: Float, length: Float, width: Float, degrees: Float) {
    withTransform({
        translate(x, y)
        rotate(degrees, Offset.Zero)
    }) {
        val tip = width * 1.9f
        drawRect(shade(0.14f), Offset(-width / 2 + width * 0.35f, tip), Size(width, length - tip))
        drawPath(polygon(Offset(0f, 0f), Offset(width / 2, tip), Offset(-width / 2, tip)), Color(0xFFE3C39A))
        drawPath(
            polygon(Offset(0f, 0f), Offset(width * 0.16f, tip * 0.3f), Offset(-width * 0.16f, tip * 0.3f)),
            Graphite
        )
        drawRect(Color(0xFF26231F), Offset(-width / 2, tip), Size(width, length - tip))
        drawRect(Color.White.copy(alpha = 0.16f), Offset(-width * 0.28f, tip), Size(width * 0.12f, length - tip))
    }
}

private fun DrawScope.drawFormsStudy() {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFFD6D1C9), Color(0xFFC6C0B7))))
    rotate(-5f, Offset(w / 2, h / 2)) {
        val corner = CornerRadius(0.03f * h)
        drawRoundRect(shade(0.12f), Offset(0.06f * w, 0.1f * h), Size(0.9f * w, 1.2f * h), corner)
        drawRoundRect(Color(0xFFF3F0EA), Offset(0.05f * w, 0.08f * h), Size(0.9f * w, 1.2f * h), corner)
    }
    sphere(0.33f * w, 0.36f * h, 0.2f * h)
    cube(0.26f * w, 0.76f * h, 0.34f * h)
    cylinder(0.56f * w, 0.84f * h, min(0.085f * w, 0.14f * h), 0.4f * h)
    pencil(0.76f * w, 0.08f * h, 0.95f * h, 0.055f * h, -24f)
}

private fun DrawScope.drawObservationStudy() {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFFF1EEE8))
    apple(w / 2, h * 0.54f, min(w, h) * 0.3f, guides = true)
}

private fun DrawScope.drawObservationSheet() {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFFF1EEE8))
    for (i in 1 until 8) drawLine(graphite(0.07f), Offset(0f, h * i / 8), Offset(w, h * i / 8), 1f)
    apple(0.2f * w, 0.56f * h, 0.24f * h, guides = true)
    val mugX = 0.5f * w
    val mugR = min(0.085f * w, 0.14f * h)
    cylinder(mugX, 0.86f * h, mugR, 0.46f * h, bright = true)
    val handle = 0.1f * h
    drawArc(
        graphite(0.7f), -90f, 180f, false,
        Offset(mugX + mugR - handle, 0.86f * h - 0.26f * h - handle), Size(2 * handle, 2 * handle),
        style = Stroke(max(1f, h * 0.012f))
    )
    cube(0.79f * w, 0.64f * h, 0.34f * h)
    val target = Offset(0.9f * w, 0.2f * h)
    val ring = Stroke(max(1f, h * 0.008f))
    for (r in listOf(0.04f, 0.08f, 0.12f)) drawCircle(graphite(0.55f), r * h, target, style = ring)
    drawLine(graphite(0.55f), Offset(target.x - 0.16f * h, target.y), Offset(target.x + 0.16f * h, target.y), ring.width)
    drawLine(graphite(0.55f), Offset(target.x, target.y - 0.16f * h), Offset(target.x, target.y + 0.16f * h), ring.width)
}

private fun DrawScope.drawTraditional() {
    val w = size.width
    val h = size.height
    val u = min(w, h)
    drawRect(Color(0xFFE9E1D7))
    withTransform({
        translate(w * 0.46f, h * 0.52f)
        rotate(-7f, Offset.Zero)
    }) {
        val corner = CornerRadius(u * 0.03f)
        drawRoundRect(shade(0.12f), Offset(-0.28f * u, -0.35f * u), Size(0.62f * u, 0.78f * u), corner)
        drawRoundRect(Color(0xFFFBF9F5), Offset(-0.3f * u, -0.38f * u), Size(0.62f * u, 0.78f * u), corner)
        val pen = Stroke(u * 0.014f, cap = StrokeCap.Round)
        val arc = Path().apply {
            moveTo(-0.2f * u, 0.12f * u)
            cubicTo(-0.15f * u, -0.2f * u, 0.1f * u, -0.28f * u, 0.2f * u, 0f)
        }
        drawPath(arc, graphite(0.7f), style = pen)
        drawCircle(graphite(0.7f), 0.1f * u, Offset(0f, 0.16f * u), style = pen)
        drawLine(graphite(0.7f), Offset(-0.18f * u, 0.3f * u), Offset(0.2f * u, 0.3f * u), u * 0.014f, StrokeCap.Round)
    }
    pencil(w * 0.78f, h * 0.12f, 0.8f * h, 0.075f * u, -32f)
}

private fun DrawScope.drawDigital() {
    val w = size.width
    val h = size.height
    val u = min(w, h)
    drawRect(Color(0xFFE4E2DE))
    withTransform({
        translate(w * 0.5f, h * 0.52f)
        rotate(-4f, Offset.Zero)
    }) {
        drawRoundRect(shade(0.14f), Offset(-0.44f * u, -0.29f * u), Size(0.92f * u, 0.66f * u), CornerRadius(u * 0.06f))
        drawRoundRect(Color(0xFF34312E), Offset(-0.46f * u, -0.32f * u), Size(0.92f * u, 0.66f * u), CornerRadius(u * 0.06f))
        drawRoundRect(Color(0xFFF3EFE9), Offset(-0.41f * u, -0.27f * u), Size(0.82f * u, 0.56f * u), CornerRadius(u * 0.03f))
        val stroke = Path().apply {
            moveTo(-0.26f * u, 0.12f * u)
            cubicTo(-0.16f * u, -0.2f * u, 0.06f * u, -0.2f * u, 0.1f * u, 0.04f * u)
            cubicTo(0.12f * u, 0.16f * u, 0.24f * u, 0.1f * u, 0.3f * u, -0.08f * u)
        }
        drawPath(stroke, Coral, style = Stroke(u * 0.02f, cap = StrokeCap.Round))
        val swatches = listOf(Graphite, Coral, CoralText, Color(0xFFC9C5BE))
        swatches.forEachIndexed { i, color -> drawCircle(color, 0.025f * u, Offset(-0.34f * u, (-0.17f + i * 0.075f) * u)) }
    }
    withTransform({
        translate(w * 0.72f, h * 0.46f)
        rotate(-35f, Offset.Zero)
    }) {
        drawRoundRect(Color(0xFF26231F), Offset(-0.018f * u, 0f), Size(0.036f * u, 0.52f * u), CornerRadius(0.018f * u))
        drawPath(polygon(Offset(0f, -0.045f * u), Offset(0.016f * u, 0f), Offset(-0.016f * u, 0f)), Color(0xFFD8D3CC))
    }
}

// ---------------------------------------------------------------- composables

@Composable
internal fun FormsStudy(modifier: Modifier = Modifier, ratio: Float = 1.6f) {
    Canvas(
        modifier.aspectRatio(ratio).clip(RoundedCornerShape(24.dp))
            .semantics { contentDescription = "Pencil study of a sphere, a cube and a cylinder beside a pencil" }
    ) { drawFormsStudy() }
}

@Composable
internal fun ObservationStudy(modifier: Modifier = Modifier, ratio: Float = 1.3f) {
    Canvas(
        modifier.aspectRatio(ratio).clip(RoundedCornerShape(24.dp))
            .semantics { contentDescription = "Pencil study of an apple with construction guides around it" }
    ) { drawObservationStudy() }
}

@Composable
internal fun ObservationSheet(modifier: Modifier = Modifier, ratio: Float = 1.6f) {
    Canvas(
        modifier.aspectRatio(ratio).clip(RoundedCornerShape(24.dp))
            .semantics { contentDescription = "Sketchbook page with an apple, a mug and a cube drawn from observation" }
    ) { drawObservationSheet() }
}

@Composable
internal fun TraditionalArt(modifier: Modifier = Modifier, ratio: Float = 1.25f) {
    Canvas(
        modifier.aspectRatio(ratio).clip(RoundedCornerShape(24.dp))
            .semantics { contentDescription = "A sheet of paper with a pencil" }
    ) { drawTraditional() }
}

@Composable
internal fun DigitalArt(modifier: Modifier = Modifier, ratio: Float = 1.25f) {
    Canvas(
        modifier.aspectRatio(ratio).clip(RoundedCornerShape(24.dp))
            .semantics { contentDescription = "A drawing tablet with a stylus" }
    ) { drawDigital() }
}
