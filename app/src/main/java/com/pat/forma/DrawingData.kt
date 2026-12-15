package com.pat.forma

/** One of the four steps on the Drawing journey. Only the open ones have a screen so far. */
class DrawStage(val title: String, val summary: String, val icon: String, val filled: Boolean, val open: Boolean)

val drawingJourney = listOf(
    DrawStage("Learn to see", "Observation, lines, shapes and proportions", Svg.Eye, filled = false, open = true),
    DrawStage("Understand form", "Volume, perspective and three-dimensional space", Svg.Square, filled = true, open = false),
    DrawStage("Understand light", "Values, shading, texture and materials", Svg.Sun, filled = false, open = false),
    DrawStage("Draw the world", "Objects, environments, anatomy and figures", Svg.Person, filled = false, open = false)
)

/**
 * A lesson in Drawing Foundations. The id is permanent: lesson completions are stored against it.
 * These six are the proposed opening sequence, not the whole Drawing curriculum, and none of them
 * is written yet, so nothing can be marked complete until its content exists.
 */
class DrawLesson(
    val id: String,
    val number: String,
    val title: String,
    val summary: String,
    val icon: String,
    val filled: Boolean = false
)

val drawingFoundations = listOf(
    DrawLesson("dr-observation", "01", "The Art of Observation", "Learn to look carefully before putting pencil to paper.", Svg.Eye),
    DrawLesson("dr-lines", "02", "Lines and Line Control", "Explore straight lines, curves, pressure and confident strokes.", Svg.Pencil),
    DrawLesson("dr-shapes", "03", "Basic Shapes", "Understand circles, squares, triangles and their proportions.", Svg.Shapes),
    DrawLesson("dr-forms", "04", "From Shapes to Forms", "Turn flat shapes into three-dimensional objects.", Svg.Square, filled = true),
    DrawLesson("dr-proportion", "05", "Proportion and Measurement", "Compare sizes, distances and relationships.", Svg.Ruler),
    DrawLesson("dr-contour", "06", "Contour and Construction", "Build drawings using structure and visible boundaries.", Svg.Frame)
)
