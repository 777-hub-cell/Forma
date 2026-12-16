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
    /** A labelled drawing plus its explanation. See Diagrams.kt for the commands. */
    data class Diagram(override val id: String, val shapes: String, val caption: String) : Block {
        override val quote get() = "Diagram: $caption"
    }
    /** Draggable converging lens; focal length in cm. */
    data class Lens(override val id: String, val focal: Float) : Block {
        override val quote get() = "Interactive diagram: a converging lens with focal length ${focal.tidy()} cm"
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

/*
 * One set of rules for every visual, whether it comes from a lesson file or from the instructor.
 * Each function reads only the fields it knows, checks them, and throws IllegalArgumentException
 * (or a JSON exception) if anything is out of range.
 */
private const val MAX_VALUE = 1_000_000f

internal fun journeyOf(id: String, b: JSONObject): Block.Journey {
    val forward = b.getDouble("forward").toFloat()
    val back = b.getDouble("back").toFloat()
    require(forward > 0 && back >= 0 && forward <= MAX_VALUE && back <= MAX_VALUE) { "Bad journey in $id" }
    return Block.Journey(id, forward, back)
}

internal fun vectorOf(id: String, b: JSONObject): Block.VectorComponents {
    val magnitude = b.getDouble("magnitude").toFloat()
    val angle = b.getDouble("angle").toFloat()
    val unit = b.optString("unit", "")
    require(magnitude > 0 && magnitude <= MAX_VALUE && angle in 0f..90f) { "Bad vector in $id" }
    require(unit.length <= 8 && unit.all { it.isLetterOrDigit() || it in "/·°^ " }) { "Bad unit in $id" }
    return Block.VectorComponents(id, magnitude, angle, unit, b.optBoolean("interactive", false))
}

internal fun equationOf(id: String, b: JSONObject, caption: String?): Block.Equation {
    val latex = b.getString("latex")
    require(latex.length <= 120) { "Equation too long in $id" }
    simpleMath(latex) // throws if it uses something the renderer can't draw
    return Block.Equation(id, latex, caption?.takeIf { it.length <= 200 })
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
                val j = journeyOf(blockId, b)
                values["$blockId.forward"] = j.forward.tidy()
                values["$blockId.back"] = j.back.tidy()
                values["$blockId.finish"] = j.finish.tidy()
                values["$blockId.distance"] = j.distance.tidy()
            }
            "vector_components" -> {
                val v = vectorOf(blockId, b)
                val rad = Math.toRadians(v.angle.toDouble())
                values["$blockId.magnitude"] = v.magnitude.tidy()
                values["$blockId.angle"] = v.angle.tidy()
                values["$blockId.fx"] = (v.magnitude * cos(rad)).toFloat().tidy()
                values["$blockId.fy"] = (v.magnitude * sin(rad)).toFloat().tidy()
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
            "journey" -> journeyOf(blockId, b)
            "vector_components" -> vectorOf(blockId, b)
            "lens" -> Block.Lens(blockId, b.getDouble("focal").toFloat().also { require(it in 10f..30f) { "Bad lens in $blockId" } })
            "diagram" -> Block.Diagram(blockId, b.getString("shapes"), b.getString("caption"))
            "equation" -> equationOf(blockId, b, if (b.has("caption")) fill(blockId, b.getString("caption")) else null)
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
