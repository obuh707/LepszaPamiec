package pl.kognitest

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Czy przypominać o czytaniu materiału na głos (ustawienie; tylko materiał słowny). */
val LocalReadAloud = androidx.compose.runtime.staticCompositionLocalOf { false }

/** Ekran zapamiętywania z odliczaniem; po czasie automatycznie przechodzi dalej. */
@Composable
fun TimedMemorize(
    title: String,
    instruction: String,
    seconds: Int,
    nextLabel: String,
    onDone: () -> Unit,
    step: Int = 1,
    header: String = "Zapamiętywanie",
    /** Plansza: najpierw instrukcja i „Zaczynam”, potem cała plansza bez przewijania. */
    board: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    var left by remember { mutableIntStateOf(seconds) }
    var started by remember { androidx.compose.runtime.mutableStateOf(!board) }
    val tip = remember { STRONG_IMAGE_TIPS.random() }
    val done by rememberUpdatedState(onDone)
    val aloud = LocalReadAloud.current

    LaunchedEffect(started) {
        if (!started) return@LaunchedEffect
        while (left > 0) {
            delay(1000)
            left--
        }
        done()
    }

    StepScaffold(
        step = step, header = header, title = title, instruction = instruction,
        onNext = onDone, nextLabel = nextLabel,
        scrollable = !board, onStart = if (board) ({ started = true }) else null,
    ) {
        Text(
            if (left >= 60) "Zostało: ${left / 60}:${"%02d".format(left % 60)}" else "Zostało: $left s",
            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
        )
        LinearProgressIndicator(progress = { left.toFloat() / seconds }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        if (!board) Text(
            "💡 $tip",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (aloud) {
            Text(
                "📢 Przeczytaj wszystko na głos – wymówione słowa pamięta się lepiej niż przeczytane po cichu.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary,
            )
        }
        Spacer(Modifier.height(if (board) 0.dp else 12.dp))
        content()
    }
}

@Composable
private fun NumberedLines(lines: List<String>) {
    lines.forEachIndexed { i, w ->
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${i + 1}.",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(44.dp),
            )
            Text(w, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Plansza size×size; [content] – emoji w polach (indeks pola → emoji). */
@Composable
fun GridView(
    size: Int,
    content: Map<Int, String>,
    colors: Map<Int, Color> = emptyMap(),
    onCellClick: ((Int) -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))) {
        for (r in 0 until size) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until size) {
                    val idx = r * size + c
                    val click = if (onCellClick != null) Modifier.clickable { onCellClick(idx) } else Modifier
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .border(0.5.dp, MaterialTheme.colorScheme.outline)
                            .background(colors[idx] ?: MaterialTheme.colorScheme.surfaceVariant)
                            .then(click),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(content[idx] ?: "", fontSize = 34.sp)
                    }
                }
            }
        }
    }
}

