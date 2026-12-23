package pl.kognitest

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

// ===========================================================================
// Dział „Uważność i skupienie”
// ===========================================================================

private enum class MindMode {
    MENU, SCAN, SENSES, THOUGHTS, EATING, LISTENING, KINDNESS, BREATHS, THREE,
    OBJECT, BALLS, FOCUS, ACTIVITY, PLACE, TEST,
}

@Composable
fun MindfulScreen(storage: Storage, reviews: ReviewScheduler, onBack: () -> Unit) {
    val today = remember { LocalDate.now().toEpochDay() }
    var mode by remember { mutableStateOf(MindMode.MENU) }
    var run by remember { mutableIntStateOf(0) }
    var startedAt by remember { mutableLongStateOf(0L) }
    BackHandler { if (mode == MindMode.MENU) onBack() else mode = MindMode.MENU }

    fun open(m: MindMode) {
        startedAt = System.currentTimeMillis()
        mode = m
    }

    /** Dzień zalicza się po co najmniej minucie ćwiczenia ([always] – także krótsze, odhaczane czynności). */
    fun finish(always: Boolean = false) {
        val seconds = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
        storage.addPractice(seconds)
        if (always || seconds >= 60) storage.addMindfulDay(today)
        mode = MindMode.MENU
    }

    key(mode, run) {
        when (mode) {
            MindMode.MENU -> MindfulMenu(storage, reviews, today, onBack, ::open)
            MindMode.SCAN -> BodyScanScreen { finish() }
            MindMode.SENSES -> SensesScreen { finish() }
            MindMode.THOUGHTS -> ThoughtsScreen { finish() }
            MindMode.EATING -> GuidedScreen("Uważne jedzenie", EATING_SCRIPT) { finish() }
            MindMode.LISTENING -> GuidedScreen("Uważne słuchanie", LISTENING_SCRIPT) { finish() }
            MindMode.KINDNESS -> GuidedScreen("Życzliwość", KINDNESS_SCRIPT) { finish() }
            MindMode.BREATHS -> BreathCountScreen { finish() }
            MindMode.THREE -> GuidedScreen("Trzy minuty", THREE_MINUTES_SCRIPT) { completed ->
                if (completed) storage.markSlot(today, slotForHour(LocalTime.now().hour))
                finish()
            }
            MindMode.OBJECT -> ScoredExercise(onAgain = { run++ }, onDone = { finish() }) { ObjectExercise(it) }
            MindMode.BALLS -> ScoredExercise(onAgain = { run++ }, onDone = { finish() }) { done ->
                BallsExercise(
                    done, rounds = 5,
                    startLevel = remember { storage.rawString("ballsLevel")?.toIntOrNull() ?: 1 },
                    onLevel = { storage.putRaw("ballsLevel", "$it") },
                )
            }
            MindMode.FOCUS -> FocusScreen(storage) { finish() }
            MindMode.ACTIVITY -> ActivityScreen { done -> if (done) finish(always = true) else mode = MindMode.MENU }
            MindMode.PLACE -> PlaceAuditScreen(storage, today) { mode = MindMode.MENU }
            MindMode.TEST -> MindfulTestScreen(storage, today) { mode = MindMode.MENU }
        }
    }
}

/** Ćwiczenie z wynikiem uruchomione samodzielnie. */
@Composable
private fun ScoredExercise(onAgain: () -> Unit, onDone: () -> Unit, content: @Composable ((ExerciseResult) -> Unit) -> Unit) {
    var result by remember { mutableStateOf<ExerciseResult?>(null) }
    CompositionLocalProvider(LocalStandalone provides true) {
        val r = result
        if (r == null) content { result = it } else ExerciseResultView(r, onAgain = onAgain, onBack = onDone)
    }
}

