package com.pat.forma

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private class ReviewFocus(val id: String, val title: String, val note: String, val icon: String, val filled: Boolean = false)

private val reviewFocus = listOf(
    ReviewFocus("observation", "Observation", "Accuracy and details", Svg.Eye),
    ReviewFocus("proportions", "Proportions", "Shapes and measurements", Svg.Shapes),
    ReviewFocus("structure", "Structure", "Form and perspective", Svg.Square, true),
    ReviewFocus("light", "Light & shadow", "Values and shading", Svg.Sun),
    ReviewFocus("technique", "Technique", "Lines and execution", Svg.Pencil),
    ReviewFocus("overall", "Overall critique", "Review everything", Svg.Frame)
)

internal fun drawingsDir(context: Context) = File(context.filesDir, "drawings")

/** Copies the picked image into the app's own storage. Returns its file name, or null if it isn't a readable image. */
private fun saveDrawing(context: Context, uri: Uri): String? {
    val dir = drawingsDir(context).apply { mkdirs() }
    val name = "${UUID.randomUUID()}.img"
    val file = File(dir, name)
    return try {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        input.use { source -> file.outputStream().use { source.copyTo(it) } }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            file.delete()
            null
        } else name
    } catch (e: Exception) {
        file.delete()
        null
    }
}

internal fun loadDrawing(context: Context, name: String): ImageBitmap? {
    if (name != File(name).name) return null
    val file = File(drawingsDir(context), name)
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    var sample = 1
    while (bounds.outWidth / sample > 1800 || bounds.outHeight / sample > 1800) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(file.path, options)?.asImageBitmap()
}

// ---------------------------------------------------------------- review workspace

@Composable
fun DrawingReviewScreen(onBack: () -> Unit, onUploaded: (file: String, focus: String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var chosen by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val picked = chosen.split(",").filter { it.isNotEmpty() }.toSet()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            val name = withContext(Dispatchers.IO) { saveDrawing(context, uri) }
            if (name == null) error = "That file couldn't be opened as an image. Try another one."
            else {
                error = null
                onUploaded(name, chosen)
            }
        }
    }

    LanguagePage {
        BackRow("Drawing", onBack)
        Label("FORMA / DRAWING", 12, CoralText)
        Label("Let's review your work.", 28, weight = FontWeight.Medium)
        Label("Upload a drawing and ${InstructorName.inSentence(androidx.compose.ui.platform.LocalContext.current)} will help you understand what you've done well and what you can improve.", 14, Muted)

        Column(
            Modifier.fillMaxWidth().background(SoftTile, RoundedCornerShape(24.dp)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(18.dp)).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.size(56.dp).background(SoftTile, CircleShape), Alignment.Center) {
                    SvgIcon(Svg.ImagePlus, 26.dp, CoralText)
                }
                Label("Bring in your drawing", 18, weight = FontWeight.Medium)
                Label("Choose an image from your phone, or a photo of your paper drawing.", 13, Muted)
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(Coral)
                        .clickable(role = Role.Button) { picker.launch("image/*") }
                        .heightIn(min = 48.dp).padding(horizontal = 24.dp),
                    Alignment.Center
                ) { Label("Upload drawing", 15, Color.White, FontWeight.Medium) }
                error?.let { Label(it, 13, CoralText) }
            }
            Label("Supports traditional and digital artwork", 12, Muted)
        }

        Rule()
        Label("What would you like reviewed?", 20, weight = FontWeight.Medium)
        reviewFocus.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { item ->
                    val on = item.id in picked
                    val shape = RoundedCornerShape(16.dp)
                    Column(
                        Modifier.weight(1f).heightIn(min = 112.dp).clip(shape).background(CardColor)
                            .border(if (on) 1.5.dp else 0.dp, if (on) Coral else Color.Transparent, shape)
                            .toggleable(on, role = Role.Checkbox) { checked ->
                                chosen = (if (checked) picked + item.id else picked - item.id).joinToString(",")
                            }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SvgIcon(item.icon, 24.dp, CoralText, filled = item.filled)
                        Label(item.title, 16, weight = FontWeight.Medium)
                        Label(item.note, 12, Muted)
                    }
                }
            }
        }

        Rule()
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            SvgIcon(Svg.Chat, 24.dp, Muted)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Label(InstructorName.askHint(androidx.compose.ui.platform.LocalContext.current), 16, Muted, FontWeight.Medium)
                Label("Ask a question about your drawing or request specific feedback.", 12, Muted)
            }
            Label("Coming soon", 12, Muted)
        }
    }
}

// ---------------------------------------------------------------- uploaded drawing

@Composable
fun DrawingUploadedScreen(file: String, focus: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(null, file) {
        value = withContext(Dispatchers.IO) { loadDrawing(context, file) }
    }
    val asked = focus.split(",").mapNotNull { id -> reviewFocus.firstOrNull { it.id == id }?.title }

    LanguagePage {
        BackRow("Review workspace", onBack)
        Label("FORMA / DRAWING", 12, CoralText)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Label("Your uploaded drawing", 22, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Pill("Uploaded")
        }
        val bitmap = image
        if (bitmap != null) Image(
            bitmap, "Your uploaded drawing",
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)), contentScale = ContentScale.FillWidth
        ) else Box(Modifier.fillMaxWidth().aspectRatio(1.3f).background(SoftTile, RoundedCornerShape(20.dp)), Alignment.Center) {
            Label("Loading drawing…", 13, Muted)
        }
        if (asked.isNotEmpty()) Label("You asked for: ${asked.joinToString(", ")}", 13, Muted)

        Rule()
        Label(InstructorName.critiqueTitle(androidx.compose.ui.platform.LocalContext.current), 20, weight = FontWeight.Medium)
        CritiqueSection(file, asked)
        OutlineButton("Upload another drawing", Svg.ImagePlus, onBack)
    }
}
