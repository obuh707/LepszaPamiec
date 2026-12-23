package pl.kognitest

// ===========================================================================
// Elementy zależne od systemu – wersja na Windows (Compose for Desktop).
// Odpowiednik pliku PlatformAndroid.kt z aplikacji na telefon.
// ===========================================================================

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.Writer
import java.util.Base64
import java.util.Properties
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.swing.SwingUtilities
import org.json.JSONObject
import org.vosk.LibVosk
import org.vosk.LogLevel
import org.vosk.Model
import org.vosk.Recognizer

// ---------------------------------------------------------------------------
// „Wstecz”: klawisz Esc albo pasek z przyciskiem nad ekranem
// ---------------------------------------------------------------------------

class BackEntry(enabled: Boolean, var onBack: () -> Unit) {
    var enabled by mutableStateOf(enabled)
}

object BackDispatcher {
    val entries = mutableStateListOf<BackEntry>()

    val canGoBack: Boolean get() = entries.any { it.enabled }

    /** Wywołuje najgłębiej położoną (ostatnio dodaną) obsługę „wstecz”. */
    fun back(): Boolean {
        val e = entries.lastOrNull { it.enabled } ?: return false
        e.onBack()
        return true
    }
}

@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    val current by rememberUpdatedState(onBack)
    val entry = remember { BackEntry(enabled) { current() } }
    entry.enabled = enabled
    DisposableEffect(entry) {
        BackDispatcher.entries.add(entry)
        onDispose { BackDispatcher.entries.remove(entry) }
    }
}

// ---------------------------------------------------------------------------
// Zapis danych: plik w %APPDATA%\KogniTest
// ---------------------------------------------------------------------------

fun dataDirectory(): File {
    val base = System.getenv("APPDATA")?.let(::File) ?: File(System.getProperty("user.home"), ".config")
    return File(base, "KogniTest").apply { mkdirs() }
}

/** Ustawienia i wyniki w pliku .properties (zapis przy każdym „apply”, najpierw do pliku tymczasowego). */
class FileStore(private val file: File) : KeyValueStore {
    private val props = Properties()
    private val lock = Any()

    init {
        if (file.exists()) runCatching { file.reader(Charsets.UTF_8).use { props.load(it) } }
    }

    override fun getString(key: String, default: String?): String? = synchronized(lock) { props.getProperty(key) ?: default }

    override fun getInt(key: String, default: Int): Int =
        synchronized(lock) { props.getProperty(key)?.toIntOrNull() ?: default }

    override fun getBoolean(key: String, default: Boolean): Boolean =
        synchronized(lock) { props.getProperty(key)?.toBooleanStrictOrNull() ?: default }

    override fun edit(): KeyValueStore.Editor = DesktopEditor()

