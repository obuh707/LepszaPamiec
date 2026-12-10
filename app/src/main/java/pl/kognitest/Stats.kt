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
fun ReflectionScreen(onDone: (technique: String?, energy: Int?) -> Unit) {
    var technique by remember { mutableStateOf<String?>(null) }
    var energy by remember { mutableIntStateOf(0) }
    StepScaffold(
        step = 0, header = "Refleksja", title = "Jak Ci poszło zapamiętywanie?",
        instruction = "Dwa szybkie pytania. Po kilku treningach w Statystykach zobaczysz, która technika i pora dnia " +
            "dają Ci najlepsze wyniki.",
        onNext = { onDone(technique, energy.takeIf { it > 0 }) },
        nextLabel = "Pokaż wynik",
    ) {
        Text("Jakiej techniki użyłeś/aś?", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TECHNIQUES.forEach { t ->
                FilterChip(selected = technique == t, onClick = { technique = if (technique == t) null else t }, label = { Text(t) })
            }
        }
        ChoiceRow("Poziom energii (1 – zmęczony, 5 – pełen sił)", listOf(1, 2, 3, 4, 5), energy, { "$it" }) { energy = it }
        TextButton(onClick = { onDone(null, null) }) { Text("Pomiń") }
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
    val insights = listOfNotNull(
        insight(byTechnique, "Technika"),
        insight(byTime, "Pora dnia"),
        insight(byContent, "Rodzaj materiału"),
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
        StatsSection("Technika", byTechnique, "Brak danych – wybierz technikę w refleksji po treningu.")
        StatsSection("Pora dnia", byTime, "")
        StatsSection("Energia", byEnergy, "Brak danych – oceń energię w refleksji po treningu.")
        StatsSection("Rodzaj materiału", byContent, "")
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
