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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// Drabinka liczbowa
// ---------------------------------------------------------------------------

@Composable
fun LadderExercise(onDone: (ExerciseResult) -> Unit, hard: Boolean = false) {
    val ladders = remember { listOf(4, 5, 6).map { generateLadder(it, hard) } }
    var index by remember { mutableIntStateOf(0) }
    var shown by remember { mutableIntStateOf(-1) } // -1 start, 0..n-1 działania, n = pytanie
    var running by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    val answers = remember { mutableStateListOf<Int?>() }
    val ladder = ladders[index]
    val asking = shown >= ladder.steps.size
    val answered = answers.size > index

    LaunchedEffect(index, running) {
        if (running) {
            shown = -1
            delay(2200)
            for (i in ladder.steps.indices) {
                shown = i
                delay(2500)
            }
            shown = ladder.steps.size
            running = false
        }
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.LADDER.title,
        instruction = dontRehearse() + "Zacznij od liczby i wykonuj w pamięci kolejne działania. Każde pojawi się tylko na " +
            "chwilę. Na końcu podaj wynik.",
        onNext = {
            val ok = answers.indices.count { answers[it] == ladders[it].answer }
            onDone(ExerciseResult("LADDER", Exercise.LADDER.title, ok, ladders.size, "poprawne drabinki: $ok/${ladders.size}"))
        },
        nextEnabled = answers.size == ladders.size,
    ) {
        Text("Drabinka ${index + 1} z ${ladders.size}", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
            Text(
                when {
                    !running && !asking && !answered -> "?"
                    shown == -1 && running -> "${ladder.start}"
                    shown in ladder.steps.indices -> ladder.steps[shown]
                    else -> "= ?"
                },
                fontSize = 64.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
            )
        }
        when {
            answered -> {
                val ok = answers[index] == ladder.answer
                Text(
                    if (ok) "✓ Dobrze: ${ladder.answer}" else "✗ Prawidłowo: ${ladder.answer} (Ty: ${answers[index] ?: "—"})",
                    style = MaterialTheme.typography.titleLarge, color = if (ok) Palette.Good else Palette.Bad,
                )
                Text(
                    "${ladder.start} " + ladder.steps.zip(ladder.results).joinToString(" ") { (s, r) -> "$s → $r" },
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                if (index < ladders.lastIndex) {
                    Button(onClick = {
                        index++
                        input = ""
                    }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Następna drabinka") }
                }
            }
            asking -> {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.filter(Char::isDigit).take(6) },
                    label = { Text("Wynik") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineMedium,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { answers.add(input.toIntOrNull()) }),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(onClick = { answers.add(input.toIntOrNull()) }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Sprawdź") }
            }
            !running -> Button(onClick = { running = true }, modifier = Modifier.fillMaxWidth().height(60.dp)) {
                Text("▶  Start", fontSize = 20.sp)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Cel liczbowy
// ---------------------------------------------------------------------------

@Composable
fun TargetExercise(onDone: (ExerciseResult) -> Unit) {
    val puzzles = remember { List(3) { generateTarget(4) } }
    var index by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val solved = remember { mutableStateListOf<Boolean>() }
    var revealed by remember { mutableStateOf(false) }
    val p = puzzles[index]
    val finishedThis = solved.size > index

    fun nextPuzzle() {
        if (index < puzzles.lastIndex) {
            index++
            input = ""
            message = ""
            revealed = false
        }
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.TARGET.title,
        instruction = dontRehearse() + "Użyj wszystkich liczb, każdej raz, i działań + − × ÷ (możesz dodać nawiasy), " +
            "żeby otrzymać cel. Wpisz działanie, np. (7 + 3) × 4 − 2.",
        onNext = {
            val ok = solved.count { it }
            onDone(ExerciseResult("TARGET", Exercise.TARGET.title, ok, puzzles.size, "rozwiązane: $ok/${puzzles.size}"))
        },
        nextEnabled = solved.size == puzzles.size,
    ) {
        Text("Zadanie ${index + 1} z ${puzzles.size}", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        Text("Cel", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.align(Alignment.CenterHorizontally))
        Text("${p.target}", fontSize = 60.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.CenterHorizontally))
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            p.numbers.forEach { n ->
                Box(
                    Modifier.background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.small)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) { Text("$n", fontSize = 28.sp, fontWeight = FontWeight.Bold) }
            }
        }
        if (!finishedThis) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(40) },
                label = { Text("Twoje działanie") },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleLarge,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("+", "−", "×", "÷", "(", ")").forEach { op ->
                    OutlinedButton(onClick = { input += " $op " }, modifier = Modifier.weight(1f)) { Text(op, fontSize = 18.sp) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = {
                    revealed = true
                    solved.add(false)
                }, modifier = Modifier.weight(1f).height(52.dp)) { Text("Poddaję się") }
                Button(onClick = {
                    val c = checkTarget(input, p)
                    message = c.message
                    if (c.ok) solved.add(true)
                }, modifier = Modifier.weight(1f).height(52.dp)) { Text("Sprawdź") }
            }
        }
        if (message.isNotEmpty()) {
            Text(message, style = MaterialTheme.typography.bodyLarge,
                color = if (solved.getOrNull(index) == true) Palette.Good else Palette.Bad)
        }
        if (revealed) {
            Text("Jedno z rozwiązań: ${p.solution} = ${p.target}", style = MaterialTheme.typography.bodyLarge, color = Palette.Gold)
        }
        if (finishedThis && index < puzzles.lastIndex) {
            Spacer(Modifier.height(8.dp))
            Button(onClick = { nextPuzzle() }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Następne zadanie") }
        }
    }
}

// ---------------------------------------------------------------------------
// Brakująca liczba
// ---------------------------------------------------------------------------

@Composable
fun SeriesExercise(onDone: (ExerciseResult) -> Unit) {
    val series = remember { listOf(1, 1, 2, 2, 3).map { generateSeries(it) } }
    var index by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    val answers = remember { mutableStateListOf<Int?>() }
    val s = series[index]
    val answered = answers.size > index

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.SERIES.title,
        instruction = dontRehearse() + "Znajdź regułę i podaj liczbę w miejsce „?”.",
        onNext = {
            val ok = answers.indices.count { answers[it] == series[it].answer }
            onDone(ExerciseResult("SERIES", Exercise.SERIES.title, ok, series.size, "poprawne: $ok/${series.size}"))
        },
        nextEnabled = answers.size == series.size,
    ) {
        Text("Ciąg ${index + 1} z ${series.size}", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(24.dp))
        Text(
            s.shown.joinToString(",  ") { it?.toString() ?: "?" },
            fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(24.dp))
        if (!answered) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.filter(Char::isDigit).take(7) },
                label = { Text("Brakująca liczba") },
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineMedium,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { answers.add(input.toIntOrNull()) }),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { answers.add(input.toIntOrNull()) }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Sprawdź") }
        } else {
            val ok = answers[index] == s.answer
            Text(
                if (ok) "✓ Dobrze: ${s.answer}" else "✗ Prawidłowo: ${s.answer}",
                style = MaterialTheme.typography.titleLarge, color = if (ok) Palette.Good else Palette.Bad,
            )
            Text("Reguła: ${s.rule}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (index < series.lastIndex) {
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    index++
                    input = ""
                }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Następny ciąg") }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Mini sudoku
// ---------------------------------------------------------------------------

@Composable
fun SudokuExercise(n: Int, onDone: (ExerciseResult) -> Unit) {
    val sudoku = remember { generateSudoku(n) }
    val cells = remember { sudoku.givens.toMutableStateList() }
    var selected by remember { mutableIntStateOf(-1) }
    var seconds by remember { mutableIntStateOf(0) }
    val conflicts = sudokuConflicts(cells, n, sudoku.boxRows, sudoku.boxCols)
    val solved = cells == sudoku.solution

    var started by remember { mutableStateOf(false) }

    LaunchedEffect(solved, started) {
        while (started && !solved) {
            delay(1000)
            seconds++
        }
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = "Sudoku $n×$n",
        instruction = dontRehearse() + "Wpisz cyfry 1–$n tak, żeby w każdym wierszu, kolumnie i ramce każda wystąpiła raz. " +
            "Dotknij pola, potem cyfry.",
        onNext = {
            onDone(
                ExerciseResult(
                    "SUDOKU", "Sudoku $n×$n", if (solved) 1 else 0, 1,
                    if (solved) "rozwiązane w ${seconds / 60}:${"%02d".format(seconds % 60)}" else "nierozwiązane",
                )
            )
        },
        nextLabel = if (solved) "Dalej" else "Zakończ (nierozwiązane)",
        scrollable = false,
        onStart = { started = true },
    ) {
        Text(
            if (solved) "✓ Rozwiązane w ${seconds / 60}:${"%02d".format(seconds % 60)}!" else "Czas: ${seconds / 60}:${"%02d".format(seconds % 60)}",
            style = MaterialTheme.typography.titleMedium,
            color = if (solved) Palette.Good else MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(8.dp))
        FitBoard {
        Column(Modifier.fillMaxWidth().border(2.dp, Palette.Gold)) {
            for (r in 0 until n) {
                Row(Modifier.fillMaxWidth()) {
                    for (c in 0 until n) {
                        val i = r * n + c
                        val given = sudoku.isGiven(i)
                        val bg = when {
                            i == selected -> Palette.Gold.copy(alpha = 0.35f)
                            ((r / sudoku.boxRows) + (c / sudoku.boxCols)) % 2 == 0 -> MaterialTheme.colorScheme.surfaceVariant
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).background(bg)
                                .border(0.5.dp, MaterialTheme.colorScheme.outline)
                                .clickable(enabled = !given && !solved) { selected = i },
                            contentAlignment = Alignment.Center,
                        ) {
                            val v = cells[i]
                            if (v != 0) {
                                Text(
                                    "$v", fontSize = if (n == 4) 34.sp else 26.sp,
                                    fontWeight = if (given) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        i in conflicts -> Palette.Bad
                                        given -> MaterialTheme.colorScheme.onSurface
                                        else -> Palette.BlueLight
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
        }
        Spacer(Modifier.height(12.dp))
        if (!solved) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..n).forEach { d ->
                    Button(
                        onClick = { if (selected >= 0) cells[selected] = d },
                        modifier = Modifier.weight(1f).height(56.dp),
                    ) { Text("$d", fontSize = 20.sp) }
                }
                OutlinedButton(onClick = { if (selected >= 0) cells[selected] = 0 }, modifier = Modifier.weight(1f).height(56.dp)) {
                    Text("⌫")
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Ekran łamigłówek
// ---------------------------------------------------------------------------

private data class PuzzleItem(
    val emoji: String,
    val title: String,
    val description: String,
    val screen: @Composable ((ExerciseResult) -> Unit) -> Unit,
)

@Composable
fun PuzzlesScreen(storage: Storage, onBack: () -> Unit) {
    val items = listOf(
        PuzzleItem("🪜", "Drabinka liczbowa", "Działania w pamięci – łatwa") { LadderExercise(it) },
        PuzzleItem("🪜", "Drabinka liczbowa – trudna", "Większe liczby, kwadraty") { LadderExercise(it, hard = true) },
        PuzzleItem("🎯", "Cel liczbowy", "Użyj wszystkich liczb, by trafić w cel") { TargetExercise(it) },
        PuzzleItem("🔢", "Brakująca liczba", "Znajdź regułę ciągu") { SeriesExercise(it) },
        PuzzleItem("🧩", "Sudoku 4×4", "Na rozgrzewkę") { SudokuExercise(4, it) },
        PuzzleItem("🧩", "Sudoku 6×6", "Większe wyzwanie") { SudokuExercise(6, it) },
        PuzzleItem("🔢", "Tabela Schultego", "Liczby 1–25 po kolei, na czas – uwaga i pole widzenia") { SchulteExercise(it) },
        PuzzleItem("🔴", "Tabela Schultego – trudna", "Czarne rosnąco na zmianę z czerwonymi malejąco") { SchulteExercise(it, hard = true) },
        PuzzleItem("🎨", "Kolor, nie słowo (Stroop)", "Wskaż kolor liter, a nie napisane słowo") { StroopExercise(it) },
        PuzzleItem("➡️", "Strzałki", "Reaguj tylko na środkową strzałkę") { FlankerExercise(it) },
        PuzzleItem("👁️", "Szybkie oko", "Pojazd w środku i piesek na obrzeżu – na ułamek sekundy") { FieldOfViewExercise(it) },
        PuzzleItem("👁️", "Szybkie oko – z rozpraszaczami", "To samo, ale z trójkątami dookoła") { FieldOfViewExercise(it, distractors = true) },
        PuzzleItem("🧠", "Dual n-back", "Miejsce i litera sprzed n kroków – trening pamięci roboczej") { NBackExercise(it) },
        PuzzleItem("📝", "Ostatnie słowa zdań", "Oceniaj zdania i pamiętaj ich ostatnie słowa") { ReadingSpanExercise(it, listOf(2, 3, 4, 5)) },
        PuzzleItem("🧳", "Walizka", "Coraz dłuższa lista przedmiotów do powtórzenia") { SequenceGrowExercise(it, simon = false) },
        PuzzleItem("🟥", "Simon", "Powtórz coraz dłuższą sekwencję kolorów") { SequenceGrowExercise(it, simon = true) },
        PuzzleItem("🃏", "Pary (memory)", "Znajdź pary w jak najmniejszej liczbie ruchów") { MemoryPairsExercise(it, pairs = 8) },
        PuzzleItem("🔍", "Co się zmieniło?", "Co zniknęło, co nowego, co zamieniło się miejscami") { WhatChangedExercise(it) },
        PuzzleItem("🔤", "Alfabet wspak", "Alfabet od końca i liczby w kolejności alfabetycznej") { AlphabetBackExercise(it) },
        PuzzleItem("↩️", "Literowanie wspak", "Zapamiętaj słowo i wpisz je od tyłu") { SpellBackExercise(it) },
        PuzzleItem("🗣️", "Słowa na litery imienia", "Po trzy słowa na każdą literę") { NameLettersExercise(it) },
        PuzzleItem("🍎", "Fluencja kategorii", "Minuta słów z jednej kategorii") { FluencyExercise(it, category = remember { FLUENCY_CATEGORIES.random() }) },
        PuzzleItem("🍓", "Fluencja z podwójną regułą", "Np. czerwone owoce albo słowa na 4 litery zakończone na K") { FluencyExercise(it, rule = remember { DOUBLE_RULES.random() }) },
        PuzzleItem("🔵", "Śledzenie kulek", "Pilnuj wzrokiem kilku kulek w tłumie") { BallsExercise(it) },
        PuzzleItem("📅", "Jaki to dzień tygodnia?", "Oblicz w pamięci dzień dla podanej daty") { DayOfWeekExercise(it) },
        PuzzleItem("📣", "Liczenie na głos", "Od 1 do 50 jak najszybciej") { CountAloudExercise(it) },
        PuzzleItem("⚡", "Szybkie działania", "20 prostych działań na czas") { SpeedMathExercise(it) },
        PuzzleItem("🛒", "Bieżący rachunek", "Sumuj ceny zakupów w pamięci") { RunningTotalExercise(it) },
        PuzzleItem("🔗", "Trzy słowa – jedno wspólne", "Znajdź słowo pasujące do trzech") { RemoteAssocExercise(it) },
        PuzzleItem("💡", "Zagadki z haczykiem", "Zakwestionuj pierwsze skojarzenie") { RiddlesExercise(it) },
    )
    var active by remember { mutableIntStateOf(-1) }
    var result by remember { mutableStateOf<ExerciseResult?>(null) }
    var startedAt by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    BackHandler { if (active >= 0) active = -1 else onBack() }

    if (active >= 0) {
        CompositionLocalProvider(LocalStandalone provides true) {
            androidx.compose.runtime.key(active, result == null) {
                val r = result
                if (r == null) {
                    LaunchedEffect(Unit) { startedAt = System.currentTimeMillis() }
                    items[active].screen { res ->
                        storage.addPractice(((System.currentTimeMillis() - startedAt) / 1000).toInt())
                        result = res
                    }
                } else {
                    ExerciseResultView(r, onAgain = { result = null }, onBack = {
                        result = null
                        active = -1
                    })
                }
            }
        }
        return
    }

    HubList(
        "🧩 Łamigłówki i ćwiczenia",
        "Myślenie liczbowe i logiczne, uwaga, szybkość i pamięć robocza. Każde ćwiczenie zajmuje 1–3 minuty. " +
            "Prawie wszystkie mogą też wypaść jako przerywnik w treningu.",
        onBack,
    ) {
        items.forEachIndexed { i, item ->
            HubCard(item.emoji, item.title, item.description) {
                result = null
                active = i
            }
        }
    }
}

/** Wynik ćwiczenia uruchomionego samodzielnie. */
@Composable
fun ExerciseResultView(r: ExerciseResult, onAgain: () -> Unit, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(r.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
        ScoreRing(r.score, r.max)
        if (r.note.isNotBlank()) Text(r.note, style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onAgain, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Jeszcze raz", fontSize = 18.sp) }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Wróć") }
    }
}

/** Lista z nagłówkiem dla ekranów-zbiorów (łamigłówki, mówienie, oddech i ruch). */
@Composable
fun HubList(title: String, intro: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz") }
            Text(title, style = MaterialTheme.typography.headlineSmall)
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InstructionCard(intro)
            content()
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun HubCard(emoji: String, title: String, description: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 30.sp, modifier = Modifier.padding(end = 14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", fontSize = 28.sp, color = Palette.Gold)
        }
    }
}
