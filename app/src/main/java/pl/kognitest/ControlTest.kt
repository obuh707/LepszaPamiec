package pl.kognitest

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ===========================================================================
// Test kontrolny – raz w miesiącu ta sama procedura, niezależna od codziennych
// ćwiczeń: lista 10 słów (od razu i po kilku minutach), powtarzanie cyfr,
// odejmowanie od 100 po 7, fluencja „zwierzęta”. Pokazuje prawdziwy postęp,
// a nie tylko wprawę w ćwiczeniach („Fitness mózgu”: niezależna miara).
// ===========================================================================

/** Osobne listy – nie występują w zwykłych treningach. */
private val CONTROL_LISTS = listOf(
    listOf("KAŁUŻA", "NAPARSTEK", "BUDKA", "SKRZYDŁO", "KORALE", "BARYŁKA", "PAPRYKA", "ZAMEK", "PIEKARZ", "TRAWNIK"),
    listOf("GUZIK", "FONTANNA", "PIERNIK", "KOMETA", "SZUFLADA", "LATARNIA", "BRZOZA", "KOWAL", "PUDEŁKO", "OBRUS"),
    listOf("PROM", "ROGAL", "MALINA", "ZAPAŁKA", "SKRZYNKA", "POMNIK", "KRET", "FARTUCH", "PŁETWA", "DZBANEK"),
    listOf("TORT", "MOTYKA", "CZAJKA", "ŁOPATA", "MEDAL", "KOŁDRA", "DYNIA", "HAMAK", "SZPILKA", "PALMA"),
)

data class ControlResult(
    val timestamp: Long, val list: Int, val immediate: Int, val delayed: Int,
    val digits: Int, val subtraction: Int, val fluency: Int,
) {
    /** Wynik łączny 0–40. */
    val total: Int get() = immediate + delayed + digits + subtraction + (fluency.coerceAtMost(20) / 2)
}

fun Storage.controlResults(): List<ControlResult> = runCatching {
    JSONArray(rawString("control") ?: "[]").objectList().map {
        ControlResult(it.getLong("ts"), it.getInt("l"), it.getInt("i"), it.getInt("d"), it.getInt("dg"), it.getInt("s"), it.getInt("f"))
    }
}.getOrDefault(emptyList()).sortedByDescending { it.timestamp }

fun Storage.saveControl(r: ControlResult) {
    val arr = runCatching { JSONArray(rawString("control") ?: "[]") }.getOrDefault(JSONArray())
    arr.put(
        JSONObject().put("ts", r.timestamp).put("l", r.list).put("i", r.immediate).put("d", r.delayed)
            .put("dg", r.digits).put("s", r.subtraction).put("f", r.fluency)
    )
    putRaw("control", arr.toString())
}

/** Czy pora na test (nigdy nie robiony po 5 treningach albo 28+ dni od ostatniego). */
fun controlDue(storage: Storage, sessions: Int): Boolean {
    val last = storage.controlResults().firstOrNull() ?: return sessions >= 5
    return System.currentTimeMillis() - last.timestamp >= 28 * MS_DAY
}

@Composable
fun ControlDueCard(onOpen: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("🩺", fontSize = 30.sp, modifier = Modifier.padding(end = 12.dp))
            Column(Modifier.weight(1f)) {
                Text("Pora na test kontrolny", style = MaterialTheme.typography.titleMedium, color = Palette.Gold)
                Text("Raz w miesiącu – sprawdź prawdziwy postęp (ok. 8 minut).", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", fontSize = 32.sp, color = Palette.Gold)
        }
    }
}

