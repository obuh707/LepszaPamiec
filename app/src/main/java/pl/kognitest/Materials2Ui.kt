package pl.kognitest

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// Trasa: plansza 5×5 z linią
// ---------------------------------------------------------------------------

/** [path] – pola trasy (pierwsze = start 🏠); [drawn] – ile pierwszych pól połączyć linią. */
@Composable
fun RouteBoard(path: List<Int>, drawn: Int, onCellClick: ((Int) -> Unit)? = null, highlight: Set<Int> = emptySet()) {
    val line = Palette.Gold
    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)).border(2.dp, Palette.NavyLine, RoundedCornerShape(12.dp))) {
        Column(Modifier.fillMaxSize()) {
            for (r in 0 until ROUTE_SIZE) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until ROUTE_SIZE) {
                        val idx = r * ROUTE_SIZE + c
                        val click = if (onCellClick != null) Modifier.clickable { onCellClick(idx) } else Modifier
                        Box(
                            Modifier.weight(1f).fillMaxSize().border(0.5.dp, Palette.NavyLine)
                                .background(if (idx in highlight) Palette.Bad.copy(alpha = 0.35f) else Palette.NavyHigh).then(click),
                        )
                    }
                }
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            val cw = size.width / ROUTE_SIZE
            fun center(i: Int) = Offset((i % ROUTE_SIZE + 0.5f) * cw, (i / ROUTE_SIZE + 0.5f) * cw)
            for (k in 1 until drawn.coerceAtMost(path.size)) {
                drawLine(line, center(path[k - 1]), center(path[k]), strokeWidth = cw * 0.18f, cap = StrokeCap.Round)
            }
            if (path.isNotEmpty()) drawCircle(Palette.Good, cw * 0.32f, center(path[0]))
            if (drawn >= path.size && path.size > 1) drawCircle(Palette.Bad, cw * 0.22f, center(path.last()))
        }
    }
}

