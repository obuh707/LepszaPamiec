package pl.kognitest

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// ===========================================================================
// Dziennik: (1) styl życia – sen, ruch, spotkania, stres; (2) dziennik dnia –
// wieczorem 3 rzeczy z dnia, a następnego dnia / po tygodniu test „co pamiętasz?”.
// ===========================================================================

data class Lifestyle(val sleep: Int? = null, val move: Int? = null, val social: Boolean? = null, val stress: Int? = null)

fun Storage.lifestyle(): Map<Long, Lifestyle> = runCatching {
    val o = JSONObject(rawString("lifestyle") ?: "{}")
    o.keys().asSequence().associate { k ->
        val v = o.getJSONObject(k)
        k.toLong() to Lifestyle(
            sleep = if (v.has("sl")) v.getInt("sl") else null,
            move = if (v.has("mv")) v.getInt("mv") else null,
            social = if (v.has("so")) v.getBoolean("so") else null,
            stress = if (v.has("st")) v.getInt("st") else null,
        )
    }
}.getOrDefault(emptyMap())

fun Storage.saveLifestyle(day: Long, l: Lifestyle) {
    val o = runCatching { JSONObject(rawString("lifestyle") ?: "{}") }.getOrDefault(JSONObject())
    o.put(day.toString(), JSONObject().also { v ->
        l.sleep?.let { v.put("sl", it) }
        l.move?.let { v.put("mv", it) }
        l.social?.let { v.put("so", it) }
        l.stress?.let { v.put("st", it) }
    })
    putRaw("lifestyle", o.toString())
}

data class JournalTest(val ts: Long, val daysAfter: Int, val score: Int, val max: Int)
data class JournalEntry(val day: Long, val items: List<String>, val tests: List<JournalTest> = emptyList())

fun Storage.journal(): List<JournalEntry> = runCatching {
    JSONArray(rawString("journal") ?: "[]").objectList().map { o ->
        JournalEntry(
            o.getLong("day"), o.getJSONArray("items").stringList(),
            o.optJSONArray("tests")?.objectList()?.map { JournalTest(it.getLong("ts"), it.getInt("d"), it.getInt("s"), it.getInt("m")) } ?: emptyList(),
        )
    }
}.getOrDefault(emptyList()).sortedByDescending { it.day }

fun Storage.saveJournal(entries: List<JournalEntry>) {
    val arr = JSONArray()
    entries.sortedByDescending { it.day }.take(120).forEach { e ->
        arr.put(
            JSONObject().put("day", e.day).put("items", JSONArray(e.items)).put(
                "tests",
                JSONArray().also { a -> e.tests.forEach { t -> a.put(JSONObject().put("ts", t.ts).put("d", t.daysAfter).put("s", t.score).put("m", t.max)) } },
            )
        )
    }
    putRaw("journal", arr.toString())
}

private val PL = Locale.forLanguageTag("pl-PL")

fun dayLabel(day: Long): String {
    val d = LocalDate.ofEpochDay(day)
    val today = LocalDate.now()
    return when (d) {
        today -> "dziś"
        today.minusDays(1) -> "wczoraj"
        else -> d.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", PL))
    }
}

/** Wpis do sprawdzenia: z wczoraj (bez testu) albo sprzed 7+ dni (z jednym testem). */
fun journalDue(entries: List<JournalEntry>, today: Long = LocalDate.now().toEpochDay()): JournalEntry? =
    entries.firstOrNull { it.day < today && it.tests.isEmpty() && today - it.day <= 3 }
        ?: entries.firstOrNull { today - it.day in 7..14 && it.tests.size == 1 }

/** Karta na ekranie głównym: czeka test z dziennika. */
@Composable
fun JournalDueCard(storage: Storage, onOpen: () -> Unit) {
    val due = remember { journalDue(storage.journal()) } ?: return
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("📔", fontSize = 30.sp, modifier = Modifier.padding(end = 12.dp))
            Column(Modifier.weight(1f)) {
                Text("Co pamiętasz z dnia: ${dayLabel(due.day)}?", style = MaterialTheme.typography.titleMedium, color = Palette.Gold)
                Text("Sprawdź, ile zostało z Twojego dziennika.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", fontSize = 32.sp, color = Palette.Gold)
        }
    }
}

