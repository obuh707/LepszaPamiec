package pl.kognitest

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.io.File

fun main() {
    // Windows domyślnie używa strony kodowej 1250; Vosk (przez JNA) zwraca tekst w UTF-8 –
    // bez tego polskie litery w rozpoznanej mowie byłyby zniekształcone.
    System.setProperty("jna.encoding", "UTF-8")
    System.setProperty("file.encoding", "UTF-8")
    runApp()
}

private fun runApp() = application {
    remember { VoskEngine.preload() }
    val storage = remember { Storage(FileStore(File(dataDirectory(), "kognitrening.properties"))) }
    val state = rememberWindowState(
        placement = WindowPlacement.Maximized, // cała szerokość ekranu
        size = DpSize(1100.dp, 900.dp),
        position = WindowPosition(Alignment.Center),
    )
    Window(
        onCloseRequest = ::exitApplication,
        title = "KogniTest – trening pamięci",
        state = state,
        onPreviewKeyEvent = { e ->
            e.type == KeyEventType.KeyDown && e.key == Key.Escape && BackDispatcher.back()
        },
    ) {
        KogniTheme {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize()) {
                    BackBar()
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        App(storage, NoReviewScheduler)
                    }
                }
            }
        }
    }
}

/** Telefon ma przycisk „wstecz” – na komputerze zastępuje go ten pasek albo klawisz Esc. */
@Composable
private fun BackBar() {
    if (!BackDispatcher.canGoBack) return
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { BackDispatcher.back() }) { Text("←  Wstecz (Esc)") }
    }
}
