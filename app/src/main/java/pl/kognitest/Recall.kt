package pl.kognitest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** step: 3 = trening, 0 = powtórka, -1 = zawody (bez paska kroków). */
fun recallHeader(step: Int) = when (step) {
    0 -> "Powtórka"
    -1 -> "Zawody"
    -2 -> "Szybkie czytanie"
    -3 -> "Moja lista"
    else -> "Przypominanie"
}

@Composable
fun RecallFor(material: Material, step: Int, settings: Settings, onDone: (RecallOutcome) -> Unit) {
    when (material) {
        is Material.Words -> CuedWordsRecall(material.words, null, step, settings.activeLoci, settings.cuedRecall && step == 3, onDone)
        is Material.CatWords -> CuedWordsRecall(material.words, material.categories, step, settings.activeLoci, settings.cuedRecall && step == 3, onDone)
        is Material.Facts -> QuestionsScreen(
            questionsFor(material), step, "Fakty: ${material.name}",
            "Odpowiedz krótko – słowo, liczba albo rok.", onDone,
        )
        is Material.Route -> RouteRecallScreen(material.path, step, recallHeader(step), onDone)
        is Material.Rare -> QuestionsScreen(
            questionsFor(material), step, "Trudne słowa",
            "Podaj słowo, które ma to znaczenie.", onDone,
        )
        is Material.Verbatim -> VerbatimRecallScreen(verbatimById(material.textId), step, recallHeader(step), onDone)
        is Material.Commands -> WordsRecallScreen(material.items.size, step, emptyList(), cue = "Wymień polecenia – wystarczą najważniejsze słowa (np. „chleb”, „Ewa”).") {
            onDone(myListOutcome(material.items, it))
        }
        is Material.Scene -> QuestionsScreen(
            questionsFor(material), step, "Szczegóły obrazka",
            "Odpowiedz krótko: jedno słowo, liczba albo tak/nie.", onDone,
        )
        is Material.Order -> OrderRecallScreen(material.sequence, step, onDone)
        is Material.Cards -> OrderRecallScreen(
            material.cards, step, onDone, columns = 4,
            title = "Ułóż karty w kolejności",
            render = { CardChip(it, width = 60.dp) },
        )
        is Material.Abstract -> OrderRecallScreen(
            material.seeds, step, onDone, columns = 3,
            title = "Ułóż obrazy w kolejności",
            render = { AbstractView(it, 84.dp) },
        )
        is Material.Spoken -> NumberRecallScreen(material.digits.length, step) { typed ->
            onDone(digitsOutcome(material.digits, typed))
        }
        is Material.Password -> PasswordRecallScreen(material.text.length, step) { typed ->
            onDone(
                RecallOutcome(
                    material.text.mapIndexed { i, c ->
                        val a = typed.getOrNull(i)?.toString() ?: ""
                        Item("${i + 1}.", c.toString(), a, a == c.toString())
                    }
                )
            )
        }
        is Material.Dates -> QuestionsScreen(
            questionsFor(material), step, "Daty",
            "Podaj rok (np. 1847).", onDone,
        )
        is Material.Contacts -> QuestionsScreen(
            questionsFor(material), step, "Kontakty",
            "Podaj numer telefonu – wpisz albo podyktuj cyfry.", onDone,
        )
        is Material.MyList -> WordsRecallScreen(material.items.size, step, settings.activeLoci) {
            onDone(myListOutcome(material.items, it))
        }
        is Material.PutAway -> PutAwayRecallScreen(material.items, step, onDone)
        is Material.Conversation -> QuestionsScreen(
            questionsFor(material), step, "Pytania do rozmowy",
            "Odpowiedz krótko – wystarczy jedno słowo albo liczba.", onDone,
        )
        is Material.People -> QuestionsScreen(
            questionsFor(material), step, "Kto to jest?",
            "Podaj imię, nazwisko albo zawód tej osoby.", onDone,
        )
        is Material.Grid -> GridRecallScreen(material, step, onDone)
        is Material.Text -> QuestionsScreen(
            questionsFor(material), step, "Pytania do tekstu",
            "Odpowiedz krótko – wystarczy jedno lub dwa słowa.", onDone,
        )
        is Material.Pairs -> QuestionsScreen(
            questionsFor(material), step, "Pary skojarzeń",
            "Podaj drugi element pary.", onDone,
        )
        is Material.Plan -> QuestionsScreen(
            questionsFor(material), step, "Plan tygodnia",
            "Podaj dzień tygodnia albo godzinę (np. 10:30).", onDone,
        )
        is Material.Faces -> QuestionsScreen(
            questionsFor(material), step, "Imiona",
            "Przypomnij sobie imię tej osoby.", onDone,
        )
        is Material.Vocab -> QuestionsScreen(
            questionsFor(material), step, "Słówka",
            "Podaj polskie znaczenie słówka.", onDone,
        )
        is Material.Number -> NumberRecallScreen(material.digits.length, step) { typed ->
            onDone(digitsOutcome(material.digits, typed))
        }
    }
}

