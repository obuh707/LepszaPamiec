package pl.kognitest

// ===========================================================================
// Elementy zależne od Androida. Wersja na Windows ma własny plik PlatformDesktop.kt
// z tymi samymi funkcjami; ten plik nie jest kompilowany do wersji Windows.
// ===========================================================================

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import java.util.Locale

/** Systemowy przycisk / gest „wstecz”. */
@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    androidx.activity.compose.BackHandler(enabled, onBack)
}

/** Zapis ustawień i wyników w SharedPreferences (te same klucze co we wcześniejszych wersjach). */
class SharedPrefsStore(context: Context) : KeyValueStore {
    private val prefs = context.getSharedPreferences("kognitrening", Context.MODE_PRIVATE)

    override fun getString(key: String, default: String?): String? = prefs.getString(key, default)
    override fun getInt(key: String, default: Int): Int = prefs.getInt(key, default)
    override fun getBoolean(key: String, default: Boolean): Boolean = prefs.getBoolean(key, default)

    override fun edit(): KeyValueStore.Editor = AndroidEditor(prefs.edit())

    private class AndroidEditor(private val e: android.content.SharedPreferences.Editor) : KeyValueStore.Editor {
        override fun putString(key: String, value: String?): KeyValueStore.Editor {
            e.putString(key, value)
            return this
        }

        override fun putInt(key: String, value: Int): KeyValueStore.Editor {
            e.putInt(key, value)
            return this
        }

        override fun putBoolean(key: String, value: Boolean): KeyValueStore.Editor {
            e.putBoolean(key, value)
            return this
        }

        override fun remove(key: String): KeyValueStore.Editor {
            e.remove(key)
            return this
        }

        override fun apply() {
            e.apply()
        }
    }
}

@Composable
fun rememberVoiceAvailable(): Boolean {
    val context = LocalContext.current
    return remember { SpeechRecognizer.isRecognitionAvailable(context) }
}

/** Rozpoznawanie mowy po polsku (systemowy SpeechRecognizer, ciągły nasłuch). */
@Composable
fun rememberMicRecognizer(
    onText: (String) -> Unit,
    onPartial: (String) -> Unit,
    onListening: (Boolean) -> Unit,
    onFatalError: (String) -> Unit,
): MicRecognizer {
    val context = LocalContext.current
    val text by rememberUpdatedState(onText)
    val partial by rememberUpdatedState(onPartial)
    val listening by rememberUpdatedState(onListening)
    val fatal by rememberUpdatedState(onFatalError)
    val pending = remember { arrayOfNulls<(Boolean) -> Unit>(1) }
    val mic = remember {
        val available = SpeechRecognizer.isRecognitionAvailable(context)
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        MicRecognizer(available, granted).also { m ->
            if (available) {
                val rec = ContinuousRecognizer(
                    context,
                    onText = { text(it) },
                    onPartial = { partial(it) },
                    onListening = { listening(it) },
                    onFatalError = { fatal(it) },
                )
                m.startImpl = { rec.start() }
                m.stopImpl = { rec.stop() }
                m.destroyImpl = { rec.destroy() }
            }
        }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pending[0]?.invoke(granted)
        pending[0] = null
    }
    mic.requestImpl = { callback ->
        pending[0] = callback
        launcher.launch(Manifest.permission.RECORD_AUDIO)
    }
    DisposableEffect(Unit) { onDispose { mic.destroyImpl() } }
    return mic
}

/** Polski lektor (TextToSpeech). */
@Composable
fun rememberSpeaker(): Speaker {
    val context = LocalContext.current
    return remember {
        val speaker = Speaker()
        var tts: TextToSpeech? = null
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale.forLanguageTag("pl-PL")) ?: TextToSpeech.LANG_NOT_SUPPORTED
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    speaker.failed = true
                } else {
                    tts?.setSpeechRate(0.95f)
                    speaker.ready = true
                }
            } else {
                speaker.failed = true
            }
        }
        speaker.sayImpl = { t -> tts?.speak(t, TextToSpeech.QUEUE_FLUSH, null, "kogni-${System.nanoTime()}") }
        speaker.shutdownImpl = {
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
        speaker
    }
}

/** Ile widocznych elementów prosi o niewygaszanie – ekran może zgasnąć dopiero, gdy znikną wszystkie. */
private var screenOnRequests = 0

/** Ekran nie gaśnie, dopóki ten element jest widoczny (wszystkie ćwiczenia korzystające z StepScaffold). */
@Composable
fun KeepScreenOn() {
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(view) {
        screenOnRequests++
        view.keepScreenOn = true
        onDispose {
            screenOnRequests--
            if (screenOnRequests <= 0) view.keepScreenOn = false
        }
    }
}

/** Zwraca funkcję, która (na Androidzie 13+) prosi o zgodę na powiadomienia. */
@Composable
fun rememberNotificationPermission(onResult: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val result by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { result(it) }
    return {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