@Composable
fun ControlTestScreen(storage: Storage, onBack: () -> Unit) {
    var phase by remember { mutableIntStateOf(0) }
    var results by remember { mutableStateOf(storage.controlResults()) }
    val listIndex = remember { results.size % CONTROL_LISTS.size }
    val words = CONTROL_LISTS[listIndex]
    var immediate by remember { mutableIntStateOf(0) }
    var digits by remember { mutableIntStateOf(0) }
    var subtraction by remember { mutableIntStateOf(0) }
    var fluency by remember { mutableIntStateOf(0) }
    var last by remember { mutableStateOf<ControlResult?>(null) }
    val startedAt = remember { System.currentTimeMillis() }
    BackHandler { if (phase == 0 || phase == 7) onBack() else phase = 0 }

    key(phase) {
        CompositionLocalProvider(LocalStandalone provides true) {
            when (phase) {
                0 -> StepScaffold(
                    step = 0, header = "Test kontrolny", title = "Comiesięczny test pamięci",
                    instruction = "Zawsze ta sama procedura (ok. 8 minut), więc wyniki z kolejnych miesięcy można porównywać: " +
                        "1) zapamiętasz 10 słów, 2) powtarzanie cyfr, 3) odejmowanie od 100 po 7, 4) minuta nazw zwierząt, " +
                        "5) przypomnisz sobie słowa z początku. Rób go w podobnych warunkach – o podobnej porze, wypoczęty/a.",
                    onNext = { phase = 1 }, nextLabel = "Zaczynam",
                ) {
                    if (results.isEmpty()) {
                        Text("To będzie Twój pierwszy test – punkt odniesienia na przyszłość.", style = MaterialTheme.typography.bodyLarge)
                    } else {
                        ControlHistory(results)
                    }
                }
                1 -> MemorizeFor(Material.Words(words), 45, Settings(), step = 0, headerText = "Test kontrolny") { phase = 2 }
                2 -> WordsRecallScreen(words.size, 0, emptyList(), cue = "Test kontrolny – podaj słowa, które pamiętasz.") { a ->
                    immediate = wordOutcome(words, a).items.count { it.correct }
                    phase = 3
                }
                3 -> DigitsExercise { r ->
                    digits = r.score
                    phase = 4
                }
                4 -> SubtractionExercise({ r ->
                    subtraction = r.score
                    phase = 5
                }, fixedStart = 100, fixedStep = 7)
                5 -> FluencyExercise({ r ->
                    fluency = r.note.substringAfter("słów: ").substringBefore(" ").toIntOrNull() ?: r.score
                    phase = 6
                }, category = "zwierzęta")
                6 -> WordsRecallScreen(
                    words.size, 0, emptyList(),
                    cue = "Przypomnij sobie 10 słów z początku testu – bez podpowiedzi.",
                ) { a ->
                    val r = ControlResult(
                        System.currentTimeMillis(), listIndex, immediate,
                        wordOutcome(words, a).items.count { it.correct }, digits, subtraction, fluency,
                    )
                    storage.saveControl(r)
                    storage.addPractice(((System.currentTimeMillis() - startedAt) / 1000).toInt())
                    results = storage.controlResults()
                    last = r
                    phase = 7
                }
                else -> StepScaffold(
                    step = 0, header = "Test kontrolny", title = "Wynik: ${last?.total ?: 0} / 40",
                    instruction = "Porównuj wyniki z kolejnych miesięcy. Pojedynczy słabszy dzień nic nie znaczy – liczy się trend. " +
                        "Gdyby wyniki wyraźnie spadały przez kilka miesięcy, warto porozmawiać z lekarzem.",
                    onNext = onBack, nextLabel = "Wróć",
                ) {
                    last?.let { r ->
                        Text("Słowa od razu: ${r.immediate}/10", style = MaterialTheme.typography.titleMedium)
                        Text("Słowa po kilku minutach: ${r.delayed}/10", style = MaterialTheme.typography.titleMedium)
                        Text("Powtarzanie cyfr: ${r.digits}/4", style = MaterialTheme.typography.titleMedium)
                        Text("Odejmowanie po 7: ${r.subtraction}/6", style = MaterialTheme.typography.titleMedium)
                        Text("Zwierzęta w minutę: ${r.fluency}", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                    ControlHistory(results)
                }
            }
        }
    }
}

@Composable
private fun ControlHistory(results: List<ControlResult>) {
    val fmt = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }
    SectionCard("Poprzednie testy") {
        if (results.size >= 2) {
            ScoreChart(results.reversed().map { it.total / 40f }, Modifier.fillMaxWidth().height(80.dp), slots = 12)
        }
        results.take(12).forEach { r ->
            Text(
                "${fmt.format(Date(r.timestamp))}: ${r.total}/40 · słowa ${r.immediate}+${r.delayed} · cyfry ${r.digits} · " +
                    "odejm. ${r.subtraction} · zwierzęta ${r.fluency}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
