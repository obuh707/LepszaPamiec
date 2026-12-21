package pl.kognitest

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private enum class SpeakMode { MENU, STRUCTURE, SPINE, SENTENCE, PARAPHRASE, WRONGNAME, TEACH, USES, MEMORIES, ROUTE }

@Composable
fun SpeakingScreen(storage: Storage, onBack: () -> Unit) {
    var mode by remember { mutableStateOf(SpeakMode.MENU) }
    var run by remember { mutableIntStateOf(0) }
    var exResult by remember { mutableStateOf<ExerciseResult?>(null) }
    var history by remember { mutableStateOf(storage.speakingResults()) }
    val back = {
        history = storage.speakingResults()
        mode = SpeakMode.MENU
    }
    BackHandler { if (mode == SpeakMode.MENU) onBack() else back() }

    fun save(r: SpeakingResult) {
        storage.saveSpeaking(r)
        history = storage.speakingResults()
    }

    key(mode, run) {
        when (mode) {
            SpeakMode.MENU -> HubList(
                "🎤 Mówienie",
                "Ćwiczenia mówienia bez przygotowania: krótko, na głos, z prostym schematem. Aplikacja zapisze, co " +
                    "mówisz, policzy tempo i wtrącenia („yyy”, „jakby”) – a trzymanie się schematu ocenisz sam/a.",
                onBack,
            ) {
                HubCard("🧱", "Wypowiedź ze strukturą", "Temat lub sytuacja, 15 s na przygotowanie, 60 s mówienia") {
                    mode = SpeakMode.STRUCTURE
                }
                HubCard("📚", "Opowieść według szkieletu", "Historia z wplecionymi słowami: Pewnego razu… Aż w końcu…") {
                    mode = SpeakMode.SPINE
                }
                HubCard("✂️", "Jedno zdanie", "Przeczytaj historyjkę i streść ją w jednym zdaniu") { mode = SpeakMode.SENTENCE }
                HubCard("👂", "Parafraza ze słuchu", "Lektor czyta zdanie – powiedz je własnymi słowami") { mode = SpeakMode.PARAPHRASE }
                HubCard("🙃", "Zła nazwa", "Nazywaj przedmioty… niewłaściwie. Ćwiczy elastyczność myślenia") {
                    exResult = null
                    mode = SpeakMode.WRONGNAME
                }
                HubCard("👩‍🏫", "Wyjaśnij komuś", "Przeczytaj historyjkę i opowiedz ją tak, by zrozumiało dziecko") { mode = SpeakMode.TEACH }
                HubCard("🔧", "Nietypowe zastosowania", "Minuta pomysłów: do czego jeszcze może służyć ten przedmiot?") { mode = SpeakMode.USES }
                HubCard("🕰️", "Wspomnienia", "Pytanie o Twoje życie – opowiedz ze szczegółami") { mode = SpeakMode.MEMORIES }
                HubCard("🧭", "Droga w myślach", "Opisz z pamięci trasę z domu, ulica po ulicy") { mode = SpeakMode.ROUTE }
                if (history.isNotEmpty()) {
                    SectionCard("Ostatnie wypowiedzi") {
                        history.take(6).forEach { r ->
                            Text(
                                "${r.kind}: ${r.words} słów" +
                                    (if (r.wpm > 0) " · ${r.wpm} słów/min" else "") +
                                    " · wtrącenia: ${r.fillers}" +
                                    (if (r.max > 0) " · ${r.score}/${r.max}" else ""),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            SpeakMode.STRUCTURE -> StructuredSpeech(onSave = ::save, onAgain = { run++ }, onBack = back)
            SpeakMode.SPINE -> StorySpineSpeech(onSave = ::save, onAgain = { run++ }, onBack = back)
            SpeakMode.SENTENCE -> OneSentence(onSave = ::save, onAgain = { run++ }, onBack = back)
            SpeakMode.PARAPHRASE -> Paraphrase(onSave = ::save, onAgain = { run++ }, onBack = back)
            SpeakMode.TEACH -> TeachBack(onSave = ::save, onAgain = { run++ }, onBack = back)
            SpeakMode.USES -> AlternativeUses(onSave = ::save, onAgain = { run++ }, onBack = back)
            SpeakMode.ROUTE -> RouteInMind(onSave = ::save, onAgain = { run++ }, onBack = back)
            SpeakMode.MEMORIES -> Memories(onSave = ::save, onAgain = { run++ }, onBack = back)
            SpeakMode.WRONGNAME -> CompositionLocalProvider(LocalStandalone provides true) {
                val r = exResult
                if (r == null) {
                    WrongNameExercise { exResult = it }
                } else {
                    ExerciseResultView(r, onAgain = {
                        exResult = null
                        run++
                    }, onBack = back)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Wspólne: nagrywanie wypowiedzi na czas
// ---------------------------------------------------------------------------

/** Mówienie przez [seconds] sekund; zwraca zapis tekstowy i faktyczny czas mówienia. */
@Composable
private fun TimedSpeech(
    header: String,
    title: String,
    seconds: Int,
    hint: @Composable (elapsed: Int) -> Unit,
    onDone: (transcript: String, spokenSeconds: Int) -> Unit,
) {
    var transcript by remember { mutableStateOf("") }
    var elapsed by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    val voice = rememberVoiceInput { t -> transcript = (transcript + " " + t).trim() }

    LaunchedEffect(running) {
        if (running) {
            if (voice.voiceMode) voice.start()
            while (elapsed < seconds && running) {
                delay(1000)
                elapsed++
            }
            if (running) {
                voice.stop()
                delay(1200) // ostatnie słowa z rozpoznawania
                running = false
                onDone((transcript + " " + typed).trim(), elapsed)
            }
        }
    }

    StepScaffold(
        step = 0, header = header, title = title, instruction = null,
        onNext = if (running) {
            {
                running = false
                voice.stop()
                onDone((transcript + " " + typed).trim(), elapsed.coerceAtLeast(1))
            }
        } else {
            null
        },
        nextLabel = "Skończyłem/am",
    ) {
        hint(elapsed)
        Spacer(Modifier.height(12.dp))
        if (!running) {
            if (!voice.available) {
                Text(
                    "Rozpoznawanie mowy jest niedostępne – możesz wpisać wypowiedź.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error,
                )
            }
            Button(onClick = {
                if (voice.voiceMode && !voice.hasMic) voice.start() else running = true
            }, modifier = Modifier.fillMaxWidth().height(60.dp)) { Text("🎤  Zaczynam mówić (${seconds} s)", fontSize = 18.sp) }
            if (voice.message.isNotEmpty()) Text(voice.message, color = MaterialTheme.colorScheme.error)
        } else {
            Text(
                "${seconds - elapsed} s",
                fontSize = 44.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            LinearProgressIndicator(progress = { elapsed.toFloat() / seconds }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            if (voice.voiceMode) {
                Text(if (voice.hearing) "🎤 Słucham…" else "🎤 …", color = MaterialTheme.colorScheme.secondary)
                Text(
                    (transcript + " " + voice.partial).trim().takeLast(200),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                OutlinedTextField(
                    value = typed, onValueChange = { typed = it }, minLines = 4,
                    label = { Text("Twoja wypowiedź") }, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Ekran podsumowania wypowiedzi: zapis, liczby, wtrącenia, ocena własna. */
@Composable
private fun SpeechSummary(
    title: String,
    transcript: String,
    spokenSeconds: Int,
    extra: @Composable () -> Unit,
    askRating: Boolean,
    onFinish: (rating: Int) -> Unit,
    onAgain: () -> Unit,
    onBack: () -> Unit,
) {
    var rating by remember { mutableIntStateOf(0) }
    var saved by remember { mutableStateOf(false) }
    val words = wordCount(transcript)
    val wpm = if (spokenSeconds > 0) words * 60 / spokenSeconds else 0
    val fillers = countFillers(transcript)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Stat("$words", "słów")
            Stat("$wpm", "słów/min")
            Stat("${fillers.values.sum()}", "wtrąceń")
        }
        Text(
            when {
                wpm == 0 -> ""
                wpm < 90 -> "Tempo spokojne – dobre do przemyśleń, ale możesz mówić odrobinę płynniej."
                wpm <= 160 -> "Tempo w sam raz – łatwe do słuchania."
                else -> "Szybko! Zwolnij i zrób pauzę po ważnym zdaniu – słuchacze nadążą."
            },
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (fillers.isNotEmpty()) {
            Text(
                "Wtrącenia: " + fillers.entries.joinToString { "„${it.key}” ×${it.value}" } +
                    ". Zamiast wtrącenia – krótka cisza na wdech.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        extra()
        SectionCard("Twoja wypowiedź") {
            Text(transcript.ifBlank { "(nic nie zostało zapisane)" }, style = MaterialTheme.typography.bodyLarge)
        }
        if (askRating && !saved) {
            ChoiceRow("Jak trzymałeś/aś się schematu?", listOf(1, 2, 3, 4, 5), rating, { "$it" }) { rating = it }
        }
        if (!saved) {
            Button(onClick = {
                saved = true
                onFinish(rating)
            }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Zapisz wynik") }
        } else {
            Text("Zapisano ✓", color = Palette.Good)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onAgain, modifier = Modifier.weight(1f)) { Text("Jeszcze raz") }
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Wróć") }
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun StepsList(steps: List<String>, current: Int) {
    steps.forEachIndexed { i, s ->
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                .background(if (i == current) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)
                .padding(10.dp),
        ) {
            Text("${i + 1}. ", fontWeight = FontWeight.Bold, color = if (i == current) Palette.Gold else MaterialTheme.colorScheme.onSurfaceVariant)
            Text(s, style = MaterialTheme.typography.bodyLarge, fontWeight = if (i == current) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

// ---------------------------------------------------------------------------
// 1. Wypowiedź ze strukturą
// ---------------------------------------------------------------------------

@Composable
private fun StructuredSpeech(onSave: (SpeakingResult) -> Unit, onAgain: () -> Unit, onBack: () -> Unit) {
    var prompt by remember { mutableStateOf(SPEECH_PROMPTS.random()) }
    var phase by remember { mutableIntStateOf(0) } // 0 przygotowanie, 1 mówienie, 2 podsumowanie
    var prep by remember { mutableIntStateOf(15) }
    var transcript by remember { mutableStateOf("") }
    var spoken by remember { mutableIntStateOf(0) }
    val steps = prompt.structure.steps

    LaunchedEffect(phase, prompt) {
        if (phase == 0) {
            prep = 15
            while (prep > 0) {
                delay(1000)
                prep--
            }
        }
    }

    when (phase) {
        0 -> StepScaffold(
            step = 0, header = "Wypowiedź ze strukturą · ${prompt.category}", title = prompt.text,
            instruction = "Przygotuj się w głowie według schematu: ${prompt.structure.name}. Nie układaj zdań – " +
                "tylko po jednym haśle na krok.",
            onNext = { phase = 1 },
            nextLabel = if (prep > 0) "Gotowe ($prep s)" else "Mów",
        ) {
            StepsList(steps, -1)
            TextButton(onClick = { prompt = SPEECH_PROMPTS.filter { it != prompt }.random() }) { Text("Wylosuj inny temat") }
        }
        1 -> TimedSpeech(
            header = prompt.structure.name, title = prompt.text, seconds = 60,
            hint = { elapsed -> StepsList(steps, (elapsed * steps.size / 60).coerceAtMost(steps.lastIndex)) },
        ) { t, s ->
            transcript = t
            spoken = s
            phase = 2
        }
        else -> SpeechSummary(
            title = "Wypowiedź: ${prompt.category}",
            transcript = transcript, spokenSeconds = spoken,
            extra = { Text("Schemat: ${prompt.structure.name}", style = MaterialTheme.typography.bodyMedium, color = Palette.Gold) },
            askRating = true,
            onFinish = { rating ->
                onSave(
                    SpeakingResult(
                        System.currentTimeMillis(), "Struktura", wordCount(transcript),
                        if (spoken > 0) wordCount(transcript) * 60 / spoken else 0,
                        countFillers(transcript).values.sum(), rating, 5,
                    )
                )
            },
            onAgain = onAgain, onBack = onBack,
        )
    }
}

// ---------------------------------------------------------------------------
// 2. Opowieść według szkieletu
// ---------------------------------------------------------------------------

@Composable
private fun StorySpineSpeech(onSave: (SpeakingResult) -> Unit, onAgain: () -> Unit, onBack: () -> Unit) {
    val words = remember { WORD_BANK.shuffled().take(4).map { it.lowercase() } }
    var phase by remember { mutableIntStateOf(0) }
    var transcript by remember { mutableStateOf("") }
    var spoken by remember { mutableIntStateOf(0) }
    val used = words.map { w -> w to gradeAnswer(transcript, listOf(stemOf(w))) }

    when (phase) {
        0 -> StepScaffold(
            step = 0, header = "Opowieść według szkieletu", title = "Wpleć te słowa w historię",
            instruction = "Opowiedz zmyśloną historię krok po kroku według szkieletu. Użyj wszystkich słów poniżej. " +
                "Nie planuj za dużo – pierwszy pomysł jest dobry.",
            onNext = { phase = 1 }, nextLabel = "Zaczynam",
        ) {
            Text(words.joinToString("  ·  ").uppercase(), style = MaterialTheme.typography.titleLarge, color = Palette.Gold)
            Spacer(Modifier.height(8.dp))
            StepsList(STORY_SPINE, -1)
        }
        1 -> TimedSpeech(
            header = "Opowieść według szkieletu", title = words.joinToString(" · "), seconds = 90,
            hint = { elapsed -> StepsList(STORY_SPINE, (elapsed * STORY_SPINE.size / 90).coerceAtMost(STORY_SPINE.lastIndex)) },
        ) { t, s ->
            transcript = t
            spoken = s
            phase = 2
        }
        else -> SpeechSummary(
            title = "Twoja opowieść",
            transcript = transcript, spokenSeconds = spoken,
            extra = {
                Text(
                    "Wplecione słowa: " + used.joinToString { (w, ok) -> (if (ok) "✓ " else "✗ ") + w },
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            askRating = true,
            onFinish = { _ ->
                onSave(
                    SpeakingResult(
                        System.currentTimeMillis(), "Opowieść", wordCount(transcript),
                        if (spoken > 0) wordCount(transcript) * 60 / spoken else 0,
                        countFillers(transcript).values.sum(), used.count { it.second }, words.size,
                    )
                )
            },
            onAgain = onAgain, onBack = onBack,
        )
    }
}

// ---------------------------------------------------------------------------
// 3. Jedno zdanie
// ---------------------------------------------------------------------------

@Composable
private fun OneSentence(onSave: (SpeakingResult) -> Unit, onAgain: () -> Unit, onBack: () -> Unit) {
    val story = remember { STORY_BANK.random() }
    var phase by remember { mutableIntStateOf(0) }
    var answer by remember { mutableStateOf("") }
    val voice = rememberVoiceInput { t -> answer = (answer + " " + t).trim() }

    when (phase) {
        0 -> StepScaffold(
            step = 0, header = "Jedno zdanie", title = story.title,
            instruction = "Przeczytaj historyjkę. Potem streścisz ją w JEDNYM zdaniu – najwyżej 20 słów, z najważniejszymi " +
                "informacjami.",
            onNext = { phase = 1 }, nextLabel = "Przeczytałem/am",
        ) { Text(story.text, style = MaterialTheme.typography.titleLarge.copy(lineHeight = 34.sp)) }
        1 -> {
            LaunchedEffect(Unit) { voice.autoStart() }
            StepScaffold(
                step = 0, header = "Jedno zdanie", title = "Streść w jednym zdaniu",
                instruction = "Powiedz albo wpisz jedno zdanie (do 20 słów): kto, co, gdzie – najważniejsze.",
                onNext = {
                    voice.stop()
                    phase = 2
                },
                nextLabel = "Sprawdź",
            ) {
                VoicePanel(voice, "🎤 Mów") {}
                OutlinedTextField(
                    value = answer, onValueChange = { answer = it }, minLines = 3,
                    label = { Text("Twoje zdanie (${wordCount(answer)} słów)") }, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        else -> {
            val facts = summaryFacts(answer, story)
            val words = wordCount(answer)
            SpeechSummary(
                title = "Jedno zdanie",
                transcript = answer, spokenSeconds = 0,
                extra = {
                    Text(
                        if (words <= 20) "✓ Długość: $words słów – zwięźle." else "✗ $words słów – spróbuj zmieścić się w 20.",
                        color = if (words <= 20) Palette.Good else Palette.Bad, style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        "Kluczowe informacje: ${facts.count { it.second }}/${facts.size}",
                        style = MaterialTheme.typography.titleMedium, color = Palette.Gold,
                    )
                    facts.forEach { (f, ok) -> Text((if (ok) "✓ " else "• ") + f, style = MaterialTheme.typography.bodyMedium) }
                    Text(
                        "Streszczenie nie musi mieć wszystkiego – ważne, by trafić w sedno.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                askRating = false,
                onFinish = { _ ->
                    onSave(
                        SpeakingResult(
                            System.currentTimeMillis(), "Jedno zdanie", words, 0, countFillers(answer).values.sum(),
                            facts.count { it.second } + if (words <= 20) 1 else 0, facts.size + 1,
                        )
                    )
                },
                onAgain = onAgain, onBack = onBack,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 4. Parafraza ze słuchu
// ---------------------------------------------------------------------------

@Composable
private fun Paraphrase(onSave: (SpeakingResult) -> Unit, onAgain: () -> Unit, onBack: () -> Unit) {
    val sentences = remember { STORY_BANK.flatMap { it.sentences }.shuffled().take(5) }
    val speaker = rememberSpeaker()
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    var index by remember { mutableIntStateOf(0) }
    var stage by remember { mutableIntStateOf(0) } // 0 słuchaj, 1 mów, 2 wynik zdania
    var showText by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf("") }
    val results = remember { mutableStateListOf<Boolean>() }
    val voice = rememberVoiceInput { t -> answer = (answer + " " + t).trim() }
    val sentence = sentences[index]
    val stems = remember(index) { keywordStems(sentence) }

    StepScaffold(
        step = 0, header = "Parafraza · zdanie ${index + 1} z ${sentences.size}",
        title = when (stage) {
            0 -> "Posłuchaj"
            1 -> "Powiedz to własnymi słowami"
            else -> "Porównaj"
        },
        instruction = when (stage) {
            0 -> "Lektor przeczyta zdanie raz. Słuchaj uważnie – nie zobaczysz go."
            1 -> "Przekaż sens innymi słowami. Nie musisz pamiętać wszystkiego dosłownie."
            else -> null
        },
        onNext = when (stage) {
            0 -> null
            1 -> { { voice.stop(); stage = 2 } }
            else -> {
                {
                    if (index < sentences.lastIndex) {
                        index++
                        stage = 0
                        answer = ""
                        showText = false
                    } else {
                        onSave(SpeakingResult(System.currentTimeMillis(), "Parafraza", 0, 0, 0, results.count { it }, sentences.size))
                        onBack()
                    }
                }
            }
        },
        nextLabel = when (stage) {
            1 -> "Sprawdź"
            else -> if (index < sentences.lastIndex) "Następne zdanie" else "Zakończ (${results.count { it }}/${sentences.size})"
        },
    ) {
        when (stage) {
            0 -> {
                Box(
                    Modifier.align(Alignment.CenterHorizontally).size(150.dp).clip(RoundedCornerShape(75.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) { Text("🔊", fontSize = 60.sp) }
                Spacer(Modifier.height(16.dp))
                if (showText) Text(sentence, style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = {
                        if (speaker.ready) speaker.say(sentence) else showText = true
                        stage = 1
                    },
                    enabled = speaker.ready || speaker.failed,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) { Text(if (speaker.ready) "▶  Odsłuchaj zdanie" else if (speaker.failed) "Pokaż zdanie (brak lektora)" else "Przygotowuję lektora…") }
            }
            1 -> {
                if (showText) {
                    LaunchedEffect(Unit) {
                        delay(5000)
                        showText = false
                    }
                    Text(sentence, style = MaterialTheme.typography.titleLarge)
                }
                VoicePanel(voice, "🎤 Mów") {}
                OutlinedTextField(
                    value = answer, onValueChange = { answer = it }, minLines = 3,
                    label = { Text("Twoja parafraza") }, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { stage = 2 }),
                )
            }
            else -> {
                val found = keywordsFound(answer, stems)
                val verbatim = isVerbatim(answer, sentence)
                val ok = !verbatim && stems.isNotEmpty() && found.size * 2 >= stems.size
                LaunchedEffect(index) { results.add(ok) }
                Text(
                    when {
                        verbatim -> "Prawie słowo w słowo – spróbuj następnym razem własnymi słowami."
                        ok -> "✓ Sens zachowany: ${found.size}/${stems.size} kluczowych słów."
                        else -> "✗ Umknęła część sensu: ${found.size}/${stems.size} kluczowych słów."
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (ok) Palette.Good else Palette.Bad,
                )
                SectionCard("Oryginał") { Text(sentence, style = MaterialTheme.typography.bodyLarge) }
                SectionCard("Ty") { Text(answer.ifBlank { "—" }, style = MaterialTheme.typography.bodyLarge) }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Zła nazwa (także jako ćwiczenie przerywnikowe)
// ---------------------------------------------------------------------------

@Composable
fun WrongNameExercise(onDone: (ExerciseResult) -> Unit) {
    val things = remember { THINGS.shuffled() }
    var index by remember { mutableIntStateOf(0) }
    var left by remember { mutableIntStateOf(45) }
    var running by remember { mutableStateOf(false) }
    var valid by remember { mutableIntStateOf(0) }
    var mistakes by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("") }
    var input by remember { mutableStateOf("") }
    val used = remember { mutableStateListOf<String>() }
    val thing = things[index % things.size]
    val finished = left == 0

    fun judge(raw: String) {
        if (!running) return
        val w = raw.trim().split(Regex("\\s+")).firstOrNull { normalizeWord(it).length >= 2 } ?: return
        val n = normalizeWord(w)
        when {
            gradeAnswer(w, listOf(stemOf(thing.name))) -> {
                mistakes++
                message = "„$w” – to prawdziwa nazwa! Powiedz coś innego."
            }
            n in used -> {
                mistakes++
                message = "„$w” – już było."
            }
            else -> {
                used += n
                valid++
                message = "✓ $w"
                index++
            }
        }
    }

    val voice = rememberVoiceInput { judge(it) }

    LaunchedEffect(running) {
        if (running) {
            if (voice.voiceMode) voice.start()
            while (left > 0) {
                delay(1000)
                left--
            }
            running = false
            voice.stop()
        }
    }

    StepScaffold(
        step = exStep(), header = exHeader(), title = Exercise.WRONGNAME.title,
        instruction = dontRehearse() + "Pokażę przedmioty. Powiedz na głos DOWOLNĄ nazwę, byle NIEWŁAŚCIWĄ – np. przy 🍎 " +
            "„parasol”. Nie powtarzaj słów i nie wpadaj w schemat (same owoce, same kolory).",
        onNext = {
            onDone(
                ExerciseResult(
                    "WRONGNAME", Exercise.WRONGNAME.title, minOf(valid, 20), 20,
                    "złe nazwy: $valid, wpadki: $mistakes",
                )
            )
        },
        nextEnabled = finished,
    ) {
        Text("$left s · nazw: $valid · wpadek: $mistakes", style = MaterialTheme.typography.titleMedium)
        Box(Modifier.fillMaxWidth().height(170.dp), contentAlignment = Alignment.Center) {
            Text(if (running || finished) thing.emoji else "🙃", fontSize = 110.sp)
        }
        if (message.isNotEmpty()) {
            Text(message, style = MaterialTheme.typography.titleMedium,
                color = if (message.startsWith("✓")) Palette.Good else Palette.Bad)
        }
        if (!running && !finished) {
            Button(onClick = {
                if (voice.voiceMode && !voice.hasMic) voice.start() else running = true
            }, modifier = Modifier.fillMaxWidth().height(60.dp)) { Text("▶  Start (45 s)", fontSize = 18.sp) }
        }
        if (running) {
            if (voice.voiceMode) {
                Text(if (voice.hearing) "🎤 Słucham…" else "🎤 …", color = MaterialTheme.colorScheme.secondary)
            }
            OutlinedTextField(
                value = input, onValueChange = { input = it.replace("\n", "") },
                label = { Text(if (voice.voiceMode) "Albo wpisz" else "Zła nazwa") }, singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    judge(input)
                    input = ""
                }),
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = { index++ }) { Text("Pomiń przedmiot") }
        }
    }
}

// ---------------------------------------------------------------------------
// 5. Wyjaśnij komuś (uczenie innych utrwala)
// ---------------------------------------------------------------------------

@Composable
private fun TeachBack(onSave: (SpeakingResult) -> Unit, onAgain: () -> Unit, onBack: () -> Unit) {
    val story = remember { STORY_BANK.random() }
    var phase by remember { mutableIntStateOf(0) }
    var transcript by remember { mutableStateOf("") }
    var spoken by remember { mutableIntStateOf(0) }

    when (phase) {
        0 -> StepScaffold(
            step = 0, header = "Wyjaśnij komuś", title = story.title,
            instruction = "Przeczytaj uważnie. Za chwilę opowiesz to bez kartki komuś, kto nic o tym nie wie – np. " +
                "wnukowi albo sąsiadce. Uczenie innych to jeden z najlepszych sposobów zapamiętywania.",
            onNext = { phase = 1 }, nextLabel = "Przeczytałem/am",
        ) { Text(story.text, style = MaterialTheme.typography.titleLarge.copy(lineHeight = 34.sp)) }
        1 -> TimedSpeech(
            header = "Wyjaśnij komuś", title = "Opowiedz własnymi słowami", seconds = 75,
            hint = {
                Text(
                    "Mów prosto, jak do dziecka: kto, gdzie, co się stało, jak się skończyło. Dodaj szczegóły, które pamiętasz.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
        ) { t, s ->
            transcript = t
            spoken = s
            phase = 2
        }
        else -> {
            val facts = summaryFacts(transcript, story)
            SpeechSummary(
                title = "Twoje wyjaśnienie",
                transcript = transcript, spokenSeconds = spoken,
                extra = {
                    Text("Przekazane szczegóły: ${facts.count { it.second }}/${facts.size}", style = MaterialTheme.typography.titleMedium, color = Palette.Gold)
                    facts.forEach { (f, ok) -> Text((if (ok) "✓ " else "• ") + f, style = MaterialTheme.typography.bodyMedium) }
                },
                askRating = true,
                onFinish = { _ ->
                    onSave(
                        SpeakingResult(
                            System.currentTimeMillis(), "Wyjaśnij komuś", wordCount(transcript),
                            if (spoken > 0) wordCount(transcript) * 60 / spoken else 0,
                            countFillers(transcript).values.sum(), facts.count { it.second }, facts.size,
                        )
                    )
                },
                onAgain = onAgain, onBack = onBack,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 6. Nietypowe zastosowania (myślenie rozbieżne)
// ---------------------------------------------------------------------------

@Composable
private fun AlternativeUses(onSave: (SpeakingResult) -> Unit, onAgain: () -> Unit, onBack: () -> Unit) {
    val thing = remember { THINGS.random() }
    var phase by remember { mutableIntStateOf(0) }
    var ideas by remember { mutableIntStateOf(0) }
    var transcript by remember { mutableStateOf("") }
    var spoken by remember { mutableIntStateOf(0) }

    when (phase) {
        0 -> StepScaffold(
            step = 0, header = "Nietypowe zastosowania", title = "${thing.emoji} ${thing.name.replaceFirstChar { it.uppercase() }}",
            instruction = "Przez minutę wymyślaj na głos, do czego JESZCZE może służyć ten przedmiot – im dziwniej, tym lepiej " +
                "(latarka: wałek do ciasta, miecz świetlny dla wróżek…). Po każdym pomyśle dotknij „+1”.",
            onNext = { phase = 1 }, nextLabel = "Zaczynam",
        ) { Text(thing.emoji, fontSize = 110.sp, modifier = Modifier.align(Alignment.CenterHorizontally)) }
        1 -> TimedSpeech(
            header = "Nietypowe zastosowania", title = "${thing.emoji} ${thing.name}", seconds = 60,
            hint = {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Pomysłów: $ideas", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    Button(onClick = { ideas++ }, modifier = Modifier.height(64.dp)) { Text("+1", fontSize = 26.sp) }
                }
            },
        ) { t, s ->
            transcript = t
            spoken = s
            phase = 2
        }
        else -> SpeechSummary(
            title = "Nietypowe zastosowania: ${thing.name}",
            transcript = transcript, spokenSeconds = spoken,
            extra = {
                Text("Pomysłów: $ideas", style = MaterialTheme.typography.headlineSmall, color = Palette.Gold)
                Text(
                    "Dobry wynik to 8–10 pomysłów na minutę. Liczy się ilość i różnorodność – nie oceniaj pomysłów w trakcie.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            askRating = false,
            onFinish = { _ ->
                onSave(
                    SpeakingResult(
                        System.currentTimeMillis(), "Zastosowania", wordCount(transcript),
                        if (spoken > 0) wordCount(transcript) * 60 / spoken else 0,
                        countFillers(transcript).values.sum(), minOf(ideas, 10), 10,
                    )
                )
            },
            onAgain = onAgain, onBack = onBack,
        )
    }
}

// ---------------------------------------------------------------------------
// 7. Wspomnienia (pamięć autobiograficzna)
// ---------------------------------------------------------------------------

private val MEMORY_PROMPTS = listOf(
    "Opowiedz o swoim pierwszym dniu w szkole albo w pierwszej pracy.",
    "Jaki był najpiękniejszy dzień wakacji, jaki pamiętasz? Gdzie, z kim, co jedliście?",
    "Opisz mieszkanie albo dom, w którym dorastałeś/aś – pokój po pokoju.",
    "Kto był dla Ciebie ważnym nauczycielem w życiu i czego Cię nauczył?",
    "Opowiedz o przyjacielu z dzieciństwa. Co razem robiliście?",
    "Jaka była najtrudniejsza decyzja, którą podjąłeś/podjęłaś, i co z niej wynikło?",
    "Opisz ulubioną potrawę z domu rodzinnego: kto ją robił, jak pachniała, przy jakiej okazji.",
    "Jakiej umiejętności nauczyłeś/aś się, z której jesteś dumny/a? Jak to było?",
    "Opowiedz o podróży, która zapadła Ci w pamięć.",
    "Jakie święto lub uroczystość wspominasz najcieplej? Opisz ten dzień.",
    "Co robiłeś/aś w wolnym czasie, gdy miałeś/aś kilkanaście lat?",
    "Jaką lekcję życiową uważasz za najważniejszą i skąd się wzięła?",
    "Opowiedz o zwierzęciu, które było ważne w Twoim życiu.",
    "Opisz zwykły dzień sprzed 20 lat – od rana do wieczora.",
    "Jaka piosenka lub film przypomina Ci ważny moment? Opowiedz o nim.",
)

@Composable
private fun Memories(onSave: (SpeakingResult) -> Unit, onAgain: () -> Unit, onBack: () -> Unit) {
    var prompt by remember { mutableStateOf(MEMORY_PROMPTS.random()) }
    var phase by remember { mutableIntStateOf(0) }
    var transcript by remember { mutableStateOf("") }
    var spoken by remember { mutableIntStateOf(0) }

    when (phase) {
        0 -> StepScaffold(
            step = 0, header = "Wspomnienia", title = prompt,
            instruction = "Przez chwilę przypomnij sobie tę sytuację: miejsce, ludzi, kolory, dźwięki, zapachy. Potem opowiedz ją " +
                "na głos ze szczegółami. Przywoływanie wspomnień ćwiczy pamięć epizodyczną i mowę.",
            onNext = { phase = 1 }, nextLabel = "Opowiadam",
        ) {
            TextButton(onClick = { prompt = MEMORY_PROMPTS.filter { it != prompt }.random() }) { Text("Inne pytanie") }
        }
        1 -> TimedSpeech(
            header = "Wspomnienia", title = prompt, seconds = 90,
            hint = { Text("Kto? Gdzie? Kiedy? Co widziałeś/aś, słyszałeś/aś, czułeś/aś?", style = MaterialTheme.typography.bodyLarge) },
        ) { t, s ->
            transcript = t
            spoken = s
            phase = 2
        }
        else -> SpeechSummary(
            title = "Twoje wspomnienie",
            transcript = transcript, spokenSeconds = spoken,
            extra = {},
            askRating = true,
            onFinish = { rating ->
                onSave(
                    SpeakingResult(
                        System.currentTimeMillis(), "Wspomnienia", wordCount(transcript),
                        if (spoken > 0) wordCount(transcript) * 60 / spoken else 0,
                        countFillers(transcript).values.sum(), rating, 5,
                    )
                )
            },
            onAgain = onAgain, onBack = onBack,
        )
    }
}

// ---------------------------------------------------------------------------
// Droga w myślach
// ---------------------------------------------------------------------------

private val ROUTE_PROMPTS = listOf(
    "Z domu do najbliższej apteki", "Z domu do ulubionej kawiarni lub restauracji", "Z domu na dworzec albo przystanek autobusowy",
    "Z domu do sklepu, w którym robisz zakupy", "Z domu do przychodni", "Z domu do najbliższego parku",
    "Z domu do kogoś z rodziny lub przyjaciół", "Droga do szkoły, do której chodziłeś/aś w dzieciństwie",
    "Z domu na pocztę lub do paczkomatu", "Z domu do miejsca, w którym najchętniej spacerujesz",
)

@Composable
private fun RouteInMind(onSave: (SpeakingResult) -> Unit, onAgain: () -> Unit, onBack: () -> Unit) {
    var prompt by remember { mutableStateOf(ROUTE_PROMPTS.random()) }
    var phase by remember { mutableIntStateOf(0) }
    var transcript by remember { mutableStateOf("") }
    var spoken by remember { mutableIntStateOf(0) }

    when (phase) {
        0 -> StepScaffold(
            step = 0, header = "Droga w myślach", title = prompt,
            instruction = "Zobacz drogę w wyobraźni, zanim zaczniesz mówić. Potem opowiedz ją na głos krok po kroku: nazwy ulic, skręty, " +
                "przystanki, sklepy i budynki po drodze. To ćwiczy pamięć przestrzenną. Na koniec możesz sprawdzić trasę na mapie.",
            onNext = { phase = 1 }, nextLabel = "Opowiadam",
        ) {
            TextButton(onClick = { prompt = ROUTE_PROMPTS.filter { it != prompt }.random() }) { Text("Inny cel") }
        }
        1 -> TimedSpeech(
            header = "Droga w myślach", title = prompt, seconds = 90,
            hint = { Text("Od drzwi: w którą stronę? Jaka ulica? Co mijasz po lewej i po prawej?", style = MaterialTheme.typography.bodyLarge) },
        ) { t, s ->
            transcript = t
            spoken = s
            phase = 2
        }
        else -> SpeechSummary(
            title = "Twoja droga",
            transcript = transcript, spokenSeconds = spoken,
            extra = {},
            askRating = true,
            onFinish = { rating ->
                onSave(
                    SpeakingResult(
                        System.currentTimeMillis(), "Droga w myślach", wordCount(transcript),
                        if (spoken > 0) wordCount(transcript) * 60 / spoken else 0,
                        countFillers(transcript).values.sum(), rating, 5,
                    )
                )
            },
            onAgain = onAgain, onBack = onBack,
        )
    }
}
