package com.pat.forma

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private const val PLAY = "M8 5v14l11-7z"
private val GuideInk = Color(0xFFD8CDC2)
private val GridStroke = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** Runs [block] in KanjiVG's 109 x 109 coordinate grid, scaled to fit the canvas. */
private fun DrawScope.inGrid(block: DrawScope.() -> Unit) {
    val factor = size.minDimension / 109f
    scale(factor, factor, Offset.Zero) { block() }
}

// ---------------------------------------------------------------- lesson screen

@Composable
fun JapaneseLessonScreen(lessonId: String, onBack: () -> Unit, onKana: (Int) -> Unit) {
    val lesson = japaneseFoundations.firstOrNull { it.id == lessonId }
    if (lesson == null) {
        LanguagePage {
            BackRow("Japanese", onBack)
            Label("This lesson isn't available.", 16)
        }
        return
    }
    JapaneseClassroom(lesson.title, lessonMaterial(lesson)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BackRow("Japanese Foundations", onBack)
            Label("LESSON ${lesson.number}  ·  ${lesson.tag}", 12, CoralText)
            Label(lesson.title, 28, weight = FontWeight.Medium)
            Label(lesson.summary, 14, Muted)
            when (lesson.id) {
                "ja-sounds" -> SoundsLesson()
                "ja-hiragana-vowels" -> HiraganaLesson(onKana)
                else -> IntroducingLesson()
            }
            Rule()
            CompleteButton(lesson.id)
        }
    }
}

/** What the floating instructor is told this lesson contains. */
private fun lessonMaterial(lesson: JaLesson): String = when (lesson.id) {
    "ja-sounds" -> "Lesson 1.1. Japanese has five short, steady vowel sounds: " +
        vowelKana.joinToString("; ") { "${it.char} (${it.romaji}) ${it.hint}" } + "."
    "ja-hiragana-vowels" -> "Lesson 1.2. The learner meets the first five hiragana characters, the vowels: " +
        vowelKana.joinToString("; ") { "${it.char} (${it.romaji})" } +
        ". Each has its own page with stroke order and a writing pad."
    else -> "Lesson 1.3. Greeting and introducing yourself. Phrases: こんにちは (konnichiwa, hello), " +
        "はじめまして (hajimemashite, nice to meet you), わたしのなまえは＿＿です (watashi no namae wa ＿＿ desu, my name is ＿＿), " +
        "おなまえはなんですか (onamae wa nan desu ka, what is your name?), " +
        "よろしくおねがいします (yoroshiku onegai shimasu, nice to meet you). The lesson ends with a conversation with an AI partner."
}

@Composable
private fun Heading(text: String) =
    Label(text, 22, weight = FontWeight.Medium, modifier = Modifier.padding(top = 10.dp))

// ---------------------------------------------------------------- lesson 1.1

@Composable
private fun SoundsLesson() {
    val speak = rememberSpeak()
    Heading("The five vowel sounds")
    Label("Japanese has five vowel sounds. Each one is short and steady, and it is pronounced the same way every time.", 16)
    Heading("Listen and notice")
    Label("Listen to each vowel. Pay attention to how your mouth moves and how each sound differs.", 16)
    SoftCard {
        vowelKana.forEachIndexed { i, kana ->
            if (i > 0) Rule()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Label(kana.char, 30, modifier = Modifier.width(52.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Label(kana.romaji, 17, weight = FontWeight.Medium)
                    Label(kana.hint, 13, Muted)
                }
                SpeakerButton("Listen to ${kana.romaji}") { speak(kana.char) }
            }
        }
    }
    KanaQuiz(listen = true)
    Heading("What comes next?")
    Label("Once you're comfortable with these sounds, you'll learn to recognise and write the hiragana characters.", 16)
}

@Composable
private fun SpeakerButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(SoftTile).clickable(onClick = onClick),
        Alignment.Center
    ) { SvgIcon(Svg.Volume, 22.dp, CoralText, label) }
}

/**
 * A small self-check. Listen mode plays a vowel and asks for the character; read mode shows a
 * character and asks for its sound. Nothing here is saved or counted as progress.
 */
