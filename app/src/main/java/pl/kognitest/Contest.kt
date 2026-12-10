package pl.kognitest

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.min

/** [textual] – zapamiętywanie z listy i odpowiedź wpisywana; pozostałe korzystają z ekranów treningu. */
enum class Discipline(val label: String, val emoji: String, val textual: Boolean) {
    DIGITS("Cyfry", "🔢", true),
    BINARY("Cyfry binarne", "⚫", true),
    WORDS("Słowa", "📝", true),
    SPOKEN("Cyfry ze słuchu", "👂", true),
    DATES("Daty", "📜", false),
    CARDS("Karty", "🃏", false),
    IMAGES("Obrazy abstrakcyjne", "🎨", false),
}

fun contestSize(d: Discipline, minutes: Int) = when (d) {
    Discipline.DIGITS -> if (minutes == 1) 40 else 120
    Discipline.BINARY -> if (minutes == 1) 60 else 180
    Discipline.WORDS -> if (minutes == 1) 20 else 60
    Discipline.SPOKEN -> if (minutes == 1) 30 else 100
    Discipline.DATES -> if (minutes == 1) 8 else 30
    Discipline.CARDS -> if (minutes == 1) 13 else 52
    Discipline.IMAGES -> if (minutes == 1) 9 else 30
}

private fun disciplineRule(d: Discipline, max: Int) = when (d) {
    Discipline.DIGITS -> "$max cyfr w wierszach po 10. Bezbłędny wiersz = 10 pkt, jeden błąd = 5 pkt."
    Discipline.BINARY -> "$max zer i jedynek w wierszach po 10. Wskazówka: trójki zamieniaj na cyfry (000 = 0, 001 = 1 … 111 = 7)."
    Discipline.WORDS -> "$max słów. Punkt za każde słowo na właściwej pozycji."
    Discipline.SPOKEN -> "Lektor czyta $max cyfr, jedną na sekundę. Liczą się cyfry od początku do pierwszego błędu."
    Discipline.DATES -> "$max zmyślonych wydarzeń z latami. Punkt za każdy poprawny rok."
    Discipline.CARDS -> "$max kart. Punkt za każdą kartę na właściwej pozycji."
    Discipline.IMAGES -> "$max obrazów. Punkt za każdy obraz na właściwej pozycji."
}

/** Cyfry liczone wierszami po 10: bezbłędny wiersz = 10 pkt, jeden błąd = 5 pkt, więcej = 0. */
fun scoreDigits(target: String, typed: String): Int {
    var score = 0
    for (start in target.indices step 10) {
        val row = target.substring(start, min(start + 10, target.length))
        val answer = typed.drop(start).take(row.length)
        if (answer.isEmpty()) continue
        val errors = row.indices.count { i -> answer.getOrNull(i) != row[i] }
        score += when (errors) {
            0 -> row.length
            1 -> row.length / 2
            else -> 0
        }
    }
    return score
}

/** Cyfry ze słuchu: liczy się ciąg poprawnych cyfr od początku do pierwszego błędu. */
fun scoreSpoken(target: String, typed: String): Int =
    target.indices.takeWhile { i -> typed.getOrNull(i) == target[i] }.count()

/** Słowa: punkt za każde słowo na właściwej pozycji. */
fun scoreWords(target: List<String>, typed: List<String>): Int =
    target.indices.count { i -> typed.getOrNull(i)?.let { answerMatches(it, target[i]) } == true }

private enum class ContestPhase { SETUP, MEMORIZE, RECALL, RESULT }

