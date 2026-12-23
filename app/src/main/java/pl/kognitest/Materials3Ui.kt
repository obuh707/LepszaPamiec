package pl.kognitest

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate

// ===========================================================================
// Ekrany: „Gdzie to odłożyłem?”, „Rozmowa”, „Jaki to dzień tygodnia?”, „Pamiętaj, żeby…”
// ===========================================================================

/** Plan mieszkania: 6 pokoi w dwóch kolumnach; [content] – emoji rzeczy w pokoju. */
@Composable
fun RoomsPlan(content: (Int) -> List<String>, enabled: (Int) -> Boolean = { true }, onRoom: ((Int) -> Unit)? = null) {
    val shape = RoundedCornerShape(14.dp)
    ROOMS.indices.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { r ->
                val active = onRoom != null && enabled(r)
                Column(
                    Modifier.weight(1f).heightIn(min = 92.dp).clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, if (active) Palette.Gold else MaterialTheme.colorScheme.outline, shape)
                        .then(if (active) Modifier.clickable { onRoom?.invoke(r) } else Modifier)
                        .padding(10.dp),
                ) {
                    Text("${ROOMS[r].emoji} ${ROOMS[r].name}", style = MaterialTheme.typography.titleSmall)
                    Text(content(r).joinToString("  "), fontSize = 30.sp)
                }
            }
        }
    }
}

