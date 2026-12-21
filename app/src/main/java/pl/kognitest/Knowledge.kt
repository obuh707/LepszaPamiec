package pl.kognitest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.time.LocalDate

// ===========================================================================
// Fiszki w pudełkach Leitnera, quiz „Którą technikę wybrać?” i „Fakt czy mit?”
// ===========================================================================

// ---------------------------------------------------------------------------
// Pudełka Leitnera
// ---------------------------------------------------------------------------

data class Flashcard(val key: String, val front: String, val back: String)
data class LeitnerState(val box: Int, val due: Long)

/** Odstępy powtórek (dni) dla pudełek 1–5. */
private val LEITNER_DAYS = listOf(1, 2, 4, 7, 14)
private const val NEW_PER_DAY = 10

enum class Deck(val title: String, val emoji: String) {
    VOCAB("Słówka angielskie", "🔤"),
    RARE("Trudne słowa", "📚"),
    GSP("Moje obrazy GSP (00–99)", "🔢"),
    DIGITS("Moja „dziesiątka” i haki (godziny, dni, ciało)", "🕘"),
}

fun deckCards(d: Deck, s: Settings): List<Flashcard> = when (d) {
    Deck.VOCAB -> VOCAB_BANK.map { Flashcard(it.cue, it.cue, it.target.replace("/", " / ")) }
    Deck.RARE -> RARE_WORDS.map { Flashcard(it.cue, it.target, it.cue) }
    Deck.GSP -> s.gspImages.toSortedMap().map { (k, v) -> Flashcard(k, k, v) }
    Deck.DIGITS -> s.digitImages.mapIndexed { i, v -> Flashcard("d$i", "$i", v) } +
        s.hourPegs.mapIndexed { i, v -> Flashcard("h$i", "godz. ${i + 7}:00", v) } +
        s.dayPegs.mapIndexed { i, v -> Flashcard("w$i", DAYS[i], v) } +
        BODY_PEGS.mapIndexed { i, v -> Flashcard("b$i", "ciało, miejsce ${i + 1}.", v) }
}

fun Storage.leitner(d: Deck): Map<String, LeitnerState> = runCatching {
    val o = JSONObject(rawString("leitner_${d.name}") ?: "{}")
    o.keys().asSequence().associateWith { k -> o.getJSONObject(k).let { LeitnerState(it.getInt("b"), it.getLong("d")) } }
}.getOrDefault(emptyMap())

fun Storage.saveLeitner(d: Deck, m: Map<String, LeitnerState>) {
    val o = JSONObject()
    m.forEach { (k, v) -> o.put(k, JSONObject().put("b", v.box).put("d", v.due)) }
    putRaw("leitner_${d.name}", o.toString())
}

/** Karty na dziś: zaległe + do [NEW_PER_DAY] nowych. */
fun dueCards(cards: List<Flashcard>, state: Map<String, LeitnerState>, today: Long): List<Flashcard> {
    val due = cards.filter { c -> state[c.key]?.let { it.due <= today } == true }.sortedBy { state.getValue(it.key).box }
    val fresh = cards.filter { it.key !in state }.shuffled().take(NEW_PER_DAY)
    return due + fresh
}

