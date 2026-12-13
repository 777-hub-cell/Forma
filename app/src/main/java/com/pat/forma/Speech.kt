package com.pat.forma

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * Wraps Android's built-in text-to-speech. Whether a Japanese voice exists depends on the phone,
 * so speak() reports a plain-English problem instead of failing silently.
 */
internal class Speaker(context: Context) {
    private var ready = false
    private var engine: TextToSpeech? = null

    init {
        engine = TextToSpeech(context.applicationContext) { status -> ready = status == TextToSpeech.SUCCESS }
    }

    /** Returns null when speech started, or a message that is safe to show. */
    fun speak(text: String, locale: Locale): String? {
        val tts = engine ?: return "Speech isn't available on this phone."
        if (!ready) return "The voice is still starting. Try again in a moment."
        val result = tts.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            return "This phone has no ${locale.displayLanguage} voice installed. " +
                "You can add one in your phone's text-to-speech settings."
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "forma")
        return null
    }

    fun shutdown() {
        engine?.stop()
        engine?.shutdown()
        engine = null
    }
}

/** Returns a function that speaks text aloud in [locale] (Japanese by default). */
@Composable
internal fun rememberSpeak(locale: Locale = Locale.JAPAN): (String) -> Unit {
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    DisposableEffect(speaker) { onDispose { speaker.shutdown() } }
    return remember(speaker, locale) {
        val speak: (String) -> Unit = { text ->
            val problem = speaker.speak(text, locale)
            if (problem != null) Toast.makeText(context, problem, Toast.LENGTH_LONG).show()
        }
        speak
    }
}

/**
 * Returns a function that opens the phone's speech recogniser and hands back what it heard.
 * Recognising words is not the same as judging pronunciation, so callers show the text for the
 * learner to check rather than treating it as a score.
 */
@Composable
internal fun rememberDictation(languageTag: String = "ja-JP", onResult: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val latest by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!heard.isNullOrBlank()) latest(heard)
        }
    }
    return remember(launcher, languageTag) {
        val start: () -> Unit = {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now")
            }
            try {
                launcher.launch(intent)
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(context, "This phone has no speech recogniser. You can type instead.", Toast.LENGTH_LONG).show()
            }
        }
        start
    }
}