private fun digitsOutcome(digits: String, typed: String) = RecallOutcome(
    digits.mapIndexed { i, d ->
        val a = typed.getOrNull(i)?.toString() ?: ""
        Item("${i + 1}.", d.toString(), a, a == d.toString())
    }
)

// ---------------------------------------------------------------------------
// Hasło – wpisanie dokładnie, z wielkością liter
// ---------------------------------------------------------------------------

@Composable
fun PasswordRecallScreen(length: Int, step: Int, onDone: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    StepScaffold(
        step = step, header = recallHeader(step),
        title = "Wpisz hasło",
        instruction = "Wpisz hasło dokładnie – wielkość liter ma znaczenie. Odtwórz w myślach swoją historyjkę znak po znaku.",
        onNext = { onDone(input) },
        nextLabel = "Sprawdź wynik",
    ) {
        OutlinedTextField(
            value = input,
            onValueChange = { input = it.filter { c -> !c.isWhitespace() }.take(length) },
            label = { Text("Hasło (${input.length}/$length)") },
            singleLine = true,
            textStyle = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, letterSpacing = 3.sp,
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Ascii,
                capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.None,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone(input) }),
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
    }
}

// ---------------------------------------------------------------------------
// Liczby
// ---------------------------------------------------------------------------

@Composable
fun NumberRecallScreen(length: Int, step: Int, onDone: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val voice = rememberVoiceInput { text -> input = (input + digitsFromText(text)).take(length) }

    LaunchedEffect(Unit) {
        if (!voice.autoStart() && !voice.voiceMode) runCatching { focus.requestFocus() }
    }

    StepScaffold(
        step = step, header = recallHeader(step),
        title = "Podaj liczbę",
        instruction = "Wpisz albo podyktuj zapamiętane cyfry w kolejności (${plural(length, "cyfra", "cyfry", "cyfr")}).",
        onNext = {
            voice.stop()
            onDone(input)
        },
        nextLabel = "Sprawdź wynik",
    ) {
        VoicePanel(voice, "🎤 Dyktuj cyfry") { runCatching { focus.requestFocus() } }
        OutlinedTextField(
            value = input,
            onValueChange = { input = it.filter(Char::isDigit).take(length) },
            label = { Text("Cyfry (${input.length}/$length)") },
            singleLine = true,
            textStyle = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 4.sp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            trailingIcon = {
                if (input.isNotEmpty()) TextButton(onClick = { input = input.dropLast(1) }) { Text("⌫") }
            },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
    }
}

// ---------------------------------------------------------------------------
// Słowa – swobodne przypominanie
// ---------------------------------------------------------------------------

@Composable
fun WordsRecallScreen(wordCount: Int, step: Int, loci: List<String>, cue: String? = null, onDone: (List<String>) -> Unit) {
    val answers = remember { mutableStateListOf<String>() }
    var input by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }

    fun addAnswer(raw: String, minLength: Int) {
        val t = raw.trim().trim { !it.isLetter() }
        if (t.length >= minLength && answers.none { normalizeWord(it) == normalizeWord(t) }) answers.add(t)
    }

    fun addTyped() {
        addAnswer(input, 1)
        input = ""
    }

    // z mowy pomijamy 1-literowe wtrącenia („i”, „a”, „o”)
    val voice = rememberVoiceInput { text -> text.split(Regex("\\s+")).forEach { addAnswer(it, 2) } }

    LaunchedEffect(Unit) {
        if (!voice.autoStart() && !voice.voiceMode) runCatching { focus.requestFocus() }
    }

    StepScaffold(
        step = step, header = recallHeader(step),
        title = if (voice.voiceMode) "Powiedz zapamiętane słowa" else "Wpisz zapamiętane słowa",
        instruction = (if (step == 0) "Przypomnij sobie słowa z listy, którą zapamiętywałeś/aś podczas treningu. " else "") +
            if (voice.voiceMode) {
                "Wymawiaj słowa na głos, wyraźnie i z krótkimi przerwami. Źle rozpoznane słowo usuń, brakujące dopisz ręcznie."
            } else {
                "Wpisz wszystkie słowa, które pamiętasz – w dowolnej kolejności, każde zatwierdź Enterem."
            },
        onNext = {
            voice.stop()
            addTyped()
            onDone(answers.toList())
        },
        nextLabel = "Sprawdź wynik",
    ) {
        if (cue != null) {
            InstructionCard("💡 $cue")
            Spacer(Modifier.height(8.dp))
        }
        if (loci.isNotEmpty()) {
            Text(
                "📍 Przejdź w myślach swoją ścieżkę: " + loci.take(wordCount).joinToString(" → "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
            Spacer(Modifier.height(8.dp))
        }
        VoicePanel(voice, "🎤 Mów słowa") { runCatching { focus.requestFocus() } }
        OutlinedTextField(
            value = input,
            onValueChange = { input = it.replace("\n", "") },
            label = { Text(if (voice.voiceMode) "Dopisz ręcznie (opcjonalnie)" else "Słowo ${answers.size + 1}") },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { addTyped() }),
            trailingIcon = { TextButton(onClick = { addTyped() }) { Text("Dodaj") } },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
        Spacer(Modifier.height(8.dp))
        Text("Twoje odpowiedzi: ${answers.size} (na liście było $wordCount)", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(8.dp))
        answers.toList().forEachIndexed { i, a ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${i + 1}. $a", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { answers.removeAt(i) }) { Text("Usuń") }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Słowa – rozpoznawanie (po przypominaniu)
// ---------------------------------------------------------------------------

@Composable
fun RecognitionScreen(words: List<String>, onDone: (Recognition) -> Unit) {
    val options = remember { (words + WORD_BANK.filter { it !in words }.shuffled().take(words.size)).shuffled() }
    val selected = remember { mutableStateListOf<String>() }

    StepScaffold(
        step = 3, header = "Rozpoznawanie",
        title = "Które słowa były na liście?",
        instruction = "Zaznacz ${plural(words.size, "słowo", "słowa", "słów")}, które były na liście do zapamiętania. " +
            "Ponowne dotknięcie odznacza. Ten wynik nie zmienia punktacji – pokazuje, ile słów rozpoznajesz, " +
            "nawet jeśli nie udało się ich przywołać.",
        onNext = {
            val hits = selected.count { it in words }
            onDone(Recognition(selected.toList(), hits, selected.size - hits, words.size))
        },
        nextEnabled = selected.isNotEmpty(),
        nextLabel = "Sprawdź",
    ) {
        Text("Zaznaczono: ${selected.size} / ${words.size}", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        options.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { w ->
                    val m = Modifier.weight(1f).padding(vertical = 4.dp).height(52.dp)
                    if (w in selected) {
                        Button(onClick = { selected.remove(w) }, modifier = m) { Text(w) }
                    } else {
                        OutlinedButton(onClick = { if (selected.size < words.size) selected.add(w) }, modifier = m) { Text(w) }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Pytania (tekst, pary, plan dnia)
// ---------------------------------------------------------------------------

@Composable
fun QuestionsScreen(
    questions: List<Question>,
    step: Int,
    title: String,
    instruction: String,
    onDone: (RecallOutcome) -> Unit,
) {
    var index by remember { mutableIntStateOf(0) }
    val items = remember { mutableStateListOf<Item>() }
    var input by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val q = questions[index]
    val last = index == questions.lastIndex

    val voice = rememberVoiceInput { text -> input = (input + " " + text).trim() }

    fun next() {
        val a = input.trim()
        items.add(Item(q.face?.let { "face:$it|${q.prompt}" } ?: q.prompt, q.expected, a, gradeQuestion(q, a)))
        input = ""
        voice.partial = ""
        if (last) {
            voice.stop()
            onDone(RecallOutcome(items.toList()))
        } else {
            index++
        }
    }

    LaunchedEffect(Unit) {
        if (!voice.autoStart() && !voice.voiceMode) runCatching { focus.requestFocus() }
    }

    StepScaffold(
        step = step, header = recallHeader(step),
        title = "$title – ${index + 1} z ${questions.size}",
        instruction = instruction + if (voice.voiceMode) " Odpowiedz na głos; odpowiedź możesz poprawić w polu tekstowym." else "",
        onNext = { next() },
        nextLabel = if (last) "Sprawdź wynik" else "Dalej",
    ) {
        VoicePanel(voice, "🎤 Mów odpowiedź") { runCatching { focus.requestFocus() } }
        q.face?.let {
            FaceView(it, 150.dp, Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(8.dp))
        }
        Text(q.prompt, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it.replace("\n", "") },
            label = { Text("Twoja odpowiedź") },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { next() }),
            trailingIcon = {
                if (input.isNotEmpty()) TextButton(onClick = { input = "" }) { Text("Wyczyść") }
            },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
        TextButton(
            onClick = {
                input = ""
                next()
            },
            modifier = Modifier.align(Alignment.End),
        ) { Text("Nie pamiętam") }
    }
}

// ---------------------------------------------------------------------------
// Gdzie co leżało – rozkładanie przedmiotów na planszy
// ---------------------------------------------------------------------------

@Composable
fun GridRecallScreen(m: Material.Grid, step: Int, onDone: (RecallOutcome) -> Unit) {
    val placed = remember { mutableStateMapOf<Int, String>() } // pole → emoji
    var selected by remember { mutableStateOf<String?>(null) }
    val names = remember { m.items.associate { it.emoji to it.name } }
    val tray = remember { m.items.map { it.emoji }.shuffled() }
    val left = tray.filter { it !in placed.values && it != selected }
    val allPlaced = placed.size == m.items.size

    StepScaffold(
        step = step, header = recallHeader(step),
        title = "Rozłóż przedmioty",
        instruction = "Dotknij przedmiotu, a potem pola, na którym leżał. Zajęte pole oddaje przedmiot.",
        onNext = {
            val items = m.items.map { g ->
                val cell = placed.entries.firstOrNull { it.value == g.emoji }?.key
                Item(
                    "${g.emoji} ${g.name}", cellLabel(g.cell, m.size),
                    cell?.let { cellLabel(it, m.size) } ?: "", cell == g.cell,
                )
            }
            onDone(RecallOutcome(items))
        },
        nextLabel = if (allPlaced) "Sprawdź wynik" else "Sprawdź (nie wszystko rozłożone)",
        scrollable = false,
        compact = true,
    ) {
        FitBoard { GridView(
            m.size, placed.toMap(),
            onCellClick = { idx ->
                val sel = selected
                val cur = placed[idx]
                if (sel != null) {
                    placed[idx] = sel
                    selected = cur
                } else if (cur != null) {
                    placed.remove(idx)
                    selected = cur
                }
            },
        ) }
        Spacer(Modifier.height(12.dp))
        Text(
            selected?.let { "Trzymasz: $it ${names[it] ?: ""} – dotknij pola" } ?: "Wybierz przedmiot:",
            style = MaterialTheme.typography.titleMedium,
            color = if (selected != null) MaterialTheme.colorScheme.primary else Color.Unspecified,
        )
        Spacer(Modifier.height(6.dp))
        // stała wysokość – plansza nie zmienia rozmiaru, gdy rzeczy ubywa
        Column(Modifier.height(((m.items.size + 3) / 4 * 70).dp)) { left.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { e ->
                    OutlinedButton(
                        onClick = { selected = e },
                        modifier = Modifier.weight(1f).height(64.dp),
                    ) { Text(e, fontSize = 28.sp) }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(6.dp))
        } }
    }
}

// ---------------------------------------------------------------------------
// Kolejność – układanie słów
// ---------------------------------------------------------------------------

@Composable
fun OrderRecallScreen(
    sequence: List<String>,
    step: Int,
    onDone: (RecallOutcome) -> Unit,
    columns: Int = 2,
    title: String = "Ułóż w kolejności",
    render: (@Composable (String) -> Unit)? = null,
) {
    val pool = remember { sequence.shuffled() }
    val chosen = remember { mutableStateListOf<String>() }

    StepScaffold(
        step = step, header = recallHeader(step),
        title = title,
        instruction = "Dotykaj w takiej kolejności, w jakiej było przy zapamiętywaniu. „Cofnij” usuwa ostatnio dodane.",
        onNext = {
            onDone(
                RecallOutcome(
                    sequence.mapIndexed { i, w ->
                        val a = chosen.getOrNull(i) ?: ""
                        Item("${i + 1}.", w, a, a == w)
                    }
                )
            )
        },
        nextEnabled = chosen.isNotEmpty(),
        nextLabel = if (chosen.size == sequence.size) "Sprawdź wynik" else "Sprawdź (${chosen.size}/${sequence.size})",
    ) {
        if (chosen.isEmpty()) {
            Text("Twoja kolejność pojawi się tutaj.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (render == null) {
            chosen.forEachIndexed { i, w ->
                Text("${i + 1}. $w", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        } else {
            chosen.chunked(columns).forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEachIndexed { c, w ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${r * columns + c + 1}.", style = MaterialTheme.typography.labelSmall)
                            render(w)
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (chosen.isNotEmpty()) {
            TextButton(onClick = { chosen.removeAt(chosen.lastIndex) }) { Text("Cofnij") }
        }
        Spacer(Modifier.height(12.dp))
        val rest = pool.filter { it !in chosen }
        if (rest.isNotEmpty()) Text("Do wyboru:", style = MaterialTheme.typography.titleSmall)
        rest.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { w ->
                    if (render == null) {
                        OutlinedButton(
                            onClick = { chosen.add(w) },
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) { Text(w) }
                    } else {
                        Box(
                            Modifier.weight(1f).clickable { chosen.add(w) },
                            contentAlignment = Alignment.Center,
                        ) { render(w) }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
