package pl.kognitest

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Rozpoznawanie mowy niezależne od systemu: implementację dostarcza plik platformy
 * (Android – systemowy SpeechRecognizer, Windows – na razie brak).
 */
class MicRecognizer(val available: Boolean, initialHasMic: Boolean) {
    var hasMic by mutableStateOf(initialHasMic)
    internal var startImpl: () -> Unit = {}
    internal var stopImpl: () -> Unit = {}
    internal var destroyImpl: () -> Unit = {}
    internal var requestImpl: ((Boolean) -> Unit) -> Unit = { it(false) }

    fun start() = startImpl()
    fun stop() = stopImpl()

    /** Prosi o dostęp do mikrofonu; [onResult] dostaje odpowiedź użytkownika. */
    fun requestPermission(onResult: (Boolean) -> Unit) = requestImpl { granted ->
        hasMic = granted
        onResult(granted)
    }
}

/** Stan odpowiadania głosem na jednym ekranie (tryb, uprawnienie, nasłuch, podgląd). */
class VoiceInput internal constructor(private val mic: MicRecognizer) {
    val available: Boolean get() = mic.available
    val hasMic: Boolean get() = mic.hasMic
    var voiceMode by mutableStateOf(mic.available)
    var listening by mutableStateOf(false)
    var hearing by mutableStateOf(false)
    var partial by mutableStateOf("")
    var message by mutableStateOf("")

    fun start() {
        message = ""
        if (!mic.hasMic) {
            mic.requestPermission { granted ->
                if (granted) {
                    mic.start()
                    listening = true
                } else {
                    voiceMode = false
                    message = "Bez dostępu do mikrofonu użyj klawiatury."
                }
            }
        } else {
            mic.start()
            listening = true
        }
    }

    fun stop() {
        mic.stop()
        listening = false
    }

    /** Włącza nasłuch od razu, jeśli tryb głosowy jest wybrany i mamy zgodę na mikrofon. */
    fun autoStart(): Boolean {
        if (voiceMode && mic.hasMic) {
            start()
            return true
        }
        return false
    }
}

@Composable
fun rememberVoiceInput(onText: (String) -> Unit): VoiceInput {
    val currentOnText by rememberUpdatedState(onText)
    val holder = remember { arrayOfNulls<VoiceInput>(1) }
    val mic = rememberMicRecognizer(
        onText = { currentOnText(it) },
        onPartial = { holder[0]?.partial = it },
        onListening = { holder[0]?.hearing = it },
        onFatalError = { err ->
            holder[0]?.let { v ->
                v.message = "$err Użyj klawiatury."
                v.listening = false
                v.voiceMode = false
            }
        },
    )
    return remember { VoiceInput(mic).also { holder[0] = it } }
}

/** Przełącznik głos / klawiatura oraz stan nasłuchu. */
@Composable
fun ColumnScope.VoicePanel(voice: VoiceInput, startLabel: String, onKeyboard: () -> Unit) {
    if (voice.available) {
        ChoiceRow("Sposób odpowiadania", listOf(true, false), voice.voiceMode, { if (it) "🎤 Głosem" else "⌨ Klawiaturą" }) {
            if (it != voice.voiceMode) {
                voice.voiceMode = it
                voice.message = ""
                if (it) {
                    voice.start()
                } else {
                    voice.stop()
                    onKeyboard()
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
    if (voice.voiceMode) {
        if (voice.listening) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (voice.hearing) "🎤 Słucham…" else "🎤 …",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { voice.stop() }) { Text("⏸ Wstrzymaj") }
            }
            Text(voice.partial, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Button(onClick = { voice.start() }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(startLabel, fontSize = 18.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    if (voice.message.isNotEmpty()) {
        Text(voice.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }
}
