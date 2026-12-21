package pl.kognitest

import androidx.compose.foundation.layout.IntrinsicSize

import androidx.compose.foundation.layout.fillMaxHeight

import androidx.compose.foundation.layout.heightIn

import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val GOOD = Palette.Good

private fun hoursLabel(h: Int) = when (h) {
    0 -> "Wył."
    24 -> "Jutro"
    SERIES -> "Seria"
    else -> "$h h"
}

private fun timeLabel(ts: Long) = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))

/** „dziś 18:30”, „jutro 9:15”, „12.12 9:15”. */
private fun whenLabel(ts: Long): String {
    val day = java.time.Instant.ofEpochMilli(ts).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    val today = java.time.LocalDate.now()
    val prefix = when (day) {
        today -> "dziś"
        today.plusDays(1) -> "jutro"
        else -> SimpleDateFormat("dd.MM", Locale.getDefault()).format(Date(ts))
    }
    return "$prefix ${timeLabel(ts)}"
}

// ---------------------------------------------------------------------------
// Ekran główny
// ---------------------------------------------------------------------------

private fun greeting(): String {
    val h = java.time.LocalTime.now().hour
    return if (h in 5..17) "Dzień dobry" else "Dobry wieczór"
}

@Composable
fun HomeScreen(
    storage: Storage,
    onStart: (Settings) -> Unit,
    onHistory: () -> Unit,
    onDelayed: (Session, Int) -> Unit,
    onSettings: () -> Unit,
    onWarmup: () -> Unit,
    onContest: () -> Unit,
    onReading: () -> Unit,
    onMyList: () -> Unit,
    onSpeaking: () -> Unit,
    onPuzzles: () -> Unit,
    onBody: () -> Unit,
    onStats: () -> Unit,
    onJournal: () -> Unit = {},
    onKnowledge: () -> Unit = {},
    onControl: () -> Unit = {},
    onMindful: () -> Unit = {},
) {
    val sessions = remember { storage.load() }
    val settings = remember { storage.settings() }
    val streak = remember(sessions) { streakDays(sessions) }
    val now = remember { System.currentTimeMillis() }
    val due = sessions.firstNotNullOfOrNull { s -> s.dueReviewIndex(now).takeIf { it >= 0 }?.let { s to it } }
    val upcoming = sessions.mapNotNull { s -> s.nextPendingReview?.takeIf { it.dueAt > now } }.minByOrNull { it.dueAt }
    val next = remember { nextContent(settings.contents, sessions.firstOrNull()?.content) }
    val levels = remember { Content.entries.associateWith { storage.level(it) } }
    var showTips by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting(), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.secondary)
                Text("Trening pamięci", style = MaterialTheme.typography.headlineMedium)
            }
            IconButton(onClick = onSettings) {
                Icon(
                    Icons.Outlined.Settings, contentDescription = "Ustawienia",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(28.dp),
                )
            }
        }

        if (due != null) {
            val (dueSession, dueIndex) = due
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier.fillMaxWidth().clickable { onDelayed(dueSession, dueIndex) },
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("⏰", fontSize = 30.sp, modifier = Modifier.padding(end = 12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Czeka powtórka" + if (dueSession.reviews.size > 1) " ${dueIndex + 1} z ${dueSession.reviews.size}" else "",
                            style = MaterialTheme.typography.titleMedium, color = Palette.Gold,
                        )
                        Text(
                            "${dueSession.title} z ${dueSession.dateLabel()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text("›", fontSize = 32.sp, color = Palette.Gold)
                }
            }
        }

        JournalDueCard(storage, onJournal)
        if (remember { controlDue(storage, sessions.size) }) ControlDueCard(onControl)

        // ---- seria i wykres ----
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (sessions.isEmpty()) {
                    Text("Pierwszy trening przed Tobą", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Zapamiętasz materiał, wykonasz krótkie ćwiczenie odciągające uwagę, a potem sprawdzisz, ile pamiętasz.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Row(Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text("Seria", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                            Text(
                                "🔥 " + plural(streak, "dzień", "dni", "dni"),
                                fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Palette.Gold,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Ostatnio", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                            Text(
                                "${sessions.first().score}/${sessions.first().total}",
                                fontSize = 26.sp, fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    ScoreChart(sessions.reversed().map { it.ratio }, Modifier.fillMaxWidth().height(64.dp))
                }
            }
        }

        // ---- start ----
        Button(
            onClick = { onStart(settings) },
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().height(84.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("▶  Rozpocznij trening", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Teraz: ${next.emoji} ${next.label}" +
                        if (settings.adaptive) " · poziom ${levels.getValue(next)}" else "",
                    fontSize = 14.sp,
                )
            }
        }

        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeTile("✨", "Rozgrzewka", onWarmup, Modifier.weight(1f))
            HomeTile("🏆", "Zawody", onContest, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeTile("📖", "Czytanie", onReading, Modifier.weight(1f))
            HomeTile("🛒", "Moja lista", onMyList, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeTile("🎤", "Mówienie", onSpeaking, Modifier.weight(1f))
            HomeTile("🧩", "Łamigłówki", onPuzzles, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeTile("🌬️", "Oddech i ruch", onBody, Modifier.weight(1f))
            HomeTile("📔", "Dziennik", onJournal, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeTile("📚", "Fiszki i quizy", onKnowledge, Modifier.weight(1f))
            HomeTile("🩺", "Test kontrolny", onControl, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeTile("📊", "Statystyki", onStats, Modifier.weight(1f))
            HomeTile("🕘", "Historia", onHistory, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            HomeTile("🧘", "Uważność i skupienie", onMindful, Modifier.weight(1f))
        }

        DailyChallengeCard(storage)

        if (upcoming != null && due == null) {
            Text(
                "⏰ Najbliższa powtórka: ${whenLabel(upcoming.dueAt)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // ---- kafelki rodzajów ----
        Text("Twoje ćwiczenia pamięci", style = MaterialTheme.typography.titleMedium)
        Content.entries.filter { it in settings.contents && it.inRotation }.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { c ->
                    val isNext = c == next
                    Card(
                        modifier = Modifier.weight(1f).then(
                            if (isNext) Modifier.border(2.dp, Palette.Gold, MaterialTheme.shapes.medium) else Modifier
                        ),
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(c.emoji, fontSize = 28.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(c.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (settings.adaptive) "poziom ${levels.getValue(c)} z ${Levels.max(c)}" else "poziom ręczny",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        TextButton(onClick = onSettings) { Text("Zmień ćwiczenia i ustawienia") }

        OutlinedButton(onClick = onHistory, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("📊  Historia treningów")
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth().clickable { showTips = !showTips },
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("💡  Jak zapamiętywać skuteczniej", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text(if (showTips) "▲" else "▼", color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                if (showTips) {
                    Text(
                        "• Historyjka: połącz słowa w jedną zabawną scenę – sprawdza się też przy kolejności.\n" +
                            "• Wyobrażenie: zobacz rzecz – kolor, rozmiar, zapach. Im dziwniej, tym lepiej.\n" +
                            "• Pary: zlep oba elementy w jeden obraz (pani Anna z ogromnymi nożyczkami).\n" +
                            "• Plansza: opowiedz sobie trasę – w lewym górnym rogu klucz, pod nim…\n" +
                            "• Tekst i plan: wyłap konkrety – kto, gdzie, kiedy, ile, jakiego koloru.\n" +
                            "• Fakty: zapytaj „dlaczego?” – połączenie z tym, co wiesz, utrwala.\n" +
                            "• Sprawdzaj się zamiast czytać ponownie – samo przypominanie to najlepsza powtórka.\n" +
                            "• Ucz kogoś: wyjaśnienie innym zmusza do uporządkowania wiedzy.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Ustawienia
// ---------------------------------------------------------------------------

@Composable
fun SettingsScreen(
    storage: Storage,
    onBack: () -> Unit,
    onEditLoci: () -> Unit,
    onEditDigits: () -> Unit,
    onEditPegs: () -> Unit,
    onEditGsp: () -> Unit,
    onDrillGsp: () -> Unit,
    onEditDays: () -> Unit = {},
) {
    var settings by remember { mutableStateOf(storage.settings()) }
    var levelsVersion by remember { mutableIntStateOf(0) }
    var notifMessage by remember { mutableStateOf("") }
    BackHandler(onBack = onBack)

    fun update(s: Settings) {
        settings = s
        storage.saveSettings(s)
    }

    val askNotifications = rememberNotificationPermission { granted ->
        notifMessage = if (granted) "" else
            "Bez zgody na powiadomienia przypomnienie pojawi się tylko na ekranie głównym."
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz")
            }
            Text("Ustawienia", style = MaterialTheme.typography.headlineSmall)
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SectionCard("Co zapamiętujesz") {
                Content.entries.filter { it.inRotation }.forEach { c ->
                    CheckRow("${c.emoji}  ${c.label}", c in settings.contents) { on ->
                        val next = if (on) settings.contents + c else settings.contents - c
                        if (next.isNotEmpty()) update(settings.copy(contents = next))
                    }
                }
                Text(
                    "Przy kilku zaznaczonych kolejne treningi idą po kolei, na zmianę.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard("Poziom trudności") {
                CheckRow("Automatyczny – dopasowany do wyników", settings.adaptive) { update(settings.copy(adaptive = it)) }
                if (settings.adaptive) {
                    Text(
                        "Komplet poprawnych → poziom w górę, poniżej połowy → w dół.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val levels = remember(levelsVersion) { Content.entries.associateWith { storage.level(it) } }
                    Content.entries.filter { it in settings.contents && it.inRotation }.forEach { c ->
                        val lvl = levels.getValue(c)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("${c.emoji} ${c.label}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(
                                "$lvl/${Levels.max(c)} · ${Levels.describe(c, Levels.params(c, lvl))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    TextButton(onClick = {
                        storage.resetLevels()
                        levelsVersion++
                    }) { Text("Zresetuj poziomy") }
                } else {
                    if (Content.WORDS in settings.contents) {
                        ChoiceRow("Liczba słów", listOf(3, 5, 7, 10), settings.wordCount, { "$it" }) {
                            update(settings.copy(wordCount = it))
                        }
                        ChoiceRow("Czas na zapamiętanie słów", listOf(20, 30, 60), settings.memorizeSeconds, { "$it s" }) {
                            update(settings.copy(memorizeSeconds = it))
                        }
                    }
                    if (Content.STORY in settings.contents) {
                        ChoiceRow("Czas na przeczytanie tekstu", listOf(60, 90, 120), settings.storySeconds, { "$it s" }) {
                            update(settings.copy(storySeconds = it))
                        }
                    }
                }
            }

            SectionCard("Przypominanie") {
                if (Content.WORDS in settings.contents) {
                    CheckRow("Po słowach: test rozpoznawania", settings.recognition) { update(settings.copy(recognition = it)) }
                }
                CheckRow("Słowa: podpowiedzi po swobodnym przypominaniu (kategorie, pierwsze litery)", settings.cuedRecall) {
                    update(settings.copy(cuedRecall = it))
                }
                CheckRow("Przed przypominaniem: „Ile zapamiętałeś/aś?”", settings.askPrediction) { update(settings.copy(askPrediction = it)) }
                ChoiceRow("Powtórki po treningu", listOf(0, 1, 3, 24, SERIES), settings.delayedHours, { hoursLabel(it) }) {
                    update(settings.copy(delayedHours = it))
                    if (it != 0) askNotifications()
                }
                Text(
                    if (settings.delayedHours == SERIES) {
                        "Seria powtórek rozłożonych w czasie: po 15 minutach, po 1, 3, 7 i 30 dniach. Każda powtórka " +
                            "wzmacnia ślad pamięciowy – a wykres pokaże Twoją krzywą zapominania."
                    } else {
                        "Po tym czasie dostaniesz powiadomienie i sprawdzisz, ile z treningu zostało w pamięci długotrwałej."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (notifMessage.isNotEmpty()) {
                    Text(notifMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }

            SectionCard("Techniki zapamiętywania") {
                CheckRow(
                    "📍 Moja ścieżka pamięciowa (słowa i kolejność)" +
                        if (settings.lociPlaces.isEmpty()) "" else " – ${plural(settings.lociPlaces.size, "miejsce", "miejsca", "miejsc")}",
                    settings.useLoci,
                ) { on ->
                    if (on && settings.lociPlaces.size < 3) onEditLoci() else update(settings.copy(useLoci = on))
                }
                CheckRow("🧍 Haki na ciele zamiast ścieżki – 10 miejsc od czubka głowy do stóp", settings.useBodyPegs) {
                    update(settings.copy(useBodyPegs = it))
                }
                TextButton(onClick = onEditLoci) {
                    Text(if (settings.lociPlaces.isEmpty()) "Utwórz swoją ścieżkę" else "Edytuj ścieżkę")
                }
                CheckRow("🔢 Pokazuj moje obrazy cyfr („dziesiątka”)", settings.showDigitImages) {
                    update(settings.copy(showDigitImages = it))
                }
                TextButton(onClick = onEditDigits) { Text("Edytuj obrazy cyfr") }
                CheckRow(
                    "🔢 Liczby: obrazy dla par cyfr (GSP) – " + "${settings.gspImages.size}/100",
                    settings.useGsp,
                ) { on ->
                    if (on && settings.gspImages.isEmpty()) onEditGsp() else update(settings.copy(useGsp = on))
                }
                Row {
                    TextButton(onClick = onEditGsp) { Text("Obrazy 00–99") }
                    TextButton(onClick = onDrillGsp) { Text("Fiszki GSP") }
                }
                CheckRow("🕘 Zakładki godzin i haki dni tygodnia w planie dnia", settings.usePegs) { update(settings.copy(usePegs = it)) }
                Row {
                    TextButton(onClick = onEditPegs) { Text("Zakładki godzin") }
                    TextButton(onClick = onEditDays) { Text("Haki dni tygodnia") }
                }
                CheckRow("🔔 „Pamiętaj, żeby…” – drobne zadanie do wykonania w trakcie treningu", settings.intentions) { update(settings.copy(intentions = it)) }
                CheckRow("📢 Przypominaj, żeby czytać materiał na głos", settings.readAloud) { update(settings.copy(readAloud = it)) }
                CheckRow("🌬️ Pół minuty oddechu 4–4–4 przed treningiem", settings.breath444) { update(settings.copy(breath444 = it)) }
                CheckRow("✨ Rozgrzewka wyobraźni przed każdym treningiem", settings.warmup) { update(settings.copy(warmup = it)) }
                CheckRow("🌬️ Minuta spokojnego oddechu przed treningiem", settings.breathBefore) { update(settings.copy(breathBefore = it)) }
                CheckRow("🤸 Minuta ruchu przed treningiem", settings.moveBefore) { update(settings.copy(moveBefore = it)) }
                CheckRow("📝 Krótka refleksja po treningu (technika, energia, wyrazistość)", settings.askReflection) { update(settings.copy(askReflection = it)) }
                CheckRow("❓ Pytanie „Dlaczego? Po co?” przy zapamiętywaniu list", settings.askWhy) { update(settings.copy(askWhy = it)) }
                CheckRow("🔠 Pierwsze litery (akronim) przy zapamiętywaniu list", settings.showAcronym) { update(settings.copy(showAcronym = it)) }
            }

            SectionCard("Ćwiczenia w przerywniku") {
                Exercise.entries.forEach { e ->
                    CheckRow(e.title, e in settings.exercises) { on ->
                        val next = if (on) settings.exercises + e else settings.exercises - e
                        if (next.isNotEmpty()) update(settings.copy(exercises = next))
                    }
                }
                Text(
                    "Losowane spośród zaznaczonych. Co najmniej jedno musi zostać zaznaczone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Trening: zapamiętanie → ćwiczenie → przypomnienie (→ rozpoznawanie)
// ---------------------------------------------------------------------------

private enum class Phase { INTENTION, BREATH444, BREATH, MOVE, WARMUP, MEMORIZE, EXERCISE, PREDICT, RECALL, RECOGNITION, REFLECT }

@Composable
fun TrainingFlow(
    settings: Settings,
    storage: Storage,
    onFinish: (Session) -> Unit,
    onAbort: () -> Unit,
) {
    val history = remember { storage.load() }
    val content = remember { nextContent(settings.contents, history.firstOrNull()?.content) }
    val level = remember { storage.level(content) }
    val params = remember { if (settings.adaptive) Levels.params(content, level) else manualParams(content, settings) }
    var material by remember { mutableStateOf(generateMaterial(content, params, history)) }
    val exercise = remember { pickExercise(history.firstOrNull()?.exercise?.id, settings.exercises) }
    val phases = remember {
        listOfNotNull(
            Phase.BREATH444.takeIf { settings.breath444 },
            Phase.BREATH.takeIf { settings.breathBefore },
            Phase.MOVE.takeIf { settings.moveBefore },
            Phase.WARMUP.takeIf { settings.warmup },
            Phase.INTENTION.takeIf { settings.intentions },
            Phase.MEMORIZE,
        )
    }
    var phase by remember { mutableStateOf(phases.first()) }
    fun nextPrep() {
        phase = phases[phases.indexOf(phase) + 1]
    }
    var exerciseResult by remember { mutableStateOf<ExerciseResult?>(null) }
    var outcome by remember { mutableStateOf<RecallOutcome?>(null) }
    var recognitionResult by remember { mutableStateOf<Recognition?>(null) }
    var confirmExit by remember { mutableStateOf(false) }
    var predicted by remember { mutableStateOf<Int?>(null) }
    val startedAt = remember { System.currentTimeMillis() }
    val intent = remember { if (settings.intentions) IntentionState(randomIntention()) else null }

    BackHandler { confirmExit = true }
    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Przerwać trening?") },
            text = { Text("Ten trening nie zostanie zapisany.") },
            confirmButton = { TextButton(onClick = onAbort) { Text("Przerwij") } },
            dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Kontynuuj") } },
        )
    }

    fun finish(o: RecallOutcome, recognition: Recognition?, technique: String?, energy: Int?, vividness: Int? = null) {
        val now = System.currentTimeMillis()
        val ratio = if (o.items.isEmpty()) 0f else o.items.count { it.correct }.toFloat() / o.items.size
        onFinish(
            Session(
                timestamp = now,
                content = content,
                material = material,
                seconds = params.seconds,
                exercise = exerciseResult ?: ExerciseResult(exercise.name, exercise.title, 0, 0),
                items = o.items,
                extraAnswers = o.extra,
                recognition = recognition,
                level = if (settings.adaptive) level else null,
                levelAfter = if (settings.adaptive) Levels.adjust(content, level, ratio) else null,
                reviews = reviewOffsets(settings).map { Review(now + it) },
                technique = technique,
                energy = energy,
                hints = o.hints,
                predicted = predicted,
                vividness = vividness,
                durationSec = ((now - startedAt) / 1000).toInt(),
                intention = intent?.takeIf { it.result != null }?.intention?.short,
                intentionDone = intent?.result,
            )
        )
    }

    /** Po przypominaniu: refleksja (jeśli włączona) albo od razu wynik. */
    fun afterRecall(o: RecallOutcome, recognition: Recognition?) {
        if (settings.askReflection) {
            outcome = o
            recognitionResult = recognition
            phase = Phase.REFLECT
        } else {
            finish(o, recognition, null, null)
        }
    }

    Column(Modifier.fillMaxSize()) {
    Box(Modifier.weight(1f).fillMaxWidth()) { when (phase) {
        Phase.BREATH -> BreathingScreen(onDone = ::nextPrep, header = "Przygotowanie", onSkip = ::nextPrep)
        Phase.MOVE -> MoveScreen(onDone = ::nextPrep, header = "Przygotowanie", onSkip = ::nextPrep)
        Phase.BREATH444 -> BreathingScreen(onDone = ::nextPrep, cycles = 3, header = "Przygotowanie", onSkip = ::nextPrep, holdSec = 4, exhaleSec = 4)
        Phase.WARMUP -> WarmupScreen { nextPrep() }
        Phase.INTENTION -> IntentionScreen(checkNotNull(intent).intention, onDone = ::nextPrep)
        Phase.MEMORIZE -> CompositionLocalProvider(LocalReadAloud provides (settings.readAloud && content in READ_ALOUD)) {
            MemorizeFor(material, params.seconds, settings, onMaterial = { material = it }) { phase = Phase.EXERCISE }
        }
        Phase.EXERCISE -> ExerciseHost(exercise) {
            exerciseResult = it
            phase = if (settings.askPrediction && expectedItems(material) > 0) Phase.PREDICT else Phase.RECALL
        }
        Phase.PREDICT -> PredictionScreen(expectedItems(material)) {
            predicted = it
            phase = Phase.RECALL
        }
        Phase.RECALL -> RecallFor(material, 3, settings) { o ->
            if (material is Material.Words && settings.recognition) {
                outcome = o
                phase = Phase.RECOGNITION
            } else {
                afterRecall(o, null)
            }
        }
        Phase.RECOGNITION -> RecognitionScreen((material as Material.Words).words) { r ->
            afterRecall(outcome ?: RecallOutcome(emptyList()), r)
        }
        Phase.REFLECT -> ReflectionScreen { technique, energy, vividness ->
            finish(outcome ?: RecallOutcome(emptyList()), recognitionResult, technique, energy, vividness)
        }
    } }
    if (intent != null && phase in INTENTION_PHASES) IntentionBar(intent, afterExercise = phase != Phase.EXERCISE)
    }
}

private val INTENTION_PHASES = setOf(Phase.EXERCISE, Phase.PREDICT, Phase.RECALL, Phase.RECOGNITION)

/** Materiał słowny, przy którym czytanie na głos ma sens. */
private val READ_ALOUD = setOf(
    Content.WORDS, Content.STORY, Content.PAIRS, Content.PLAN, Content.ORDER, Content.NUMBERS, Content.FACES, Content.VOCAB,
    Content.DATES, Content.CONTACTS, Content.FACTS, Content.RARE, Content.CATWORDS, Content.PEOPLE,
)

// ---------------------------------------------------------------------------
// Powtórka (odroczone przypomnienie)
// ---------------------------------------------------------------------------

@Composable
fun DelayedFlow(session: Session, index: Int, settings: Settings, onFinish: (Session) -> Unit, onAbort: () -> Unit) {
    var started by remember { mutableStateOf(false) }
    BackHandler { onAbort() }
    val review = session.reviews[index]

    if (!started) {
        StepScaffold(
            step = 0,
            header = "Powtórka" + if (session.reviews.size > 1) " ${index + 1} z ${session.reviews.size}" else "",
            title = session.title,
            instruction = "Podczas treningu ${session.dateLabel()} zapamiętywałeś/aś ten materiał. Bez zaglądania do " +
                "wyników sprawdź, ile pamiętasz teraz – po ${offsetLabel(review.dueAt - session.timestamp)}. " +
                "Samo przypominanie sobie to najskuteczniejsza powtórka.",
            onNext = { started = true },
            nextLabel = "Zaczynamy",
        ) {
            Text("Od razu po treningu: ${session.score} / ${session.total}", style = MaterialTheme.typography.titleMedium)
            session.reviews.forEachIndexed { k, r ->
                if (r.done) {
                    Text(
                        "Po ${offsetLabel(r.dueAt - session.timestamp)}: ${r.score} / ${r.total}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    } else {
        RecallFor(session.material, 0, settings) { o ->
            onFinish(session.withReview(index, o.items, o.extra, System.currentTimeMillis()))
        }
    }
}

// ---------------------------------------------------------------------------
// Wynik
// ---------------------------------------------------------------------------

enum class Origin { TRAINING, HISTORY, DELAYED }

private fun tip(c: Content) = when (c) {
    Content.WORDS -> "Połącz słowa w jedną wyrazistą scenę albo historyjkę."
    Content.STORY -> "Wyobrażaj sobie scenę jak film i wyłapuj konkrety: kto, gdzie, kiedy, ile."
    Content.PAIRS -> "Zlep oba elementy pary w jeden dziwny obraz – np. pan Marek piekarz z bochenkiem na głowie."
    Content.GRID -> "Opowiedz sobie trasę po planszy: w lewym górnym rogu klucz, dwa pola dalej balon…"
    Content.PLAN -> "Skojarz sprawę z dniem i godziną – np. „wtorek o 10:30, dentysta, dziesięć zębów”."
    Content.ORDER -> "Zrób z kolejnych słów łańcuch, w którym każde wynika z poprzedniego – albo rozłóż je na swojej ścieżce."
    Content.NUMBERS -> "Zamień cyfry na obrazy ze swojej „dziesiątki” i połącz je w krótką, dziwną historyjkę."
    Content.FACES -> "Zamień imię na obraz i przyczep go do cechy twarzy – np. Marek: marchewka zatknięta za okulary."
    Content.VOCAB -> "Znajdź polskie słowo o podobnym brzmieniu i połącz je obrazem ze znaczeniem."
    Content.SPOKEN -> "Słuchając, od razu zamieniaj cyfry na obrazy i dokładaj je do historyjki – nie powtarzaj cyfr w myślach."
    Content.DATES -> "Zamień rok na 2 obrazy (np. 18 i 47 z GSP albo cyfry z „dziesiątki”) i wpleć je w scenę wydarzenia."
    Content.CARDS -> "Nadaj każdej karcie stały obraz (np. kiery – rodzina, piki – narzędzia) i układaj je na ścieżce."
    Content.IMAGES -> "Szukaj w każdym wzorze czegoś znajomego – twarzy, zwierzęcia, litery – i łącz te skojarzenia w łańcuch."
    Content.PASSWORD -> "Każdy znak to obraz; wielkie litery – ogromne, cyfry – z Twojej „dziesiątki”. Opowiedz historię po kolei."
    Content.CONTACTS -> "Połącz osobę z obrazami cyfr jej numeru – najlepiej w kilku krótkich scenach po 3 cyfry."
    Content.MYLIST -> "Rozłóż pozycje na swojej ścieżce albo połącz je w jedną zabawną historyjkę."
    Content.FACTS -> "Przy każdym fakcie zapytaj „dlaczego?” i wymyśl uzasadnienie – połączone fakty trzymają się razem."
    Content.ROUTE -> "Opowiedz sobie trasę słowami („dwa w prawo, w dół”) albo wyobraź sobie, że idziesz nią po swoim osiedlu."
    Content.RARE -> "Rozbij słowo na znajome części lub znajdź podobnie brzmiące słowo i połącz je obrazem ze znaczeniem."
    Content.VERBATIM -> "Ucz się z zanikającymi słowami: czytaj na głos, ukrywaj coraz więcej i odtwarzaj luki z pamięci."
    Content.COMMANDS -> "Słuchając, zobacz siebie, jak wykonujesz każde polecenie po kolei – jak film z Twojego dnia."
    Content.SCENE -> "Opisz obrazek w myślach rząd po rzędzie i policz rzeczy, które się powtarzają."
    Content.PUTAWAY -> "Odkładaj rzeczy świadomie: powiedz na głos, gdzie kładziesz, i dodaj dziwny obraz (klucze w cukiernicy)."
    Content.TALK -> "Oglądaj rozmowę jak film i przy każdej liczbie, imieniu i miejscu zatrzymaj na chwilę obraz."
    Content.PEOPLE -> "Zamień nazwisko w scenę (pan Kowal kuje podkowę), a obok postaw prawdziwy zawód tej osoby."
    Content.CATWORDS -> "Grupuj słowa w kategorie przy zapamiętywaniu – przy przypominaniu przejdź kategorię po kategorii."
}

private fun feedback(ratio: Float, c: Content) = when {
    ratio >= 1f -> "Komplet! Świetna robota."
    ratio >= 0.7f -> "Bardzo dobrze. Wskazówka: ${tip(c)}"
    ratio >= 0.4f -> "Nieźle. Wskazówka: ${tip(c)}"
    else -> "To był trudny poziom – nie zrażaj się. Wskazówka: ${tip(c)}"
}

@Composable
private fun ItemsList(items: List<Item>, content: Content, extra: List<String>, onToggle: ((Int) -> Unit)?) {
    when (content) {
        Content.WORDS, Content.MYLIST, Content.CATWORDS, Content.COMMANDS -> {
            items.forEach { item ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Mark(item.correct)
                    Text(item.expected, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (item.correct && normalizeWord(item.answer) != normalizeWord(item.expected)) {
                        Text("wpisano: ${item.answer}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (extra.isNotEmpty()) {
                Text(
                    "Spoza listy: ${extra.joinToString(", ")}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        Content.IMAGES -> items.forEach { item ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Mark(item.correct)
                Text(item.prompt, style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(36.dp))
                AbstractView(item.expected, 48.dp)
                if (!item.correct) {
                    Spacer(Modifier.width(12.dp))
                    Text("Ty:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(6.dp))
                    if (item.answer.isNotBlank()) AbstractView(item.answer, 48.dp) else Text("—")
                }
            }
        }
        Content.GRID, Content.ORDER, Content.NUMBERS, Content.SPOKEN, Content.CARDS, Content.PASSWORD,
        Content.ROUTE, Content.VERBATIM, Content.PUTAWAY -> items.forEach { item ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Mark(item.correct)
                Text("${item.prompt} ${item.expected}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (!item.correct) {
                    Text("Ty: ${item.answer.ifBlank { "—" }}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
            }
        }
        else -> items.forEachIndexed { i, item ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Mark(item.correct)
                        if (item.prompt.startsWith("face:")) {
                            FaceView(item.prompt.removePrefix("face:").substringBefore("|"), 64.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(item.prompt.substringAfter("|", ""), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        } else {
                            Text(item.prompt, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        }
                    }
                    Text("Twoja odpowiedź: ${item.answer.ifBlank { "—" }}", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Poprawnie: ${item.expected}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (onToggle != null) {
                        TextButton(onClick = { onToggle(i) }, modifier = Modifier.align(Alignment.End)) {
                            Text(if (item.correct) "Nie uznawaj" else "Uznaj odpowiedź")
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun Mark(ok: Boolean) {
    Text(
        if (ok) "✓" else "✗",
        fontSize = 22.sp, fontWeight = FontWeight.Bold,
        color = if (ok) GOOD else MaterialTheme.colorScheme.error,
        modifier = Modifier.width(32.dp),
    )
}

private fun toggled(items: List<Item>, i: Int) =
    items.mapIndexed { j, x -> if (j == i) x.copy(correct = !x.correct) else x }

@Composable
fun ResultScreen(
    session: Session,
    history: List<Session>,
    origin: Origin,
    reviewIndex: Int,
    onAgain: (() -> Unit)?,
    onBack: () -> Unit,
    onChange: (Session) -> Unit,
) {
    BackHandler(onBack = onBack)
    var showMaterial by remember { mutableStateOf(false) }
    val review = session.reviews.getOrNull(reviewIndex)?.takeIf { origin == Origin.DELAYED && it.done }
    val showDelayed = review != null

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            if (review != null) {
                "Powtórka" + if (session.reviews.size > 1) " ${reviewIndex + 1} z ${session.reviews.size}" else ""
            } else {
                "Wynik"
            },
            style = MaterialTheme.typography.headlineSmall,
        )
        Text("${session.title} · ${session.dateLabel()}", style = MaterialTheme.typography.bodyMedium)

        val (score, total) = if (review != null) review.score to review.total else session.score to session.total
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            ScoreRing(score, total)
            if (total > 0 && score == total) {
                Spacer(Modifier.height(12.dp))
                PerfectBadge("⭐ Komplet!")
            }
        }

        if (review != null) {
            Text("Od razu po treningu było: ${session.score} / ${session.total}", style = MaterialTheme.typography.titleMedium)
            if (session.score > 0) {
                val kept = (100 * review.score / session.score).coerceAtMost(100)
                Text(
                    "Po ${offsetLabel(review.dueAt - session.timestamp)} zostało w pamięci ok. $kept% tego, co pamiętałeś/aś od razu.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            session.nextPendingReview?.let {
                Text(
                    "⏰ Następna powtórka: ${whenLabel(it.dueAt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        } else {
            if (session.reviews.isNotEmpty() && origin == Origin.TRAINING) {
                Text(
                    "⏰ Powtórki: " + session.reviews.joinToString(", ") { "po " + offsetLabel(it.dueAt - session.timestamp) } +
                        ". Przypomnimy Ci powiadomieniem.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Text(feedback(session.ratio, session.content), style = MaterialTheme.typography.bodyLarge)
        }

        if (!showDelayed && session.hints.isNotEmpty()) {
            Text(
                "Z podpowiedziami: " + session.hints.joinToString(", ") { "${it.label} +${it.added}" } +
                    " → razem ${session.score + session.hints.sumOf { it.added }} / ${session.total}. " +
                    "Wynik główny liczy się bez podpowiedzi.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        if (!showDelayed && session.intention != null) {
            Text(
                "🔔 Pamiętaj, żeby… ${session.intention}: " + if (session.intentionDone == true) "zrobione, brawo!" else "tym razem uciekło.",
                style = MaterialTheme.typography.bodyMedium,
                color = if (session.intentionDone == true) Palette.Good else MaterialTheme.colorScheme.error,
            )
        }
        if (!showDelayed && session.predicted != null) {
            val diff = session.predicted - session.score
            Text(
                "Przewidywanie: ${session.predicted}, wynik: ${session.score}. " + when {
                    diff == 0 -> "Trafiłeś/aś idealnie – dobrze znasz swoją pamięć."
                    diff > 0 -> "Przeceniłeś/aś się o $diff – warto częściej sprawdzać się zamiast zakładać, że „umiem”."
                    else -> "Pamiętasz więcej, niż sądziłeś/aś (o ${-diff}) – możesz sobie bardziej ufać."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (!showDelayed && session.level != null && session.levelAfter != null) {
            val after = session.levelAfter
            val dir = when {
                after > session.level -> "⬆ poziom w górę"
                after < session.level -> "⬇ poziom w dół"
                else -> "poziom bez zmian"
            }
            Text(
                "Poziom ${session.level} → $after ($dir). Następnym razem: " +
                    Levels.describe(session.content, Levels.params(session.content, after)) + ".",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        if (session.reviews.any { it.done }) {
            HorizontalDivider()
            Text("Krzywa zapominania", style = MaterialTheme.typography.titleMedium)
            RetentionChart(
                listOf("od razu" to session.ratio) + session.reviews.filter { it.done && it.total > 0 }.map {
                    offsetLabel(it.dueAt - session.timestamp) to it.score.toFloat() / it.total
                }
            )
            Text(
                "Bez powtórek wynik z czasem spada. Regularne powtórki spłaszczają tę krzywą.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider()

        val canToggle = session.content.allowOverride
        if (review != null) {
            ItemsList(
                review.items, session.content, review.extra,
                if (canToggle) {
                    { i: Int ->
                        onChange(
                            session.copy(
                                reviews = session.reviews.mapIndexed { k, r ->
                                    if (k == reviewIndex) r.copy(items = toggled(r.items, i)) else r
                                }
                            )
                        )
                    }
                } else {
                    null
                },
            )
        } else {
            if (canToggle) {
                Text(
                    "Ocena jest automatyczna. Jeśli odpowiedź była dobra, a nie została uznana (albo odwrotnie), popraw ją przyciskiem.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ItemsList(
                session.items, session.content, session.extraAnswers,
                if (canToggle) {
                    { i: Int -> onChange(session.copy(items = toggled(session.items, i))) }
                } else {
                    null
                },
            )
        }

        session.recognition?.let { r ->
            if (!showDelayed) {
                HorizontalDivider()
                Text("Rozpoznawanie", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Rozpoznane: ${r.hits} z ${r.targets}" +
                        (if (r.falseAlarms > 0) " · błędnie zaznaczone: ${r.falseAlarms}" else ""),
                    style = MaterialTheme.typography.bodyLarge,
                )
                val gap = r.hits - session.score
                if (gap > 0) {
                    Text(
                        "Rozpoznałeś/aś o ${plural(gap, "słowo", "słowa", "słów")} więcej, niż udało się przypomnieć – " +
                            "są w pamięci, trzeba tylko lepszych „haczyków” do ich wydobycia.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        when (val m = session.material) {
            is Material.PutAway -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj mieszkanie" else "Pokaż mieszkanie") }
                if (showMaterial) RoomsPlan(content = { r -> m.items.filter { it.cell == r }.map { it.emoji } })
            }
            is Material.Conversation -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj rozmowę" else "Pokaż rozmowę") }
                if (showMaterial) Text(talkById(m.talkId).sentences.joinToString(" "), style = MaterialTheme.typography.bodyLarge)
            }
            is Material.People -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj osoby" else "Pokaż osoby") }
                if (showMaterial) m.people.forEach { Text("${it.name} ${it.surname} – ${it.job}") }
            }
            is Material.Grid -> {
                TextButton(onClick = { showMaterial = !showMaterial }) {
                    Text(if (showMaterial) "Ukryj prawidłowe ułożenie" else "Pokaż prawidłowe ułożenie")
                }
                if (showMaterial) GridView(m.size, m.items.associate { it.cell to it.emoji })
            }
            is Material.Text -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj tekst" else "Pokaż tekst") }
                if (showMaterial) Text(storyById(m.storyId).text, style = MaterialTheme.typography.bodyLarge)
            }
            is Material.Plan -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj plan" else "Pokaż plan") }
                if (showMaterial) {
                    m.entries.forEach { Text("${it.day.replaceFirstChar { c -> c.uppercase() }}, ${it.time} – ${it.task}") }
                }
            }
            is Material.Pairs -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj pary" else "Pokaż pary") }
                if (showMaterial) m.pairs.forEach { Text("${it.cue} — ${it.target}") }
            }
            is Material.Dates -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj daty" else "Pokaż daty") }
                if (showMaterial) m.events.forEach { Text("${it.year} – ${it.event}") }
            }
            is Material.Contacts -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj numery" else "Pokaż numery") }
                if (showMaterial) m.people.forEach { Text("${it.name}: ${it.formatted}") }
            }
            is Material.MyList -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj listę" else "Pokaż listę") }
                if (showMaterial) m.items.forEachIndexed { i, it -> Text("${i + 1}. $it") }
            }
            is Material.Vocab -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj słówka" else "Pokaż słówka") }
                if (showMaterial) m.pairs.forEach { Text("${it.cue} — ${it.target.replace("/", " / ")}") }
            }
            is Material.Facts -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj fakty" else "Pokaż fakty") }
                if (showMaterial) m.facts.forEach { Text("• ${it.statement}") }
            }
            is Material.Route -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj trasę" else "Pokaż trasę") }
                if (showMaterial) {
                    RouteBoard(m.path, m.path.size)
                    Text(routeDirections(m.path), style = MaterialTheme.typography.titleMedium)
                }
            }
            is Material.Rare -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj słowa" else "Pokaż słowa") }
                if (showMaterial) m.pairs.forEach { Text("${it.cue} – ${it.target}") }
            }
            is Material.Verbatim -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj tekst" else "Pokaż tekst") }
                if (showMaterial) Text(verbatimById(m.textId).text, style = MaterialTheme.typography.bodyLarge)
            }
            is Material.Commands -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj polecenia" else "Pokaż polecenia") }
                if (showMaterial) m.items.forEachIndexed { i, it -> Text("${i + 1}. $it") }
            }
            is Material.Scene -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj obrazek" else "Pokaż obrazek") }
                if (showMaterial) SceneView(m.cells)
            }
            is Material.CatWords -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj kategorie" else "Pokaż kategorie") }
                if (showMaterial) {
                    m.words.zip(m.categories).groupBy({ it.second }, { it.first }).forEach { (c, ws) ->
                        Text("$c: ${ws.joinToString(", ")}")
                    }
                }
            }
            is Material.Faces -> {
                TextButton(onClick = { showMaterial = !showMaterial }) { Text(if (showMaterial) "Ukryj osoby" else "Pokaż osoby") }
                if (showMaterial) {
                    m.people.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FaceView(p.spec, 56.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(p.name, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
            else -> {}
        }

        if (!showDelayed && session.exercise.max > 0) {
            HorizontalDivider()
            Text("Ćwiczenie przerywnikowe", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth()) {
                Text(session.exercise.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${session.exercise.score} / ${session.exercise.max}",
                    style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
                )
            }
            if (session.exercise.note.isNotBlank()) {
                Text(session.exercise.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (history.size >= 2) {
            HorizontalDivider()
            Text("Postęp (% poprawnych)", style = MaterialTheme.typography.titleMedium)
            ScoreChart(history.reversed().map { it.ratio }, Modifier.fillMaxWidth().height(100.dp))
        }

        Spacer(Modifier.height(6.dp))
        if (onAgain != null) {
            Button(onClick = onAgain, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text("Trenuj ponownie", fontSize = 18.sp)
            }
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Menu") }
    }
}

// ---------------------------------------------------------------------------
// Historia
// ---------------------------------------------------------------------------

@Composable
fun HistoryScreen(storage: Storage, onOpen: (Session) -> Unit, onBack: () -> Unit) {
    var sessions by remember { mutableStateOf(storage.load()) }
    var confirmClear by remember { mutableStateOf(false) }
    BackHandler(onBack = onBack)

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Usunąć całą historię?") },
            text = { Text("Wszystkie zapisane treningi zostaną trwale usunięte z tego urządzenia.") },
            confirmButton = {
                TextButton(onClick = {
                    storage.clear()
                    sessions = emptyList()
                    confirmClear = false
                }) { Text("Usuń") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Anuluj") } },
        )
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth()) {
            TextButton(onClick = onBack) { Text("← Wstecz") }
            Spacer(Modifier.weight(1f))
            if (sessions.isNotEmpty()) TextButton(onClick = { confirmClear = true }) { Text("Usuń wszystko") }
        }
        Text("Historia treningów", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        if (sessions.isEmpty()) Text("Brak zapisanych treningów.", style = MaterialTheme.typography.bodyLarge)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(sessions) { s ->
                Card(Modifier.fillMaxWidth().clickable { onOpen(s) }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                s.dateLabel() + " · " + s.exercise.title +
                                    (s.level?.let { " · poziom $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${s.score}/${s.total}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            s.reviews.lastOrNull { it.done }?.let {
                                Text(
                                    "powtórka ${s.reviewsDone}/${s.reviews.size}: ${it.score}/${it.total}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Kafelek na ekranie głównym: emoji nad podpisem, wysokość rośnie z tekstem (duża czcionka systemowa). */
@Composable
private fun HomeTile(emoji: String, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 10.dp),
        modifier = modifier.fillMaxHeight().heightIn(min = 76.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 24.sp)
            Text(
                label,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
            )
        }
    }
}