// ---------------------------------------------------------------------------
// Ekran dziennika
// ---------------------------------------------------------------------------

@Composable
fun JournalScreen(storage: Storage, onBack: () -> Unit) {
    var mode by remember { mutableIntStateOf(0) } // 0 menu, 1 nowy wpis, 2 test
    var entries by remember { mutableStateOf(storage.journal()) }
    var testing by remember { mutableStateOf<JournalEntry?>(null) }
    val today = remember { LocalDate.now().toEpochDay() }
    BackHandler { if (mode == 0) onBack() else mode = 0 }

    key(mode) {
        when (mode) {
            1 -> JournalEntryScreen { items ->
                entries = (entries.filter { it.day != today } + JournalEntry(today, items)).also { storage.saveJournal(it) }
                mode = 0
            }
            2 -> testing?.let { e ->
                JournalTestScreen(e) { score, max ->
                    val t = JournalTest(System.currentTimeMillis(), (today - e.day).toInt(), score, max)
                    entries = entries.map { if (it.day == e.day) it.copy(tests = it.tests + t) else it }.also { storage.saveJournal(it) }
                    mode = 0
                }
            }
            else -> HubList(
                "📔 Dziennik",
                "Wieczorem zapisz 3 rzeczy z dnia – ze szczegółami. Następnego dnia i po tygodniu sprawdzisz, ile pamiętasz. " +
                    "To trening pamięci na Twoim własnym życiu. Poniżej zapisuj też sen, ruch i stres – Statystyki pokażą, " +
                    "jak wpływają na wyniki treningów.",
                onBack,
            ) {
                LifestyleCard(storage, today)
                val todayEntry = entries.firstOrNull { it.day == today }
                HubCard(
                    "🌙", if (todayEntry == null) "Zapisz dzisiejszy dzień" else "Popraw dzisiejszy wpis",
                    "3 rzeczy z dnia: co się wydarzyło, gdzie, kto, jakie szczegóły",
                ) { mode = 1 }
                journalDue(entries, today)?.let { due ->
                    HubCard("🔎", "Co pamiętasz z dnia: ${dayLabel(due.day)}?", "Przypomnij sobie bez zaglądania, potem porównaj") {
                        testing = due
                        mode = 2
                    }
                }
                if (entries.isNotEmpty()) {
                    SectionCard("Ostatnie wpisy") {
                        entries.take(10).forEach { e ->
                            Column {
                                Text(dayLabel(e.day).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleSmall, color = Palette.Gold)
                                e.items.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                                if (e.tests.isNotEmpty()) {
                                    Text(
                                        e.tests.joinToString(" · ") { "po ${plural(it.daysAfter, "dniu", "dniach", "dniach")}: ${it.score}/${it.max}" },
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LifestyleCard(storage: Storage, today: Long) {
    var l by remember { mutableStateOf(storage.lifestyle()[today] ?: Lifestyle()) }
    fun save(n: Lifestyle) {
        l = n
        storage.saveLifestyle(today, n)
    }
    SectionCard("Dziś: styl życia") {
        ChoiceRow("Sen ostatniej nocy", listOf(5, 6, 7, 8, 9), l.sleep ?: -1, {
            when (it) {
                5 -> "≤5 h"
                9 -> "9+ h"
                else -> "$it h"
            }
        }) { save(l.copy(sleep = it)) }
        ChoiceRow("Ruch (spacer, ćwiczenia)", listOf(0, 15, 30, 60), l.move ?: -1, { if (it == 60) "60+ min" else "$it min" }) {
            save(l.copy(move = it))
        }
        ChoiceRow("Spotkanie lub rozmowa z kimś bliskim", listOf(true, false), l.social, { if (it == true) "Tak" else "Nie" }) {
            save(l.copy(social = it))
        }
        ChoiceRow("Stres (1 – spokój, 5 – duży)", listOf(1, 2, 3, 4, 5), l.stress ?: -1, { "$it" }) { save(l.copy(stress = it)) }
    }
}

@Composable
private fun JournalEntryScreen(onSave: (List<String>) -> Unit) {
    val items = remember { mutableStateListOf("", "", "") }
    var current by remember { mutableIntStateOf(0) }
    val voice = rememberVoiceInput { t -> items[current] = (items[current] + " " + t).trim() }
    StepScaffold(
        step = 0, header = "Dziennik", title = "3 rzeczy z dzisiaj",
        instruction = "Opisz trzy rzeczy z dzisiejszego dnia – małe lub duże. Dodaj szczegóły: gdzie, z kim, co " +
            "zauważyłeś/aś, co czułeś/aś, jaki kolor, smak, dźwięk. Szczegóły to haczyki dla pamięci.",
        onNext = {
            voice.stop()
            onSave(items.map { it.trim() }.filter { it.isNotEmpty() })
        },
        nextEnabled = items.any { it.isNotBlank() },
        nextLabel = "Zapisz",
    ) {
        VoicePanel(voice, "🎤 Dyktuj") {}
        items.indices.forEach { i ->
            OutlinedTextField(
                value = items[i], onValueChange = { items[i] = it }, minLines = 2,
                label = { Text("${i + 1}. " + if (i == current && voice.listening) "dyktujesz tutaj" else "rzecz z dnia") },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            )
            if (voice.voiceMode && i != current) {
                androidx.compose.material3.TextButton(onClick = { current = i }) { Text("Dyktuj do punktu ${i + 1}") }
            }
        }
    }
}

@Composable
private fun JournalTestScreen(e: JournalEntry, onDone: (Int, Int) -> Unit) {
    var stage by remember { mutableIntStateOf(0) }
    var recall by remember { mutableStateOf("") }
    val grades = remember { mutableStateListOf<Int>().also { l -> repeat(e.items.size) { l.add(-1) } } }
    val voice = rememberVoiceInput { t -> recall = (recall + " " + t).trim() }
    LaunchedEffect(stage) { if (stage == 0) voice.autoStart() }

    if (stage == 0) {
        StepScaffold(
            step = 0, header = "Dziennik", title = "Co pamiętasz z dnia: ${dayLabel(e.day)}?",
            instruction = "Bez zaglądania opowiedz albo wpisz, co zapisałeś/aś w dzienniku tego dnia – ze wszystkimi " +
                "szczegółami, jakie pamiętasz. Potem porównasz z zapisem.",
            onNext = {
                voice.stop()
                stage = 1
            },
            nextLabel = "Porównaj z zapisem",
        ) {
            VoicePanel(voice, "🎤 Mów") {}
            OutlinedTextField(value = recall, onValueChange = { recall = it }, minLines = 5, label = { Text("Co pamiętasz") }, modifier = Modifier.fillMaxWidth())
        }
    } else {
        StepScaffold(
            step = 0, header = "Dziennik", title = "Porównaj",
            instruction = "Oceń każdą zapisaną rzecz: przypomniałeś/aś ją sobie w całości, częściowo czy wcale?",
            onNext = { onDone(grades.sumOf { it.coerceAtLeast(0) }, e.items.size * 2) },
            nextEnabled = grades.none { it < 0 },
            nextLabel = "Zapisz wynik",
        ) {
            if (recall.isNotBlank()) {
                SectionCard("Twoje wspomnienie") { Text(recall, style = MaterialTheme.typography.bodyLarge) }
                Spacer(Modifier.height(8.dp))
            }
            e.items.forEachIndexed { i, item ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(item, style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2 to "W całości", 1 to "Częściowo", 0 to "Wcale").forEach { (v, label) ->
                                if (grades[i] == v) {
                                    Button(onClick = {}, modifier = Modifier.weight(1f)) { Text(label) }
                                } else {
                                    OutlinedButton(onClick = { grades[i] = v }, modifier = Modifier.weight(1f)) { Text(label) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
