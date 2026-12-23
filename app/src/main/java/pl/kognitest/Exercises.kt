package pl.kognitest

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Ćwiczenia przerywnikowe: zajmują uwagę między zapamiętaniem słów a ich przypomnieniem,
 * żeby nie dało się ich po cichu powtarzać. Każde jest punktowane automatycznie.
 */
enum class Exercise(val title: String) {
    TRAIL("Łączenie 1‑A‑2‑B"),
    VIGILANCE("Czujność"),
    SUBTRACTION("Odejmowanie w pamięci"),
    DIGITS("Powtarzanie cyfr"),
    FLUENCY("Fluencja słowna"),
    LETTERS("Zmienne litery"),
    LADDER("Drabinka liczbowa"),
    TARGET("Cel liczbowy"),
    SERIES("Brakująca liczba"),
    SUDOKU("Mini sudoku"),
    WRONGNAME("Zła nazwa"),
    CATEGORY("Fluencja kategorii"),
    SCHULTE("Tabela Schultego"),
    STROOP("Kolor, nie słowo (Stroop)"),
    FLANKER("Strzałki"),
    SPAN("Ostatnie słowa zdań"),
    SUITCASE("Walizka"),
    SIMON("Simon – kolorowe pola"),
    PAIRS_GAME("Pary (memory)"),
    CHANGES("Co się zmieniło?"),
    NBACK("Dual n-back"),
    FIELD("Szybkie oko"),
    NAME_LETTERS("Słowa na litery imienia"),
    ALPHA("Alfabet wspak"),
    SPELL_BACK("Literowanie wspak"),
    COUNT_ALOUD("Liczenie na głos"),
    SPEED_MATH("Szybkie działania"),
    RUNNING_TOTAL("Bieżący rachunek"),
    REMOTE("Trzy słowa – jedno wspólne"),
    RIDDLES("Zagadki z haczykiem"),
    DOUBLE_RULE("Fluencja z podwójną regułą"),
    BALLS("Śledzenie kulek"),
}

/** Losuje ćwiczenie spośród włączonych w ustawieniach, w miarę możliwości inne niż ostatnio. */
fun pickExercise(last: String?, enabled: Set<Exercise>): Exercise {
    val pool = enabled.ifEmpty { Exercise.entries.toSet() }
    return pool.filter { it.name != last }.ifEmpty { pool.toList() }.random()
}

/** true = ćwiczenie uruchomione samodzielnie (łamigłówki, mówienie), a nie jako przerywnik w treningu. */
val LocalStandalone = staticCompositionLocalOf { false }

@Composable
fun exStep(): Int = if (LocalStandalone.current) 0 else 2

@Composable
fun exHeader(): String = if (LocalStandalone.current) "Ćwiczenie" else "Ćwiczenie przerywnikowe"

@Composable
fun dontRehearse(): String =
    if (LocalStandalone.current) "" else "Materiał zniknął – nie powtarzaj go teraz, skup się na ćwiczeniu. "

