package pl.kognitest

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// ===========================================================================
// Ćwiczenia uwagi i pamięci roboczej (na podstawie książek: Right – tabele
// Schultego i test Stroopa, McPherson – zdania z ostatnim słowem, Foster –
// walizka, memory i „co zniknęło”, Speedy Publishing – Simon i dual n-back,
// „Fitness mózgu” – szybkość przetwarzania w polu widzenia, Mlodinow – strzałki).
// ===========================================================================

private fun nowMs() = System.currentTimeMillis()

/** Duży przycisk startu używany w kilku ćwiczeniach. */
@Composable
private fun StartButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().height(64.dp)) { Text(label, fontSize = 20.sp) }
}

// ---------------------------------------------------------------------------
// Tabela Schultego
// ---------------------------------------------------------------------------

private data class SchulteCell(val label: String, val red: Boolean)

private fun schulteOrder(hard: Boolean): List<SchulteCell> =
    if (hard) {
        // czarne 1→13 na zmianę z czerwonymi 12→1 (wariant Gorbowa)
        (0 until 25).map { i -> if (i % 2 == 0) SchulteCell("${i / 2 + 1}", false) else SchulteCell("${12 - i / 2}", true) }
    } else {
        (1..25).map { SchulteCell("$it", false) }
    }

private val SCHULTE_RED = Color(0xFFE5484D)

