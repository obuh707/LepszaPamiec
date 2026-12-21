package pl.kognitest

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------------------
// Refleksja po treningu
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReflectionScreen(onDone: (technique: String?, energy: Int?, vividness: Int?) -> Unit) {
    var technique by remember { mutableStateOf<String?>(null) }
    var energy by remember { mutableIntStateOf(0) }
    var vivid by remember { mutableIntStateOf(0) }
    StepScaffold(
        step = 0, header = "Refleksja", title = "Jak Ci poszło zapamiętywanie?",
        instruction = "Trzy szybkie pytania. Po kilku treningach w Statystykach zobaczysz, która technika, pora dnia " +
            "i jak wyraźne obrazy dają Ci najlepsze wyniki.",
        onNext = { onDone(technique, energy.takeIf { it > 0 }, vivid.takeIf { it > 0 }) },
        nextLabel = "Pokaż wynik",
    ) {
        Text("Jakiej techniki użyłeś/aś?", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TECHNIQUES.forEach { t ->
                FilterChip(selected = technique == t, onClick = { technique = if (technique == t) null else t }, label = { Text(t) })
            }
        }
        ChoiceRow("Poziom energii (1 – zmęczony, 5 – pełen sił)", listOf(1, 2, 3, 4, 5), energy, { "$it" }) { energy = it }
        ChoiceRow("Jak wyraźne były Twoje wyobrażenia? (1 – brak obrazu, 5 – jak na żywo)", listOf(1, 2, 3, 4, 5), vivid, { "$it" }) { vivid = it }
        TextButton(onClick = { onDone(null, null, null) }) { Text("Pomiń") }
    }
}

// ---------------------------------------------------------------------------
// Statystyki
// ---------------------------------------------------------------------------