@Composable
fun LeitnerSession(storage: Storage, deck: Deck, onBack: () -> Unit) {
    val settings = remember { storage.settings() }
    val today = remember { LocalDate.now().toEpochDay() }
    val cards = remember { deckCards(deck, settings) }
    var state by remember { mutableStateOf(storage.leitner(deck)) }
    val queue = remember { dueCards(cards, state, today).toMutableList() }
    var index by remember { mutableIntStateOf(0) }
    var shown by remember { mutableStateOf(false) }
    var known by remember { mutableIntStateOf(0) }
    var startedAt by remember { mutableStateOf(System.currentTimeMillis()) }

    fun grade(ok: Boolean) {
        val c = queue[index]
        val box = if (ok) ((state[c.key]?.box ?: 0) + 1).coerceAtMost(5) else 1
        val due = today + if (ok) LEITNER_DAYS[box - 1] else 0
        state = state + (c.key to LeitnerState(box, due))
        storage.saveLeitner(deck, state)
        if (ok) known++ else queue.add(c) // nieznaną kartę powtórz jeszcze dziś
        shown = false
        index++
        if (index >= queue.size) {
            storage.addPractice(((System.currentTimeMillis() - startedAt) / 1000).toInt())
            startedAt = System.currentTimeMillis()
        }
    }

    if (cards.isEmpty()) {
        StepScaffold(step = 0, header = "Fiszki", title = deck.title, instruction = "Ta talia jest pusta – najpierw uzupełnij swoje obrazy w ustawieniach.", onNext = onBack, nextLabel = "Wróć") {}
        return
    }
    if (index >= queue.size) {
        val boxes = (1..5).map { b -> state.values.count { it.box == b } }
        StepScaffold(step = 0, header = "Fiszki", title = "Na dziś koniec", instruction = null, onNext = onBack, nextLabel = "Wróć") {
            Text(
                if (queue.isEmpty()) "Nie ma kart do powtórki – wróć jutro." else "Znane za pierwszym razem: $known.",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(12.dp))
            Text("Karty w pudełkach:", style = MaterialTheme.typography.titleMedium)
            boxes.forEachIndexed { i, n ->
                Text("Pudełko ${i + 1} (co ${plural(LEITNER_DAYS[i], "dzień", "dni", "dni")}): $n", style = MaterialTheme.typography.bodyLarge)
            }
            Text("Nowe, jeszcze nieoglądane: ${cards.count { it.key !in state }}", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }
    val c = queue[index]
    val box = state[c.key]?.box
    StepScaffold(
        step = 0, header = "Fiszki · ${deck.title}", title = "Karta ${index + 1} z ${queue.size}",
        instruction = "Przypomnij sobie odpowiedź, zanim ją odsłonisz. Znana karta idzie do wyższego pudełka (rzadsze " +
            "powtórki), nieznana wraca do pierwszego.",
        scrollable = false,
    ) {
        Text(if (box == null) "nowa karta" else "pudełko $box", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(c.front, fontSize = 36.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(20.dp))
                if (shown) Text(c.back, fontSize = 28.sp, color = Palette.Gold, textAlign = TextAlign.Center)
            }
        }
        if (!shown) {
            Button(onClick = { shown = true }, modifier = Modifier.fillMaxWidth().height(64.dp)) { Text("Pokaż odpowiedź", fontSize = 18.sp) }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { grade(false) }, modifier = Modifier.weight(1f).height(64.dp)) { Text("✗ Nie znałem/am") }
                Button(onClick = { grade(true) }, modifier = Modifier.weight(1f).height(64.dp)) { Text("✓ Znałem/am") }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Quiz: Którą technikę wybrać?
// ---------------------------------------------------------------------------

data class QuizQuestion(val question: String, val options: List<String>, val correct: Int, val explanation: String)

private val T_STORY = "Historyjka łącząca elementy"
private val T_LOCI = "Ścieżka pamięciowa (loci)"
private val T_CHUNK = "Grupowanie cyfr i obrazy liczb"
private val T_FACE = "Imię jako obraz + cecha twarzy"
private val T_ACRO = "Pierwsze litery (akronim)"
private val T_WHY = "Pytanie „dlaczego?” i łączenie z wiedzą"
private val T_NOTE = "Zapisanie / przypomnienie w kalendarzu"
private val T_SPACED = "Powtórki rozłożone w czasie"

val TECHNIQUE_QUIZ = listOf(
    QuizQuestion(
        "Dzwonisz z budki do informacji, numer okazuje się zajęty, a nie masz czym pisać. Musisz go pamiętać kilka minut.",
        listOf(T_CHUNK, T_FACE, T_ACRO, T_WHY), 0,
        "Podziel numer na grupy po 2–3 cyfry i zamień je na obrazy – grupy mieszczą się w pamięci roboczej, obrazy trzymają się dłużej.",
    ),
    QuizQuestion(
        "Idziesz na przyjęcie i poznasz kilkanaście nowych osób.",
        listOf(T_LOCI, T_FACE, T_CHUNK, T_NOTE), 1,
        "Zamień imię na obraz (Marek – marchewka) i przyczep go do charakterystycznej cechy twarzy. Powtórz imię w rozmowie.",
    ),
    QuizQuestion(
        "Jesteś kelnerem i chcesz zapamiętać zamówienia przy kilku stolikach bez notesu.",
        listOf(T_ACRO, T_LOCI, T_WHY, T_SPACED), 1,
        "Stoliki są gotową ścieżką miejsc – wyobraź sobie każde danie na „swoim” krześle albo stoliku.",
    ),
    QuizQuestion(
        "Szef wydaje Ci pięć poleceń naraz i musisz pamiętać wszystkie.",
        listOf(T_STORY, T_CHUNK, T_FACE, T_SPACED), 0,
        "Połącz polecenia w jedną scenę, w której jedno wynika z drugiego – i powtórz je na głos od razu.",
    ),
    QuizQuestion(
        "Uczysz się do egzaminu, który jest za miesiąc.",
        listOf(T_ACRO, T_CHUNK, T_SPACED, T_FACE), 2,
        "Powtórki rozłożone w czasie (np. po 1, 3, 7 i 14 dniach) z samodzielnym przypominaniem dają najtrwalsze efekty.",
    ),
    QuizQuestion(
        "Musisz zapamiętać kolejność planet albo kolorów tęczy.",
        listOf(T_FACE, T_ACRO, T_NOTE, T_CHUNK), 1,
        "Zdanie z pierwszych liter kolejnych elementów świetnie sprawdza się przy dobrze znanych elementach w ustalonej kolejności.",
    ),
    QuizQuestion(
        "Czytasz artykuł o zdrowiu i chcesz zrozumieć i zapamiętać najważniejsze fakty.",
        listOf(T_WHY, T_CHUNK, T_LOCI, T_FACE), 0,
        "Zadawanie pytania „dlaczego to prawda?” łączy nowe fakty z tym, co już wiesz – lepiej niż samo czytanie.",
    ),
    QuizQuestion(
        "Masz wizytę u dentysty za trzy tygodnie we wtorek o 10:30.",
        listOf(T_STORY, T_NOTE, T_ACRO, T_CHUNK), 1,
        "Rzeczy jednorazowe i odległe najlepiej zapisać – pamięć zostaw na to, czego zapisać się nie da (zakładki godzinowe pomagają doraźnie).",
    ),
    QuizQuestion(
        "Masz wygłosić 10-minutowe przemówienie bez kartki.",
        listOf(T_LOCI, T_FACE, T_CHUNK, T_NOTE), 0,
        "Starożytni mówcy rozkładali kolejne punkty mowy w miejscach znanego budynku – to właśnie ścieżka pamięciowa.",
    ),
    QuizQuestion(
        "Zapominasz w sklepie, po co przyszedłeś/aś, choć lista ma tylko 6 rzeczy.",
        listOf(T_STORY, T_SPACED, T_FACE, T_WHY), 0,
        "Krótką listę połącz w zabawną historyjkę albo rozłóż w mieszkaniu – w sklepie „przejdź” ją w myślach.",
    ),
    QuizQuestion(
        "Uczysz się słówek w obcym języku.",
        listOf(T_CHUNK, T_FACE, T_SPACED, T_ACRO), 2,
        "Fiszki w pudełkach (Leitner) + skojarzenie brzmienia z polskim słowem to sprawdzone połączenie.",
    ),
    QuizQuestion(
        "Nie pamiętasz, czy wysłałeś/aś przelew i czy zamknąłeś/aś drzwi.",
        listOf(T_ACRO, T_WHY, T_LOCI, "Świadome zatrzymanie i powiedzenie na głos „zamykam drzwi”"), 3,
        "Czynności automatyczne nie zapisują się w pamięci. Pomaga skupienie się na chwilę i nazwanie czynności na głos.",
    ),
)

// ---------------------------------------------------------------------------
// Quiz: Fakt czy mit? (o mózgu i pamięci)
// ---------------------------------------------------------------------------

data class MythItem(val statement: String, val isTrue: Boolean, val explanation: String)

val MYTHS = listOf(
    MythItem("Używamy tylko 10% mózgu.", false, "To mit. Badania obrazowe pokazują, że w ciągu dnia pracują wszystkie obszary mózgu, choć nie wszystkie naraz."),
    MythItem("Mózg dorosłego człowieka może tworzyć nowe połączenia między neuronami.", true, "Tak – to neuroplastyczność. Nauka nowych umiejętności zmienia mózg w każdym wieku."),
    MythItem("Po 30. roku życia nie da się już poprawić pamięci.", false, "Nieprawda. Techniki pamięciowe, ruch, sen i nauka działają w każdym wieku."),
    MythItem("Regularny ruch (np. szybki spacer) sprzyja pamięci.", true, "Tak. Wysiłek tlenowy poprawia ukrwienie mózgu i wspiera hipokamp, ważny dla pamięci."),
    MythItem("Sen ma niewielki wpływ na zapamiętywanie.", false, "Wręcz przeciwnie – podczas snu mózg utrwala to, czego nauczyliśmy się w ciągu dnia."),
    MythItem("Wielozadaniowość (robienie kilku rzeczy naraz) osłabia zapamiętywanie.", true, "Tak. Przy podzielonej uwadze informacje zapisują się płycej i gorzej się je potem przywołuje."),
    MythItem("Gry „na mózg” na pewno chronią przed demencją.", false, "Brak na to przekonujących dowodów. Ćwiczenia poprawiają głównie to, co się ćwiczy – stąd ważna różnorodność i życie towarzyskie."),
    MythItem("Przypominanie sobie (sprawdzanie się) uczy lepiej niż ponowne czytanie.", true, "Tak – to tzw. efekt testowania. Każde przypomnienie wzmacnia ślad pamięciowy."),
    MythItem("Powtarzanie wszystkiego naraz tuż przed egzaminem jest najskuteczniejsze.", false, "Powtórki rozłożone w czasie dają znacznie trwalsze efekty niż jednorazowe „zakuwanie”."),
    MythItem("Przewlekły stres może osłabiać pamięć.", true, "Tak. Długotrwale podwyższony kortyzol szkodzi m.in. hipokampowi."),
    MythItem("Kontakty z ludźmi mają znaczenie dla sprawności umysłu.", true, "Tak. Rozmowy i życie towarzyskie angażują pamięć, uwagę i emocje – to jeden z filarów zdrowia mózgu."),
    MythItem("Pamięć fotograficzną można łatwo wytrenować w kilka dni.", false, "Prawdziwa pamięć ejdetyczna jest bardzo rzadka. Mistrzowie pamięci używają technik (obrazy, loci), nie „fotografii”."),
    MythItem("Dziwaczne, przesadzone obrazy zapamiętujemy łatwiej niż zwyczajne.", true, "Tak – mózg lepiej zapisuje to, co niezwykłe, zabawne i poruszające."),
    MythItem("Zapominanie jest zawsze objawem choroby.", false, "Nie. Zapominanie to normalny proces – mózg odsiewa to, co nieistotne. Niepokój budzą nagłe, narastające zmiany."),
    MythItem("Nauka nowego języka lub instrumentu to dobry trening dla mózgu.", true, "Tak. Długotrwała, wymagająca nauka czegoś nowego buduje rezerwę poznawczą."),
)

@Composable
fun QuizScreen(title: String, questions: List<QuizQuestion>, onBack: () -> Unit) {
    val qs = remember { questions.shuffled() }
    var index by remember { mutableIntStateOf(0) }
    var chosen by remember { mutableIntStateOf(-1) }
    var score by remember { mutableIntStateOf(0) }
    if (index >= qs.size) {
        StepScaffold(step = 0, header = title, title = "Wynik: $score z ${qs.size}", instruction = null, onNext = onBack, nextLabel = "Wróć") {
            Text("Wróć do quizu za jakiś czas – sprawdzisz, ile zostało w pamięci.", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }
    val q = qs[index]
    StepScaffold(
        step = 0, header = "$title · ${index + 1} z ${qs.size}", title = q.question, instruction = null,
        onNext = if (chosen >= 0) {
            {
                index++
                chosen = -1
            }
        } else {
            null
        },
        nextLabel = if (index < qs.lastIndex) "Dalej" else "Wynik",
    ) {
        q.options.forEachIndexed { i, o ->
            val label = when {
                chosen < 0 -> o
                i == q.correct -> "✓ $o"
                i == chosen -> "✗ $o"
                else -> o
            }
            OutlinedButton(
                onClick = {
                    if (chosen < 0) {
                        chosen = i
                        if (i == q.correct) score++
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).height(64.dp),
            ) { Text(label, textAlign = TextAlign.Center) }
        }
        if (chosen >= 0) {
            Spacer(Modifier.height(8.dp))
            InstructionCard(q.explanation)
        }
    }
}

@Composable
fun KnowledgeScreen(storage: Storage, onBack: () -> Unit) {
    var mode by remember { mutableStateOf<String?>(null) }
    BackHandler { if (mode == null) onBack() else mode = null }
    val today = remember { LocalDate.now().toEpochDay() }
    val settings = remember { storage.settings() }
    key(mode) {
        when (val m = mode) {
            null -> HubList(
                "📚 Fiszki i quizy",
                "Fiszki w pudełkach Leitnera: karty, które znasz, wracają coraz rzadziej, a trudne – częściej. " +
                    "Quizy pomagają wybierać właściwą technikę i oddzielać fakty od mitów o pamięci.",
                onBack,
            ) {
                Deck.entries.forEach { d ->
                    val cards = remember { deckCards(d, settings) }
                    val due = remember { dueCards(cards, storage.leitner(d), today).size }
                    HubCard(d.emoji, d.title, if (cards.isEmpty()) "Talia pusta – uzupełnij obrazy w ustawieniach" else "Na dziś: ${plural(due, "karta", "karty", "kart")} · w talii ${cards.size}") {
                        mode = d.name
                    }
                }
                HubCard("🌱", "Pięć nowych słów", storage.fiveWordsStatus(today)) { mode = "FIVE" }
                HubCard("🧭", "Którą technikę wybrać?", "Sytuacje z życia – dobierz najlepszy sposób zapamiętania") { mode = "QUIZ" }
                HubCard("🧠", "Fakt czy mit?", "Co naprawdę wiadomo o mózgu i pamięci") { mode = "MYTH" }
            }
            "FIVE" -> FiveWordsScreen(storage) { mode = null }
            "QUIZ" -> QuizScreen("Którą technikę wybrać?", TECHNIQUE_QUIZ) { mode = null }
            "MYTH" -> QuizScreen(
                "Fakt czy mit?",
                MYTHS.map { QuizQuestion(it.statement, listOf("Fakt", "Mit"), if (it.isTrue) 0 else 1, it.explanation) },
            ) { mode = null }
            else -> LeitnerSession(storage, Deck.valueOf(m)) { mode = null }
        }
    }
}
