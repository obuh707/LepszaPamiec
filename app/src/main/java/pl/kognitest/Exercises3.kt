package pl.kognitest

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

// ===========================================================================
// Ćwiczenia słowne i liczbowe: trzy słowa na litery imienia, alfabet wspak,
// literowanie wspak, liczenie na głos, szybkie działania, bieżący rachunek,
// trzy słowa – jedno wspólne, zagadki z podstępem.
// ===========================================================================

private fun nowMs() = System.currentTimeMillis()

// ---------------------------------------------------------------------------
// Fluencja kategorii – kategorie do FluencyExercise
// ---------------------------------------------------------------------------

val FLUENCY_CATEGORIES = listOf(
    "zwierzęta", "owoce", "warzywa", "zawody", "meble", "ubrania", "narzędzia", "rzeczy w kuchni",
    "pojazdy", "kwiaty i rośliny", "sporty", "rzeczy w łazience", "instrumenty muzyczne", "ptaki", "napoje",
)

// ---------------------------------------------------------------------------
// Trzy słowa na każdą literę imienia
// ---------------------------------------------------------------------------

private val SHORT_NAMES = listOf("EWA", "OLGA", "MAREK", "KAROL", "PIOTR", "BEATA", "IRENA", "TOMEK", "ADAM", "LIDIA", "BOGDAN", "JULIA")

@Composable
fun NameLettersExercise(onDone: (ExerciseResult) -> Unit) {
    val name = remember { SHORT_NAMES.random() }
    val letters = remember { name.toList() }
    val perLetter = 3
    val seconds = 120
    var pos by remember { mutableIntStateOf(0) }
    val accepted = remember { mutableStateListOf<String>() }
    val used = remember { mutableStateListOf<String>() }
    var countHere by remember { mutableIntStateOf(0) }
    var left by remember { mutableIntStateOf(seconds) }
    var running by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val finished = left == 0 || pos >= letters.size
    val target = letters.size * perLetter

    fun tryWords(text: String) {
        if (!running || pos >= letters.size) return
        text.split(Regex("\\s+")).map { it.lowercase().trim { c -> !c.isLetter() } }.filter { it.length >= 2 }.forEach { w ->
            if (pos >= letters.size) return@forEach
            val l = normalizeWord(letters[pos].toString())
            val n = normalizeWord(w)
            when {
                !n.startsWith(l) -> message = "„$w” – nie zaczyna się na ${letters[pos]}"
                n in used -> message = "„$w” – już było"
                else -> {
                    used += n
                    accepted += "${letters[pos]}: $w"
                    message = ""
                    countHere++
                    if (countHere >= perLetter) {
                        pos++
                        countHere = 0
                    }
                }
            }
        }
    }

    val voice = rememberVoiceInput { tryWords(it) }

    LaunchedEffect(running) {
        if (running) {
            if (voice.voiceMode) voice.start()
            while (left > 0 && pos < letters.size) {
                delay(1000)
                left--
            }
            running = false
            voice.stop()
        }
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.NAME_LETTERS.title,
        instruction = dontRehearse() + "Imię: $name. Podaj po $perLetter różne słowa na każdą jego literę, po kolei " +
            "(najpierw na ${letters.first()}, potem na ${letters.getOrNull(1) ?: ""}…). Masz $seconds s.",
        onNext = {
            onDone(
                ExerciseResult(
                    "NAME_LETTERS", "${Exercise.NAME_LETTERS.title} ($name)", (accepted.size * 10 / target), 10,
                    "słów: ${accepted.size}/$target" + if (accepted.isNotEmpty()) "; ${accepted.joinToString(", ")}" else "",
                )
            )
        },
        nextEnabled = finished,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("%d:%02d".format(left / 60, left % 60), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            Text("Słów: ${accepted.size}/$target", style = MaterialTheme.typography.titleLarge)
        }
        Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            letters.forEachIndexed { i, ch ->
                Text(
                    ch.toString(), fontSize = if (i == pos) 72.sp else 44.sp, fontWeight = FontWeight.Bold,
                    color = when {
                        i < pos -> Palette.Good
                        i == pos -> Palette.Gold
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Spacer(Modifier.height(1.dp))
            }
        }
        if (running && pos < letters.size) {
            Text("Na ${letters[pos]}: ${countHere}/$perLetter", style = MaterialTheme.typography.titleMedium)
        }
        if (!running && !finished) {
            VoicePanelChoice(voice)
            Button(onClick = {
                if (voice.voiceMode && !voice.hasMic) voice.start() else running = true
            }, modifier = Modifier.fillMaxWidth().height(64.dp)) { Text("Start – $seconds s", fontSize = 20.sp) }
        }
        if (running) {
            if (voice.voiceMode) Text(if (voice.hearing) "🎤 Słucham…" else "🎤 …", color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(
                value = input, onValueChange = { input = it.replace("\n", "") },
                label = { Text(if (voice.voiceMode) "Albo wpisz" else "Słowo") }, singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    tryWords(input)
                    input = ""
                }),
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = {
                pos++
                countHere = 0
            }) { Text("Następna litera") }
        }
        if (message.isNotEmpty()) Text(message, color = MaterialTheme.colorScheme.error)
        if (accepted.isNotEmpty()) Text(accepted.joinToString("   "), style = MaterialTheme.typography.bodyLarge)
    }
}

