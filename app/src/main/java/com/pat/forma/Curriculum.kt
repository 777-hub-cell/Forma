package com.pat.forma

enum class TopicIcon {
    Calculator, Algebra, Powers, Shapes, Triangle, Axes, Vectors,
    Graph, Matrix, Trend, Bars, Tree, Infinity,
    Ruler, Orbit, Waves, Bolt, Cube, Thermometer, Atom
}

data class Topic(
    val id: String,
    val title: String,
    val summary: String,
    val icon: TopicIcon,
    val level: String? = null
)

data class Subject(
    val name: String,
    val headline: String,
    val description: String,
    val pathIntro: String,
    val topics: List<Topic>,
    val level: String? = null
)

val mathTopics = listOf(
    Topic("arithmetic", "Numbers & Arithmetic", "Counting, operations, fractions, decimals and percentages", TopicIcon.Calculator),
    Topic("algebra", "Pre-Algebra & Algebra", "Patterns, expressions, equations and inequalities", TopicIcon.Algebra),
    Topic("powers", "Powers, Roots & Logarithms", "Exponents, radicals and logarithmic relationships", TopicIcon.Powers),
    Topic("geometry", "Geometry", "Shapes, measurements, proofs and spatial reasoning", TopicIcon.Shapes),
    Topic("trigonometry", "Trigonometry", "Angles, triangles, sine, cosine and identities", TopicIcon.Triangle),
    Topic("coordinate", "Coordinate Geometry", "Coordinates, curves and equations of shapes", TopicIcon.Axes),
    Topic("vectors", "Vectors", "Magnitude, direction and vector operations", TopicIcon.Vectors),
    Topic("functions", "Functions & Graphs", "Relations, transformations and visualising functions", TopicIcon.Graph),
    Topic("calculus", "Calculus", "Limits, differentiation and integration", TopicIcon.Graph),
    Topic("linear", "Linear Algebra", "Matrices, vector spaces and transformations", TopicIcon.Matrix),
    Topic("differential", "Differential Equations", "Modelling change and dynamic systems", TopicIcon.Trend),
    Topic("statistics", "Probability & Statistics", "Uncertainty, distributions and data analysis", TopicIcon.Bars),
    Topic("discrete", "Discrete Mathematics", "Logic, sets, combinatorics and graph theory", TopicIcon.Tree),
    Topic("complex", "Complex Numbers", "Imaginary numbers and complex analysis foundations", TopicIcon.Infinity),
    Topic("advanced", "Advanced Mathematics", "Real analysis, abstract algebra, topology and more", TopicIcon.Infinity),
)

val physicsTopics = listOf(
    Topic("foundations", "Foundations of Physics", "Measurements, units, quantities and scientific reasoning", TopicIcon.Ruler, "Grade 10"),
    Topic("mechanics", "Classical Mechanics", "Motion, forces, energy, momentum, circular motion and rotation", TopicIcon.Orbit, "Grades 10–12 · AP Physics 1"),
    Topic("waves", "Waves, Sound & Optics", "Oscillations, wave behaviour, light and lenses", TopicIcon.Waves, "Grades 10–12 · Planned"),
    Topic("electromagnetism", "Electricity & Magnetism", "Electric fields, circuits, magnetism and electromagnetism", TopicIcon.Bolt, "Grades 10–12 · Planned"),
    Topic("matter", "Matter & Materials", "States of matter, properties of materials and atomic structure", TopicIcon.Cube, "Grades 10–12 · Planned"),
    Topic("thermal", "Thermal & Statistical Physics", "Heat, temperature, thermodynamics and statistical behaviour", TopicIcon.Thermometer, "Post-Secondary · Planned"),
    Topic("modern", "Modern Physics", "Atoms, nuclear physics, quantum mechanics and relativity", TopicIcon.Atom, "Grade 12+ · Planned"),
    Topic("theoretical", "Advanced Theoretical Physics", "Lagrangian mechanics, general relativity, quantum field theory and cosmology", TopicIcon.Tree, "Advanced · Planned"),
)

val mathematics = Subject(
    "Mathematics", "Mathematical Foundations",
    "From the basics to advanced mathematics. Build understanding one concept at a time.",
    "Explore the full mathematics curriculum.", mathTopics
)

val physics = Subject(
    "Physics", "Understand the physical world",
    "Algebra-based physics from Grade 10 foundations through Grade 12 mechanics and AP Physics 1 rotational dynamics.",
    "Build your understanding step by step from Grade 10 foundations through algebra-based mechanics.",
    physicsTopics,
    level = "Grades 10–12 · Algebra-based"
)

/** Biology's stages and chapters aren't designed yet, so none are listed. */
val biology = Subject(
    "Biology", "Understand living things",
    "Explore life through interactive diagrams, from cells and processes to whole organisms.",
    "The Biology curriculum is still being planned.", emptyList()
)
