package com.pat.forma

import android.content.Context
import org.json.JSONObject
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

sealed interface Block {
    val id: String
    /** What the instructor is told when the student asks about this block. */
    val quote: String

    data class Section(override val id: String, val text: String) : Block {
        override val quote get() = text
    }
    data class Text(override val id: String, val text: String) : Block {
        override val quote get() = text
    }
    /** Walk `forward` metres, then `back` metres the other way. Finish may be behind the start. */
    data class Journey(override val id: String, val forward: Float, val back: Float) : Block {
        val finish get() = forward - back
        val distance get() = forward + back
        override val quote get() =
            "Diagram: from 0 m, walk forward to ${forward.tidy()} m, then back to ${finish.tidy()} m. " +
                "Distance ${distance.tidy()} m, displacement ${finish.tidy()} m."
    }
    /** A vector split into horizontal and vertical components. Angle is in degrees from the horizontal. */
    data class VectorComponents(
        override val id: String, val magnitude: Float, val angle: Float,
        val unit: String, val interactive: Boolean
    ) : Block {
        override val quote get() =
            "Diagram: a vector of size ${magnitude.tidy()} $unit at ${angle.tidy()}° above the horizontal, " +
                "with horizontal component A cos θ and vertical component A sin θ." +
                (if (interactive) " The student can drag the angle." else "")
    }
    data class Equation(override val id: String, val latex: String, val caption: String?) : Block {
        override val quote get() = "Equation: $latex" + (caption?.let { " ($it)" } ?: "")
    }
    data class Exercise(
        override val id: String, val question: String, val options: List<String>,
        val answer: Int, val right: String, val wrong: String
    ) : Block {
        override val quote get() = question
    }
}

data class Lesson(val title: String, val stage: String, val blocks: List<Block>)

/** Two decimal places at most, no trailing ".0". */
fun Float.tidy(): String {
    val r = Math.round(this * 100f) / 100f
    return if (r % 1f == 0f) r.toInt().toString() else r.toString()
}

private val placeholder = Regex("\\{([\\w.]+)\\}")

/**
 * Throws on malformed content, so authoring mistakes show up immediately.
 *
 * Text may contain placeholders such as `{s3.d1.forward}`. They are filled from the diagram
 * blocks, so changing a number in a diagram changes the prose that mentions it.
 * Diagram blocks provide: journey -> forward, back, finish, distance;
 * vector_components -> magnitude, angle, fx, fy (at the starting angle).
 */
fun loadLesson(context: Context, id: String): Lesson {
    val json = JSONObject(context.assets.open("lessons/$id.json").bufferedReader().use { it.readText() })
    val array = json.getJSONArray("blocks")
    val raw = List(array.length()) { array.getJSONObject(it) }
    require(raw.map { it.getString("id") }.distinct().size == raw.size) { "Duplicate block id in $id" }

    // Pass 1: validate diagrams and collect the values prose may refer to.
    val values = HashMap<String, String>()
    for (b in raw) {
        val blockId = b.getString("id")
        when (b.getString("type")) {
            "journey" -> {
                val forward = b.getDouble("forward").toFloat()
                val back = b.getDouble("back").toFloat()
                require(forward > 0 && back >= 0) { "Bad journey in $blockId" }
                values["$blockId.forward"] = forward.tidy()
                values["$blockId.back"] = back.tidy()
                values["$blockId.finish"] = (forward - back).tidy()
                values["$blockId.distance"] = (forward + back).tidy()
            }
            "vector_components" -> {
                val magnitude = b.getDouble("magnitude").toFloat()
                val angle = b.getDouble("angle").toFloat()
                require(magnitude > 0 && angle in 0f..90f) { "Bad vector in $blockId" }
                val rad = Math.toRadians(angle.toDouble())
                values["$blockId.magnitude"] = magnitude.tidy()
                values["$blockId.angle"] = angle.tidy()
                values["$blockId.fx"] = (magnitude * cos(rad)).toFloat().tidy()
                values["$blockId.fy"] = (magnitude * sin(rad)).toFloat().tidy()
            }
        }
    }
    fun fill(blockId: String, s: String) = placeholder.replace(s) {
        values[it.groupValues[1]] ?: error("Unknown placeholder ${it.value} in $blockId")
    }

    // Pass 2: build the blocks.
    val blocks = raw.map { b ->
        val blockId = b.getString("id")
        when (val type = b.getString("type")) {
            "section" -> Block.Section(blockId, b.getString("text"))
            "text" -> Block.Text(blockId, fill(blockId, b.getString("text")))
            "journey" -> Block.Journey(blockId, b.getDouble("forward").toFloat(), b.getDouble("back").toFloat())
            "vector_components" -> Block.VectorComponents(
                blockId, b.getDouble("magnitude").toFloat(), b.getDouble("angle").toFloat(),
                b.optString("unit", ""), b.optBoolean("interactive", false)
            )
            "equation" -> {
                val latex = b.getString("latex")
                simpleMath(latex) // throws if it uses something the renderer can't draw
                Block.Equation(blockId, latex, if (b.has("caption")) fill(blockId, b.getString("caption")) else null)
            }
            "exercise" -> {
                val list = b.getJSONArray("options")
                val options = List(list.length()) { list.getString(it) }
                val answer = b.getInt("answer")
                require(answer in options.indices) { "Bad answer in $blockId" }
                // Stable shuffle: the same order every time, but the right answer isn't always first.
                val order = options.indices.shuffled(Random(blockId.hashCode().toLong()))
                Block.Exercise(
                    blockId, fill(blockId, b.getString("question")),
                    order.map { options[it] }, order.indexOf(answer),
                    fill(blockId, b.getString("right")), fill(blockId, b.getString("wrong"))
                )
            }
            else -> error("Unknown block type: $type")
        }
    }
    return Lesson(json.getString("title"), json.getString("stage"), blocks)
}