@Composable
fun RouteRecallScreen(path: List<Int>, step: Int, header: String, onDone: (RecallOutcome) -> Unit) {
    val chosen = remember { mutableStateListOf(path.first()) }
    var bad by remember { mutableIntStateOf(-1) }
    LaunchedEffect(bad) {
        if (bad >= 0) {
            delay(300)
            bad = -1
        }
    }
    StepScaffold(
        step = step, header = header, title = "Odtwórz trasę",
        instruction = "Start (zielone kółko) jest zaznaczony. Dotykaj kolejnych pól trasy – tylko sąsiednich, w górę, w dół, " +
            "w lewo lub w prawo. „Cofnij” usuwa ostatni krok.",
        onNext = {
            onDone(
                RecallOutcome(
                    (1 until path.size).map { k ->
                        val got = chosen.getOrNull(k)
                        Item("krok $k", cellLabel(path[k], ROUTE_SIZE), got?.let { cellLabel(it, ROUTE_SIZE) } ?: "", got == path[k])
                    }
                )
            )
        },
        nextLabel = if (chosen.size == path.size) "Sprawdź wynik" else "Sprawdź (${chosen.size - 1}/${path.size - 1} kroków)",
    ) {
        RouteBoard(chosen.toList(), chosen.size, onCellClick = { c ->
            if (chosen.size < path.size && c in routeNeighbors(chosen.last()) && c !in chosen) chosen.add(c) else bad = c
        }, highlight = if (bad >= 0) setOf(bad) else emptySet())
        Row {
            TextButton(onClick = { if (chosen.size > 1) chosen.removeAt(chosen.lastIndex) }) { Text("Cofnij") }
            Text("Kroki: ${chosen.size - 1} / ${path.size - 1}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(12.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Tekst dosłownie: zapamiętywanie z zanikającymi słowami i przypominanie
// ---------------------------------------------------------------------------

/** Tekst z ukrytymi słowami (indeksy słów w [hidden] zastępowane kreskami). */
fun maskedText(lines: List<String>, hidden: Set<Int>): String {
    var k = 0
    return lines.joinToString("\n") { line ->
        line.split(" ").joinToString(" ") { w ->
            val idx = k++
            if (idx in hidden) w.map { if (it.isLetterOrDigit()) '_' else it }.joinToString("") else w
        }
    }
}

@Composable
fun VerbatimMemorize(t: VerbatimText, seconds: Int, step: Int, header: String, onDone: () -> Unit) {
    val words = remember { t.lines.flatMap { it.split(" ") } }
    val order = remember { words.indices.shuffled() }
    var hiddenCount by remember { mutableIntStateOf(0) }
    TimedMemorize(
        title = "Zapamiętaj dosłownie",
        instruction = "Naucz się tekstu słowo w słowo. Przeczytaj go 2–3 razy na głos, potem dotykaj „Ukryj więcej słów” " +
            "i odtwarzaj w myślach brakujące słowa – aż przypomnisz sobie całość bez podglądania.",
        seconds = seconds, nextLabel = "Umiem – dalej", onDone = onDone, step = step, header = header,
    ) {
        Text(t.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(8.dp))
        Text(
            maskedText(t.lines, order.take(hiddenCount).toSet()),
            style = MaterialTheme.typography.titleLarge.copy(lineHeight = 34.sp),
        )
        Spacer(Modifier.height(12.dp))
        Row {
            TextButton(onClick = { hiddenCount = (hiddenCount + (words.size + 3) / 4).coerceAtMost(words.size) }) {
                Text("Ukryj więcej słów")
            }
            if (hiddenCount > 0) TextButton(onClick = { hiddenCount = 0 }) { Text("Pokaż wszystko") }
        }
    }
}

@Composable
fun VerbatimRecallScreen(t: VerbatimText, step: Int, header: String, onDone: (RecallOutcome) -> Unit) {
    var input by remember { mutableStateOf("") }
    val voice = rememberVoiceInput { s -> input = (input + " " + s).trim() }
    LaunchedEffect(Unit) { voice.autoStart() }
    StepScaffold(
        step = step, header = header, title = "Powiedz albo wpisz tekst",
        instruction = "Odtwórz tekst jak najdokładniej, słowo w słowo, w tej samej kolejności. Interpunkcja i polskie " +
            "znaki nie mają znaczenia. (${t.title})",
        onNext = {
            voice.stop()
            onDone(verbatimOutcome(t.text, input))
        },
        nextLabel = "Sprawdź wynik",
    ) {
        VoicePanel(voice, "🎤 Mów tekst") {}
        OutlinedTextField(
            value = input, onValueChange = { input = it }, minLines = 5,
            label = { Text("Tekst z pamięci") }, modifier = Modifier.fillMaxWidth(),
        )
    }
}

// ---------------------------------------------------------------------------
// Polecenia ze słuchu
// ---------------------------------------------------------------------------

@Composable
fun CommandsMemorizeScreen(items: List<String>, step: Int, header: String, onDone: () -> Unit) {
    val speaker = rememberSpeaker()
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    var started by remember { mutableStateOf(false) }
    var index by remember { mutableIntStateOf(-1) }
    val done by rememberUpdatedState(onDone)

    LaunchedEffect(started) {
        if (started) {
            delay(700)
            for (i in items.indices) {
                index = i
                if (speaker.ready) speaker.say(items[i])
                delay(3200)
            }
            delay(500)
            done()
        }
    }

    StepScaffold(
        step = step, header = header, title = "Słuchaj poleceń",
        instruction = "Lektor przeczyta ${plural(items.size, "polecenie", "polecenia", "poleceń")} – jak szef albo ktoś " +
            "z rodziny, kto prosi o kilka rzeczy naraz. Nie zobaczysz ich. Wyobrażaj sobie, jak wykonujesz każde z nich, " +
            "po kolei, w jednym ciągu.",
    ) {
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier.align(Alignment.CenterHorizontally).size(180.dp).clip(RoundedCornerShape(90.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                when {
                    !started -> "🔊"
                    speaker.failed && index >= 0 -> "📋"
                    else -> "🗣️"
                },
                fontSize = 72.sp,
            )
        }
        Spacer(Modifier.height(16.dp))
        if (started && speaker.failed && index >= 0) {
            Text(items[index], style = MaterialTheme.typography.headlineSmall, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        if (started) {
            Text("${(index + 1).coerceAtLeast(0)} / ${items.size}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.align(Alignment.CenterHorizontally))
        } else {
            if (speaker.failed) {
                Text(
                    "Brak polskiego głosu lektora – polecenia pojawią się na ekranie, każde na 3 sekundy.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = { started = true }, enabled = speaker.ready || speaker.failed,
                modifier = Modifier.fillMaxWidth().height(60.dp),
            ) { Text(if (speaker.ready || speaker.failed) "▶  Zacznij słuchać" else "Przygotowuję lektora…", fontSize = 18.sp) }
        }
    }
}

// ---------------------------------------------------------------------------
// Szczegóły obrazka
// ---------------------------------------------------------------------------

@Composable
fun SceneView(cells: List<String>) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF2E5E3E)).border(2.dp, Palette.NavyLine, RoundedCornerShape(16.dp)).padding(6.dp),
    ) {
        for (r in 0 until SCENE_ROWS) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until SCENE_COLS) {
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        Text(cells[r * SCENE_COLS + c], fontSize = 40.sp)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Pierwsze litery (akronim) przy zapamiętywaniu
// ---------------------------------------------------------------------------

@Composable
fun AcronymBox(items: List<String>) {
    var own by remember { mutableStateOf("") }
    val letters = items.map { it.trim().first().uppercaseChar() }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("🔠 Pierwsze litery: ${letters.joinToString(" · ")}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Ułóż z nich słowo albo zabawne zdanie (każde słowo na kolejną literę) – zdanie łatwiej zapamiętać niż listę.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedTextField(value = own, onValueChange = { own = it }, label = { Text("Twoje słowo / zdanie (opcjonalnie)") }, modifier = Modifier.fillMaxWidth())
        }
    }
}

// ---------------------------------------------------------------------------
// Przypominanie słów ze stopniowanymi podpowiedziami (kategorie → pierwsze litery)
// ---------------------------------------------------------------------------

@Composable
fun CuedWordsRecall(
    words: List<String>,
    categories: List<String>?,
    step: Int,
    loci: List<String>,
    cued: Boolean,
    onDone: (RecallOutcome) -> Unit,
) {
    var stage by remember { mutableIntStateOf(0) } // 0 swobodnie, 1 kategorie, 2 litery
    val answers0 = remember { mutableStateListOf<String>() }
    val answersMore = remember { mutableStateListOf<String>() }
    val hints = remember { mutableStateListOf<HintStage>() }

    fun finish() {
        val free = wordOutcome(words, answers0)
        onDone(free.copy(hints = hints.toList()))
    }

    fun missing() = wordOutcome(words, answers0 + answersMore).items.filter { !it.correct }.map { it.expected }

    fun goNext(from: Int) {
        val miss = missing()
        if (!cued || miss.isEmpty()) {
            finish()
            return
        }
        val next = if (from == 0 && categories != null) 1 else if (from <= 1) 2 else 3
        if (next >= 3) finish() else stage = next
    }

    androidx.compose.runtime.key(stage) {
        when (stage) {
            0 -> WordsRecallScreen(words.size, step, loci) { a ->
                answers0.addAll(a)
                goNext(0)
            }
            1 -> {
                val cats = categories.orEmpty().distinct()
                WordsRecallScreen(
                    words.size, step, emptyList(),
                    cue = "Podpowiedź 1 – kategorie: ${cats.joinToString(", ")}. Dopisz słowa, które teraz sobie przypominasz.",
                ) { a ->
                    val before = words.size - missing().size
                    answersMore.addAll(a)
                    hints.add(HintStage("kategorie", (words.size - missing().size) - before))
                    goNext(1)
                }
            }
            else -> {
                val miss = missing()
                WordsRecallScreen(
                    words.size, step, emptyList(),
                    cue = "Podpowiedź ${if (categories != null) 2 else 1} – pierwsze litery brakujących słów: " +
                        miss.joinToString("   ") { it.first() + "…" + " (${it.length})" } + ".",
                ) { a ->
                    val before = words.size - miss.size
                    answersMore.addAll(a)
                    hints.add(HintStage("pierwsze litery", (words.size - missing().size) - before))
                    goNext(2)
                }
            }
        }
    }
}