@Composable
private fun KanaQuiz(listen: Boolean) {
    val speak = rememberSpeak()
    var round by remember { mutableStateOf(0) }
    val target = remember(round) { vowelKana.random() }
    var chosen by remember(round) { mutableStateOf<Kana?>(null) }

    Column(
        Modifier.fillMaxWidth().background(SoftTile, RoundedCornerShape(24.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Label(if (listen) "YOUR TURN" else "CHECK YOUR RECOGNITION", 12, CoralText)
        Label(if (listen) "Can you recognise the sounds?" else "Can you recognise this character?", 20, weight = FontWeight.Medium)
        if (listen) {
            Label("Listen to a sound and pick the matching character.", 14, Muted)
            OutlineButton("Play the sound", Svg.Volume) { speak(target.char) }
        } else {
            Label("Pick the sound this character makes, without any romanised help.", 14, Muted)
            Box(Modifier.fillMaxWidth(), Alignment.Center) { Label(target.char, 64) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            vowelKana.forEach { option ->
                val shape = RoundedCornerShape(14.dp)
                val border = when {
                    chosen == null -> Track
                    option === target -> Green
                    option === chosen -> Coral
                    else -> Track
                }
                Box(
                    Modifier.weight(1f).heightIn(min = 64.dp).clip(shape).background(CardColor)
                        .border(2.dp, border, shape)
                        .clickable(enabled = chosen == null) { chosen = option },
                    Alignment.Center
                ) { Label(if (listen) option.char else option.romaji, if (listen) 26 else 22) }
            }
        }
        val picked = chosen
        if (picked != null) {
            if (picked === target) Label("Correct.", 15, Green)
            else Label(
                if (listen) "Not quite. That was ${target.char} (${target.romaji})."
                else "Not quite. ${target.char} makes the sound “${target.romaji}”.",
                15, CoralText
            )
            OutlineButton("Another one") { round++ }
        }
    }
}

// ---------------------------------------------------------------- lesson 1.2

@Composable
private fun HiraganaLesson(onKana: (Int) -> Unit) {
    val context = LocalContext.current
    val speak = rememberSpeak()
    var selected by rememberSaveable { mutableStateOf(0) }
    var explored by remember { mutableStateOf(setOf(0)) }
    val kana = vowelKana[selected]
    val strokes = remember(kana.char) { Hiragana.strokes(context, kana.char) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row {
            Label("Characters explored", 13, Muted, modifier = Modifier.weight(1f))
            Label("${explored.size} of ${vowelKana.size}", 13, Muted)
        }
        ProgressBar(explored.size / vowelKana.size.toFloat())
    }
    Heading("The five vowel characters")
    Label("Tap a character to explore its sound, shape and writing.", 16)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        vowelKana.forEachIndexed { i, k ->
            val shape = RoundedCornerShape(16.dp)
            Column(
                Modifier.weight(1f).heightIn(min = 80.dp).clip(shape)
                    .background(if (i == selected) SoftTile else CardColor)
                    .border(2.dp, if (i == selected) Coral else Track, shape)
                    .clickable { selected = i; explored = explored + i }.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Label(k.char, 28)
                Label(k.romaji, 14, CoralText)
            }
        }
    }
    SoftCard {
        Label("CHARACTER EXPLORER", 12, Muted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(104.dp).background(SoftTile, RoundedCornerShape(20.dp)), Alignment.Center) {
                Label(kana.char, 64)
            }
            Column(Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Label(kana.romaji, 28, weight = FontWeight.Medium)
                Label(kana.hint, 14, Muted)
                ListenLink("Listen to sound") { speak(kana.char) }
            }
        }
        Rule()
        Label("How to write it", 18, weight = FontWeight.Medium)
        if (strokes.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                strokes.indices.forEach { i -> StrokeTile(strokes, i + 1, Modifier.weight(1f)) }
            }
            Label("Each tile adds one stroke. The coral line is the newest one.", 13, Muted)
        }
        PrimaryButton("Practise writing ${kana.char}") { onKana(selected) }
    }
    KanaQuiz(listen = false)
}

// ---------------------------------------------------------------- character page