@Composable
fun ContestScreen(storage: Storage, onBack: () -> Unit) {
    val settings = remember { storage.settings() }
    var phase by remember { mutableStateOf(ContestPhase.SETUP) }
    var discipline by remember { mutableStateOf(Discipline.DIGITS) }
    var minutes by remember { mutableIntStateOf(1) }
    var target by remember { mutableStateOf("") }            // cyfry / zera-jedynki
    var words by remember { mutableStateOf(listOf<String>()) }
    var material by remember { mutableStateOf<Material?>(null) } // daty, karty, obrazy
    var typed by remember { mutableStateOf("") }
    var score by remember { mutableIntStateOf(0) }
    var previousBest by remember { mutableIntStateOf(0) }
    var results by remember { mutableStateOf(storage.contestResults()) }

    val max = contestSize(discipline, minutes)
    val header = "Zawody · ${discipline.emoji} ${discipline.label} · $minutes min"

    BackHandler { if (phase == ContestPhase.SETUP || phase == ContestPhase.RESULT) onBack() else phase = ContestPhase.SETUP }

    fun typedWords() = typed.split(Regex("[\\s,;]+")).filter { it.isNotBlank() }

    fun record(newScore: Int) {
        score = newScore
        previousBest = results.filter { it.discipline == discipline.name && it.minutes == minutes }.maxOfOrNull { it.score } ?: 0
        storage.saveContest(ContestResult(System.currentTimeMillis(), discipline.name, minutes, score, max))
        results = storage.contestResults()
        phase = ContestPhase.RESULT
    }

    fun finishText() {
        record(
            when (discipline) {
                Discipline.DIGITS -> scoreDigits(target, typed.filter(Char::isDigit))
                Discipline.BINARY -> scoreDigits(target, typed.filter { it == '0' || it == '1' })
                Discipline.SPOKEN -> scoreSpoken(target, digitsFromText(typed))
                else -> scoreWords(words, typedWords())
            }
        )
    }

    fun start() {
        typed = ""
        target = when (discipline) {
            Discipline.BINARY -> (1..max).map { (0..1).random() }.joinToString("")
            else -> (1..max).map { (0..9).random() }.joinToString("")
        }
        words = WORD_BANK.shuffled().take(min(max, WORD_BANK.size))
        material = when (discipline) {
            Discipline.DATES -> Material.Dates(generateDates(max))
            Discipline.CARDS -> Material.Cards(FULL_DECK.shuffled().take(max))
            Discipline.IMAGES -> Material.Abstract(generateSeeds(max))
            else -> null
        }
        phase = ContestPhase.MEMORIZE
    }

    when (phase) {
        ContestPhase.SETUP -> Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz") }
                Text("🏆 Zawody pamięci", style = MaterialTheme.typography.headlineSmall)
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                InstructionCard(
                    "Jak w sporcie pamięci: masz określony czas, żeby zapamiętać jak najwięcej, a zaraz potem odtwarzasz " +
                        "wszystko po kolei. Bij własne rekordy!"
                )
                SectionCard("Konkurencja") {
                    Discipline.entries.forEach { d ->
                        Row(
                            Modifier.fillMaxWidth().clickable { discipline = d },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = d == discipline, onClick = { discipline = d })
                            Text("${d.emoji}  ${d.label}", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                ChoiceRow(
                    if (discipline == Discipline.SPOKEN) "Długość" else "Czas zapamiętywania",
                    listOf(1, 5), minutes,
                    { if (discipline == Discipline.SPOKEN) "${contestSize(Discipline.SPOKEN, it)} cyfr" else "$it min" },
                ) { minutes = it }
                Text(
                    disciplineRule(discipline, max),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SectionCard("Twoje rekordy") {
                    Discipline.entries.forEach { d ->
                        listOf(1, 5).forEach { m ->
                            val best = results.filter { it.discipline == d.name && it.minutes == m }.maxByOrNull { it.score }
                            if (best != null || d == discipline) {
                                Row(Modifier.fillMaxWidth()) {
                                    Text(
                                        "${d.emoji} ${d.label} · " + if (d == Discipline.SPOKEN) "${contestSize(d, m)} cyfr" else "$m min",
                                        Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
                                    )
                                    Text(
                                        best?.let { "${it.score} / ${it.max}" } ?: "—",
                                        style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
                                        color = if (best != null) Palette.Gold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Button(onClick = { start() }, modifier = Modifier.fillMaxWidth().padding(16.dp).height(60.dp)) {
                Text("▶  Start", fontSize = 20.sp)
            }
        }

        ContestPhase.MEMORIZE -> {
            val m = material
            when {
                discipline == Discipline.SPOKEN -> SpokenMemorizeScreen(target, 0, header) { phase = ContestPhase.RECALL }
                m != null -> MemorizeFor(m, minutes * 60, settings, step = 0, headerText = header) { phase = ContestPhase.RECALL }
                else -> TextMemorize(discipline, minutes, header, target, words) { phase = ContestPhase.RECALL }
            }
        }

        ContestPhase.RECALL -> {
            val m = material
            if (m != null) {
                RecallFor(m, -1, settings) { o -> record(o.items.count { it.correct }) }
            } else {
                StepScaffold(
                    step = 0, header = header, title = "Odtwórz z pamięci",
                    instruction = when (discipline) {
                        Discipline.WORDS -> "Wpisz słowa po kolei, oddzielając je spacją albo nową linią. Jeśli nie pamiętasz słowa, wpisz w jego miejsce „-”."
                        Discipline.BINARY -> "Wpisz zera i jedynki po kolei. Odstępy i nowe linie nie mają znaczenia."
                        else -> "Wpisz cyfry po kolei. Odstępy i nowe linie nie mają znaczenia."
                    },
                    onNext = { finishText() },
                    nextLabel = "Sprawdź wynik",
                ) {
                    val count = when (discipline) {
                        Discipline.WORDS -> typedWords().size
                        Discipline.BINARY -> typed.count { it == '0' || it == '1' }
                        else -> typed.count(Char::isDigit)
                    }
                    Text(
                        "Wpisano: $count / $max",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = typed,
                        onValueChange = { typed = it },
                        minLines = 8,
                        textStyle = if (discipline == Discipline.WORDS) {
                            MaterialTheme.typography.titleMedium
                        } else {
                            MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace)
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (discipline == Discipline.WORDS) KeyboardType.Text else KeyboardType.Number,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        ContestPhase.RESULT -> Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(header, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
            ScoreRing(score, max)
            if (score > previousBest && score > 0) {
                PerfectBadge(if (previousBest == 0) "🏆 Pierwszy rekord!" else "🏆 Nowy rekord! (było $previousBest)")
            } else if (previousBest > 0) {
                Text("Rekord: $previousBest", style = MaterialTheme.typography.bodyLarge, color = Palette.Gold)
            }
            if (discipline == Discipline.DIGITS || discipline == Discipline.BINARY || discipline == Discipline.SPOKEN) {
                SectionCard("Porównanie") {
                    val t = if (discipline == Discipline.SPOKEN) digitsFromText(typed) else typed.filter { it.isDigit() }
                    target.chunked(10).forEachIndexed { i, row ->
                        val ans = t.drop(i * 10).take(10)
                        val errors = row.indices.count { k -> ans.getOrNull(k) != row[k] }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (ans.isEmpty()) "–" else if (errors == 0) "✓" else if (errors == 1) "½" else "✗",
                                Modifier.width(28.dp), fontWeight = FontWeight.Bold,
                                color = when {
                                    ans.isEmpty() -> MaterialTheme.colorScheme.onSurfaceVariant
                                    errors == 0 -> Palette.Good
                                    errors == 1 -> Palette.Gold
                                    else -> Palette.Bad
                                },
                            )
                            Column {
                                Text(row, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyLarge)
                                if (ans.isNotEmpty() && errors > 0) {
                                    Text(
                                        ans, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (discipline == Discipline.WORDS) {
                SectionCard("Porównanie") {
                    val tw = typedWords()
                    words.forEachIndexed { i, w ->
                        val a = tw.getOrNull(i)
                        val ok = a != null && answerMatches(a, w)
                        Row(Modifier.fillMaxWidth()) {
                            Text(if (ok) "✓" else "✗", Modifier.width(28.dp), color = if (ok) Palette.Good else Palette.Bad, fontWeight = FontWeight.Bold)
                            Text("${i + 1}. $w", Modifier.weight(1f))
                            if (!ok && a != null) Text("Ty: $a", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Button(onClick = { phase = ContestPhase.SETUP }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text("Jeszcze raz", fontSize = 18.sp)
            }
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Menu") }
        }
    }
}

/** Zapamiętywanie konkurencji tekstowych (cyfry, zera-jedynki, słowa) na czas. */
@Composable
private fun TextMemorize(
    discipline: Discipline,
    minutes: Int,
    header: String,
    target: String,
    words: List<String>,
    onDone: () -> Unit,
) {
    var left by remember { mutableIntStateOf(minutes * 60) }
    LaunchedEffect(Unit) {
        while (left > 0) {
            delay(1000)
            left--
        }
        onDone()
    }
    StepScaffold(
        step = 0, header = header, title = "Zapamiętuj",
        instruction = null,
        onNext = onDone,
        nextLabel = "Gotowe – przechodzę do odpowiedzi",
    ) {
        Text(
            "%d:%02d".format(left / 60, left % 60),
            style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary,
        )
        LinearProgressIndicator(progress = { left.toFloat() / (minutes * 60) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        if (discipline == Discipline.WORDS) {
            words.chunked(2).forEachIndexed { r, pair ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    pair.forEachIndexed { c, w ->
                        Text("${r * 2 + c + 1}. $w", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        } else {
            target.chunked(10).forEachIndexed { i, row ->
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${i + 1}.", Modifier.width(36.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        row.chunked(5).joinToString("  "),
                        fontFamily = FontFamily.Monospace, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