@Composable
fun ExerciseHost(exercise: Exercise, onDone: (ExerciseResult) -> Unit) {
    when (exercise) {
        Exercise.TRAIL -> TrailExercise(onDone)
        Exercise.VIGILANCE -> VigilanceExercise(onDone)
        Exercise.SUBTRACTION -> SubtractionExercise(onDone)
        Exercise.DIGITS -> DigitsExercise(onDone)
        Exercise.FLUENCY -> FluencyExercise(onDone)
        Exercise.LETTERS -> LetterSwitchExercise(onDone)
        Exercise.LADDER -> LadderExercise(onDone)
        Exercise.TARGET -> TargetExercise(onDone)
        Exercise.SERIES -> SeriesExercise(onDone)
        Exercise.SUDOKU -> SudokuExercise(4, onDone)
        Exercise.WRONGNAME -> WrongNameExercise(onDone)
        Exercise.CATEGORY -> FluencyExercise(onDone, category = remember { FLUENCY_CATEGORIES.random() })
        Exercise.SCHULTE -> SchulteExercise(onDone)
        Exercise.STROOP -> StroopExercise(onDone)
        Exercise.FLANKER -> FlankerExercise(onDone)
        Exercise.SPAN -> ReadingSpanExercise(onDone)
        Exercise.SUITCASE -> SequenceGrowExercise(onDone, simon = false)
        Exercise.SIMON -> SequenceGrowExercise(onDone, simon = true)
        Exercise.PAIRS_GAME -> MemoryPairsExercise(onDone)
        Exercise.CHANGES -> WhatChangedExercise(onDone)
        Exercise.NBACK -> NBackExercise(onDone, fixedN = 1)
        Exercise.FIELD -> FieldOfViewExercise(onDone)
        Exercise.NAME_LETTERS -> NameLettersExercise(onDone)
        Exercise.ALPHA -> AlphabetBackExercise(onDone)
        Exercise.SPELL_BACK -> SpellBackExercise(onDone)
        Exercise.COUNT_ALOUD -> CountAloudExercise(onDone)
        Exercise.SPEED_MATH -> SpeedMathExercise(onDone)
        Exercise.RUNNING_TOTAL -> RunningTotalExercise(onDone)
        Exercise.REMOTE -> RemoteAssocExercise(onDone)
        Exercise.RIDDLES -> RiddlesExercise(onDone)
        Exercise.DOUBLE_RULE -> FluencyExercise(onDone, rule = remember { DOUBLE_RULES.random() })
        Exercise.BALLS -> BallsExercise(onDone)
    }
}

private fun randomDigits(n: Int): List<Int> {
    val out = mutableListOf<Int>()
    while (out.size < n) {
        val d = Random.nextInt(0, 10)
        if (out.isEmpty() || (d != out.last() && abs(d - out.last()) != 1)) out.add(d)
    }
    return out
}

private fun now() = System.currentTimeMillis()

// ---------------------------------------------------------------------------
// 1. Łączenie naprzemienne
// ---------------------------------------------------------------------------

private val TRAIL_LABELS = listOf("1", "A", "2", "B", "3", "C", "4", "D", "5", "E", "6", "F", "7", "G")

/** Losowe rozmieszczenie na siatce 4×5 – kółka nigdy się nie nakładają. */
private fun trailLayout(): List<Offset> =
    (0 until 20).shuffled().take(TRAIL_LABELS.size).map { c ->
        val col = c % 4
        val row = c / 4
        Offset(
            (col + 0.5f + (Random.nextFloat() * 0.4f - 0.2f)) / 4f,
            (row + 0.5f + (Random.nextFloat() * 0.4f - 0.2f)) / 5f,
        )
    }