@Composable
fun KanaScreen(index: Int, onBack: () -> Unit, onNavigate: (Int) -> Unit) {
    val i = index.coerceIn(0, vowelKana.lastIndex)
    val kana = vowelKana[i]
    val context = LocalContext.current
    val speak = rememberSpeak()
    val strokes = remember(kana.char) { Hiragana.strokes(context, kana.char) }
    var replay by remember(kana.char) { mutableStateOf(0) }

    JapaneseClassroom(
        "Hiragana ${kana.char}",
        "The learner is studying the hiragana character ${kana.char} (${kana.romaji}), ${kana.hint}. " +
            "It has ${strokes.size} strokes. The page shows an animated stroke order and a pad to practise writing."
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BackRow("Meet Hiragana", onBack)
            Label("CHARACTER ${i + 1} OF ${vowelKana.size}", 12, CoralText)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(120.dp).background(SoftTile, RoundedCornerShape(24.dp)), Alignment.Center) {
                    Label(kana.char, 76)
                }
                Column(Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Label(kana.romaji, 30, weight = FontWeight.Medium)
                    Label(kana.hint, 14, Muted)
                    ListenLink("Listen to pronunciation") { speak(kana.char) }
                }
            }
            Rule()
            Heading("Understand the character")
            Label(
                "This is the hiragana character for the sound “${kana.romaji}”. Listen carefully and repeat it aloud. " +
                    "Pay attention to the shape rather than relying only on its romanised spelling.",
                16
            )
            Heading("Stroke order")
            if (strokes.isEmpty()) {
                Label("Stroke order isn't available for this character.", 14, Muted)
            } else {
                Box(Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(24.dp)).padding(16.dp), Alignment.Center) {
                    StrokeAnimation(strokes, replay, Modifier.size(220.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    strokes.indices.forEach { s -> StrokeTile(strokes, s + 1, Modifier.weight(1f)) }
                }
                OutlineButton("Watch stroke order", PLAY) { replay++ }
            }
            Rule()
            Heading("Your turn")
            Label("Try writing ${kana.char} yourself. Follow the stroke order, then compare your result with the guide.", 16)
            WritingPad(strokes)
            Label("FORMA doesn't mark handwriting yet, so check your result against the guide yourself.", 12, Muted)
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    if (i > 0) Row(
                        Modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp))
                            .clickable { onNavigate(i - 1) }.padding(end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SvgIcon(Svg.Back, 20.dp, Muted)
                        Label("Previous", 15, Muted)
                    }
                }
                Row(
                    Modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(16.dp)).background(Coral)
                        .clickable { if (i < vowelKana.lastIndex) onNavigate(i + 1) else onBack() }
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Label(if (i < vowelKana.lastIndex) "Next character" else "Back to lesson", 15, Color.White, FontWeight.Medium)
                    SvgIcon(Svg.Forward, 18.dp, Color.White)
                }
            }
            Label("Stroke order from KanjiVG (CC BY-SA 3.0), kanjivg.tagaini.net", 11, Muted)
        }
    }
}

// ---------------------------------------------------------------- stroke order and writing

/** A square showing the first [upTo] strokes, with the newest one in coral. */
@Composable
private fun StrokeTile(paths: List<Path>, upTo: Int, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f).background(Paper, RoundedCornerShape(14.dp))) {
            inGrid {
                paths.forEach { drawPath(it, GuideInk, style = GridStroke) }
                for (s in 0 until upTo) drawPath(paths[s], if (s == upTo - 1) Coral else Ink, style = GridStroke)
            }
        }
        Label("$upTo", 13, CoralText)
    }
}

/** Draws the character one stroke at a time, in order. Changing [replay] plays it again. */
@Composable
private fun StrokeAnimation(paths: List<Path>, replay: Int, modifier: Modifier) {
    val progress = remember(paths, replay) { Animatable(0f) }
    LaunchedEffect(paths, replay) {
        progress.snapTo(0f)
        progress.animateTo(paths.size.toFloat(), tween(durationMillis = 900 * paths.size, easing = LinearEasing))
    }
    val measure = remember { PathMeasure() }
    Canvas(modifier) {
        inGrid {
            paths.forEach { drawPath(it, GuideInk, style = GridStroke) }
            val p = progress.value
            paths.forEachIndexed { s, path ->
                val fraction = (p - s).coerceIn(0f, 1f)
                if (fraction >= 1f) {
                    drawPath(path, Ink, style = GridStroke)
                } else if (fraction > 0f) {
                    measure.setPath(path, false)
                    val part = Path()
                    measure.getSegment(0f, measure.length * fraction, part, true)
                    drawPath(part, Coral, style = GridStroke)
                }
            }
        }
    }
}