/** Sam przełącznik głos / klawiatura (bez przycisku startu). */
@Composable
fun VoicePanelChoice(voice: VoiceInput) {
    if (voice.available) {
        ChoiceRow("Sposób odpowiadania", listOf(true, false), voice.voiceMode, { if (it) "🎤 Głosem" else "⌨ Klawiaturą" }) {
            voice.voiceMode = it
            voice.message = ""
        }
        Spacer(Modifier.height(8.dp))
    }
    if (voice.message.isNotEmpty()) Text(voice.message, color = MaterialTheme.colorScheme.error)
}

// ---------------------------------------------------------------------------
// Alfabet wspak i liczby w kolejności alfabetycznej
// ---------------------------------------------------------------------------

private const val ALPHABET = "ABCDEFGHIJKLMNOPRSTUWYZ"

/** 1–10 w kolejności alfabetycznej polskich nazw: cztery, dwa, dziesięć, dziewięć, jeden, osiem, pięć, siedem, sześć, trzy. */
private val NUMBERS_ALPHA = listOf(4, 2, 10, 9, 1, 8, 5, 7, 6, 3)

@Composable
fun AlphabetBackExercise(onDone: (ExerciseResult) -> Unit) {
    val target = ALPHABET.reversed()
    var phase by remember { mutableIntStateOf(0) } // 0 alfabet, 1 liczby
    var typed by remember { mutableStateOf("") }
    var errorsA by remember { mutableIntStateOf(0) }
    var errorsB by remember { mutableIntStateOf(0) }
    var startA by remember { mutableLongStateOf(0L) }
    var timeA by remember { mutableIntStateOf(0) }
    var startB by remember { mutableLongStateOf(0L) }
    var timeB by remember { mutableIntStateOf(0) }
    var posB by remember { mutableIntStateOf(0) }
    var flash by remember { mutableIntStateOf(-1) }
    val focus = remember { FocusRequester() }
    val doneA = typed.length == target.length
    val doneB = posB == NUMBERS_ALPHA.size

    LaunchedEffect(phase) { if (phase == 0) runCatching { focus.requestFocus() } }
    LaunchedEffect(flash) {
        if (flash >= 0) {
            delay(300)
            flash = -1
        }
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.ALPHA.title,
        instruction = dontRehearse() + if (phase == 0) {
            "Część 1: wpisz alfabet OD KOŃCA, bez polskich liter i bez Q, V, X: Z, Y, W, U… aż do A. Błędna litera nie " +
                "zostanie przyjęta."
        } else {
            "Część 2: dotykaj liczb od 1 do 10 w kolejności ALFABETYCZNEJ ich nazw (np. „cztery” jest przed „dwa”). " +
                "Nazwy wymawiaj w myślach."
        },
        onNext = if (phase == 0) {
            { phase = 1 }
        } else {
            {
                val pts = (5 - errorsA.coerceAtMost(5)).coerceAtLeast(if (doneA) 1 else 0) +
                    if (doneB) (5 - errorsB.coerceAtMost(5)).coerceAtLeast(1) else 0
                onDone(
                    ExerciseResult(
                        "ALPHA", Exercise.ALPHA.title, pts, 10,
                        "alfabet wspak: ${if (doneA) "$timeA s" else "nieukończony"}, błędy $errorsA; " +
                            "liczby: ${if (doneB) "$timeB s" else "nieukończone"}, błędy $errorsB",
                    )
                )
            }
        },
        nextLabel = if (phase == 0) (if (doneA) "Część 2" else "Pomiń – część 2") else "Zakończ",
    ) {
        if (phase == 0) {
            Text(
                typed.toList().joinToString(" ").ifEmpty { "…" },
                fontFamily = FontFamily.Monospace, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Palette.Gold,
            )
            Text("Litery: ${typed.length}/${target.length} · błędy: $errorsA", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            if (!doneA) {
                OutlinedTextField(
                    value = "", singleLine = true,
                    onValueChange = { raw ->
                        raw.uppercase().filter { it.isLetter() }.forEach { ch ->
                            if (typed.length < target.length) {
                                if (startA == 0L) startA = nowMs()
                                if (ch == target[typed.length]) {
                                    typed += ch
                                    if (typed.length == target.length) timeA = ((nowMs() - startA) / 1000).toInt()
                                } else {
                                    errorsA++
                                }
                            }
                        }
                    },
                    label = { Text("Następna litera") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            } else {
                Text("✓ Gotowe w $timeA s", color = Palette.Good, style = MaterialTheme.typography.titleLarge)
            }
        } else {
            Text(
                if (doneB) "✓ Gotowe w $timeB s · błędy: $errorsB" else "Dotknięto: $posB/10 · błędy: $errorsB",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            (1..10).chunked(5).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { n ->
                        val done = n in NUMBERS_ALPHA.take(posB)
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        done -> Palette.Good.copy(alpha = 0.5f)
                                        flash == n -> Palette.Bad.copy(alpha = 0.6f)
                                        else -> Color.White
                                    }
                                )
                                .border(2.dp, Palette.NavyLine, RoundedCornerShape(12.dp))
                                .clickable(enabled = !doneB && !done) {
                                    if (startB == 0L) startB = nowMs()
                                    if (NUMBERS_ALPHA[posB] == n) {
                                        posB++
                                        if (posB == NUMBERS_ALPHA.size) timeB = ((nowMs() - startB) / 1000).toInt()
                                    } else {
                                        errorsB++
                                        flash = n
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) { Text("$n", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Palette.Navy) }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            if (doneB) {
                Text(
                    "Kolejność: cztery, dwa, dziesięć, dziewięć, jeden, osiem, pięć, siedem, sześć, trzy.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Literowanie wspak
// ---------------------------------------------------------------------------

@Composable
fun SpellBackExercise(onDone: (ExerciseResult) -> Unit) {
    val words = remember {
        listOf(4, 5, 5, 6, 7, 8).map { len ->
            WORD_BANK.filter { it.length == len }.ifEmpty { WORD_BANK }.random()
        }
    }
    var index by remember { mutableIntStateOf(0) }
    var stage by remember { mutableIntStateOf(0) } // 0 start, 1 pokaz, 2 wpisz, 3 wynik
    var input by remember { mutableStateOf("") }
    val results = remember { mutableStateListOf<Boolean>() }
    val focus = remember { FocusRequester() }
    val word = words[index]

    LaunchedEffect(stage, index) {
        if (stage == 1) {
            delay(2500)
            stage = 2
        }
        if (stage == 2) runCatching { focus.requestFocus() }
    }

    fun check() {
        results.add(normalizeWord(input.filter { it.isLetter() }) == normalizeWord(word).reversed())
        stage = 3
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = "${Exercise.SPELL_BACK.title} – ${index + 1} z ${words.size}",
        instruction = dontRehearse() + "Słowo pokaże się na 2,5 sekundy. Potem wpisz je OD TYŁU, litera po literze " +
            "(np. KOT → TOK). Polskie znaki nie są wymagane.",
        onNext = when (stage) {
            3 -> {
                {
                    if (index < words.lastIndex) {
                        index++
                        input = ""
                        stage = 1
                    } else {
                        val ok = results.count { it }
                        onDone(ExerciseResult("SPELL_BACK", Exercise.SPELL_BACK.title, ok, words.size, "poprawne: $ok/${words.size}"))
                    }
                }
            }
            else -> null
        },
        nextLabel = if (index < words.lastIndex) "Następne słowo" else "Zakończ",
    ) {
        Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
            Text(
                when (stage) {
                    1 -> word
                    3 -> if (results.last()) "✓ ${word.reversed()}" else "✗ ${word.reversed()}"
                    else -> ""
                },
                fontSize = 44.sp, fontWeight = FontWeight.Bold,
                color = if (stage == 3) (if (results.last()) Palette.Good else Palette.Bad) else Palette.Gold,
            )
        }
        when (stage) {
            0 -> Button(onClick = { stage = 1 }, modifier = Modifier.fillMaxWidth().height(64.dp)) { Text("Start", fontSize = 20.sp) }
            2 -> {
                OutlinedTextField(
                    value = input, onValueChange = { input = it.uppercase().replace("\n", "") }, singleLine = true,
                    label = { Text("Słowo od tyłu") },
                    textStyle = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 3.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (input.isNotBlank()) check() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { check() }, enabled = input.isNotBlank(), modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Sprawdź") }
            }
            else -> {}
        }
    }
}

// ---------------------------------------------------------------------------
// Liczenie na głos 1–50 na czas
// ---------------------------------------------------------------------------

@Composable
fun CountAloudExercise(onDone: (ExerciseResult) -> Unit) {
    val goal = 50
    var running by remember { mutableStateOf(false) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var secs by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var highest by remember { mutableIntStateOf(0) }
    var elapsed by remember { mutableIntStateOf(0) }

    fun stop() {
        if (finished) return
        secs = ((nowMs() - startedAt) / 1000).toInt().coerceAtLeast(1)
        running = false
        finished = true
    }

    val voice = rememberVoiceInput { text ->
        if (running) {
            Regex("\\d+").findAll(text).map { it.value.toInt() }.forEach { if (it in (highest + 1)..(highest + 12)) highest = it }
            if (highest >= goal) stop()
        }
    }

    LaunchedEffect(running) {
        if (running) {
            if (voice.voiceMode) voice.start()
            while (running) {
                delay(250)
                elapsed = ((nowMs() - startedAt) / 1000).toInt()
            }
            voice.stop()
        }
    }

    val score = when {
        !finished -> 0
        secs <= 20 -> 5
        secs <= 30 -> 4
        secs <= 45 -> 3
        secs <= 60 -> 2
        else -> 1
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.COUNT_ALOUD.title,
        instruction = dontRehearse() + "Policz na głos od 1 do $goal – głośno, wyraźnie i jak najszybciej. Pomylisz się? " +
            "Powiedz poprawną liczbę i licz dalej. " +
            if (voice.voiceMode) "Aplikacja słucha i zatrzyma czas po $goal." else "Na końcu dotknij „Skończyłem/am”.",
        onNext = { onDone(ExerciseResult("COUNT_ALOUD", Exercise.COUNT_ALOUD.title, score, 5, if (finished) "czas: $secs s" else "nie ukończono")) },
        nextEnabled = finished,
    ) {
        Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
            Text(
                when {
                    finished -> "$secs s"
                    running -> if (voice.voiceMode && highest > 0) "$highest" else "${elapsed} s"
                    else -> "1 … $goal"
                },
                fontSize = 64.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
            )
        }
        if (!running && !finished) {
            VoicePanelChoice(voice)
            Button(onClick = {
                if (voice.voiceMode && !voice.hasMic) {
                    voice.start()
                } else {
                    startedAt = nowMs()
                    running = true
                }
            }, modifier = Modifier.fillMaxWidth().height(64.dp)) { Text("Start", fontSize = 20.sp) }
        }
        if (running) {
            Button(onClick = { stop() }, modifier = Modifier.fillMaxWidth().height(80.dp)) { Text("Skończyłem/am", fontSize = 20.sp) }
        }
    }
}

// ---------------------------------------------------------------------------
// Szybkie działania (seria prostych obliczeń na czas)
// ---------------------------------------------------------------------------

private data class MathTask(val text: String, val answer: Int)

private fun mathTask(): MathTask = when (Random.nextInt(3)) {
    0 -> {
        val a = Random.nextInt(2, 20)
        val b = Random.nextInt(2, 20)
        MathTask("$a + $b", a + b)
    }
    1 -> {
        val a = Random.nextInt(10, 30)
        val b = Random.nextInt(2, a)
        MathTask("$a − $b", a - b)
    }
    else -> {
        val a = Random.nextInt(2, 10)
        val b = Random.nextInt(2, 10)
        MathTask("$a × $b", a * b)
    }
}

@Composable
fun SpeedMathExercise(onDone: (ExerciseResult) -> Unit) {
    val tasks = remember { List(20) { mathTask() } }
    var index by remember { mutableIntStateOf(-1) }
    var input by remember { mutableStateOf("") }
    var skipped by remember { mutableIntStateOf(0) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var secs by remember { mutableIntStateOf(0) }
    val focus = remember { FocusRequester() }
    val finished = index >= tasks.size

    LaunchedEffect(index) { if (index in tasks.indices) runCatching { focus.requestFocus() } }

    fun advance(skip: Boolean) {
        if (skip) skipped++
        input = ""
        index++
        if (index == tasks.size) secs = ((nowMs() - startedAt) / 1000).toInt()
    }

    val correct = tasks.size - skipped
    val score = when {
        !finished -> 0
        secs <= 60 -> 5
        secs <= 90 -> 4
        secs <= 120 -> 3
        secs <= 180 -> 2
        else -> 1
    } * correct / tasks.size

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.SPEED_MATH.title,
        instruction = dontRehearse() + "20 prostych działań. Wpisz wynik – gdy będzie dobry, od razu pojawi się następne. " +
            "Liczy się szybkość: minuta to świetny wynik.",
        onNext = { onDone(ExerciseResult("SPEED_MATH", Exercise.SPEED_MATH.title, score, 5, "czas: $secs s, pominięte: $skipped")) },
        nextEnabled = finished,
    ) {
        Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
            Text(
                when {
                    index < 0 -> "7 × 8"
                    finished -> "Czas: $secs s"
                    else -> "${tasks[index].text} ="
                },
                fontSize = 54.sp, fontWeight = FontWeight.Bold,
            )
        }
        if (index < 0) {
            Button(onClick = {
                startedAt = nowMs()
                index = 0
            }, modifier = Modifier.fillMaxWidth().height(64.dp)) { Text("Start (20 działań)", fontSize = 20.sp) }
        } else if (!finished) {
            Text("Działanie ${index + 1} z ${tasks.size}", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = input,
                onValueChange = { v ->
                    input = v.filter(Char::isDigit).take(3)
                    if (input.toIntOrNull() == tasks[index].answer) advance(false)
                },
                singleLine = true, label = { Text("Wynik") },
                textStyle = MaterialTheme.typography.headlineMedium,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
            TextButton(onClick = { advance(true) }) { Text("Pomiń") }
        }
    }
}

// ---------------------------------------------------------------------------
// Bieżący rachunek – sumowanie cen w pamięci
// ---------------------------------------------------------------------------

private val SHOP_ITEMS = listOf(
    "🍞 chleb", "🥛 mleko", "🧈 masło", "🍎 jabłka", "🧀 ser", "🥚 jajka", "☕ kawa", "🍌 banany",
    "🥕 marchew", "🍅 pomidory", "🍫 czekolada", "🧃 sok", "🥔 ziemniaki", "🍯 miód", "🐟 ryba", "🍪 ciastka",
)

/** Kwota w groszach jako „12,50 zł”. */
fun formatPln(grosze: Int): String = "%d,%02d zł".format(grosze / 100, grosze % 100)

/** „12,5”, „12.50”, „12 50”, „1250” (przy 3+ cyfrach bez przecinka → złote), „dwanaście” – nie. */
fun parsePln(text: String): Int? {
    val t = text.trim().replace("zł", "").replace("zl", "").trim()
    if (t.isEmpty()) return null
    val parts = t.split(Regex("[,. ]+")).filter { it.isNotEmpty() }
    return when (parts.size) {
        1 -> parts[0].toIntOrNull()?.times(100)
        2 -> {
            val zl = parts[0].toIntOrNull() ?: return null
            val gr = parts[1].let { if (it.length == 1) it + "0" else it.take(2) }.toIntOrNull() ?: return null
            zl * 100 + gr
        }
        else -> null
    }
}

@Composable
fun RunningTotalExercise(onDone: (ExerciseResult) -> Unit) {
    val rounds = remember {
        listOf(4, 5, 6).mapIndexed { r, n ->
            SHOP_ITEMS.shuffled().take(n).map { item ->
                val price = if (r == 0) Random.nextInt(2, 16) * 100 else Random.nextInt(4, 30) * 50
                item to price
            }
        }
    }
    var round by remember { mutableIntStateOf(0) }
    var stage by remember { mutableIntStateOf(0) } // 0 start, 1 pokaz, 2 wpisz, 3 wynik
    var shown by remember { mutableIntStateOf(-1) }
    var input by remember { mutableStateOf("") }
    val results = remember { mutableStateListOf<Boolean>() }
    val focus = remember { FocusRequester() }
    val items = rounds[round]
    val sum = items.sumOf { it.second }

    LaunchedEffect(stage, round) {
        if (stage == 1) {
            delay(600)
            for (i in items.indices) {
                shown = i
                delay(2600)
            }
            shown = -1
            stage = 2
        }
        if (stage == 2) runCatching { focus.requestFocus() }
    }

    fun check() {
        results.add(parsePln(input) == sum)
        stage = 3
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = "${Exercise.RUNNING_TOTAL.title} – koszyk ${round + 1} z ${rounds.size}",
        instruction = dontRehearse() + "Produkty będą się pojawiać po kolei z ceną. Dodawaj w pamięci – na końcu podaj, ile " +
            "razem kosztowały (np. 23,50).",
        onNext = when (stage) {
            3 -> {
                {
                    if (round < rounds.lastIndex) {
                        round++
                        input = ""
                        stage = 1
                    } else {
                        val ok = results.count { it }
                        onDone(ExerciseResult("RUNNING_TOTAL", Exercise.RUNNING_TOTAL.title, ok, rounds.size, "dobre sumy: $ok/${rounds.size}"))
                    }
                }
            }
            else -> null
        },
        nextLabel = if (round < rounds.lastIndex) "Następny koszyk" else "Zakończ",
    ) {
        Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
            when (stage) {
                1 -> if (shown >= 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(items[shown].first, fontSize = 34.sp)
                        Text(formatPln(items[shown].second), fontSize = 44.sp, fontWeight = FontWeight.Bold, color = Palette.Gold)
                        Text("${shown + 1} / ${items.size}", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    Text("🛒", fontSize = 60.sp)
                }
                3 -> Text(
                    (if (results.last()) "✓ " else "✗ ") + "Razem: ${formatPln(sum)}",
                    fontSize = 30.sp, fontWeight = FontWeight.Bold,
                    color = if (results.last()) Palette.Good else Palette.Bad, textAlign = TextAlign.Center,
                )
                else -> {}
            }
        }
        if (stage == 3) {
            Text(items.joinToString(" + ") { formatPln(it.second) }, style = MaterialTheme.typography.bodyMedium)
        }
        when (stage) {
            0 -> Button(onClick = { stage = 1 }, modifier = Modifier.fillMaxWidth().height(64.dp)) { Text("Start", fontSize = 20.sp) }
            2 -> {
                OutlinedTextField(
                    value = input, onValueChange = { input = it.filter { c -> c.isDigit() || c == ',' || c == '.' || c == ' ' }.take(8) },
                    singleLine = true, label = { Text("Suma (zł)") },
                    textStyle = MaterialTheme.typography.headlineMedium,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (input.isNotBlank()) check() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { check() }, enabled = input.isNotBlank(), modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Sprawdź") }
            }
            else -> {}
        }
    }
}

// ---------------------------------------------------------------------------
// Trzy słowa – jedno wspólne
// ---------------------------------------------------------------------------

data class RemoteAssoc(val cues: List<String>, val answer: String, val accepts: List<String>)

val REMOTE_BANK = listOf(
    RemoteAssoc(listOf("kruk", "gorączka", "noc"), "biały", listOf("bia")),
    RemoteAssoc(listOf("owca", "rynek", "skrzynka"), "czarny", listOf("czarn")),
    RemoteAssoc(listOf("rączka", "środek", "medal"), "złoty", listOf("zlot")),
    RemoteAssoc(listOf("światło", "groszek", "herbata"), "zielony", listOf("zielon")),
    RemoteAssoc(listOf("kartka", "dywan", "krzyż"), "czerwony", listOf("czerwon")),
    RemoteAssoc(listOf("zakręt", "dyżur", "sos"), "ostry", listOf("ostr")),
    RemoteAssoc(listOf("ogrodnika", "przewodnik", "pasterski"), "pies", listOf("pies", "psa", "psy")),
    RemoteAssoc(listOf("trojański", "mechaniczny", "na biegunach"), "koń", listOf("kon")),
    RemoteAssoc(listOf("ptasie", "kokosowe", "zsiadłe"), "mleko", listOf("mlek")),
    RemoteAssoc(listOf("świętojańska", "polarna", "poślubna"), "noc", listOf("noc")),
    RemoteAssoc(listOf("dziecka", "kultury", "towarowy"), "dom", listOf("dom")),
    RemoteAssoc(listOf("francuski", "wiolinowy", "do sukcesu"), "klucz", listOf("klucz")),
    RemoteAssoc(listOf("toaletowy", "ścierny", "wartościowy"), "papier", listOf("papier")),
    RemoteAssoc(listOf("upałów", "uderzeniowa", "morska"), "fala", listOf("fal")),
    RemoteAssoc(listOf("minowe", "magnetyczne", "golfowe"), "pole", listOf("pol")),
    RemoteAssoc(listOf("karny", "oka", "monetą"), "rzut", listOf("rzut")),
    RemoteAssoc(listOf("słoniowa", "niezgody", "ogonowa"), "kość", listOf("kosc", "kos")),
    RemoteAssoc(listOf("polarna", "filmowa", "morska"), "gwiazda", listOf("gwiazd")),
    RemoteAssoc(listOf("powszedni", "razowy", "tostowy"), "chleb", listOf("chleb")),
    RemoteAssoc(listOf("w bok", "o tyczce", "narciarski"), "skok", listOf("skok")),
    RemoteAssoc(listOf("krwi", "danych", "centralny"), "bank", listOf("bank")),
    RemoteAssoc(listOf("milowy", "węgielny", "nazębny"), "kamień", listOf("kamien", "kamie")),
    RemoteAssoc(listOf("podstawowa", "jazdy", "życia"), "szkoła", listOf("szkol")),
    RemoteAssoc(listOf("ostatnia", "w morzu", "deszczu"), "kropla", listOf("kropl")),
    RemoteAssoc(listOf("żółty", "topiony", "pleśniowy"), "ser", listOf("ser")),
    RemoteAssoc(listOf("kolejowy", "autobusowy", "morski"), "dworzec", listOf("dworz", "dworc")),
)

@Composable
fun RemoteAssocExercise(onDone: (ExerciseResult) -> Unit) {
    val puzzles = remember { REMOTE_BANK.shuffled().take(6) }
    var index by remember { mutableIntStateOf(0) }
    var left by remember { mutableIntStateOf(30) }
    var stage by remember { mutableIntStateOf(0) } // 0 start, 1 myślenie, 2 wynik
    var input by remember { mutableStateOf("") }
    val results = remember { mutableStateListOf<Boolean>() }
    val p = puzzles[index]
    val voice = rememberVoiceInput { t -> input = t.trim() }

    fun check() {
        voice.stop()
        results.add(gradeAnswer(input, p.accepts))
        stage = 2
    }

    LaunchedEffect(stage, index) {
        if (stage == 1) {
            left = 30
            voice.autoStart()
            while (left > 0 && stage == 1) {
                delay(1000)
                left--
            }
            if (stage == 1) check()
        }
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = "${Exercise.REMOTE.title} – ${index + 1} z ${puzzles.size}",
        instruction = dontRehearse() + "Znajdź jedno słowo, które pasuje do wszystkich trzech – tworzy z każdym znane " +
            "wyrażenie. Przykład: kruk, gorączka, noc → BIAŁY (biały kruk, biała gorączka, biała noc). Masz 30 s.",
        onNext = when (stage) {
            2 -> {
                {
                    if (index < puzzles.lastIndex) {
                        index++
                        input = ""
                        stage = 1
                    } else {
                        val ok = results.count { it }
                        onDone(ExerciseResult("REMOTE", Exercise.REMOTE.title, ok, puzzles.size, "odgadnięte: $ok/${puzzles.size}"))
                    }
                }
            }
            else -> null
        },
        nextLabel = if (index < puzzles.lastIndex) "Następne" else "Zakończ",
    ) {
        if (stage == 0) {
            Button(onClick = { stage = 1 }, modifier = Modifier.fillMaxWidth().height(64.dp)) { Text("Start", fontSize = 20.sp) }
            return@StepScaffold
        }
        Text(if (stage == 1) "$left s" else "", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            p.cues.forEach { Text(it.uppercase(), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Palette.Gold) }
        }
        Spacer(Modifier.height(12.dp))
        if (stage == 1) {
            VoicePanel(voice, "🎤 Mów odpowiedź") {}
            OutlinedTextField(
                value = input, onValueChange = { input = it.replace("\n", "") }, singleLine = true,
                label = { Text("Wspólne słowo") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { check() }),
                modifier = Modifier.fillMaxWidth(),
            )
            Row {
                TextButton(onClick = { check() }) { Text("Sprawdź") }
                TextButton(onClick = {
                    input = ""
                    check()
                }) { Text("Nie wiem") }
            }
        } else {
            val ok = results.last()
            Text(
                (if (ok) "✓ " else "✗ ") + "Odpowiedź: ${p.answer.uppercase()}",
                style = MaterialTheme.typography.headlineSmall, color = if (ok) Palette.Good else Palette.Bad,
            )
            Text(p.cues.joinToString(" · ") { "${p.answer} – $it" }, style = MaterialTheme.typography.bodyMedium)
            if (!ok && input.isNotBlank()) {
                TextButton(onClick = { results[results.lastIndex] = true }) { Text("Moja odpowiedź też pasuje – uznaj") }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Zagadki z podstępem (myślenie elastyczne)
// ---------------------------------------------------------------------------

data class Riddle(val text: String, val answer: String, val accepts: List<String>)

val RIDDLES = listOf(
    Riddle("Człowiek czyta książkę. Gaśnie światło i robi się zupełnie ciemno, a on czyta dalej. Książka nie jest elektroniczna. Jak to możliwe?",
        "Jest niewidomy i czyta książkę pisaną alfabetem Braille'a.", listOf("niewidom", "braill", "brajl", "slep")),
    Riddle("Jak rzucić piłkę tak, by poleciała kawałek, zatrzymała się i wróciła – bez odbijania, sznurka i podkręcania?",
        "Rzucić ją pionowo w górę.", listOf("gor", "pionow")),
    Riddle("Dwie matki i dwie córki złowiły trzy ryby i każda dostała jedną. Jak to możliwe?",
        "Były to trzy osoby: babcia, jej córka i wnuczka.", listOf("babc", "trzy osob", "wnucz")),
    Riddle("Dwie siostry urodziły się tego samego dnia, tego samego roku, z tych samych rodziców – ale nie są bliźniaczkami. Jak to możliwe?",
        "Są z trojaczków (albo czworaczków).", listOf("trojacz", "czworacz")),
    Riddle("Im więcej z tego zabierasz, tym większe się robi. Co to?", "Dziura (dół).", listOf("dziur", "dol", "jam")),
    Riddle("Co ma szyjkę, a nie ma głowy?", "Butelka.", listOf("butel", "flasz")),
    Riddle("Ma zęby, ale nigdy nie gryzie. Co to?", "Grzebień (albo piła, zamek błyskawiczny).", listOf("grzebie", "pila", "zamek", "suwak")),
    Riddle("Ile miesięcy w roku ma 28 dni?", "Wszystkie – każdy miesiąc ma co najmniej 28 dni.", listOf("wszystk", "12", "dwanas")),
    Riddle("Chłopiec trafia do szpitala. Chirurg mówi: „Nie mogę go operować, to mój syn”. Chirurg nie jest ojcem chłopca. Kim jest?",
        "Jego matką.", listOf("matk", "mama", "mame")),
    Riddle("Rolnik miał 17 owiec. Wszystkie oprócz dziewięciu uciekły. Ile mu zostało?", "Dziewięć.", listOf("9", "dziewiec")),
    Riddle("Im dłużej suszy, tym bardziej jest mokry. Co to?", "Ręcznik.", listOf("recznik")),
    Riddle("Należy do ciebie, ale inni używają tego znacznie częściej niż ty. Co to?", "Twoje imię.", listOf("imie", "imien", "nazwisk")),
    Riddle("Biegniesz w wyścigu i wyprzedzasz osobę na drugim miejscu. Które miejsce teraz zajmujesz?", "Drugie.", listOf("drug", "2")),
    Riddle("Ma klawisze, ale nie otwiera żadnych drzwi. Co to?", "Pianino, fortepian (albo klawiatura).", listOf("pianin", "fortepian", "klawiatur", "akordeon", "organ")),
    Riddle("Biegnie, choć nie ma nóg, i ma koryto, choć nie jest świnią. Co to?", "Rzeka.", listOf("rzek")),
    Riddle("Co jest lżejsze od piórka, a nawet najsilniejszy człowiek nie utrzyma tego długo?", "Oddech.", listOf("oddech", "powietrz")),
    Riddle("Co staje się mokre podczas suszenia?", "Ręcznik.", listOf("recznik")),
    Riddle("Co ma oczy, a nie widzi?", "Igła (ziemniak, sieć).", listOf("igl", "ziemniak", "kartof", "siec", "rosol")),
).distinctBy { it.answer }

@Composable
fun RiddlesExercise(onDone: (ExerciseResult) -> Unit) {
    val riddles = remember { RIDDLES.shuffled().take(5) }
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    val results = remember { mutableStateListOf<Boolean>() }
    val r = riddles[index]
    val voice = rememberVoiceInput { t -> input = (input + " " + t).trim() }

    fun reveal() {
        voice.stop()
        results.add(gradeAnswer(input, r.accepts))
        revealed = true
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = "${Exercise.RIDDLES.title} – ${index + 1} z ${riddles.size}",
        instruction = dontRehearse() + "Zagadki z haczykiem: pierwsze skojarzenie zwykle prowadzi w ślepą uliczkę. " +
            "Zakwestionuj założenia i poszukaj innego obrazu sytuacji.",
        onNext = if (revealed) {
            {
                if (index < riddles.lastIndex) {
                    index++
                    input = ""
                    revealed = false
                } else {
                    val ok = results.count { it }
                    onDone(ExerciseResult("RIDDLES", Exercise.RIDDLES.title, ok, riddles.size, "rozwiązane: $ok/${riddles.size}"))
                }
            }
        } else {
            null
        },
        nextLabel = if (index < riddles.lastIndex) "Następna zagadka" else "Zakończ",
    ) {
        Text(r.text, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        if (!revealed) {
            VoicePanel(voice, "🎤 Mów odpowiedź") {}
            OutlinedTextField(
                value = input, onValueChange = { input = it.replace("\n", " ") }, minLines = 2,
                label = { Text("Twoja odpowiedź") }, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = { reveal() }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(if (input.isBlank()) "Pokaż rozwiązanie" else "Sprawdź")
            }
        } else {
            val ok = results.last()
            Text(
                (if (ok) "✓ " else "") + r.answer, style = MaterialTheme.typography.titleLarge,
                color = if (ok) Palette.Good else Palette.Gold,
            )
            if (!ok && input.isNotBlank()) {
                Text("Twoja odpowiedź: $input", style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { results[results.lastIndex] = true }) { Text("To to samo – uznaj") }
            }
        }
    }
}