@Composable
fun SchulteExercise(onDone: (ExerciseResult) -> Unit, hard: Boolean = false) {
    val order = remember { schulteOrder(hard) }
    val cells = remember { order.shuffled() }
    var next by remember { mutableIntStateOf(0) }
    var errors by remember { mutableIntStateOf(0) }
    var flash by remember { mutableIntStateOf(-1) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var finishedAt by remember { mutableLongStateOf(0L) }
    val done = next == order.size
    val secs = if (done) ((finishedAt - startedAt) / 1000).toInt() else 0
    val title = if (hard) "Tabela Schultego – czarne i czerwone" else Exercise.SCHULTE.title

    LaunchedEffect(flash) {
        if (flash >= 0) {
            delay(350)
            flash = -1
        }
    }

    fun score(): Int {
        val s = if (hard) secs / 1.8 else secs.toDouble()
        return when {
            !done -> 0
            s <= 25 -> 5
            s <= 35 -> 4
            s <= 50 -> 3
            s <= 70 -> 2
            else -> 1
        }
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = title,
        instruction = dontRehearse() + if (hard) {
            "Na zmianę: czarne liczby rosnąco (1, 2, 3…) i czerwone malejąco (12, 11, 10…): " +
                "czarna 1 → czerwona 12 → czarna 2 → czerwona 11… Patrz w środek tabeli, nie wodź wzrokiem po brzegach."
        } else {
            "Dotykaj liczb od 1 do 25 po kolei, jak najszybciej. Staraj się patrzeć w środek tabeli i „łapać” liczby " +
                "kątem oka."
        },
        onNext = { onDone(ExerciseResult("SCHULTE", title, score(), 5, if (done) "czas: $secs s, błędy: $errors" else "nie ukończono")) },
        nextLabel = if (done) "Dalej" else "Pomiń",
        scrollable = false,
        onStart = {},
    ) {
        Text(
            if (done) "Gotowe! Czas: $secs s · błędy: $errors" else "Znaleziono: $next / ${order.size} · błędy: $errors",
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))
        FitBoard {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).border(2.dp, Palette.NavyLine, RoundedCornerShape(10.dp))) {
            for (r in 0 until 5) {
                Row(Modifier.fillMaxWidth()) {
                    for (c in 0 until 5) {
                        val idx = r * 5 + c
                        val cell = cells[idx]
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).border(0.5.dp, Palette.NavyLine)
                                .background(if (idx == flash) Palette.Bad.copy(alpha = 0.5f) else Color.White)
                                .clickable(enabled = !done) {
                                    if (cell == order[next]) {
                                        if (next == 0) startedAt = nowMs()
                                        next++
                                        if (next == order.size) finishedAt = nowMs()
                                    } else {
                                        errors++
                                        flash = idx
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                cell.label, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                                color = if (cell.red) SCHULTE_RED else Palette.Navy,
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

// ---------------------------------------------------------------------------
// Test Stroopa – kolor czcionki, nie znaczenie słowa
// ---------------------------------------------------------------------------

private data class Ink(val name: String, val color: Color)

private val INKS = listOf(
    Ink("CZERWONY", Color(0xFFE5484D)),
    Ink("NIEBIESKI", Color(0xFF3E8BFF)),
    Ink("ZIELONY", Color(0xFF3DBE6B)),
    Ink("ŻÓŁTY", Color(0xFFF5D90A)),
)

@Composable
fun StroopExercise(onDone: (ExerciseResult) -> Unit) {
    val total = 20
    val trials = remember {
        List(total) {
            val word = INKS.random()
            val ink = if (Random.nextFloat() < 0.7f) INKS.filter { it != word }.random() else word
            word to ink
        }
    }
    var index by remember { mutableIntStateOf(-1) }
    var correct by remember { mutableIntStateOf(0) }
    var lastOk by remember { mutableStateOf<Boolean?>(null) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var finishedAt by remember { mutableLongStateOf(0L) }
    val finished = index >= total
    val secs = ((finishedAt - startedAt) / 1000).toInt()

    fun answer(ink: Ink) {
        if (index !in 0 until total) return
        val ok = trials[index].second == ink
        if (ok) correct++
        lastOk = ok
        index++
        if (index == total) finishedAt = nowMs()
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.STROOP.title,
        instruction = dontRehearse() + "Pojawi się nazwa koloru napisana jakimś kolorem. Dotknij przycisku z KOLOREM LITER, " +
            "a nie z tym, co jest napisane. Przykład: słowo ZIELONY napisane na czerwono → „czerwony”.",
        onNext = { onDone(ExerciseResult("STROOP", Exercise.STROOP.title, correct, total, "poprawne: $correct/$total, czas: $secs s")) },
        nextEnabled = finished,
        scrollable = false,
        compact = index >= 0,
    ) {
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            when {
                index < 0 -> Text("ZIELONY", fontSize = 52.sp, fontWeight = FontWeight.Black, color = INKS[0].color)
                finished -> Text("Poprawne: $correct z $total\nCzas: $secs s", fontSize = 28.sp, textAlign = TextAlign.Center)
                else -> {
                    val (word, ink) = trials[index]
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(word.name, fontSize = 52.sp, fontWeight = FontWeight.Black, color = ink.color)
                        Text(
                            "${index + 1} / $total" + when (lastOk) {
                                true -> "  ✓"
                                false -> "  ✗"
                                null -> ""
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (lastOk == false) Palette.Bad else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (index < 0) {
            StartButton("Start (20 słów)") {
                startedAt = nowMs()
                index = 0
            }
        } else if (!finished) {
            INKS.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { ink ->
                        OutlinedButton(onClick = { answer(ink) }, modifier = Modifier.weight(1f).height(64.dp)) {
                            Text(ink.name.lowercase(), fontSize = 18.sp)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Strzałki z rozpraszaczami (zadanie flankerów)
// ---------------------------------------------------------------------------

private data class FlankerTrial(val right: Boolean, val congruent: Boolean) {
    val text: String
        get() {
            val t = if (right) "→" else "←"
            val f = if (congruent) t else if (right) "←" else "→"
            return "$f$f$t$f$f"
        }
}

@Composable
fun FlankerExercise(onDone: (ExerciseResult) -> Unit) {
    val total = 24
    val trials = remember { List(total) { FlankerTrial(Random.nextBoolean(), it % 2 == 0) }.shuffled() }
    var index by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var showing by remember { mutableStateOf(false) }
    var responded by remember { mutableStateOf(false) }
    var shownAt by remember { mutableLongStateOf(0L) }
    var correct by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    val rtCong = remember { mutableStateListOf<Long>() }
    val rtIncong = remember { mutableStateListOf<Long>() }
    val finished = index >= total

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (index < total) {
            responded = false
            showing = false
            delay(450)
            showing = true
            shownAt = nowMs()
            var waited = 0
            while (!responded && waited < 2000) {
                delay(20)
                waited += 20
            }
            if (!responded) misses++
            showing = false
            index++
        }
        running = false
    }

    fun respond(right: Boolean) {
        if (!showing || responded || index >= total) return
        responded = true
        val t = trials[index]
        if (t.right == right) {
            correct++
            val rt = nowMs() - shownAt
            if (t.congruent) rtCong.add(rt) else rtIncong.add(rt)
        }
    }

    fun avg(l: List<Long>) = if (l.isEmpty()) 0 else l.average().roundToInt()

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.FLANKER.title,
        instruction = dontRehearse() + "Pojawi się rząd pięciu strzałek. Reaguj TYLKO na środkową – wskaż, w którą stronę " +
            "pokazuje. Pozostałe strzałki próbują Cię zmylić.",
        onNext = {
            onDone(
                ExerciseResult(
                    "FLANKER", Exercise.FLANKER.title, correct, total,
                    "poprawne: $correct/$total, bez reakcji: $misses; czas reakcji: zgodne ${avg(rtCong)} ms, " +
                        "mylące ${avg(rtIncong)} ms",
                )
            )
        },
        nextEnabled = finished,
        scrollable = false,
        compact = running || finished,
    ) {
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Text(
                when {
                    finished -> "Poprawne: $correct z $total"
                    showing -> trials[index].text
                    running -> "+"
                    else -> "←←→←←"
                },
                fontSize = if (finished) 30.sp else 64.sp, fontWeight = FontWeight.Bold,
            )
        }
        if (!running && !finished) {
            StartButton("Start ($total prób)") { running = true }
        } else if (!finished) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { respond(false) }, modifier = Modifier.weight(1f).height(110.dp)) { Text("←", fontSize = 48.sp) }
                Button(onClick = { respond(true) }, modifier = Modifier.weight(1f).height(110.dp)) { Text("→", fontSize = 48.sp) }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Ostatnie słowa zdań (zakres pamięci roboczej przy czytaniu)
// ---------------------------------------------------------------------------

private val SPAN_SENTENCES = listOf(
    "Zimą w górach często pada śnieg." to true,
    "Krowy dają mleko." to true,
    "Słońce wschodzi na zachodzie." to false,
    "Ryby świetnie wspinają się na drzewa." to false,
    "Pszczoły zbierają nektar z kwiatów." to true,
    "Pociąg jeździ po torach." to true,
    "Lód jest gorący jak ogień." to false,
    "Rok ma dwanaście miesięcy." to true,
    "Kot szczeka na listonosza." to false,
    "Chleb piecze się w piekarniku." to true,
    "Ludzie oddychają przez uszy." to false,
    "W nocy na niebie widać gwiazdy." to true,
    "Banany rosną na dnie morza." to false,
    "Do pisania używamy długopisu." to true,
    "Słonie są mniejsze od mrówki." to false,
    "Woda wrze w wysokiej temperaturze." to true,
    "Jesienią z drzew spadają liście." to true,
    "Samochód ma cztery skrzydła." to false,
    "Parasol chroni przed deszczem." to true,
    "Ptaki budują gniazda." to true,
    "Marchew rośnie na wysokiej palmie." to false,
    "Telefon służy do rozmowy." to true,
    "Zupę jemy widelcem." to false,
    "Nauczyciel pracuje w szkole." to true,
    "Bałwana lepi się z piasku." to false,
    "Kapelusz nosi się na głowie." to true,
    "Ogień gasimy benzyną." to false,
    "Rower ma pedały." to true,
    "Księżyc jest zrobiony z sera." to false,
    "Zegarmistrz naprawia zegarki." to true,
)

private fun lastWord(s: String) = s.trimEnd('.', '!', '?').split(" ").last()

@Composable
fun ReadingSpanExercise(onDone: (ExerciseResult) -> Unit, sizes: List<Int> = listOf(2, 3, 4)) {
    val sets = remember {
        val pool = SPAN_SENTENCES.shuffled()
        var k = 0
        sizes.map { n -> pool.subList(k, k + n).also { k += n } }
    }
    var setIndex by remember { mutableIntStateOf(0) }
    var sentenceIndex by remember { mutableIntStateOf(0) }
    var recalling by remember { mutableStateOf(false) }
    var judgedOk by remember { mutableIntStateOf(0) }
    var recalled by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    val perSet = remember { mutableStateListOf<String>() }
    val totalWords = sizes.sum()
    val set = sets[setIndex]
    val voice = rememberVoiceInput { t -> input = (input + " " + t).trim() }

    fun finishSet() {
        voice.stop()
        val got = set.count { (s, _) -> gradeAnswer(input, listOf(stemOf(lastWord(s)))) }
        recalled += got
        perSet.add("$got/${set.size}")
        input = ""
        if (setIndex < sets.lastIndex) {
            setIndex++
            sentenceIndex = 0
            recalling = false
        } else {
            onDone(
                ExerciseResult(
                    "SPAN", Exercise.SPAN.title, recalled, totalWords,
                    "zapamiętane ostatnie słowa: $recalled/$totalWords (${perSet.joinToString(", ")}); " +
                        "trafne oceny zdań: $judgedOk/$totalWords",
                )
            )
        }
    }

    if (!recalling) {
        val (sentence, truth) = set[sentenceIndex]
        StepScaffold(
            step = exStep(), header = exHeader(), title = "${Exercise.SPAN.title} – seria ${setIndex + 1} z ${sets.size}",
            instruction = dontRehearse() + "Oceń, czy zdanie jest prawdziwe, i ZAPAMIĘTAJ jego OSTATNIE słowo. " +
                "Po ${plural(set.size, "zdaniu", "zdaniach", "zdaniach")} podasz wszystkie ostatnie słowa.",
            scrollable = false,
        ) {
            Text("Zdanie ${sentenceIndex + 1} z ${set.size}", style = MaterialTheme.typography.titleMedium)
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(sentence, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, lineHeight = 40.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(true to "✓ Prawda", false to "✗ Fałsz").forEach { (v, label) ->
                    Button(onClick = {
                        if (v == truth) judgedOk++
                        if (sentenceIndex < set.lastIndex) sentenceIndex++ else recalling = true
                    }, modifier = Modifier.weight(1f).height(72.dp)) { Text(label, fontSize = 20.sp) }
                }
            }
        }
    } else {
        LaunchedEffect(setIndex) { voice.autoStart() }
        StepScaffold(
            step = exStep(), header = exHeader(), title = "Podaj ostatnie słowa",
            instruction = "Powiedz albo wpisz ostatnie słowa ${plural(set.size, "zdania", "zdań", "zdań")} – w dowolnej " +
                "kolejności, odmiana nie ma znaczenia.",
            onNext = { finishSet() },
            nextLabel = if (setIndex < sets.lastIndex) "Następna seria" else "Zakończ",
        ) {
            VoicePanel(voice, "🎤 Mów słowa") {}
            OutlinedTextField(
                value = input, onValueChange = { input = it.replace("\n", " ") },
                label = { Text("Ostatnie słowa") }, minLines = 2,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { finishSet() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Walizka i Simon – rosnąca sekwencja
// ---------------------------------------------------------------------------

private val SIMON_COLORS = listOf(Color(0xFFE5484D), Color(0xFF3E8BFF), Color(0xFF3DBE6B), Color(0xFFF5D90A))

/** [simon] = false: walizka z przedmiotami; true: cztery kolorowe pola. */
@Composable
fun SequenceGrowExercise(onDone: (ExerciseResult) -> Unit, simon: Boolean) {
    val options = remember { if (simon) (0 until 4).map { "$it" } else THINGS.shuffled().take(9).map { it.emoji } }
    val names = remember { THINGS.associate { it.emoji to it.name } }
    val seq = remember { mutableStateListOf<String>().also { l -> repeat(if (simon) 3 else 2) { l.add(options.random()) } } }
    var stage by remember { mutableIntStateOf(0) } // 0 start, 1 pokaz, 2 odtwarzanie, 3 koniec
    var shown by remember { mutableIntStateOf(-1) }
    var pos by remember { mutableIntStateOf(0) }
    var best by remember { mutableIntStateOf(0) }
    var tapFlash by remember { mutableStateOf<String?>(null) }
    val id = if (simon) "SIMON" else "SUITCASE"
    val title = if (simon) Exercise.SIMON.title else Exercise.SUITCASE.title

    LaunchedEffect(stage, seq.size) {
        if (stage == 1) {
            delay(700)
            for (i in seq.indices) {
                shown = i
                delay(if (simon) 650 else 1100)
                shown = -1
                delay(280)
            }
            pos = 0
            stage = 2
        }
    }
    LaunchedEffect(tapFlash) {
        if (tapFlash != null) {
            delay(200)
            tapFlash = null
        }
    }

    fun tap(o: String) {
        if (stage != 2) return
        tapFlash = o
        if (seq[pos] == o) {
            pos++
            if (pos == seq.size) {
                best = seq.size
                if (seq.size >= 15) {
                    stage = 3
                } else {
                    seq.add(options.random())
                    stage = 1
                }
            }
        } else {
            stage = 3
        }
    }

    val maxScore = 10
    val base = if (simon) 3 else 2
    StepScaffold(
        step = exStep(), header = exHeader(), title = title,
        instruction = dontRehearse() + if (simon) {
            "Pola rozbłysną w pewnej kolejności. Powtórz ją, dotykając pól. W każdej rundzie dochodzi jedno " +
                "rozbłyśnięcie – gra trwa do pierwszej pomyłki."
        } else {
            "Pakujesz walizkę: pokażę przedmioty po kolei. Potem dotknij ich w tej samej kolejności. W każdej rundzie " +
                "dochodzi jeden przedmiot – aż do pierwszej pomyłki. Połącz je w historyjkę!"
        },
        onNext = {
            onDone(
                ExerciseResult(
                    id, title, (best - base + 1).coerceIn(0, maxScore), maxScore,
                    "najdłuższa poprawna sekwencja: $best",
                )
            )
        },
        nextEnabled = stage == 3,
        scrollable = false,
        compact = stage > 0,
    ) {
        Text(
            when (stage) {
                0 -> "Gotowy/a?"
                1 -> "Patrz… (${seq.size})"
                2 -> "Twoja kolej: ${pos} / ${seq.size}"
                else -> "Koniec! Najdłuższa sekwencja: $best"
            },
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.height(8.dp))
        if (!simon) {
            Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                if (stage == 1 && shown >= 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(seq[shown], fontSize = 90.sp)
                        Text(names[seq[shown]] ?: "", style = MaterialTheme.typography.titleLarge)
                    }
                } else if (stage == 1) {
                    Text("🧳", fontSize = 60.sp)
                }
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            val cols = if (simon) 2 else 3
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                options.chunked(cols).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { o ->
                            val lit = (stage == 1 && shown >= 0 && simon && seq[shown] == o) || tapFlash == o
                            val bg = if (simon) {
                                SIMON_COLORS[o.toInt()].copy(alpha = if (lit) 1f else 0.35f)
                            } else {
                                if (lit) Palette.Gold else Color.White
                            }
                            Box(
                                Modifier.size(if (simon) 130.dp else 88.dp).clip(RoundedCornerShape(16.dp)).background(bg)
                                    .border(2.dp, Palette.NavyLine, RoundedCornerShape(16.dp))
                                    .clickable(enabled = stage == 2) { tap(o) },
                                contentAlignment = Alignment.Center,
                            ) { if (!simon) Text(o, fontSize = 42.sp) }
                        }
                    }
                }
            }
        }
        if (stage == 0) StartButton("Start") { stage = 1 }
    }
}

// ---------------------------------------------------------------------------
// Pary (memory)
// ---------------------------------------------------------------------------

@Composable
fun MemoryPairsExercise(onDone: (ExerciseResult) -> Unit, pairs: Int = 6) {
    val cards = remember { THINGS.shuffled().take(pairs).flatMap { listOf(it.emoji, it.emoji) }.shuffled() }
    val matched = remember { mutableStateListOf<Int>() }
    val open = remember { mutableStateListOf<Int>() }
    var moves by remember { mutableIntStateOf(0) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var finishedAt by remember { mutableLongStateOf(0L) }
    val done = matched.size == cards.size
    val cols = 4

    LaunchedEffect(open.size) {
        if (open.size == 2) {
            val (a, b) = open[0] to open[1]
            if (cards[a] == cards[b]) {
                matched.add(a)
                matched.add(b)
                open.clear()
                if (matched.size == cards.size) finishedAt = nowMs()
            } else {
                delay(850)
                open.clear()
            }
        }
    }

    val score = when {
        !done -> 0
        moves <= pairs + 2 -> 5
        moves <= pairs * 3 / 2 + 2 -> 4
        moves <= pairs * 2 + 1 -> 3
        moves <= pairs * 5 / 2 + 2 -> 2
        else -> 1
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.PAIRS_GAME.title,
        instruction = dontRehearse() + "Odkrywaj po dwie karty. Gdy pasują – zostają odkryte. Zapamiętuj, gdzie co leży, " +
            "żeby znaleźć wszystkie pary w jak najmniejszej liczbie ruchów.",
        onNext = {
            val secs = ((finishedAt - startedAt) / 1000).toInt()
            onDone(
                ExerciseResult(
                    "PAIRS_GAME", Exercise.PAIRS_GAME.title, score, 5,
                    if (done) "ruchy: $moves (minimum $pairs), czas: $secs s" else "nie ukończono, ruchy: $moves",
                )
            )
        },
        nextLabel = if (done) "Dalej" else "Pomiń",
        scrollable = false,
        onStart = {},
    ) {
        Text("Ruchy: $moves · pary: ${matched.size / 2} / $pairs", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        FitBoard(ratio = cols * 0.8f / ((cards.size + cols - 1) / cols)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            cards.indices.chunked(cols).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { i ->
                        val faceUp = i in matched || i in open
                        Box(
                            Modifier.weight(1f).aspectRatio(0.8f).clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        i in matched -> Palette.Good.copy(alpha = 0.35f)
                                        faceUp -> Color.White
                                        else -> Palette.NavyHigh
                                    }
                                )
                                .border(2.dp, Palette.NavyLine, RoundedCornerShape(12.dp))
                                .clickable(enabled = !faceUp && open.size < 2) {
                                    if (startedAt == 0L) startedAt = nowMs()
                                    open.add(i)
                                    if (open.size == 2) moves++
                                },
                            contentAlignment = Alignment.Center,
                        ) { Text(if (faceUp) cards[i] else "?", fontSize = 36.sp, color = Palette.Gold) }
                    }
                }
            }
        }
        }
    }
}

// ---------------------------------------------------------------------------
// Co zniknęło? Co nowego? Co się zamieniło?
// ---------------------------------------------------------------------------

private enum class ChangeKind { MISSING, NEW, SWAP }

private data class ChangeRound(
    val before: Map<Int, String>,
    val after: Map<Int, String>,
    val kind: ChangeKind,
    val answerCells: Set<Int>,
    val missing: String?,
    val options: List<String>,
)

private fun changeRound(kind: ChangeKind, count: Int): ChangeRound {
    val things = THINGS.shuffled()
    val cells = (0 until 9).shuffled().take(count)
    val before = cells.zip(things.take(count).map { it.emoji }).toMap()
    val spare = things.drop(count).map { it.emoji }
    return when (kind) {
        ChangeKind.MISSING -> {
            val c = cells.random()
            val gone = before.getValue(c)
            ChangeRound(before, before - c, kind, emptySet(), gone, (spare.take(3) + gone).shuffled())
        }
        ChangeKind.NEW -> {
            val c = cells.random()
            ChangeRound(before, before + (c to spare.first()), kind, setOf(c), null, emptyList())
        }
        ChangeKind.SWAP -> {
            val (a, b) = cells.shuffled().take(2)
            ChangeRound(before, before + mapOf(a to before.getValue(b), b to before.getValue(a)), kind, setOf(a, b), null, emptyList())
        }
    }
}

@Composable
fun WhatChangedExercise(onDone: (ExerciseResult) -> Unit) {
    val rounds = remember {
        listOf(
            changeRound(ChangeKind.MISSING, 5), changeRound(ChangeKind.NEW, 5), changeRound(ChangeKind.SWAP, 5),
            changeRound(ChangeKind.MISSING, 7), changeRound(ChangeKind.SWAP, 7),
        )
    }
    var index by remember { mutableIntStateOf(0) }
    var stage by remember { mutableIntStateOf(0) } // 0 start, 1 patrz, 2 przerwa, 3 odpowiedź, 4 wynik rundy
    var left by remember { mutableIntStateOf(0) }
    val tapped = remember { mutableStateListOf<Int>() }
    var picked by remember { mutableStateOf<String?>(null) }
    var lastOk by remember { mutableStateOf(false) }
    var correct by remember { mutableIntStateOf(0) }
    val round = rounds[index]
    val showSecs = 6

    LaunchedEffect(stage, index) {
        if (stage == 1) {
            left = showSecs
            while (left > 0) {
                delay(1000)
                left--
            }
            stage = 2
            delay(1000)
            stage = 3
        }
    }

    fun check() {
        lastOk = when (round.kind) {
            ChangeKind.MISSING -> picked == round.missing
            else -> tapped.toSet() == round.answerCells
        }
        if (lastOk) correct++
        stage = 4
    }

    // automatyczne sprawdzenie po wyborze
    LaunchedEffect(picked, tapped.size) {
        if (stage == 3) {
            if (round.kind == ChangeKind.MISSING && picked != null) check()
            if (round.kind != ChangeKind.MISSING && tapped.size == round.answerCells.size) check()
        }
    }

    val question = when (round.kind) {
        ChangeKind.MISSING -> "Czego brakuje?"
        ChangeKind.NEW -> "Co jest nowe? Dotknij tego przedmiotu."
        ChangeKind.SWAP -> "Które dwa przedmioty zamieniły się miejscami? Dotknij obu."
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = "${Exercise.CHANGES.title} ${index + 1}/${rounds.size}",
        instruction = dontRehearse() + "Przez $showSecs s zapamiętaj planszę. Potem coś się zmieni: przedmiot zniknie, " +
            "pojawi się nowy albo dwa zamienią się miejscami.",
        onNext = when (stage) {
            4 -> {
                {
                    if (index < rounds.lastIndex) {
                        index++
                        tapped.clear()
                        picked = null
                        stage = 1
                    } else {
                        onDone(ExerciseResult("CHANGES", Exercise.CHANGES.title, correct, rounds.size, "trafione zmiany: $correct/${rounds.size}"))
                    }
                }
            }
            else -> null
        },
        nextLabel = if (index < rounds.lastIndex) "Następna runda" else "Zakończ",
        scrollable = false,
        compact = stage > 0,
    ) {
        Text(
            when (stage) {
                0 -> "Gotowy/a?"
                1 -> "Zapamiętaj: $left s"
                2 -> "…"
                3 -> question
                else -> if (lastOk) "✓ Dobrze!" else "✗ Nie tym razem"
            },
            style = MaterialTheme.typography.titleLarge,
            color = if (stage == 4) (if (lastOk) Palette.Good else Palette.Bad) else MaterialTheme.colorScheme.onSurface,
            minLines = if (stage > 0) 2 else 1, // stała wysokość – plansza nie zmienia rozmiaru w trakcie rundy
        )
        Spacer(Modifier.height(8.dp))
        val board = when (stage) {
            1 -> round.before
            3, 4 -> round.after
            else -> emptyMap()
        }
        val colors = buildMap {
            tapped.forEach { put(it, Palette.Gold) }
            if (stage == 4) round.answerCells.forEach { put(it, Palette.Good.copy(alpha = 0.6f)) }
        }
        if (stage > 0) FitBoard {
            GridView(3, board, colors, onCellClick = if (stage == 3 && round.kind != ChangeKind.MISSING) {
                { c: Int -> if (c in board && c !in tapped) tapped.add(c) }
            } else {
                null
            })
        }
        Spacer(Modifier.height(10.dp))
        if (stage == 3 && round.kind == ChangeKind.MISSING) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                round.options.forEach { o ->
                    OutlinedButton(onClick = { picked = o }, modifier = Modifier.weight(1f).height(64.dp)) { Text(o, fontSize = 30.sp) }
                }
            }
        } else if (stage == 4 && round.kind == ChangeKind.MISSING) {
            Box(Modifier.height(64.dp), contentAlignment = Alignment.CenterStart) {
                Text("Brakowało: ${round.missing}", style = MaterialTheme.typography.titleMedium)
            }
        } else if (stage > 0) {
            Spacer(Modifier.height(64.dp))
        }
        if (stage == 0) StartButton("Start") { stage = 1 }
    }
}

// ---------------------------------------------------------------------------
// Dual n-back: miejsce na planszy + litera
// ---------------------------------------------------------------------------

private const val NBACK_LETTERS = "KLMRSTBP"

@Composable
fun NBackExercise(onDone: (ExerciseResult) -> Unit, fixedN: Int? = null) {
    var n by remember { mutableIntStateOf(fixedN ?: 1) }
    val trialsCount = 20
    var positions by remember { mutableStateOf(emptyList<Int>()) }
    var letters by remember { mutableStateOf(emptyList<Char>()) }
    var index by remember { mutableIntStateOf(-1) }
    var visible by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    val posPressed = remember { mutableStateListOf<Int>() }
    val letPressed = remember { mutableStateListOf<Int>() }
    val speaker = rememberSpeaker()
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    val total = n + trialsCount
    val finished = index >= total

    fun generate() {
        val p = mutableListOf<Int>()
        val l = mutableListOf<Char>()
        repeat(total) { i ->
            p += if (i >= n && Random.nextFloat() < 0.3f) p[i - n] else (0 until 9).filter { i < n || it != p[i - n] }.random()
            l += if (i >= n && Random.nextFloat() < 0.3f) l[i - n] else NBACK_LETTERS.filter { i < n || it != l[i - n] }.random()
        }
        positions = p
        letters = l
    }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        for (i in 0 until total) {
            index = i
            visible = true
            if (speaker.ready) speaker.say(letters[i].toString())
            delay(900)
            visible = false
            delay(1600)
        }
        index = total
        running = false
    }

    fun tally(pressed: List<Int>, isTarget: (Int) -> Boolean): Pair<Int, Int> {
        val targets = (n until total).count(isTarget)
        val hits = pressed.count { it >= n && isTarget(it) }
        val falseAlarms = pressed.count { !(it >= n && isTarget(it)) }
        return (hits - falseAlarms).coerceAtLeast(0) to targets
    }

    val showLetterOnScreen = speaker.failed || !speaker.ready

    StepScaffold(
        step = exStep(), header = exHeader(), title = "${Exercise.NBACK.title} (n = $n)",
        instruction = dontRehearse() + "Na planszy zapala się pole i jednocześnie słychać literę" +
            (if (showLetterOnScreen) " (pokazaną pod planszą)" else "") + ". Naciśnij „Miejsce”, gdy pole jest TAKIE SAMO " +
            "jak $n ${if (n == 1) "krok" else "kroki"} wcześniej, a „Literę”, gdy litera się powtarza po $n " +
            "${if (n == 1) "kroku" else "krokach"}. Czasem oba naraz.",
        onNext = {
            val (ps, pt) = tally(posPressed) { positions[it] == positions[it - n] }
            val (ls, lt) = tally(letPressed) { letters[it] == letters[it - n] }
            onDone(
                ExerciseResult(
                    "NBACK", "${Exercise.NBACK.title} (n=$n)", ps + ls, max(1, pt + lt),
                    "miejsca: $ps/$pt, litery: $ls/$lt (trafienia minus fałszywe alarmy)",
                )
            )
        },
        nextEnabled = finished,
        scrollable = false,
        compact = running || finished,
    ) {
        if (!running && !finished) {
            if (fixedN == null) {
                ChoiceRow("Poziom n", listOf(1, 2, 3), n, { "$it wstecz" }) { n = it }
                Spacer(Modifier.height(8.dp))
            }
        }
        Text(if (index in 0 until total) "Krok ${index + 1} z $total" else "", style = MaterialTheme.typography.titleMedium)
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.size(240.dp)) {
                    for (r in 0 until 3) {
                        Row(Modifier.weight(1f)) {
                            for (c in 0 until 3) {
                                val idx = r * 3 + c
                                val lit = visible && index in positions.indices && positions[index] == idx
                                Box(
                                    Modifier.weight(1f).fillMaxSize().padding(4.dp).clip(RoundedCornerShape(10.dp))
                                        .background(if (lit) Palette.Gold else Palette.NavyHigh),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (visible && showLetterOnScreen && index in letters.indices) letters[index].toString() else " ",
                    fontSize = 40.sp, fontWeight = FontWeight.Bold,
                )
            }
        }
        if (!running && !finished) {
            StartButton(if (speaker.ready || speaker.failed) "Start ($total kroków)" else "Przygotowuję lektora…") {
                generate()
                posPressed.clear()
                letPressed.clear()
                running = true
            }
        } else if (running) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { if (index >= 0 && index !in posPressed) posPressed.add(index) },
                    modifier = Modifier.weight(1f).height(80.dp),
                ) { Text("📍 Miejsce", fontSize = 18.sp) }
                Button(
                    onClick = { if (index >= 0 && index !in letPressed) letPressed.add(index) },
                    modifier = Modifier.weight(1f).height(80.dp),
                ) { Text("🔤 Litera", fontSize = 18.sp) }
            }
        } else {
            Text("Koniec – zobacz wynik.", style = MaterialTheme.typography.titleMedium)
        }
    }
}

// ---------------------------------------------------------------------------
// Szybkość w polu widzenia (środek + obwód)
// ---------------------------------------------------------------------------

private val FOV_CENTER = listOf("🚗", "🚚")
private const val FOV_TARGET = "🐶"

@Composable
fun FieldOfViewExercise(onDone: (ExerciseResult) -> Unit, distractors: Boolean = false) {
    val total = 12
    var trial by remember { mutableIntStateOf(0) }
    var stage by remember { mutableIntStateOf(0) } // 0 start, 1 punkt, 2 bodziec, 3 maska, 4 środek?, 5 gdzie?, 6 koniec
    var center by remember { mutableStateOf(FOV_CENTER[0]) }
    var where by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(450) }
    var centerAnswer by remember { mutableStateOf<String?>(null) }
    var correct by remember { mutableIntStateOf(0) }
    var lastOk by remember { mutableStateOf<Boolean?>(null) }
    val best = remember { mutableStateListOf<Int>() }

    LaunchedEffect(stage, trial) {
        when (stage) {
            1 -> {
                center = FOV_CENTER.random()
                where = Random.nextInt(8)
                delay(700)
                stage = 2
            }
            2 -> {
                delay(durationMs.toLong())
                stage = 3
            }
            3 -> {
                delay(350)
                stage = 4
            }
        }
    }

    fun answerWhere(i: Int) {
        val ok = centerAnswer == center && i == where
        lastOk = ok
        if (ok) {
            correct++
            best.add(durationMs)
            durationMs = max(50, (durationMs * 0.8).roundToInt())
        } else {
            durationMs = min(900, (durationMs * 1.25).roundToInt())
        }
        if (trial < total - 1) {
            trial++
            centerAnswer = null
            stage = 1
        } else {
            stage = 6
        }
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.FIELD.title,
        instruction = dontRehearse() + "Patrz na środek. Na ułamek sekundy pojawi się pojazd w środku i piesek $FOV_TARGET " +
            "gdzieś na obrzeżu. Odpowiedz, jaki był pojazd i gdzie był piesek. Po dobrych odpowiedziach obraz skraca się." +
            if (distractors) " Uwaga: na obrzeżu są też rozpraszające trójkąty." else "",
        onNext = {
            val thr = best.minOrNull()
            onDone(
                ExerciseResult(
                    "FIELD", Exercise.FIELD.title, correct, total,
                    "trafne próby: $correct/$total" + (thr?.let { ", najkrótszy czas z trafieniem: $it ms" } ?: ""),
                )
            )
        },
        nextEnabled = stage == 6,
        scrollable = false,
        compact = stage > 0,
    ) {
        Text(
            when (stage) {
                0 -> "Gotowy/a?"
                4 -> "Jaki pojazd był w środku?"
                5 -> "Gdzie był piesek?"
                6 -> "Koniec: $correct z $total"
                else -> "Próba ${trial + 1} z $total · ${durationMs} ms" + when (lastOk) {
                    true -> " · ✓"
                    false -> " · ✗"
                    null -> ""
                }
            },
            style = MaterialTheme.typography.titleMedium,
        )
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val side = min(maxWidth.value, maxHeight.value)
            val radius = side * 0.38f
            Box(Modifier.size(side.dp).align(Alignment.Center)) {
                fun slot(i: Int): Modifier {
                    val a = Math.toRadians(i * 45.0 - 90.0)
                    return Modifier.align(Alignment.Center).offset((radius * cos(a)).dp, (radius * sin(a)).dp)
                }
                when (stage) {
                    1 -> Text("+", fontSize = 40.sp, modifier = Modifier.align(Alignment.Center))
                    2 -> {
                        Text(center, fontSize = 44.sp, modifier = Modifier.align(Alignment.Center))
                        for (i in 0 until 8) {
                            if (i == where) Text(FOV_TARGET, fontSize = 36.sp, modifier = slot(i))
                            else if (distractors) Text("△", fontSize = 30.sp, color = Color.Gray, modifier = slot(i))
                        }
                    }
                    3 -> {
                        Text("▩", fontSize = 44.sp, modifier = Modifier.align(Alignment.Center))
                        for (i in 0 until 8) Text("▩", fontSize = 36.sp, modifier = slot(i))
                    }
                    5 -> for (i in 0 until 8) {
                        Box(
                            slot(i).size(56.dp).clip(CircleShape).background(Palette.NavyHigh)
                                .border(2.dp, Palette.Gold, CircleShape).clickable { answerWhere(i) },
                            contentAlignment = Alignment.Center,
                        ) { Text("?", fontSize = 22.sp, color = Palette.Gold) }
                    }
                    else -> {}
                }
            }
        }
        when (stage) {
            0 -> StartButton("Start ($total prób)") { stage = 1 }
            4 -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FOV_CENTER.forEach { c ->
                    OutlinedButton(onClick = {
                        centerAnswer = c
                        stage = 5
                    }, modifier = Modifier.weight(1f).height(80.dp)) { Text(c, fontSize = 40.sp) }
                }
            }
            else -> {}
        }
    }
}