@Composable
fun PutAwayMemorizeScreen(items: List<GridItem>, step: Int, header: String, onDone: (List<GridItem>) -> Unit) {
    val rooms = remember { mutableStateListOf<Int>() } // pokój kolejnych przedmiotów
    val current = items.getOrNull(rooms.size)

    StepScaffold(
        step = step, header = header,
        title = if (current != null) "Odłóż rzecz ${rooms.size + 1} z ${items.size}" else "Wszystko odłożone",
        instruction = if (current != null) {
            "Odłóż każdą rzecz do wybranego pokoju (najwyżej $MAX_PER_ROOM w jednym). Zrób to świadomie: powiedz na głos, co i gdzie " +
                "kładziesz, i wyobraź sobie dokładne miejsce, np. klucze wpadają do cukiernicy."
        } else {
            "Przejdź jeszcze raz w myślach przez mieszkanie. Potem wszystko zniknie, a po ćwiczeniu zapytamy, gdzie co jest."
        },
        onNext = if (current == null) {
            { onDone(items.mapIndexed { i, it -> it.copy(cell = rooms[i]) }) }
        } else {
            null
        },
        nextLabel = "Zapamiętałem/am – dalej",
        onStart = {},
    ) {
        if (current == null) {
            Text(
                "Przejdź jeszcze raz w myślach przez mieszkanie. Potem wszystko zniknie.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (current != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(current.emoji, fontSize = 52.sp)
                Spacer(Modifier.size(12.dp))
                Text("Masz w ręku: ${current.name}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
        }
        RoomsPlan(
            content = { r -> rooms.indices.filter { rooms[it] == r }.map { items[it].emoji } },
            enabled = { r -> current != null && rooms.count { it == r } < MAX_PER_ROOM },
            onRoom = { rooms.add(it) },
        )
        if (rooms.isNotEmpty()) TextButton(onClick = { rooms.removeAt(rooms.lastIndex) }) { Text("Cofnij ostatnią rzecz") }
    }
}

@Composable
fun PutAwayRecallScreen(items: List<GridItem>, step: Int, onDone: (RecallOutcome) -> Unit) {
    val order = remember { items.indices.shuffled() }
    val answers = remember { mutableStateListOf<Int>() } // pokój albo -1
    val current = items[order[answers.size.coerceAtMost(order.lastIndex)]]

    fun answer(room: Int) {
        if (answers.size >= order.size) return
        answers.add(room)
        if (answers.size == order.size) {
            onDone(
                RecallOutcome(
                    order.mapIndexed { k, i ->
                        Item("${items[i].emoji} ${items[i].name}:", roomName(items[i].cell), roomName(answers[k]), answers[k] == items[i].cell)
                    }
                )
            )
        }
    }

    StepScaffold(
        step = step, header = recallHeader(step),
        title = "Gdzie to jest? – ${(answers.size + 1).coerceAtMost(order.size)} z ${order.size}",
        instruction = "Dotknij pokoju, w którym jest ta rzecz.",
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(current.emoji, fontSize = 60.sp)
            Spacer(Modifier.size(12.dp))
            Text(current.name.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.headlineSmall)
        }
        Spacer(Modifier.height(8.dp))
        RoomsPlan(content = { emptyList() }, onRoom = { answer(it) })
        TextButton(onClick = { answer(-1) }, modifier = Modifier.align(Alignment.End)) { Text("Nie pamiętam") }
    }
}

// ---------------------------------------------------------------------------
// Rozmowa ze słuchu
// ---------------------------------------------------------------------------

@Composable
fun TalkMemorizeScreen(talk: Talk, step: Int, header: String, onDone: () -> Unit) {
    val speaker = rememberSpeaker()
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    var started by remember { mutableStateOf(false) }
    var index by remember { mutableIntStateOf(-1) }
    val done by rememberUpdatedState(onDone)
    val loaded = speaker.ready || speaker.failed

    LaunchedEffect(started) {
        if (started) {
            delay(700)
            for (i in talk.sentences.indices) {
                index = i
                if (speaker.ready) speaker.say(talk.sentences[i])
                delay(sentenceMs(talk.sentences[i]))
            }
            done()
        }
    }

    StepScaffold(
        step = step, header = header, title = "Rozmowa: ${talk.title}",
        instruction = "Ktoś znajomy opowiada Ci o czymś – usłyszysz ${plural(talk.sentences.size, "zdanie", "zdania", "zdań")}, tylko raz. " +
            "Wyobrażaj to sobie jak film: kto, gdzie, kiedy, ile. Potem będą pytania o szczegóły.",
    ) {
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier.align(Alignment.CenterHorizontally).size(180.dp).clip(RoundedCornerShape(90.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) { Text(if (started) "💬" else "🔊", fontSize = 72.sp) }
        Spacer(Modifier.height(16.dp))
        if (started) {
            if (speaker.failed && index >= 0) {
                Text(talk.sentences[index], style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
            }
            Text(
                "${(index + 1).coerceAtLeast(0)} / ${talk.sentences.size}", style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        } else {
            if (speaker.failed) {
                Text(
                    "Brak polskiego głosu lektora – zdania pojawią się na ekranie, po jednym.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(8.dp))
            }
            Button(onClick = { started = true }, enabled = loaded, modifier = Modifier.fillMaxWidth().height(60.dp)) {
                Text(if (loaded) "▶  Zacznij słuchać" else "Przygotowuję lektora…", fontSize = 18.sp)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Jaki to dzień tygodnia?
// ---------------------------------------------------------------------------

@Composable
fun DayOfWeekExercise(onDone: (ExerciseResult) -> Unit) {
    val year = remember { LocalDate.now().year }
    val dates = remember { randomDates(5, year) }
    var index by remember { mutableIntStateOf(0) }
    var picked by remember { mutableIntStateOf(-1) }
    var score by remember { mutableIntStateOf(0) }
    var showTable by remember { mutableStateOf(true) }
    val d = dates[index]
    val m = monthCode(d.year, d.monthValue)
    val y = yearCode(d.year)
    val sum = m + d.dayOfMonth + y
    val correct = sum % 7

    StepScaffold(
        step = exStep(), header = exHeader(), title = "Jaki to dzień? – ${index + 1} z ${dates.size}",
        instruction = dontRehearse() + "Dodaj: kod miesiąca + dzień + kod roku. Od wyniku odejmuj siódemki, aż zostanie liczba od 0 do 6: " +
            "0 to niedziela, 1 poniedziałek… 6 sobota. Kody miesięcy z czasem zapamiętasz – wtedy ukryj ściągę.",
        onNext = if (picked >= 0) {
            {
                if (index == dates.lastIndex) {
                    onDone(ExerciseResult("DAY_OF_WEEK", "Jaki to dzień tygodnia?", score, dates.size))
                } else {
                    index++
                    picked = -1
                }
            }
        } else {
            null
        },
    ) {
        Text(
            "${d.dayOfMonth} ${MONTHS_GEN[d.monthValue - 1]} ${d.year}",
            fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(8.dp))
        if (showTable) {
            SectionCard("Ściąga") {
                (1..12).chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { mm ->
                            Text(
                                "${MONTHS_SHORT[mm - 1]} ${monthCode(d.year, mm)}",
                                style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                Text(listOf(year, year + 1).joinToString("     ") { "rok $it: ${yearCode(it)}" }, style = MaterialTheme.typography.titleMedium)
            }
        }
        TextButton(onClick = { showTable = !showTable }) { Text(if (showTable) "Ukryj ściągę" else "Pokaż ściągę") }
        // tydzień od poniedziałku, niedziela (0) na końcu
        listOf(1, 2, 3, 4, 5, 6, 0).chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { code ->
                    val label = when {
                        picked < 0 -> ""
                        code == correct -> "✓ "
                        code == picked -> "✗ "
                        else -> ""
                    }
                    OutlinedButton(
                        onClick = {
                            if (picked < 0) {
                                picked = code
                                if (code == correct) score++
                            }
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text(label + DAY_BY_CODE[code]) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (picked >= 0) {
            Text(
                "$m + ${d.dayOfMonth} + $y = $sum" + (if (sum >= 7) ", minus ${sum / 7} × 7 = $correct" else "") + " → ${DAY_BY_CODE[correct]}",
                style = MaterialTheme.typography.titleMedium,
                color = if (picked == correct) Palette.Good else MaterialTheme.colorScheme.error,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Pamiętaj, żeby… – zadanie do wykonania w trakcie treningu
// ---------------------------------------------------------------------------

class IntentionState(val intention: Intention) {
    var shown by mutableStateOf(intention.word != null)
    var done by mutableStateOf(false)
    var wrongTaps by mutableIntStateOf(0)

    /** null = obrazek nie zdążył się pojawić – nie oceniamy. */
    val result: Boolean? get() = if (done) true else if (shown) false else null
}

@Composable
fun IntentionScreen(intention: Intention, onDone: () -> Unit) {
    StepScaffold(
        step = 0, header = "Pamiętaj, żeby…", title = "Zadanie na ten trening",
        instruction = "Nikt Ci o nim nie przypomni – tak jak w życiu, gdy masz po drodze kupić chleb. Wyobraź sobie teraz " +
            "chwilę, w której to robisz: „gdy zobaczę…, wtedy zrobię…”.",
        onNext = onDone, nextLabel = "Zapamiętam",
    ) {
        Text(intention.text, style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 36.sp), fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Text(
            "Zadanie możesz wyłączyć w Ustawieniach (Techniki zapamiętywania).",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Pasek na dole treningu: przesuwające się obrazki i „Notatka”. */
@Composable
fun IntentionBar(state: IntentionState, afterExercise: Boolean) {
    val target = state.intention.symbol
    var symbol by remember { mutableStateOf<String?>(null) }
    var tapped by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        // przy zadaniu ze słowem obrazki też się pojawiają – żeby pasek nie zdradzał zadania
        val seq = symbolSequence(target ?: INTENT_SYMBOLS.random())
        delay(6000)
        for (s in seq) {
            tapped = false
            symbol = s
            if (s == target) state.shown = true
            delay(6000)
            symbol = null
            delay(kotlin.random.Random.nextLong(6000, 11000))
        }
    }

    Row(
        Modifier.fillMaxWidth().height(56.dp).background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            symbol?.let { s ->
                Text(
                    if (tapped) "✓" else s, fontSize = 32.sp,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(enabled = !tapped) {
                        tapped = true
                        if (s == target) state.done = true else state.wrongTaps++
                    }.padding(horizontal = 14.dp, vertical = 2.dp),
                )
            }
        }
        TextButton(onClick = {
            message = ""
            dialog = true
        }) { Text("✍️ Notatka") }
    }

    if (dialog) {
        AlertDialog(
            onDismissRequest = { dialog = false },
            title = { Text("Notatka") },
            text = {
                Column {
                    OutlinedTextField(
                        value = input, onValueChange = { input = it.replace("\n", "") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), modifier = Modifier.fillMaxWidth(),
                    )
                    if (message.isNotEmpty()) Text(message, textAlign = TextAlign.Start)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val word = state.intention.word
                    when {
                        word != null && answerMatches(input, word) && !afterExercise -> message = "Jeszcze za wcześnie."
                        else -> {
                            if (word != null && answerMatches(input, word)) state.done = true
                            input = ""
                            dialog = false
                        }
                    }
                }) { Text("Zapisz") }
            },
            dismissButton = { TextButton(onClick = { dialog = false }) { Text("Anuluj") } },
        )
    }
}