/** A square to write on with a finger. Shows the guide strokes behind it unless hidden. */
@Composable
private fun WritingPad(guide: List<Path>) {
    val lines = remember { mutableStateListOf<List<Offset>>() }
    var current by remember { mutableStateOf(emptyList<Offset>()) }
    var showGuide by remember { mutableStateOf(true) }
    val shape = RoundedCornerShape(24.dp)

    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(shape).background(CardColor).border(1.dp, Track, shape)) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start -> current = listOf(start) },
                    onDragEnd = {
                        if (current.size > 1) lines.add(current)
                        current = emptyList()
                    },
                    onDragCancel = { current = emptyList() },
                    onDrag = { change, _ ->
                        change.consume()
                        current = current + change.position
                    }
                )
            }
        ) {
            drawLine(Track, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), strokeWidth = 2f)
            drawLine(Track, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 2f)
            if (showGuide) inGrid { guide.forEach { drawPath(it, GuideInk, style = GridStroke) } }
            val pen = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            fun trace(points: List<Offset>) {
                if (points.size < 2) return
                val path = Path()
                path.moveTo(points[0].x, points[0].y)
                for (k in 1 until points.size) path.lineTo(points[k].x, points[k].y)
                drawPath(path, Ink, style = pen)
            }
            lines.forEach { trace(it) }
            trace(current)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f)) { OutlineButton(if (showGuide) "Hide guide" else "Show guide") { showGuide = !showGuide } }
        Box(Modifier.weight(1f)) { OutlineButton("Clear") { lines.clear(); current = emptyList() } }
    }
}

// ---------------------------------------------------------------- lesson 1.3

@Composable
private fun IntroducingLesson() {
    val context = LocalContext.current
    val speak = rememberSpeak()
    var heard by rememberSaveable { mutableStateOf("") }
    val dictate = rememberDictation { heard = it }
    val conversation = remember { lessonConversation(context) }

    Heading("Start with a greeting")
    Column(
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(24.dp)).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Label("こんにちは", 38)
        Label("konnichiwa  ·  Hello / Good afternoon", 14, Muted)
        ListenLink("Listen to the greeting") { speak("こんにちは") }
    }

    Heading("Understand how it's used")
    Label("Imagine meeting someone for the first time. You greet them before introducing yourself.", 16)
    Column(
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(24.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Label("EXAMPLE CONVERSATION", 12, CoralText)
        Bubble("A", "こんにちは！", "Hello!", alignEnd = false)
        Bubble("B", "こんにちは！", "Hello!", alignEnd = true)
    }

    Heading("Your turn")
    Label("Imagine someone greets you in Japanese. Say hello back.", 16)
    SoftCard {
        Label("Speak your response", 17, weight = FontWeight.Medium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(Coral).clickable(onClick = dictate), Alignment.Center) {
                SvgIcon(Svg.Mic, 28.dp, Color.White, "Record your answer")
            }
            Label("Tap to record your answer", 14, Muted)
        }
        if (heard.isNotEmpty()) {
            val matches = heard.contains("こんにちは") || heard.contains("こんにちわ") ||
                heard.contains("konnichiwa", ignoreCase = true)
            Label("I heard: “$heard”", 15)
            if (matches) Label("That matches the greeting.", 14, Green)
            else Label("That doesn't match こんにちは yet. Listen again and have another go.", 14, CoralText)
            Label("Speech recognition shows what the phone understood. It can't judge your pronunciation.", 12, Muted)
        }
    }

    Heading("Build your own introduction")
    Label("Here are the phrases for a first meeting. Then you'll practise a complete introduction with your AI instructor.", 16)
    SoftCard {
        PhraseRow("はじめまして", "Hajimemashite", "Nice to meet you (first meeting)", "はじめまして", speak)
        Rule()
        PhraseRow("わたしのなまえは ＿＿ です", "Watashi no namae wa ＿＿ desu", "My name is ＿＿", "わたしのなまえは さくら です", speak)
        Rule()
        PhraseRow("おなまえは なんですか", "Onamae wa nan desu ka?", "What is your name?", "おなまえは なんですか", speak)
        Rule()
        PhraseRow("よろしく おねがいします", "Yoroshiku onegai shimasu", "Nice to meet you (said at the end)", "よろしく おねがいします", speak)
    }
    Label("Replace ＿＿ with your own name. The recording uses the name Sakura as an example.", 12, Muted)

    Heading("Let's have a conversation")
    Label("Imagine we've just met. Let's introduce ourselves in Japanese.", 16)
    ConversationCard(conversation)
}

@Composable
private fun Bubble(speaker: String, japanese: String, english: String, alignEnd: Boolean) {
    Box(Modifier.fillMaxWidth(), if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart) {
        Column(
            Modifier.background(if (alignEnd) SoftTile else Paper, RoundedCornerShape(18.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Label("$speaker:  $japanese", 20)
            Label(english, 13, Muted)
        }
    }
}

@Composable
private fun PhraseRow(japanese: String, reading: String, english: String, spoken: String, speak: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Label(japanese, 20)
            Label(reading, 13, Muted)
            Label(english, 13, Muted)
        }
        SpeakerButton("Listen to $reading") { speak(spoken) }
    }
}
