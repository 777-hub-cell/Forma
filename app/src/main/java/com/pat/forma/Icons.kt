package com.pat.forma

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** SVG path data on a 24 x 24 grid. */
internal object Svg {
    const val Back = "M19 12H5M11 6l-6 6 6 6"
    const val Forward = "M5 12h14M13 6l6 6-6 6"
    const val Chevron = "M9 6l6 6-6 6"
    const val Close = "M6 6l12 12M18 6L6 18"
    const val Send = "M12 19V5M6 11l6-6 6 6"
    const val Chat = "M21 12a9 9 0 0 1-13 8l-5 1 1-5A9 9 0 1 1 21 12z"
    const val Copy = "M9 9h11v11H9zM5 15H4V4h11v1"
    const val More = "M4 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0M18 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0"
    const val Gear = "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0M10 2h4l1 3 2 1 3-1 2 4-2 2v2l2 2-2 4-3-1-2 1-1 3h-4l-1-3-2-1-3 1-2-4 2-2v-2L2 9l2-4 3 1 2-1z"
    const val Sigma = "M18 7V4H6l7 8-7 8h12v-3"
    const val Pencil = "M4 20l1-5L16 4a2.8 2.8 0 0 1 4 4L9 19zM14 6l4 4"
    const val Notebook = "M6 4h12v17H6zM9 2v4M15 2v4M9 11h6M9 15h4"
    const val Atom = "M5 5c3-3 17 11 14 14S2 8 5 5zM19 5c3 3-11 17-14 14S16 2 19 5z"
    const val Calculator = "M5 3h14v18H5zM8 7h8M8 12h.01M12 12h.01M16 12h.01M8 17h.01M12 17h.01M16 17h.01"
    const val Algebra = "M7 4c-4 4-4 12 0 16M17 4c4 4 4 12 0 16M9 9l6 6M15 9l-6 6"
    const val Powers = "M4 11l8 9M12 11l-8 9M15 5c1-3 6-2 4 1l-4 4h5"
    const val Shapes = "M12 2l5 8H7zM3 17a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M14 13h8v8h-8z"
    const val Triangle = "M12 4l10 16H2z"
    const val Axes = "M4 3v17h17M4 20l8-8"
    const val Vectors = "M4 3v17h17M1 6l3-3 3 3M18 17l3 3-3 3M4 20l8-8"
    const val Graph = "M3 3h18v18H3zM3 16l5-6 5 4 8-7"
    const val Matrix = "M3 3h18v18H3zM3 9h18M3 15h18M9 3v18M15 3v18"
    const val Trend = "M3 12l7-6 4 3 7-7M4 21v-3M9 21v-7M15 21v-5M20 21V10"
    const val Bars = "M3 12h6v9H3zM9 3h6v18H9zM15 8h6v13h-6z"
    const val Tree = "M9.5 5a2.5 2.5 0 1 0 5.0 0a2.5 2.5 0 1 0 -5.0 0M2.5 19a2.5 2.5 0 1 0 5.0 0a2.5 2.5 0 1 0 -5.0 0M16.5 19a2.5 2.5 0 1 0 5.0 0a2.5 2.5 0 1 0 -5.0 0M12 8v4M5 16v-4h14v4"
    const val Infinity = "M12 12c-6-8-10-5-10 0s4 8 10 0c6-8 10-5 10 0s-4 8-10 0"
    const val Ruler = "M3 8l5-5 13 13-5 5zM7 12l3-3M10 15l2-2M13 18l3-3"
    const val Orbit = "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0M17 5a2 2 0 1 0 4 0a2 2 0 1 0 -4 0M3 19a2 2 0 1 0 4 0a2 2 0 1 0 -4 0"
    const val Waves = "M3 6q3-3 6 0t6 0t6 0M3 12q3-3 6 0t6 0t6 0M3 18q3-3 6 0t6 0t6 0"
    const val Bolt = "M13 2L4 14h7l-1 8 10-13h-7z"
    const val Mic = "M12 3a3 3 0 0 0-3 3v6a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM6 11a6 6 0 0 0 12 0M12 17v4"
    const val Volume = "M4 9v6h4l5 4V5L8 9zM16 9a4 4 0 0 1 0 6M18 7a7 7 0 0 1 0 10"
    const val Headphones = "M4 16v-4a8 8 0 0 1 16 0v4M4 14h3v6H4zM17 14h3v6h-3z"
    const val Check = "M5 12l5 5 9-10"
    const val Book = "M12 6C9 4 5 4 3 5v14c2-1 6-1 9 1 3-2 7-2 9-1V5c-2-1-6-1-9 1zM12 6v14"
    const val Globe = "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18"
    const val Talk = "M3 4h13v9H9l-4 3v-3H3zM18 9h3v9h-2v3l-4-3H9v-2"
    const val Camera = "M4 8h3l2-3h6l2 3h3v11H4zM9 13a3 3 0 1 0 6 0a3 3 0 1 0 -6 0"
    const val Dumbbell = "M7 6v12M4 8v8M17 6v12M20 8v8M7 12h10"
    const val Leaf = "M5 19c0-9 5-14 14-14 0 9-5 14-14 14zM5 19l8-8"
    const val Thermometer = "M10 14V5a2 2 0 0 1 4 0v9a5 5 0 1 1-4 0zM12 9v8"
    const val Eye = "M2 12C4.5 7.5 8 5 12 5s7.5 2.5 10 7c-2.5 4.5-6 7-10 7s-7.5-2.5-10-7zM9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0"
    const val Sun = "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M12 2v3M12 19v3M2 12h3M19 12h3M5.6 5.6l1.8 1.8M16.6 16.6l1.8 1.8M5.6 18.4l1.8-1.8M16.6 7.4l1.8-1.8"
    const val Person = "M8 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M4 21c0-4.5 3.6-7 8-7s8 2.5 8 7"
    const val Lock = "M5 11h14v10H5zM8 11V7a4 4 0 0 1 8 0v4"
    /** Draw with filled = true: a solid square. */
    const val Square = "M5 5h14v14H5z"
    const val Cube = "M12 2l9 5v10l-9 5-9-5V7zM3 7l9 5 9-5M12 12v10"
    const val ImagePlus = "M14 4H5a1 1 0 0 0-1 1v14a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-9M4 16l4-4 4 4 3-3 5 5M17 2v6M14 5h6M8 8.5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0"
    const val Frame = "M4 9V4h5M15 4h5v5M20 15v5h-5M9 20H4v-5"
}

@Composable
internal fun SvgIcon(path: String, size: Dp, tint: Color = Ink, label: String? = null, filled: Boolean = false) {
    val vector = remember(path, filled) {
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                pathData = addPathNodes(path), fill = if (filled) SolidColor(Color.Black) else null,
                stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
            ).build()
    }
    Image(vector, label, Modifier.size(size), colorFilter = ColorFilter.tint(tint))
}