    private inner class DesktopEditor : KeyValueStore.Editor {
        private val changes = LinkedHashMap<String, String?>()

        override fun putString(key: String, value: String?): KeyValueStore.Editor {
            changes[key] = value
            return this
        }

        override fun putInt(key: String, value: Int): KeyValueStore.Editor {
            changes[key] = value.toString()
            return this
        }

        override fun putBoolean(key: String, value: Boolean): KeyValueStore.Editor {
            changes[key] = value.toString()
            return this
        }

        override fun remove(key: String): KeyValueStore.Editor {
            changes[key] = null
            return this
        }

        override fun apply() {
            synchronized(lock) {
                changes.forEach { (k, v) -> if (v == null) props.remove(k) else props.setProperty(k, v) }
                val tmp = File(file.parentFile, file.name + ".tmp")
                tmp.writer(Charsets.UTF_8).use { props.store(it, "KogniTest") }
                if (!tmp.renameTo(file)) {
                    file.delete()
                    tmp.renameTo(file)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Mowa: Vosk – rozpoznawanie po polsku bez internetu
// ---------------------------------------------------------------------------

/** Wspólny model Vosk (ładowany raz, przy pierwszym użyciu albo w tle po starcie). */
object VoskEngine {
    @Volatile private var model: Model? = null

    /** Folder modelu: w zainstalowanej aplikacji, w %APPDATA%\KogniTest albo w katalogu budowania. */
    fun modelDir(): File? = listOfNotNull(
        System.getProperty("compose.application.resources.dir")?.let { File(it, "vosk-model-pl") },
        File(dataDirectory(), "vosk-model-pl"),
        File("build/appResources/common/vosk-model-pl"),
        File("desktop/build/appResources/common/vosk-model-pl"),
    ).firstOrNull { File(it, "am").isDirectory }

    val available: Boolean by lazy { modelDir() != null }

    @Synchronized
    fun model(): Model {
        model?.let { return it }
        runCatching { LibVosk.setLogLevel(LogLevel.WARNINGS) }
        val dir = modelDir() ?: error("Brak modelu mowy")
        return Model(dir.path).also { model = it }
    }

    /** Wczytuje model w tle, żeby pierwsze „Mów” działało od razu. */
    fun preload() {
        if (available) Thread { runCatching { model() } }.apply { isDaemon = true }.start()
    }
}

/** Ciągły nasłuch z mikrofonu (16 kHz mono) aż do [stop]. Wyniki trafiają do wątku interfejsu. */
private class VoskSession(
    private val onText: (String) -> Unit,
    private val onPartial: (String) -> Unit,
    private val onListening: (Boolean) -> Unit,
    private val onFatalError: (String) -> Unit,
) {
    @Volatile private var running = false
    private var thread: Thread? = null

    private fun ui(block: () -> Unit) = SwingUtilities.invokeLater(block)

    fun start() {
        if (running) return
        running = true
        thread = Thread({ loop() }, "vosk").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running = false
    }

    private fun loop() {
        try {
            val model = VoskEngine.model()
            Recognizer(model, 16000f).use { rec ->
                val format = AudioFormat(16000f, 16, 1, true, false)
                val line = AudioSystem.getTargetDataLine(format)
                line.open(format)
                line.start()
                ui { onListening(true) }
                val buffer = ByteArray(4096)
                var lastPartial = ""
                try {
                    while (running) {
                        val n = line.read(buffer, 0, buffer.size)
                        if (n <= 0) continue
                        if (rec.acceptWaveForm(buffer, n)) {
                            val text = JSONObject(rec.result).optString("text", "").trim()
                            lastPartial = ""
                            ui {
                                onPartial("")
                                if (text.isNotEmpty()) onText(text)
                            }
                        } else {
                            val partial = JSONObject(rec.partialResult).optString("partial", "").trim()
                            if (partial != lastPartial) {
                                lastPartial = partial
                                ui { onPartial(partial) }
                            }
                        }
                    }
                    val last = JSONObject(rec.finalResult).optString("text", "").trim()
                    ui {
                        onPartial("")
                        if (last.isNotEmpty()) onText(last)
                    }
                } finally {
                    line.stop()
                    line.close()
                }
            }
            ui { onListening(false) }
        } catch (e: Throwable) {
            running = false
            ui {
                onListening(false)
                onFatalError("Nie udało się włączyć mikrofonu albo rozpoznawania mowy (${e.message ?: e.javaClass.simpleName}).")
            }
        }
    }
}

@Composable
fun rememberVoiceAvailable(): Boolean = VoskEngine.available

@Composable
fun rememberMicRecognizer(
    onText: (String) -> Unit,
    onPartial: (String) -> Unit,
    onListening: (Boolean) -> Unit,
    onFatalError: (String) -> Unit,
): MicRecognizer {
    val text by rememberUpdatedState(onText)
    val partial by rememberUpdatedState(onPartial)
    val listening by rememberUpdatedState(onListening)
    val fatal by rememberUpdatedState(onFatalError)
    val mic = remember {
        // Na Windows zgodę na mikrofon nadaje system (Ustawienia → Prywatność → Mikrofon), nie aplikacja.
        MicRecognizer(available = VoskEngine.available, initialHasMic = true).also { m ->
            if (m.available) {
                val session = VoskSession({ text(it) }, { partial(it) }, { listening(it) }, { fatal(it) })
                m.startImpl = { session.start() }
                m.stopImpl = { session.stop() }
                m.destroyImpl = { session.stop() }
            }
            m.requestImpl = { it(true) }
        }
    }
    DisposableEffect(Unit) { onDispose { mic.destroyImpl() } }
    return mic
}

// ---------------------------------------------------------------------------
// Lektor: polski głos systemu Windows (SAPI) przez PowerShell
// ---------------------------------------------------------------------------

private val TTS_SCRIPT = """
    ${'$'}ErrorActionPreference = 'Stop'
    [Console]::InputEncoding = [System.Text.Encoding]::UTF8
    Add-Type -AssemblyName System.Speech
    ${'$'}s = New-Object System.Speech.Synthesis.SpeechSynthesizer
    ${'$'}v = ${'$'}s.GetInstalledVoices() | Where-Object { ${'$'}_.Enabled -and ${'$'}_.VoiceInfo.Culture.Name -eq 'pl-PL' } | Select-Object -First 1
    if (-not ${'$'}v) { [Console]::Out.WriteLine('NOVOICE'); [Console]::Out.Flush(); exit }
    ${'$'}s.SelectVoice(${'$'}v.VoiceInfo.Name)
    ${'$'}s.SetOutputToDefaultAudioDevice()
    [Console]::Out.WriteLine('READY'); [Console]::Out.Flush()
    while ((${'$'}line = [Console]::In.ReadLine()) -ne ${'$'}null) {
        ${'$'}s.SpeakAsyncCancelAll()
        if (${'$'}line.Length -gt 0) { [void]${'$'}s.SpeakAsync(${'$'}line) }
    }
""".trimIndent()

private class SapiVoice(val process: Process, val input: Writer)

/** Uruchamia PowerShell z syntezatorem; zwraca null, gdy nie ma polskiego głosu albo to nie Windows. */
private fun startSapi(): SapiVoice? = runCatching {
    if (!System.getProperty("os.name").orEmpty().lowercase().contains("windows")) return null
    val encoded = Base64.getEncoder().encodeToString(TTS_SCRIPT.toByteArray(Charsets.UTF_16LE))
    val process = ProcessBuilder(
        "powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-EncodedCommand", encoded,
    ).redirectErrorStream(true).start()
    val reader = BufferedReader(InputStreamReader(process.inputStream, Charsets.UTF_8))
    val first = reader.readLine()?.trim()
    if (first != "READY") {
        process.destroy()
        return null
    }
    Thread { runCatching { while (reader.readLine() != null) Unit } }.apply { isDaemon = true }.start()
    SapiVoice(process, OutputStreamWriter(process.outputStream, Charsets.UTF_8))
}.getOrNull()

@Composable
fun rememberSpeaker(): Speaker {
    val holder = remember { arrayOfNulls<SapiVoice>(1) }
    val closed = remember { booleanArrayOf(false) }
    val speaker = remember {
        Speaker().apply {
            sayImpl = { text ->
                holder[0]?.let { v ->
                    runCatching {
                        v.input.write(text.replace('\n', ' ') + "\n")
                        v.input.flush()
                    }
                }
            }
            shutdownImpl = {
                closed[0] = true
                holder[0]?.process?.destroy()
                holder[0] = null
            }
        }
    }
    LaunchedEffect(Unit) {
        val voice = withContext(Dispatchers.IO) { startSapi() }
        if (closed[0]) {
            voice?.process?.destroy()
        } else if (voice != null) {
            holder[0] = voice
            speaker.ready = true
        } else {
            speaker.failed = true
        }
    }
    return speaker
}

// ---------------------------------------------------------------------------
// Powiadomienia: na Windows powtórki widać na ekranie głównym
// ---------------------------------------------------------------------------

@Composable
@Suppress("UNUSED_PARAMETER")
fun rememberNotificationPermission(onResult: (Boolean) -> Unit): () -> Unit = {}

private var screenOnRequests = 0

/** Prosi Windows, żeby nie wygaszał ekranu ani nie usypiał komputera (ES_CONTINUOUS | SYSTEM | DISPLAY). */
private fun setScreenAwake(on: Boolean) {
    runCatching {
        com.sun.jna.Function.getFunction("kernel32", "SetThreadExecutionState")
            .invokeInt(arrayOf<Any>(if (on) 0x80000003.toInt() else 0x80000000.toInt()))
    }
}

/** Ekran nie gaśnie, dopóki ten element jest widoczny. */
@Composable
fun KeepScreenOn() {
    DisposableEffect(Unit) {
        if (screenOnRequests++ == 0) setScreenAwake(true)
        onDispose { if (--screenOnRequests == 0) setScreenAwake(false) }
    }
}

object NoReviewScheduler : ReviewScheduler {
    override fun schedule(timestamp: Long, index: Int, delayMs: Long) = Unit
    override fun cancel(timestamp: Long, index: Int) = Unit
    override val hasNotifications: Boolean get() = false
    override fun mindfulReminders(hours: List<Int>) = Unit
}