@Composable
fun TrailExercise(onDone: (ExerciseResult) -> Unit) {
    val layout = remember { trailLayout() }
    var next by remember { mutableIntStateOf(0) }
    var errors by remember { mutableIntStateOf(0) }
    var flash by remember { mutableIntStateOf(-1) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var finishedAt by remember { mutableLongStateOf(0L) }
    val done = next == TRAIL_LABELS.size

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.TRAIL.title,
        instruction = dontRehearse() + "Dotykaj kółek po kolei, na zmianę cyfra i litera: 1 → A → 2 → B → 3 … aż do G. " +
            "Liczy się czas i błędy.",
        onNext = {
            val secs = ((finishedAt - startedAt) / 1000).toInt()
            onDone(
                ExerciseResult(
                    "TRAIL", Exercise.TRAIL.title,
                    if (done) max(0, 5 - errors) else 0, 5,
                    if (done) "czas: $secs s, błędy: $errors" else "nie ukończono, błędy: $errors",
                )
            )
        },
        nextEnabled = true,
        nextLabel = if (done) "Dalej" else "Pomiń",
        scrollable = false,
        onStart = {},
    ) {
        Text("Połączono: $next / ${TRAIL_LABELS.size} · błędy: $errors", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(8.dp))
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            val r = with(LocalDensity.current) { 26.dp.toPx() }
            val centers = layout.map { Offset(r + it.x * (w - 2 * r), r + it.y * (h - 2 * r)) }

            Canvas(Modifier.fillMaxSize()) {
                for (i in 1 until next) drawLine(Palette.Gold, centers[i - 1], centers[i], strokeWidth = 8f)
            }
            TRAIL_LABELS.forEachIndexed { i, label ->
                val c = centers[i]
                val bg = when {
                    i < next -> Palette.Good
                    i == flash -> Palette.Bad
                    else -> Color.White
                }
                Box(
                    Modifier
                        .offset { IntOffset((c.x - r).roundToInt(), (c.y - r).roundToInt()) }
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(bg)
                        .border(2.dp, Palette.NavyLine, CircleShape)
                        .clickable(enabled = !done) {
                            if (i == next) {
                                if (next == 0) startedAt = now()
                                next++
                                flash = -1
                                if (next == TRAIL_LABELS.size) finishedAt = now()
                            } else if (i > next) {
                                errors++
                                flash = i
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) { Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Palette.Navy) }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 2. Czujność – reaguj tylko na wybraną literę
// ---------------------------------------------------------------------------

@Composable
fun VigilanceExercise(onDone: (ExerciseResult) -> Unit) {
    val target = remember { "KMRSTP".random() }
    val seq = remember {
        val others = "ABDEFHKLMNOPRSTWZ".filter { it != target }
        val s = MutableList(40) { others.random() }
        (0 until 40).shuffled().take(12).forEach { s[it] = target }
        s.toList()
    }
    val tapped = remember { List(seq.size) { false }.toMutableStateList() }
    var idx by remember { mutableIntStateOf(-1) }
    var visible by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    val finished = idx >= seq.size

    LaunchedEffect(running) {
        if (running) {
            for (i in seq.indices) {
                idx = i
                visible = true
                delay(750)
                visible = false
                delay(250)
            }
            idx = seq.size
            running = false
        }
    }

    val targets = seq.count { it == target }
    val hits = seq.indices.count { seq[it] == target && tapped[it] }
    val falseTaps = seq.indices.count { seq[it] != target && tapped[it] }

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.VIGILANCE.title,
        instruction = dontRehearse() + "Na ekranie będą migać litery. Gdy pojawi się litera $target, " +
            "od razu dotknij dużego przycisku. Przy innych literach – nie dotykaj.",
        onNext = {
            onDone(
                ExerciseResult(
                    "VIGILANCE", "${Exercise.VIGILANCE.title} (litera $target)",
                    max(0, hits - falseTaps), targets,
                    "trafienia: $hits/$targets, fałszywe reakcje: $falseTaps",
                )
            )
        },
        nextEnabled = finished,
        scrollable = false,
    ) {
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            val shown = when {
                idx < 0 -> target.toString()
                finished -> "Koniec"
                visible -> seq[idx].toString()
                else -> ""
            }
            Text(
                shown,
                fontSize = if (finished) 48.sp else 120.sp,
                fontWeight = FontWeight.Bold,
                color = if (idx < 0) MaterialTheme.colorScheme.primary else Color.Unspecified,
            )
        }
        when {
            idx < 0 -> Button(onClick = { running = true }, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                Text("Start (40 s)", fontSize = 20.sp)
            }
            !finished -> Button(
                onClick = { if (idx in seq.indices) tapped[idx] = true },
                modifier = Modifier.fillMaxWidth().height(140.dp),
            ) { Text("$target!", fontSize = 40.sp) }
            else -> Text(
                "Trafione: $hits z $targets · reakcje przy innych literach: $falseTaps",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 3. Odejmowanie w pamięci
// ---------------------------------------------------------------------------

@Composable
fun SubtractionExercise(onDone: (ExerciseResult) -> Unit, fixedStart: Int? = null, fixedStep: Int? = null) {
    val start = remember { fixedStart ?: Random.nextInt(80, 101) }
    val stepBy = remember { fixedStep ?: listOf(6, 7, 8).random() }
    val total = 6
    val answers = remember { mutableStateListOf<Int?>() }
    var input by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    fun submit() {
        answers.add(input.trim().toIntOrNull())
        input = ""
        if (answers.size == total) {
            var prev = start
            var correct = 0
            answers.forEach { a ->
                if (a != null && a == prev - stepBy) correct++
                prev = a ?: (prev - stepBy)
            }
            onDone(
                ExerciseResult(
                    "SUBTRACTION", Exercise.SUBTRACTION.title, correct, total,
                    "od $start po $stepBy: ${answers.joinToString(", ") { it?.toString() ?: "–" }}",
                )
            )
        }
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.SUBTRACTION.title,
        instruction = dontRehearse() + "Odejmij $stepBy od $start, potem od wyniku znowu $stepBy – i tak $total razy. " +
            "Poprzednie wyniki nie są pokazywane, trzymaj je w głowie.",
    ) {
        Text("Start: $start, odejmuj po $stepBy", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Odejmowanie ${answers.size + 1} z $total", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it.filter(Char::isDigit).take(3) },
            label = { Text("Wynik") },
            singleLine = true,
            textStyle = MaterialTheme.typography.headlineMedium,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (input.isNotBlank()) submit() }),
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { submit() },
            enabled = input.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text("Zatwierdź", fontSize = 18.sp) }
    }
}

// ---------------------------------------------------------------------------
// 4. Powtarzanie cyfr (wprost i wspak)
// ---------------------------------------------------------------------------

private data class DigitTrial(val digits: List<Int>, val backward: Boolean) {
    val expected: String get() = (if (backward) digits.reversed() else digits).joinToString("")
}

private enum class DigitPhase { READY, SHOWING, INPUT, FEEDBACK }

@Composable
fun DigitsExercise(onDone: (ExerciseResult) -> Unit) {
    val trials = remember {
        listOf(
            DigitTrial(randomDigits(5), false), DigitTrial(randomDigits(6), false),
            DigitTrial(randomDigits(4), true), DigitTrial(randomDigits(5), true),
        )
    }
    var index by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(DigitPhase.READY) }
    var shown by remember { mutableIntStateOf(-1) }
    var visible by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    val results = remember { mutableStateListOf<Boolean>() }
    val trial = trials[index]

    LaunchedEffect(index, phase) {
        if (phase == DigitPhase.SHOWING) {
            delay(500)
            for (i in trial.digits.indices) {
                shown = i
                visible = true
                delay(800)
                visible = false
                delay(250)
            }
            phase = DigitPhase.INPUT
        }
    }

    fun check() {
        results.add(input == trial.expected)
        input = ""
        phase = DigitPhase.FEEDBACK
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.DIGITS.title,
        instruction = dontRehearse() + "Cyfry pojawią się po kolei i znikną. Wpisz je " +
            if (trial.backward) "OD KOŃCA (wspak)." else "w tej samej kolejności.",
        scrollable = false,
    ) {
        Text(
            "Próba ${index + 1} z ${trials.size} · ${trial.digits.size} cyfr " + if (trial.backward) "· WSPAK" else "· wprost",
            style = MaterialTheme.typography.titleMedium,
        )
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            when (phase) {
                DigitPhase.SHOWING -> Text(
                    if (visible && shown >= 0) trial.digits[shown].toString() else "",
                    fontSize = 120.sp, fontWeight = FontWeight.Bold,
                )
                DigitPhase.FEEDBACK -> Text(
                    if (results.last()) "✓ Dobrze" else "✗ Prawidłowo: ${trial.expected}",
                    fontSize = 32.sp, fontWeight = FontWeight.Bold,
                    color = if (results.last()) Palette.Good else MaterialTheme.colorScheme.error,
                )
                else -> {}
            }
        }
        when (phase) {
            DigitPhase.READY -> Button(
                onClick = { phase = DigitPhase.SHOWING },
                modifier = Modifier.fillMaxWidth().height(64.dp),
            ) { Text("Start", fontSize = 20.sp) }
            DigitPhase.SHOWING -> {}
            DigitPhase.INPUT -> {
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.filter(Char::isDigit).take(9) },
                    label = { Text(if (trial.backward) "Cyfry od końca" else "Cyfry w kolejności") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineMedium,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (input.isNotEmpty()) check() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { check() },
                    enabled = input.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) { Text("Sprawdź", fontSize = 18.sp) }
            }
            DigitPhase.FEEDBACK -> Button(
                onClick = {
                    if (index < trials.lastIndex) {
                        index++
                        phase = DigitPhase.SHOWING
                    } else {
                        val ok = results.count { it }
                        onDone(
                            ExerciseResult(
                                "DIGITS", Exercise.DIGITS.title, ok, trials.size,
                                trials.mapIndexed { i, t -> "${t.digits.size}${if (t.backward) "W" else ""}:${if (results[i]) "✓" else "✗"}" }
                                    .joinToString(" "),
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text(if (index < trials.lastIndex) "Następna próba" else "Zakończ ćwiczenie", fontSize = 18.sp) }
        }
    }
}

// ---------------------------------------------------------------------------
// 5. Fluencja słowna
// ---------------------------------------------------------------------------

@Composable
fun FluencyExercise(onDone: (ExerciseResult) -> Unit, category: String? = null, rule: DoubleRule? = null) {
    if (rule != null && category == null) {
        FluencyExercise(onDone, rule.label, rule)
        return
    }
    val letter = remember { "PKSMBDTG".random().toString() }
    val kind = if (rule != null) Exercise.DOUBLE_RULE else if (category != null) Exercise.CATEGORY else Exercise.FLUENCY
    val id = kind.name
    val exTitle = kind.title
    val maxWords = if (rule != null) 8 else 15 // dwie reguły naraz są dużo trudniejsze
    val what = category?.let { if (rule != null) it else "kategoria: $it" } ?: "litera: $letter"
    var left by remember { mutableIntStateOf(60) }
    var running by remember { mutableStateOf(false) }
    val words = remember { mutableStateListOf<String>() }
    val rejected = remember { mutableStateListOf<String>() }
    var input by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var partial by remember { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val finished = left == 0

    val voiceAvailable = rememberVoiceAvailable()
    var voiceMode by remember { mutableStateOf(voiceAvailable) }

    /** Dodaje słowo, jeśli spełnia warunki. Zwraca powód odrzucenia albo null. */
    fun addWord(raw: String): String? {
        val w = raw.lowercase().trim { !it.isLetter() }
        if (w.isEmpty()) return null
        val reason = when {
            w.length < (if (category != null) 3 else 2) -> "za krótkie"
            category == null && !normalizeWord(w).startsWith(normalizeWord(letter)) -> "nie zaczyna się na $letter"
            rule?.check?.invoke(normalizeWord(w)) == false -> "nie spełnia reguły"
            words.any { normalizeWord(it) == normalizeWord(w) } -> "już było"
            else -> null
        }
        if (reason == null) words.add(w) else if (rejected.none { it == w }) rejected.add(w)
        return reason?.let { "„$w” – $it" }
    }

    val mic = rememberMicRecognizer(
            onText = { text -> if (running) text.split(Regex("\\s+")).forEach { addWord(it) } },
            onPartial = { partial = it },
            onListening = { listening = it },
            onFatalError = {
                message = "$it Możesz dokończyć, wpisując słowa."
                voiceMode = false
            },
    )
    fun askMic() = mic.requestPermission { granted ->
        if (!granted) {
            voiceMode = false
            message = "Bez dostępu do mikrofonu ćwiczenie działa z klawiaturą."
        }
    }

    LaunchedEffect(running) {
        if (running) {
            if (voiceMode && mic.hasMic) mic.start() else runCatching { focus.requestFocus() }
            while (left > 0) {
                delay(1000)
                left--
            }
            running = false
            mic.stop()
        }
    }

    fun start() {
        if (voiceMode && !mic.hasMic) {
            askMic()
        } else {
            running = true
        }
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = exTitle,
        instruction = dontRehearse() + "Przez minutę " +
            (if (voiceMode) "mów na głos, wyraźnie i z krótkimi przerwami, " else "wpisuj ") +
            (if (rule != null) {
                "jak najwięcej: ${rule.label.uppercase()}. " +
                    (if (rule.check == null) "Słowa, które nie pasują, usuń przyciskiem." else "Aplikacja sprawdzi obie reguły.")
            } else if (category != null) {
                "jak najwięcej różnych słów z kategorii: ${category.uppercase()}. Słowa spoza kategorii usuń przyciskiem."
            } else {
                "jak najwięcej różnych słów na literę $letter (bez imion i nazw miejsc)."
            }),
        onNext = {
            onDone(
                ExerciseResult(
                    id, "$exTitle (${category ?: letter})", min(words.size, maxWords), maxWords,
                    "słów: ${words.size} (${if (voiceMode) "głosem" else "klawiaturą"})" +
                        if (rejected.isNotEmpty()) "; odrzucone: ${rejected.joinToString(", ")}" else "",
                )
            )
        },
        nextEnabled = finished,
    ) {
        Text(
            if (left == 60) "1:00" else "0:%02d".format(left),
            fontSize = 48.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Text(
            "${what.replaceFirstChar { it.uppercase() }} · słów: ${words.size}",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(8.dp))

        if (!running && !finished) {
            if (voiceAvailable) {
                ChoiceRow("Sposób odpowiadania", listOf(true, false), voiceMode, { if (it) "🎤 Głosem" else "⌨ Klawiaturą" }) {
                    voiceMode = it
                    message = ""
                }
                Spacer(Modifier.height(8.dp))
            }
            Button(onClick = { start() }, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                Text("Start – 60 sekund", fontSize = 20.sp)
            }
            Spacer(Modifier.height(8.dp))
        }

        if (voiceMode && running) {
            Text(
                if (listening) "🎤 Słucham…" else "🎤 …",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Text(
                partial,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(8.dp))
        }

        if (!voiceMode || running || finished) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.replace("\n", "") },
                enabled = running,
                label = { Text(if (voiceMode) "Dopisz ręcznie (opcjonalnie)" else if (category != null) "Słowo" else "Słowo na $letter") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    message = addWord(input) ?: ""
                    input = ""
                }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
        if (message.isNotEmpty()) {
            Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(8.dp))
        if (category != null && finished) {
            Text("Usuń słowa, które nie pasują:", style = MaterialTheme.typography.bodyMedium)
            words.toList().forEachIndexed { i, w ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(w, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { words.removeAt(i) }) { Text("Usuń") }
                }
            }
        } else {
            Text(words.joinToString(", "), style = MaterialTheme.typography.titleMedium)
        }
        if (words.isNotEmpty() && (running || finished)) {
            TextButton(onClick = { words.removeAt(words.lastIndex) }) {
                Text("Cofnij ostatnie słowo (np. źle rozpoznane)")
            }
        }
        if (rejected.isNotEmpty()) {
            Text(
                "Nie zaliczone: ${rejected.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 6. Zmienne litery – słowo na literę, po zaliczeniu nowa litera
// ---------------------------------------------------------------------------

/** Litery, na które łatwo znaleźć polskie słowa (bez Ą, Ę, Ń, Q, V, X, Y). */
private const val SWITCH_LETTERS = "ABCDGJKLMNOPRSTWZ"
private const val SWITCH_SECONDS = 90
private const val SWITCH_MAX = 20

private fun nextLetter(current: Char?): Char =
    SWITCH_LETTERS.filter { it != current }.random()

@Composable
fun LetterSwitchExercise(onDone: (ExerciseResult) -> Unit) {
    var letter by remember { mutableStateOf(nextLetter(null)) }
    var left by remember { mutableIntStateOf(SWITCH_SECONDS) }
    var running by remember { mutableStateOf(false) }
    val accepted = remember { mutableStateListOf<String>() }  // „K: kot”
    val used = remember { mutableStateListOf<String>() }      // znormalizowane słowa
    var skipped by remember { mutableIntStateOf(0) }
    var heard by remember { mutableStateOf("") }               // ostatnio usłyszane, niezaliczone
    var input by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var partial by remember { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    var flashOk by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val finished = left == 0

    val voiceAvailable = rememberVoiceAvailable()
    var voiceMode by remember { mutableStateOf(voiceAvailable) }

    /**
     * Sprawdza wypowiedź / wpis: zaliczone zostaje pierwsze słowo, które zaczyna się na bieżącą literę
     * i nie było jeszcze użyte. Po zaliczeniu losowana jest nowa litera. Zwraca true, gdy coś zaliczono.
     */
    fun tryText(text: String): Boolean {
        if (!running) return false
        val tokens = text.split(Regex("\\s+"))
            .map { it.lowercase().trim { c -> !c.isLetter() } }
            .filter { it.length >= 2 }
        val l = normalizeWord(letter.toString())
        val hit = tokens.firstOrNull { normalizeWord(it).startsWith(l) && normalizeWord(it) !in used }
        if (hit == null) {
            heard = tokens.joinToString(" ")
            val repeated = tokens.any { normalizeWord(it).startsWith(l) }
            message = when {
                tokens.isEmpty() -> ""
                repeated -> "„$heard” – to słowo już było"
                else -> "„$heard” – nie zaczyna się na $letter"
            }
            return false
        }
        used.add(normalizeWord(hit))
        accepted.add("$letter: $hit")
        heard = ""
        message = ""
        flashOk = true
        letter = nextLetter(letter)
        return true
    }

    val mic = rememberMicRecognizer(
            onText = { tryText(it) },
            onPartial = { partial = it },
            onListening = { listening = it },
            onFatalError = {
                message = "$it Możesz dokończyć, wpisując słowa."
                voiceMode = false
            },
    )
    fun askMic() = mic.requestPermission { granted ->
        if (!granted) {
            voiceMode = false
            message = "Bez dostępu do mikrofonu ćwiczenie działa z klawiaturą."
        }
    }

    LaunchedEffect(running) {
        if (running) {
            if (voiceMode && mic.hasMic) mic.start() else runCatching { focus.requestFocus() }
            while (left > 0) {
                delay(1000)
                left--
            }
            running = false
            mic.stop()
        }
    }

    // krótkie zielone mignięcie po zaliczonym słowie
    LaunchedEffect(flashOk) {
        if (flashOk) {
            delay(400)
            flashOk = false
        }
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.LETTERS.title,
        instruction = dontRehearse() + "Na ekranie pojawi się litera. " +
            (if (voiceMode) "Powiedz na głos jedno słowo" else "Wpisz jedno słowo") +
            " na tę literę. Gdy zostanie zaliczone, pojawi się nowa litera. Słowa nie mogą się powtarzać. " +
            "Masz $SWITCH_SECONDS sekund – zalicz jak najwięcej liter.",
        onNext = {
            onDone(
                ExerciseResult(
                    "LETTERS", Exercise.LETTERS.title, min(accepted.size, SWITCH_MAX), SWITCH_MAX,
                    "zaliczone: ${accepted.size}, pominięte litery: $skipped " +
                        "(${if (voiceMode) "głosem" else "klawiaturą"})" +
                        if (accepted.isNotEmpty()) "; ${accepted.joinToString(", ")}" else "",
                )
            )
        },
        nextEnabled = finished,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "%d:%02d".format(left / 60, left % 60),
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text("Zaliczone: ${accepted.size}", style = MaterialTheme.typography.titleLarge)
        }

        Box(Modifier.fillMaxWidth().height(170.dp), contentAlignment = Alignment.Center) {
            Text(
                when {
                    finished -> "Koniec"
                    running -> letter.toString()
                    else -> "?"
                },
                fontSize = if (finished) 48.sp else 140.sp,
                fontWeight = FontWeight.Bold,
                color = if (flashOk) Palette.Good else MaterialTheme.colorScheme.primary,
            )
        }

        if (!running && !finished) {
            if (voiceAvailable) {
                ChoiceRow("Sposób odpowiadania", listOf(true, false), voiceMode, { if (it) "🎤 Głosem" else "⌨ Klawiaturą" }) {
                    voiceMode = it
                    message = ""
                }
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = {
                    if (voiceMode && !mic.hasMic) askMic()
                    else running = true
                },
                modifier = Modifier.fillMaxWidth().height(64.dp),
            ) { Text("Start – $SWITCH_SECONDS sekund", fontSize = 20.sp) }
        }

        if (running) {
            if (voiceMode) {
                Text(
                    if (listening) "🎤 Słucham…" else "🎤 …",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Text(
                    partial,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.replace("\n", "") },
                label = { Text(if (voiceMode) "Albo wpisz słowo" else "Słowo na $letter") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    tryText(input)
                    input = ""
                }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
            TextButton(
                onClick = {
                    skipped++
                    message = ""
                    letter = nextLetter(letter)
                },
                modifier = Modifier.align(Alignment.End),
            ) { Text("Pomiń literę") }
        }

        if (message.isNotEmpty()) {
            Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        if (accepted.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(accepted.joinToString("   "), style = MaterialTheme.typography.bodyLarge)
        }
    }
}