@Composable
private fun MindfulMenu(storage: Storage, reviews: ReviewScheduler, today: Long, onBack: () -> Unit, open: (MindMode) -> Unit) {
    val days = remember { daysInWeek(storage.mindfulDays(), today) }
    val slots = remember { storage.slotsDone(today) }
    val tests = remember { storage.mindfulTests() }
    val audit = remember { storage.placeAudit() }
    val blocks = remember { storage.focusBlocks() }

    HubList(
        "🧘 Uważność i skupienie",
        "Uważność to zauważanie tego, co dzieje się teraz, bez oceniania. Gdy myśli odpłyną, po prostu wróć – właśnie to " +
            "wracanie jest treningiem. Mlodinow poleca ćwiczyć od 3 do 6 razy w tygodniu przez co najmniej miesiąc.",
        onBack,
    ) {
        SectionCard("Ten tydzień") {
            Text(
                "Dni z ćwiczeniem: $days (cel: $MINDFUL_WEEK_GOAL)" + if (days >= MINDFUL_WEEK_GOAL) " ✓" else "",
                style = MaterialTheme.typography.titleMedium,
            )
            LinearProgressIndicator(
                progress = { (days.toFloat() / MINDFUL_WEEK_GOAL).coerceAtMost(1f) }, modifier = Modifier.fillMaxWidth(),
            )
        }
        SectionCard("3 × 3 minuty") {
            Row(Modifier.fillMaxWidth()) {
                SLOT_NAMES.forEachIndexed { i, n ->
                    Text(
                        (if (i in slots) "✅ " else "⬜ ") + n, style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Button(onClick = { open(MindMode.THREE) }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("▶  Trzy minuty teraz") }
            if (reviews.hasNotifications) ReminderSettings(storage, reviews)
        }

        Text("Z lektorem", style = MaterialTheme.typography.titleMedium)
        HubCard("🧍", "Skan ciała", "Uwaga wędruje od stóp do głowy i z powrotem – 5, 10 lub 20 minut") { open(MindMode.SCAN) }
        HubCard("🖐️", "5‑4‑3‑2‑1", "Wzrok, słuch, dotyk, węch i smak – szybki powrót do „tu i teraz”") { open(MindMode.SENSES) }
        HubCard("💭", "Obserwowanie myśli", "Zauważ myśl, nazwij ją i puść – 5 minut") { open(MindMode.THOUGHTS) }
        HubCard("🍫", "Uważne jedzenie", "Jeden mały kawałek przez 5 minut") { open(MindMode.EATING) }
        HubCard("🎶", "Uważne słuchanie", "Dźwięki bliskie, dalekie i cisza między nimi – 5 minut") { open(MindMode.LISTENING) }
        HubCard("💛", "Życzliwość", "Dobre życzenia dla siebie i innych – 4–5 minut") { open(MindMode.KINDNESS) }
        HubCard("🔢", "Liczenie oddechów", "Licz oddechy do 10, po rozproszeniu zacznij od 1 – bez lektora") { open(MindMode.BREATHS) }

        Text("Trening uwagi", style = MaterialTheme.typography.titleMedium)
        HubCard("🔎", "Obserwacja przedmiotu", "Minuta patrzenia na prawdziwą rzecz, potem opis z pamięci") { open(MindMode.OBJECT) }
        HubCard("🔵", "Śledzenie kulek", "Pilnuj wzrokiem kilku kulek w tłumie takich samych") { open(MindMode.BALLS) }
        HubCard(
            "🎯", "Bloki skupienia",
            "Jedna czynność przez 10, 15 lub 25 minut, potem przerwa · propozycja: ${suggestedBlock(blocks)} min · ukończone: ${blocks.values.sum()}",
        ) { open(MindMode.FOCUS) }

        Text("Na co dzień", style = MaterialTheme.typography.titleMedium)
        HubCard("🍵", "Jedna czynność uważnie", "Zmywanie, spacer, herbata – z pełną uwagą") { open(MindMode.ACTIVITY) }
        HubCard(
            "🪑", "Moje miejsce do skupienia",
            if (monthlyDue(audit?.day, today)) "Przegląd raz w miesiącu: co pomaga, co przeszkadza – warto zrobić teraz"
            else "Do zmiany: ${audit?.change?.ifBlank { "nic nie zapisano" }}",
        ) { open(MindMode.PLACE) }
        HubCard(
            "📋", "Test uważności",
            if (monthlyDue(tests.lastOrNull()?.day, today)) "5 pytań raz w miesiącu – warto zrobić teraz"
            else "Ostatni wynik: ${tests.last().score} z 30",
        ) { open(MindMode.TEST) }
    }
}

@Composable
private fun ReminderSettings(storage: Storage, reviews: ReviewScheduler) {
    var hours by remember { mutableStateOf(storage.mindfulReminders()) }
    var message by remember { mutableStateOf("") }
    val ask = rememberNotificationPermission { granted ->
        message = if (granted) "" else "Bez zgody na powiadomienia przypomnienia się nie pojawią."
    }
    fun set(h: List<Int>) {
        hours = h
        storage.saveMindfulReminders(h)
        reviews.mindfulReminders(h)
    }
    CheckRow("🔔 Przypominaj trzy razy dziennie", hours.isNotEmpty()) { on ->
        set(if (on) listOf(8, 13, 20) else emptyList())
        if (on) ask()
    }
    if (hours.size == 3) {
        ChoiceRow("Rano", listOf(7, 8, 9), hours[0], { "$it:00" }) { set(listOf(it, hours[1], hours[2])) }
        ChoiceRow("W południe", listOf(12, 13, 14), hours[1], { "$it:00" }) { set(listOf(hours[0], it, hours[2])) }
        ChoiceRow("Wieczorem", listOf(19, 20, 21), hours[2], { "$it:00" }) { set(listOf(hours[0], hours[1], it)) }
    }
    if (message.isNotEmpty()) Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

private fun clock(seconds: Int) = "%d:%02d".format(seconds / 60, seconds % 60)

// ---------------------------------------------------------------------------
// Prowadzone ćwiczenie z lektorem
// ---------------------------------------------------------------------------

/** Lektor czyta kolejne wskazówki, po każdej jest cisza. [onDone] dostaje true, gdy ćwiczenie dobiegło końca. */
@Composable
private fun GuidedScreen(title: String, script: List<Cue>, onDone: (Boolean) -> Unit) {
    val speaker = rememberSpeaker()
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    KeepScreenOn()
    var index by remember { mutableIntStateOf(0) }
    var left by remember { mutableIntStateOf(script.first().seconds) }
    var running by remember { mutableStateOf(false) }
    var begun by remember { mutableStateOf(false) }
    val total = remember { script.sumOf { it.seconds } }
    val finished = index >= script.size
    val remaining = if (finished) 0 else left + script.drop(index + 1).sumOf { it.seconds }
    val loaded = speaker.ready || speaker.failed

    LaunchedEffect(running) {
        while (running && index < script.size) {
            if (left == script[index].seconds && speaker.ready) speaker.say(script[index].text)
            delay(1000)
            left--
            if (left <= 0) {
                index++
                left = script.getOrNull(index)?.seconds ?: 0
            }
        }
        running = false
    }

    StepScaffold(
        step = 0, header = "Uważność", title = title,
        instruction = if (begun) null else {
            "Potrwa ${plural((total + 30) / 60, "minutę", "minuty", "minut")}. Lektor będzie Cię prowadził, a między zdaniami jest cisza na ćwiczenie. " +
                "Gdy myśli odpłyną, zauważ to i wróć – bez złości na siebie." +
                if (speaker.failed) " Brak polskiego głosu lektora – wskazówki będą tylko na ekranie, więc nie zamykaj oczu." else ""
        },
        onNext = { onDone(finished) },
        nextLabel = if (finished) "Zakończ" else "Przerwij",
    ) {
        Text(
            if (finished) "✓" else clock(remaining), fontSize = 44.sp, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        LinearProgressIndicator(progress = { 1f - remaining.toFloat() / total }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(28.dp))
        if (begun) {
            Text(
                if (finished) "Gotowe. Zauważ, jak się teraz czujesz." else script[index].text,
                style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 36.sp), textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(28.dp))
        }
        if (!finished) {
            if (running) {
                OutlinedButton(onClick = { running = false }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Pauza") }
            } else {
                Button(
                    onClick = {
                        begun = true
                        running = true
                    },
                    enabled = loaded, modifier = Modifier.fillMaxWidth().height(60.dp),
                ) { Text(if (!loaded) "Przygotowuję lektora…" else if (begun) "Wznów" else "▶  Zaczynam", fontSize = 18.sp) }
            }
        }
    }
}

@Composable
private fun BodyScanScreen(onDone: () -> Unit) {
    var minutes by remember { mutableIntStateOf(0) }
    if (minutes > 0) {
        GuidedScreen("Skan ciała", remember { bodyScanScript(minutes) }) { onDone() }
        return
    }
    var choice by remember { mutableIntStateOf(5) }
    StepScaffold(
        step = 0, header = "Uważność", title = "Skan ciała",
        instruction = "Uwaga wędruje powoli od stóp do czubka głowy i z powrotem. Niczego nie zmieniasz, tylko zauważasz: ciepło, " +
            "napięcie, mrowienie albo brak wrażeń. Połóż się lub usiądź wygodnie.",
        onNext = { minutes = choice }, nextLabel = "Dalej",
    ) {
        ChoiceRow("Ile czasu?", listOf(5, 10, 20), choice, { "$it min" }) { choice = it }
    }
}

// ---------------------------------------------------------------------------
// 5-4-3-2-1
// ---------------------------------------------------------------------------

@Composable
private fun SensesScreen(onDone: () -> Unit) {
    val speaker = rememberSpeaker()
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    var step by remember { mutableIntStateOf(0) }
    var found by remember { mutableIntStateOf(0) }
    val s = SENSE_STEPS.getOrNull(step)
    LaunchedEffect(step, speaker.ready) { if (s != null && speaker.ready) speaker.say(s.what) }

    if (s == null) {
        StepScaffold(
            step = 0, header = "Uważność", title = "Jesteś tu i teraz",
            instruction = "To ćwiczenie możesz robić bez telefonu: w kolejce, przed rozmową albo gdy myśli gonią jedna drugą.",
            onNext = onDone, nextLabel = "Zakończ",
        ) {}
        return
    }
    StepScaffold(
        step = 0, header = "5‑4‑3‑2‑1", title = s.what,
        instruction = "Rozejrzyj się spokojnie. Każdą rzecz nazwij w myślach lub na głos i dotknij koła. ${s.hint}",
        onNext = onDone, nextLabel = "Przerwij", scrollable = false,
    ) {
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            OutlinedButton(
                onClick = {
                    found++
                    if (found >= s.count) {
                        step++
                        found = 0
                    }
                },
                modifier = Modifier.height(200.dp).widthIn(min = 200.dp),
            ) { Text("${s.emoji}\n${s.count - found}", fontSize = 48.sp, textAlign = TextAlign.Center, lineHeight = 60.sp) }
        }
    }
}

// ---------------------------------------------------------------------------
// Obserwowanie myśli
// ---------------------------------------------------------------------------

private val THOUGHT_KINDS = listOf("💗 uczucie", "🖼️ obraz", "💬 słowa")

@Composable
private fun ThoughtsScreen(onDone: () -> Unit) {
    val total = 300
    KeepScreenOn()
    var left by remember { mutableIntStateOf(total) }
    var running by remember { mutableStateOf(false) }
    val counts = remember { mutableStateMapOf<String, Int>() }
    var flash by remember { mutableStateOf("") }
    var taps by remember { mutableIntStateOf(0) }
    val finished = left == 0

    LaunchedEffect(running) {
        while (running && left > 0) {
            delay(1000)
            left--
        }
        running = false
    }
    LaunchedEffect(taps) {
        delay(2500)
        flash = ""
    }

    StepScaffold(
        step = 0, header = "Uważność", title = "Obserwowanie myśli",
        instruction = "Weź kilka spokojnych oddechów i pozwól myślom przychodzić. Gdy jakąś zauważysz, sprawdź, czym jest: uczuciem, " +
            "obrazem czy słowami. Dotknij przycisku i puść ją jak chmurę. Nie oceniaj i nie ciągnij jej dalej. Jeśli jakaś myśl " +
            "jest zbyt trudna, możesz w każdej chwili przerwać.",
        onNext = onDone, nextLabel = if (finished) "Zakończ" else "Przerwij",
    ) {
        Text(
            clock(left), fontSize = 44.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Text(
            flash.ifEmpty { " " }, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(12.dp))
        if (!running && !finished) {
            Button(onClick = { running = true }, modifier = Modifier.fillMaxWidth().height(60.dp)) { Text(if (left == total) "▶  Zaczynam (5 min)" else "Wznów") }
        }
        if (running) {
            THOUGHT_KINDS.forEach { k ->
                OutlinedButton(
                    onClick = {
                        counts[k] = (counts[k] ?: 0) + 1
                        flash = "zauważona… i płynie dalej"
                        taps++
                    },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).height(64.dp),
                ) { Text(k, fontSize = 20.sp) }
            }
        }
        if (finished) {
            Text("Zauważone myśli: ${counts.values.sum()}", style = MaterialTheme.typography.titleLarge)
            THOUGHT_KINDS.forEach { Text("$it: ${counts[it] ?: 0}", style = MaterialTheme.typography.bodyLarge) }
            Text(
                "Nie ma dobrej ani złej liczby – liczy się samo zauważanie.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Obserwacja przedmiotu
// ---------------------------------------------------------------------------

@Composable
private fun ObjectExercise(onDone: (ExerciseResult) -> Unit) {
    var phase by remember { mutableIntStateOf(0) }
    var left by remember { mutableIntStateOf(60) }
    var running by remember { mutableStateOf(false) }
    val answers = remember { mutableStateListOf<Item>() }

    LaunchedEffect(running) {
        while (running && left > 0) {
            delay(1000)
            left--
        }
        if (running) {
            running = false
            phase = 1
        }
    }

    when (phase) {
        0 -> StepScaffold(
            step = 0, header = "Trening uwagi", title = "Obserwacja przedmiotu",
            instruction = "Weź do ręki zwykłą rzecz: klucz, kubek, długopis, owoc. Przez minutę oglądaj ją ze wszystkich stron, jak coś " +
                "widzianego po raz pierwszy: kształt, kolory, napisy, rysy, dotyk. Potem ją schowasz i opiszesz z pamięci.",
        ) {
            Text(
                clock(left), fontSize = 64.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(16.dp))
            if (!running) {
                Button(onClick = { running = true }, modifier = Modifier.fillMaxWidth().height(60.dp)) { Text("▶  Mam przedmiot – start", fontSize = 18.sp) }
            } else {
                Text(
                    when {
                        left > 45 -> "Kształt i wielkość…"
                        left > 30 -> "Kolory, światło i cień…"
                        left > 15 -> "Dotyk, ciężar, temperatura…"
                        else -> "Drobiazgi: napisy, rysy, plamki…"
                    },
                    style = MaterialTheme.typography.headlineSmall, modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
        1 -> StepScaffold(
            step = 0, header = "Trening uwagi", title = "Schowaj przedmiot",
            instruction = "Połóż go tak, żeby go nie widzieć. Za chwilę odpowiesz z pamięci na ${OBJECT_QUESTIONS.size} pytań.",
            onNext = { phase = 2 }, nextLabel = "Schowany – dalej",
        ) {}
        2 -> QuestionsScreen(
            OBJECT_QUESTIONS.map { Question(it, "", emptyList()) }, -4, "Opis z pamięci",
            "Opisz przedmiot tak dokładnie, jak potrafisz.",
        ) { o ->
            answers.addAll(o.items.map { it.copy(correct = false) })
            phase = 3
        }
        else -> StepScaffold(
            step = 0, header = "Trening uwagi", title = "Porównaj",
            instruction = "Weź przedmiot z powrotem. Zaznacz opisy, które się zgadzają – i zobacz, co umknęło.",
            onNext = {
                onDone(
                    ExerciseResult(
                        "OBJECT", "Obserwacja przedmiotu", answers.count { it.correct }, answers.size,
                        "Jutro spróbuj z tym samym przedmiotem – prawie zawsze znajdzie się coś nowego.",
                    )
                )
            },
            nextLabel = "Pokaż wynik",
        ) {
            answers.forEachIndexed { i, a ->
                Text(a.prompt, style = MaterialTheme.typography.titleSmall)
                CheckRow(a.answer.ifBlank { "(brak odpowiedzi)" }, a.correct) {
                    if (a.answer.isNotBlank()) answers[i] = a.copy(correct = it)
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Śledzenie kulek
// ---------------------------------------------------------------------------

private const val BALL_COUNT = 8

/** Każdą rundę: kulki błyskają (2,5 s) → ruszają się (8 s) → wskazujesz te, które błysnęły. */
@Composable
fun BallsExercise(onDone: (ExerciseResult) -> Unit, rounds: Int = 3, startLevel: Int = 1, onLevel: (Int) -> Unit = {}) {
    var round by remember { mutableIntStateOf(0) }
    var level by remember { mutableIntStateOf(startLevel.coerceIn(1, BALLS_MAX_LEVEL)) }
    var phase by remember { mutableIntStateOf(0) } // 0 start, 1 błysk, 2 ruch, 3 wskazywanie, 4 wynik rundy
    val targets = if (level >= 6) 4 else 3
    // zestaw rundy powstaje przy starcie i nie zmienia się, gdy poziom rośnie po rundzie
    var field by remember { mutableStateOf(BallField(BALL_COUNT, ballSpeed(level))) }
    var chosen by remember { mutableStateOf(setOf<Int>()) }
    var frame by remember { mutableIntStateOf(0) }
    val picked = remember { mutableStateListOf<Int>() }
    var hits by remember { mutableIntStateOf(0) }
    var asked by remember { mutableIntStateOf(0) }

    fun startRound() {
        field = BallField(BALL_COUNT, ballSpeed(level))
        chosen = (0 until BALL_COUNT).shuffled().take(targets).toSet()
        picked.clear()
        phase = 1
    }

    fun check() {
        val h = picked.count { it in chosen }
        hits += h
        asked += chosen.size
        level = nextBallLevel(level, h, chosen.size)
        onLevel(level)
        phase = 4
    }

    LaunchedEffect(phase) {
        if (phase == 1) {
            delay(2500)
            phase = 2
        } else if (phase == 2) {
            var last = 0L
            var elapsed = 0f
            while (elapsed < 8f) {
                withFrameNanos { t ->
                    val dt = if (last == 0L) 0f else ((t - last) / 1_000_000_000f).coerceAtMost(0.05f)
                    last = t
                    elapsed += dt
                    field.step(dt)
                    frame++
                }
            }
            phase = 3
        }
    }

    val idle = Palette.Blue
    val target = Palette.Gold
    val good = Palette.Good
    val bad = Palette.Bad
    val board = MaterialTheme.colorScheme.surfaceVariant

    StepScaffold(
        step = exStep(), header = exHeader(), title = "Śledzenie kulek – runda ${round + 1} z $rounds",
        instruction = dontRehearse() + "Kilka kulek zaświeci na złoto. Potem wszystkie są takie same i się ruszają. Patrz na środek i " +
            "pilnuj złotych kątem oka, a na końcu je wskaż.",
        onNext = when (phase) {
            0 -> ({ startRound() })
            3 -> ({ check() })
            4 -> ({
                if (round == rounds - 1) {
                    onDone(ExerciseResult("BALLS", Exercise.BALLS.title, hits, asked, "poziom: $level z $BALLS_MAX_LEVEL"))
                } else {
                    round++
                    startRound()
                }
            })
            else -> null
        },
        nextEnabled = phase != 3 || picked.size == chosen.size,
        nextLabel = when (phase) {
            0 -> "Start"
            3 -> "Sprawdź (${picked.size}/${chosen.size})"
            else -> if (round == rounds - 1) "Dalej" else "Następna runda"
        },
        scrollable = false,
        compact = phase > 0,
    ) {
        Text(
            when (phase) {
                1 -> "Zapamiętaj złote kulki"
                2 -> "Śledź je…"
                3 -> "Dotknij ${chosen.size} kulek, które były złote"
                4 -> "Trafione: ${picked.count { it in chosen }} z ${chosen.size}"
                else -> "Poziom $level"
            },
            style = MaterialTheme.typography.titleMedium, modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(8.dp))
        if (phase > 0) FitBoard {
        Canvas(
            Modifier.fillMaxWidth().aspectRatio(1f)
                .pointerInput(phase) {
                    if (phase == 3) {
                        detectTapGestures { p ->
                            val i = field.hit(p.x / size.width, p.y / size.height)
                            if (i >= 0) {
                                if (i in picked) picked.remove(i) else if (picked.size < chosen.size) picked.add(i)
                            }
                        }
                    }
                },
        ) {
            frame // odczyt stanu: nowa klatka = nowe rysowanie
            drawRoundRect(board, cornerRadius = CornerRadius(20.dp.toPx()))
            val r = BallField.RADIUS * size.width
            for (i in 0 until BALL_COUNT) {
                val c = Offset(field.x[i] * size.width, field.y[i] * size.height)
                val color = when {
                    phase == 1 && i in chosen -> target
                    phase == 4 && i in chosen -> if (i in picked) good else target
                    phase == 4 && i in picked -> bad
                    else -> idle
                }
                drawCircle(color, r, c)
                if (phase >= 3 && i in picked) drawCircle(Palette.Text, r, c, style = Stroke(4.dp.toPx()))
            }
        }
        }
    }
}

// ---------------------------------------------------------------------------
// Rosnące bloki skupienia + dziennik rozproszeń
// ---------------------------------------------------------------------------

private val DISTRACTIONS = listOf("📱 telefon", "💭 myśli", "🔊 hałas", "👤 ktoś mi przerwał", "😴 zmęczenie", "🍪 głód / pragnienie")

/** Odliczanie według zegara, więc nie rozjeżdża się przy dłuższych blokach. */
@Composable
private fun CountdownEffect(running: Boolean, phase: Int, left: Int, onTick: (Int) -> Unit) {
    LaunchedEffect(running, phase) {
        if (!running) return@LaunchedEffect
        val end = System.currentTimeMillis() + left * 1000L
        while (true) {
            delay(250)
            val rest = ((end - System.currentTimeMillis() + 999) / 1000).toInt().coerceAtLeast(0)
            onTick(rest)
            if (rest == 0) break
        }
    }
}

@Composable
private fun FocusScreen(storage: Storage, onDone: () -> Unit) {
    var doneBlocks by remember { mutableStateOf(storage.focusBlocks()) }
    var minutes by remember { mutableIntStateOf(suggestedBlock(doneBlocks)) }
    var task by remember { mutableStateOf("") }
    var phase by remember { mutableIntStateOf(0) } // 0 wybór, 1 praca, 2 przerwa, 3 koniec
    var left by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    val log = remember { mutableStateMapOf<String, Int>() }
    val totals = remember {
        runCatching {
            val o = JSONObject(storage.rawString("distractions") ?: "{}")
            o.keys().asSequence().associateWith { o.getInt(it) }
        }.getOrDefault(emptyMap())
    }

    fun saveLog() {
        if (log.isEmpty()) return
        val o = runCatching { JSONObject(storage.rawString("distractions") ?: "{}") }.getOrDefault(JSONObject())
        log.forEach { (k, v) -> o.put(k, o.optInt(k, 0) + v) }
        storage.putRaw("distractions", o.toString())
        log.clear()
    }

    CountdownEffect(running, phase, left) { rest ->
        left = rest
        if (rest == 0) {
            running = false
            if (phase == 1) {
                saveLog()
                storage.addFocusBlock(minutes)
                doneBlocks = storage.focusBlocks()
                left = breakFor(minutes) * 60
                phase = 2
                running = true
            } else {
                phase = 3
            }
        }
    }

    when (phase) {
        0 -> StepScaffold(
            step = 0, header = "Skupienie", title = "Blok skupienia",
            instruction = "Wybierz jedną czynność i rób TYLKO ją. Telefon odłóż ekranem do dołu, wyłącz powiadomienia. Zacznij od 10 minut; " +
                "po trzech ukończonych blokach aplikacja zaproponuje dłuższy. Po bloku jest krótka przerwa.",
            onNext = {
                left = minutes * 60
                phase = 1
                running = true
            },
            nextLabel = "Start",
        ) {
            ChoiceRow("Długość bloku", FOCUS_BLOCKS, minutes, { "$it min" }) { minutes = it }
            Text(
                "Przerwa po bloku: ${breakFor(minutes)} min · ukończone: " + FOCUS_BLOCKS.joinToString { "$it min – ${doneBlocks[it] ?: 0}×" },
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                task, { task = it.replace("\n", "") }, label = { Text("Co będę robić? (opcjonalnie)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (totals.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Dotąd rozpraszało najczęściej: " + totals.entries.sortedByDescending { it.value }.take(3).joinToString { "${it.key} (${it.value})" },
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        1 -> StepScaffold(
            step = 0, header = "Skupienie", title = task.ifBlank { "Jedna czynność" }, instruction = null,
            onNext = {
                saveLog()
                onDone()
            },
            nextLabel = "Zakończ wcześniej",
        ) {
            KeepScreenOn()
            Text(
                clock(left), fontSize = 64.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            LinearProgressIndicator(progress = { 1f - left / (minutes * 60f) }, modifier = Modifier.fillMaxWidth())
            TextButton(onClick = { running = !running }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(if (running) "Pauza" else "Wznów") }
            Spacer(Modifier.height(8.dp))
            Text("Uwaga uciekła? Dotknij, co ją odciągnęło, i wróć do zadania:", style = MaterialTheme.typography.titleSmall)
            DISTRACTIONS.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { d ->
                        OutlinedButton(
                            onClick = { log[d] = (log[d] ?: 0) + 1 },
                            modifier = Modifier.weight(1f).padding(vertical = 2.dp),
                        ) { Text(d + (log[d]?.let { " ×$it" } ?: "")) }
                    }
                }
            }
        }
        2 -> StepScaffold(
            step = 0, header = "Skupienie", title = "Blok ukończony – przerwa",
            instruction = "Wstań, rozciągnij się, napij się wody i popatrz w dal. Nie sięgaj po telefon – niech głowa naprawdę odpocznie.",
            onNext = onDone, nextLabel = "Zakończ",
        ) {
            Text(
                clock(left), fontSize = 64.sp, fontWeight = FontWeight.Bold, color = Palette.Good,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        else -> StepScaffold(
            step = 0, header = "Skupienie", title = "Przerwa skończona",
            instruction = "Możesz zacząć kolejny blok albo na dziś skończyć.",
            onNext = { phase = 0 }, nextLabel = "Kolejny blok",
        ) {
            OutlinedButton(onClick = onDone, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Na dziś wystarczy") }
        }
    }
}

// ---------------------------------------------------------------------------
// Na co dzień: jedna czynność, miejsce, test uważności
// ---------------------------------------------------------------------------

@Composable
private fun ActivityScreen(onDone: (Boolean) -> Unit) {
    var activity by remember { mutableStateOf(MINDFUL_ACTIVITIES.random()) }
    StepScaffold(
        step = 0, header = "Na co dzień", title = "Jedna czynność uważnie",
        instruction = "Zrób tę czynność bez telefonu, radia i pośpiechu. Gdy myśli odpłyną, wróć do tego, co czują dłonie, i do dźwięków.",
        onNext = { onDone(true) }, nextLabel = "✓ Zrobione",
    ) {
        Text(activity, style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 34.sp))
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = { activity = MINDFUL_ACTIVITIES.filter { it != activity }.random() }) { Text("Wylosuj inną") }
        TextButton(onClick = { onDone(false) }) { Text("Wróć bez zapisywania") }
    }
}

@Composable
private fun PlaceAuditScreen(storage: Storage, today: Long, onDone: () -> Unit) {
    val last = remember { storage.placeAudit() }
    val helps = remember { mutableStateListOf<String>().also { it.addAll(last?.helps.orEmpty()) } }
    val hinders = remember { mutableStateListOf<String>().also { it.addAll(last?.hinders.orEmpty()) } }
    var change by remember { mutableStateOf("") }

    StepScaffold(
        step = 0, header = "Raz w miesiącu", title = "Moje miejsce do skupienia",
        instruction = "Usiądź tam, gdzie zwykle ćwiczysz albo pracujesz, i rozejrzyj się. Zaznacz, jak jest naprawdę, i wybierz JEDNĄ drobną zmianę.",
        onNext = {
            storage.savePlaceAudit(PlaceAudit(today, helps.toSet(), hinders.toSet(), change.trim().ifBlank { last?.change.orEmpty() }))
            onDone()
        },
        nextLabel = "Zapisz",
    ) {
        if (!last?.change.isNullOrBlank()) {
            InstructionCard("Ostatnio do zmiany: „${last?.change}”. Udało się?")
            Spacer(Modifier.height(8.dp))
        }
        SectionCard("Co mi tu pomaga") {
            PLACE_HELPS.forEach { p -> CheckRow(p, p in helps) { if (it) helps.add(p) else helps.remove(p) } }
        }
        Spacer(Modifier.height(10.dp))
        SectionCard("Co mi tu przeszkadza") {
            PLACE_HINDERS.forEach { p -> CheckRow(p, p in hinders) { if (it) hinders.add(p) else hinders.remove(p) } }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            change, { change = it.replace("\n", "").take(120) }, label = { Text("Jedna zmiana na ten miesiąc") },
            placeholder = { Text("np. telefon zostaje w kuchni") }, modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MindfulTestScreen(storage: Storage, today: Long, onDone: () -> Unit) {
    val answers = remember { mutableStateListOf(0, 0, 0, 0, 0) }
    var history by remember { mutableStateOf(storage.mindfulTests()) }
    var saved by remember { mutableStateOf(false) }

    if (saved) {
        val score = answers.sum()
        val previous = history.dropLast(1).lastOrNull()
        StepScaffold(
            step = 0, header = "Test uważności", title = "Wynik: $score z 30",
            instruction = "Im więcej punktów, tym częściej jesteś „tu i teraz”. To krótka ankieta, a nie badanie – porównuj wynik tylko ze sobą, raz w miesiącu.",
            onNext = onDone, nextLabel = "Wróć",
        ) {
            if (previous != null) {
                Text("Poprzednio: ${previous.score}", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                ScoreChart(history.map { (it.score - 5) / 25f }, Modifier.fillMaxWidth().height(90.dp))
            }
        }
        return
    }
    StepScaffold(
        step = 0, header = "Raz w miesiącu", title = "Test uważności",
        instruction = "Jak często Ci się to zdarza? 1 – prawie zawsze, 2 – bardzo często, 3 – dość często, 4 – dość rzadko, " +
            "5 – bardzo rzadko, 6 – prawie nigdy.",
        onNext = {
            storage.saveMindfulTest(DatedScore(today, answers.sum()))
            history = storage.mindfulTests()
            saved = true
        },
        nextEnabled = answers.all { it > 0 }, nextLabel = "Pokaż wynik",
    ) {
        MINDFUL_STATEMENTS.forEachIndexed { i, s ->
            ChoiceRow("${i + 1}. $s", listOf(1, 2, 3, 4, 5, 6), answers[i], { "$it" }) { answers[i] = it }
            Spacer(Modifier.height(16.dp))
        }
    }
}