@Composable
fun StatsScreen(storage: Storage, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val sessions = remember { storage.load() }
    val byTechnique = remember { groupStats(sessions) { it.technique } }
    val byTime = remember { groupStats(sessions) { timeOfDay(it.timestamp) } }
    val byEnergy = remember { groupStats(sessions) { s -> s.energy?.let { "Energia $it" } } }
    val byContent = remember { groupStats(sessions) { "${it.content.emoji} ${it.content.label}" } }
    val byVivid = remember { groupStats(sessions) { s -> s.vividness?.let { "Wyrazistość $it" } } }
    val lifestyle = remember { storage.lifestyle() }
    val bySleep = remember { groupStats(sessions) { s -> lifestyle[s.date().toEpochDay()]?.sleep?.let { sleepLabel(it) } } }
    val byMove = remember { groupStats(sessions) { s -> lifestyle[s.date().toEpochDay()]?.move?.let { moveLabel(it) } } }
    val byStress = remember { groupStats(sessions) { s -> lifestyle[s.date().toEpochDay()]?.stress?.let { "Stres $it" } } }
    val mindDays = remember { storage.mindfulDays() }
    val byMindful = remember { groupStats(sessions) { s -> if (mindDays.isEmpty()) null else if (s.date().toEpochDay() in mindDays) "Dzień z ćwiczeniem uważności" else "Dzień bez ćwiczenia" } }
    val intentions = remember { sessions.mapNotNull { it.intentionDone } }
    val calibration = remember { calibration(sessions) }
    val hours = remember { trainingHours(sessions, storage) }
    val insights = listOfNotNull(
        insight(byTechnique, "Technika"),
        insight(byTime, "Pora dnia"),
        insight(byContent, "Rodzaj materiału"),
        insight(byVivid, "Wyrazistość obrazów"),
        insight(bySleep, "Sen"),
        insight(byMove, "Ruch"),
        insight(byMindful, "Uważność"),
    )
    HubList(
        "📊 Statystyki",
        "Średnie wyniki treningów w podziale na technikę, porę dnia, energię i rodzaj materiału. " +
            "Technikę i energię zapisujesz w krótkiej refleksji po treningu.",
        onBack,
    ) {
        if (sessions.isEmpty()) {
            Text("Brak treningów – wróć tu po kilku sesjach.", style = MaterialTheme.typography.bodyLarge)
            return@HubList
        }
        if (insights.isNotEmpty()) {
            SectionCard("💡 Wnioski") {
                insights.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
            }
        } else {
            Text(
                "Wnioski pojawią się, gdy w grupach będzie po co najmniej 3 treningi i różnica okaże się wyraźna.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SectionCard("⏱️ Czas treningu (ostatnie 8 tygodni)") {
            Text(
                "Łącznie ok. ${"%.1f".format(hours)} h z zalecanych 15 h. Według „Fitness mózgu” wyraźna poprawa wymaga " +
                    "około 15 godzin ćwiczenia w ciągu 8 tygodni – i dalszej regularności.",
                style = MaterialTheme.typography.bodyMedium,
            )
            androidx.compose.material3.LinearProgressIndicator(progress = { (hours / 15f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
        }
        calibration?.let { c ->
            SectionCard("🎯 Czy dobrze oceniasz swoją pamięć?") {
                Text(c, style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (intentions.isNotEmpty()) {
            SectionCard("🔔 Pamiętaj, żeby…") {
                Text("Wykonane zamiary: ${intentions.count { it }} z ${intentions.size}", style = MaterialTheme.typography.bodyLarge)
            }
        }
        StatsSection("Technika", byTechnique, "Brak danych – wybierz technikę w refleksji po treningu.")
        StatsSection("Pora dnia", byTime, "")
        StatsSection("Energia", byEnergy, "Brak danych – oceń energię w refleksji po treningu.")
        StatsSection("Rodzaj materiału", byContent, "")
        StatsSection("Wyrazistość wyobrażeń", byVivid, "Brak danych – oceń wyrazistość w refleksji po treningu.")
        StatsSection("Sen poprzedniej nocy", bySleep, "Brak danych – wypełniaj dziennik stylu życia (📔 Dziennik).")
        StatsSection("Ruch tego dnia", byMove, "")
        StatsSection("Stres tego dnia", byStress, "")
        StatsSection("Uważność tego dnia", byMindful, "Brak danych – zrób ćwiczenie z działu 🧘 Uważność i skupienie.")
    }
}

@Composable
private fun StatsSection(title: String, rows: List<StatRow>, empty: String) {
    SectionCard(title) {
        if (rows.isEmpty()) {
            Text(empty, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        rows.forEach { r ->
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(r.label, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "${(r.average * 100).toInt()}% · ${r.count}×",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box(
                    Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        Modifier.fillMaxWidth(r.average.coerceIn(0.02f, 1f)).fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp)).background(Palette.Gold),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Przewidywanie wyniku (metapamięć)
// ---------------------------------------------------------------------------

/** Liczba ocenianych pozycji dla materiału. */
fun expectedItems(m: Material): Int = when (m) {
    is Material.Words -> m.words.size
    is Material.Order -> m.sequence.size
    is Material.Cards -> m.cards.size
    is Material.Abstract -> m.seeds.size
    is Material.Number -> m.digits.length
    is Material.Spoken -> m.digits.length
    is Material.Password -> m.text.length
    is Material.Grid -> m.items.size
    is Material.MyList -> m.items.size
    is Material.Route -> m.path.size - 1
    is Material.Verbatim -> verbatimById(m.textId).text.split(Regex("\\s+")).count { w -> w.any(Char::isLetterOrDigit) }
    is Material.Commands -> m.items.size
    is Material.CatWords -> m.words.size
    is Material.PutAway -> m.items.size
    else -> questionsFor(m).size
}

@Composable
fun PredictionScreen(max: Int, onDone: (Int?) -> Unit) {
    StepScaffold(
        step = 3, header = "Przewidywanie", title = "Ile zapamiętałeś/aś?",
        instruction = "Zanim sprawdzisz, oszacuj: ile z $max pozycji podasz poprawnie? Ludzie często źle oceniają, co " +
            "naprawdę pamiętają – to ćwiczenie uczy trafnej oceny.",
    ) {
        (0..max).toList().chunked(6).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { n ->
                    androidx.compose.material3.OutlinedButton(
                        onClick = { onDone(n) },
                        modifier = Modifier.weight(1f).height(52.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    ) { Text("$n") }
                }
                repeat(6 - row.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
        }
        TextButton(onClick = { onDone(null) }) { Text("Pomiń") }
    }
}

/** Opis trafności przewidywań (min. 3 treningi z przewidywaniem). */
fun calibration(sessions: List<Session>): String? {
    val withPred = sessions.filter { it.predicted != null && it.total > 0 }
    if (withPred.size < 3) return null
    val diffs = withPred.map { (it.predicted!! - it.score).toFloat() / it.total }
    val avg = diffs.average()
    val exact = withPred.count { it.predicted == it.score }
    val pct = (kotlin.math.abs(avg) * 100).toInt()
    return "Trafne przewidywania: $exact z ${withPred.size}. " + when {
        avg > 0.08 -> "Zwykle przeceniasz swój wynik (średnio o $pct% pozycji) – sprawdzaj się częściej, zamiast zakładać, że umiesz."
        avg < -0.08 -> "Zwykle nie doceniasz swojej pamięci (średnio o $pct% pozycji) – pamiętasz więcej, niż myślisz."
        else -> "Dobrze oceniasz swoją pamięć – średnia różnica to tylko $pct% pozycji."
    }
}

/** Godziny ćwiczeń w ostatnich 8 tygodniach: treningi (czas lub ok. 4 min) + czas z innych ćwiczeń. */
fun trainingHours(sessions: List<Session>, storage: Storage): Float {
    val from = System.currentTimeMillis() - 56 * MS_DAY
    val train = sessions.filter { it.timestamp >= from }.sumOf { it.durationSec ?: 240 }
    return (train + storage.practiceSecondsSince(from)) / 3600f
}

fun sleepLabel(h: Int) = when {
    h < 6 -> "Sen poniżej 6 h"
    h < 7 -> "Sen 6 h"
    h < 8 -> "Sen 7 h"
    else -> "Sen 8 h i więcej"
}

fun moveLabel(min: Int) = when {
    min == 0 -> "Bez ruchu"
    min < 30 -> "Ruch do 30 min"
    else -> "Ruch 30 min i więcej"
}