/** Słowa przypisane do kolejnych miejsc ścieżki pamięciowej. */
@Composable
private fun LociLines(words: List<String>, places: List<String>) {
    words.forEachIndexed { i, w ->
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Text(
                "📍 ${i + 1}. ${places.getOrElse(i) { places[i % places.size] }}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            Text(w, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Cyfry w kolumnach; pod każdą (opcjonalnie) obraz z „dziesiątki”. */
@Composable
fun DigitsWithImages(digits: String, images: List<String>?) {
    digits.chunked(4).forEach { group ->
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            group.forEach { ch ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(ch.toString(), fontSize = 48.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    if (images != null) {
                        Text(
                            images.getOrElse(ch - '0') { "" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                }
            }
            repeat(4 - group.length) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** Pary cyfr z obrazami GSP (ostatnia nieparzysta cyfra – obraz z „dziesiątki”). */
@Composable
fun DigitsWithGsp(digits: String, settings: Settings) {
    digits.chunked(2).chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            row.forEach { pair ->
                val image = if (pair.length == 2) settings.gspImages[pair] else settings.digitImages.getOrNull(pair[0] - '0')
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(pair, fontSize = 44.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(
                        image ?: "—", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2,
                    )
                }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** Liczby: obrazy par (GSP), obrazy cyfr („dziesiątka”) albo same cyfry. */
@Composable
fun NumberDisplay(digits: String, settings: Settings) {
    when {
        settings.useGsp && settings.gspImages.isNotEmpty() -> DigitsWithGsp(digits, settings)
        settings.showDigitImages -> DigitsWithImages(digits, settings.digitImages)
        else -> DigitsWithImages(digits, null)
    }
}

/** Cyfry ze słuchu: lektor czyta po jednej cyfrze na sekundę; cyfr nie widać. */
@Composable
fun SpokenMemorizeScreen(digits: String, step: Int, header: String, onDone: () -> Unit) {
    val speaker = rememberSpeaker()
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    var started by remember { androidx.compose.runtime.mutableStateOf(false) }
    var index by remember { mutableIntStateOf(-1) }
    val done by rememberUpdatedState(onDone)

    LaunchedEffect(started) {
        if (started) {
            delay(700)
            for (i in digits.indices) {
                index = i
                if (speaker.ready) speaker.say(digits[i].toString())
                delay(1000)
            }
            delay(600)
            done()
        }
    }

    StepScaffold(
        step = step, header = header, title = "Słuchaj uważnie",
        instruction = "Lektor przeczyta ${plural(digits.length, "cyfrę", "cyfry", "cyfr")}, jedną na sekundę. Nie zobaczysz ich – " +
            "zamieniaj je w wyobraźni na obrazy i łącz w historyjkę. Zrób głośniej telefon.",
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
                    speaker.failed && index >= 0 -> digits[index].toString() // brak głosu: pokazujemy cyfrę
                    index >= 0 -> "🔊"
                    else -> "…"
                },
                fontSize = 72.sp,
            )
        }
        Spacer(Modifier.height(16.dp))
        if (started) {
            Text(
                "${(index + 1).coerceAtLeast(0)} / ${digits.length}",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        } else {
            if (speaker.failed) {
                Text(
                    "Na tym telefonie brak polskiego głosu lektora – cyfry pojawią się na ekranie, po jednej na sekundę. " +
                        "Głos możesz doinstalować w ustawieniach Androida (Zamiana tekstu na mowę).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(8.dp))
            }
            androidx.compose.material3.Button(
                onClick = { started = true },
                enabled = speaker.ready || speaker.failed,
                modifier = Modifier.fillMaxWidth().height(60.dp),
            ) { Text(if (speaker.ready || speaker.failed) "▶  Zacznij słuchać" else "Przygotowuję lektora…", fontSize = 18.sp) }
        }
    }
}

@Composable
fun MemorizeFor(
    material: Material,
    seconds: Int,
    settings: Settings,
    step: Int = 1,
    headerText: String? = null,
    /** Materiał uzupełniony przez użytkownika (np. wybrane pokoje). */
    onMaterial: (Material) -> Unit = {},
    onDone: () -> Unit,
) {
    val loci = settings.activeLoci
    val header = headerText ?: if (step <= 0) "Zawody" else "Zapamiętywanie"
    when (material) {
        is Material.Words -> TimedMemorize(
            title = "Zapamiętaj ${plural(material.words.size, "słowo", "słowa", "słów")}",
            instruction = if (loci.isNotEmpty()) {
                "Umieść każde słowo w kolejnym miejscu swojej ścieżki i wyobraź sobie wyrazistą scenę: co to słowo tam robi?"
            } else {
                "Za chwilę słowa znikną. Po krótkim ćwiczeniu poprosimy Cię o ich przypomnienie – w dowolnej kolejności."
            },
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) {
            ListExtras(material.words, settings)
            if (loci.isNotEmpty()) LociLines(material.words, loci) else NumberedLines(material.words)
        }

        is Material.Order -> TimedMemorize(
            title = "Zapamiętaj kolejność",
            instruction = if (loci.isNotEmpty()) {
                "Rozłóż słowa po kolei na swojej ścieżce – kolejność miejsc da Ci kolejność słów."
            } else {
                "Zapamiętaj słowa razem z ich KOLEJNOŚCIĄ. Po ćwiczeniu ułożysz je dokładnie w tej samej kolejności. " +
                    "Pomaga historyjka, w której każde słowo wynika z poprzedniego."
            },
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) {
            ListExtras(material.sequence, settings)
            if (loci.isNotEmpty()) LociLines(material.sequence, loci) else NumberedLines(material.sequence)
        }

        is Material.Text -> {
            val story = storyById(material.storyId)
            TimedMemorize(
                title = story.title,
                instruction = "Przeczytaj uważnie tekst i zapamiętaj jak najwięcej szczegółów: imiona, miejsca, liczby, " +
                    "kolory. Po ćwiczeniu przerywnikowym odpowiesz na pytania.",
                seconds = seconds, nextLabel = "Przeczytałem/am – dalej", onDone = onDone, step = step, header = header,
            ) { Text(story.text, style = MaterialTheme.typography.titleLarge.copy(lineHeight = 34.sp)) }
        }

        is Material.Pairs -> TimedMemorize(
            title = "Zapamiętaj ${plural(material.pairs.size, "parę", "pary", "par")}",
            instruction = "Zapamiętaj, co jest z czym w parze. Potem zobaczysz pierwszy element i podasz drugi. " +
                "Połącz je w jeden obraz – np. pani Anna obcina włosy ogromnymi nożyczkami fryzjerki.",
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) { PairLines(material.pairs) }

        is Material.Vocab -> TimedMemorize(
            title = "Zapamiętaj ${plural(material.pairs.size, "słówko", "słówka", "słówek")}",
            instruction = "Dla każdego słówka znajdź polskie słowo o podobnym brzmieniu i połącz je obrazem ze znaczeniem – " +
                "np. „bridge” brzmi jak brydż: wyobraź sobie partię brydża rozgrywaną na środku mostu.",
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) { PairLines(material.pairs.map { PairItem(it.cue, it.target.replace("/", " / ")) }) }

        is Material.Plan -> TimedMemorize(
            title = "Zapamiętaj plan tygodnia",
            instruction = "Zapamiętaj, co masz do zrobienia oraz kiedy – dzień tygodnia i godzinę." +
                if (settings.usePegs) " Połącz sprawę z obrazem godziny (zakładką), np. dentysta wiercący w kubku kawy." else "",
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) {
            material.entries.forEach { e ->
                val peg = settings.pegFor(e.time.substringBefore(":").toIntOrNull() ?: -1)
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(
                        "${e.day.replaceFirstChar { it.uppercase() }}, godz. ${e.time}" + (peg?.let { "   ·   $it" } ?: ""),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    settings.dayPegFor(e.day)?.let {
                        Text("${e.day}: $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                    Text(e.task, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
            }
        }

        is Material.Grid -> TimedMemorize(
            title = "Zapamiętaj, gdzie co leży",
            instruction = "Zapamiętaj położenie każdego przedmiotu. Po ćwiczeniu rozłożysz je z powrotem na planszy.",
            board = true,
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) {
            FitBoard { GridView(material.size, material.items.associate { it.cell to it.emoji }) }
            Spacer(Modifier.height(8.dp))
            Text(
                material.items.joinToString("  ") { "${it.emoji} ${it.name}" },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        is Material.Number -> TimedMemorize(
            title = "Zapamiętaj liczbę",
            instruction = if (settings.showDigitImages) {
                "Zamień cyfry na obrazy ze swojej „dziesiątki” (pod cyframi) i połącz je w krótką, dziwną historyjkę."
            } else {
                "Zapamiętaj wszystkie cyfry w kolejności. Pomaga dzielenie na grupy i zamiana cyfr na obrazy."
            },
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) { NumberDisplay(material.digits, settings) }

        is Material.Spoken -> SpokenMemorizeScreen(material.digits, if (step <= 0) 0 else 1, header, onDone)

        is Material.Dates -> TimedMemorize(
            title = "Zapamiętaj ${plural(material.events.size, "datę", "daty", "dat")}",
            instruction = "Zamień rok na obrazy (np. ze swojej „dziesiątki” lub GSP) i wpleć je w scenę wydarzenia.",
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) {
            material.events.forEach { e ->
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text("${e.year}", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(e.event.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        is Material.Cards -> TimedMemorize(
            title = "Zapamiętaj kolejność kart",
            instruction = "Nadaj każdej karcie obraz (np. osobę albo przedmiot) i połącz je w historyjkę albo rozłóż na swojej ścieżce.",
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) {
            material.cards.chunked(4).forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEachIndexed { c, card ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${r * 4 + c + 1}.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            CardChip(card, width = 64.dp)
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.width(64.dp)) }
                }
            }
        }

        is Material.Abstract -> TimedMemorize(
            title = "Zapamiętaj kolejność obrazów",
            instruction = "Każdy wzór niech Ci się z czymś skojarzy (np. „smok z zygzakiem”) – i połącz skojarzenia w łańcuch.",
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) {
            material.seeds.chunked(3).forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEachIndexed { c, seed ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${r * 3 + c + 1}.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            AbstractView(seed, 92.dp)
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.width(92.dp)) }
                }
            }
        }

        is Material.Password -> TimedMemorize(
            title = "Zapamiętaj hasło",
            instruction = "Zamień każdy znak na obraz i ułóż historyjkę – np. k = kot, R = wielka Rakieta, 7 = kosa. " +
                "Wielkie litery zrób w historii OGROMNE. Hasło trzeba będzie wpisać dokładnie.",
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) { PasswordView(material.text) }

        is Material.Contacts -> TimedMemorize(
            title = "Zapamiętaj ${if (material.people.size == 1) "numer" else "numery"}",
            instruction = "Połącz osobę z obrazami cyfr jej numeru – np. Ewa jedzie na łabędziu (2) z kajdankami (3)…",
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) {
            material.people.forEach { c ->
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text("📞 ${c.name}", style = MaterialTheme.typography.titleLarge)
                    Text(c.formatted, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        is Material.MyList -> TimedMemorize(
            title = material.title,
            instruction = if (loci.isNotEmpty()) {
                "Rozłóż pozycje na swojej ścieżce – każdą jako wyrazisty obraz w kolejnym miejscu."
            } else {
                "Zamień każdą pozycję w obraz i połącz je w jedną historyjkę."
            },
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) {
            ListExtras(material.items, settings)
            if (loci.isNotEmpty()) LociLines(material.items, loci) else NumberedLines(material.items)
        }

        is Material.Facts -> TimedMemorize(
            title = "Poznaj: ${material.name}",
            instruction = "Przeczytaj fakty o tej osobie. Przy każdym zapytaj siebie „Dlaczego tak może być?” i wymyśl krótkie " +
                "uzasadnienie (np. urodziła się w Gdańsku, więc pewnie lubi morze) – to wiąże nowy fakt z tym, co już wiesz.",
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) {
            material.facts.forEach { f ->
                Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text(f.statement, style = MaterialTheme.typography.titleLarge)
                    Text("❓ dlaczego?", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        is Material.Route -> TimedMemorize(
            title = "Zapamiętaj trasę",
            instruction = "Prześledź trasę od zielonego kółka (start) do czerwonego (meta) i opowiedz ją sobie: „dwa w prawo, " +
                "w dół, w lewo…”. Potem odtworzysz ją na pustej planszy.",
            board = true,
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) { FitBoard { RouteBoard(material.path, material.path.size) } }

        is Material.Rare -> TimedMemorize(
            title = "Zapamiętaj ${plural(material.pairs.size, "słowo", "słowa", "słów")}",
            instruction = "Zapamiętaj, co znaczą te słowa. Rozbij słowo na znajome części albo skojarz z podobnie brzmiącym " +
                "(„sybaryta” – sybaryta wyleguje się na sofie). Potem zobaczysz znaczenie i podasz słowo.",
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) { PairLines(material.pairs) }

        is Material.Verbatim -> VerbatimMemorize(verbatimById(material.textId), seconds, step, header, onDone)

        is Material.Commands -> CommandsMemorizeScreen(material.items, if (step <= 0) 0 else 1, header, onDone)

        is Material.Scene -> TimedMemorize(
            title = "Przyjrzyj się obrazkowi",
            instruction = "Zapamiętaj jak najwięcej szczegółów: co gdzie jest, ile czego jest, co stoi obok czego. " +
                "Opisz sobie obrazek w myślach, rząd po rzędzie. Potem odpowiesz na pytania.",
            board = true,
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) { FitBoard(ratio = SCENE_COLS.toFloat() / SCENE_ROWS) { SceneView(material.cells) } }

        is Material.CatWords -> TimedMemorize(
            title = "Zapamiętaj ${plural(material.words.size, "słowo", "słowa", "słów")}",
            instruction = "Słowa należą do kilku kategorii. Pogrupuj je w myślach (np. trzy owoce, trzy narzędzia) – grupy " +
                "ułatwiają przypominanie.",
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) {
            ListExtras(material.words, settings)
            NumberedLines(material.words)
        }

        is Material.PutAway -> PutAwayMemorizeScreen(material.items, if (step <= 0) 0 else 1, header) {
            onMaterial(Material.PutAway(it))
            onDone()
        }

        is Material.Conversation -> TalkMemorizeScreen(talkById(material.talkId), if (step <= 0) 0 else 1, header, onDone)

        is Material.People -> TimedMemorize(
            title = "Poznaj ${plural(material.people.size, "osobę", "osoby", "osób")}",
            instruction = "Zapamiętaj imię, nazwisko i zawód. Uwaga: nazwisko brzmi jak inny zawód! Zobacz je jak obraz " +
                "(pan Kowal kuje podkowę) i połącz z twarzą i prawdziwym zawodem.",
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) {
            material.people.forEach { p ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FaceView(p.spec, 96.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${p.name} ${p.surname}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("zawód: ${p.job}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        is Material.Faces -> TimedMemorize(
            title = "Zapamiętaj imiona",
            instruction = "Zamień imię na obraz i połącz go z charakterystyczną cechą twarzy – np. Marek: marchewka " +
                "zatknięta za okulary, Ewa: ewakuacja z bujnej czupryny.",
            seconds = seconds, nextLabel = "Zapamiętałem/am – dalej", onDone = onDone, step = step, header = header,
        ) {
            material.people.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { p ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            FaceView(p.spec, 120.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(p.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** Dodatki przy listach: pytanie „Dlaczego?” i pierwsze litery (akronim) – według ustawień. */
@Composable
private fun ListExtras(items: List<String>, settings: Settings) {
    if (settings.askWhy) {
        InstructionCard("❓ Przy każdej pozycji zapytaj siebie: po co mi to? dlaczego to jest na liście? Wymyśl krótką odpowiedź – nawet zmyśloną.")
        Spacer(Modifier.height(8.dp))
    }
    if (settings.showAcronym && items.size >= 3) {
        AcronymBox(items)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PairLines(pairs: List<PairItem>) {
    pairs.forEach { p ->
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                p.cue, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f),
            )
            Text("—", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 8.dp))
            Text(p.target, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        }
    }
}
