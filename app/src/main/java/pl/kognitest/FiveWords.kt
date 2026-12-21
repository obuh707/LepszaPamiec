package pl.kognitest

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

// ===========================================================================
// Pięć nowych słów: dziś poznajesz, następnego dnia podajesz znaczenie i układasz zdanie
// ===========================================================================

private data class FiveWords(val day: Long, val words: List<String>, val seen: List<String>, val tested: Boolean)

private fun Storage.fiveWords(): FiveWords? = rawString("fiveWords")?.let { raw ->
    runCatching {
        val o = JSONObject(raw)
        FiveWords(o.getLong("d"), o.getJSONArray("w").stringList(), o.getJSONArray("s").stringList(), o.getBoolean("t"))
    }.getOrNull()
}

private fun Storage.saveFiveWords(f: FiveWords) = putRaw(
    "fiveWords",
    JSONObject().put("d", f.day).put("w", JSONArray(f.words)).put("s", JSONArray(f.seen)).put("t", f.tested).toString(),
)

fun Storage.fiveWordsStatus(today: Long): String {
    val f = fiveWords()
    return when {
        f == null || f.tested -> "Poznaj 5 rzadkich słów – jutro sprawdzisz, co zostało"
        f.day < today -> "Czeka test z poznanych słów!"
        else -> "Poznane dziś – test jutro"
    }
}

/** 5 słów, których jeszcze nie było; gdy bank się skończy – od nowa. */
private fun nextFive(seen: List<String>): List<PairItem> {
    val fresh = RARE_WORDS.filter { it.cue !in seen }.shuffled()
    return (fresh + RARE_WORDS.filter { it.cue in seen }.shuffled()).take(5)
}

@Composable
fun FiveWordsScreen(storage: Storage, onBack: () -> Unit) {
    val today = remember { LocalDate.now().toEpochDay() }
    var state by remember { mutableStateOf(storage.fiveWords()) }
    val f = state
    when {
        f == null || f.tested -> {
            val words = remember { nextFive(f?.seen ?: emptyList()) }
            StepScaffold(
                step = 0, header = "Pięć nowych słów", title = "Poznaj słowa",
                instruction = "Przeczytaj każde słowo i znaczenie na głos, a potem ułóż z nim zdanie o sobie. Spróbuj użyć ich dziś " +
                    "w rozmowie. Jutro podasz znaczenia z pamięci.",
                onNext = {
                    val old = f?.seen.orEmpty()
                    val cues = words.map { it.cue }
                    val seen = if (old.size + 5 > RARE_WORDS.size) cues else (old + cues).distinct()
                    val next = FiveWords(today, cues, seen, false)
                    storage.saveFiveWords(next)
                    state = next
                },
                nextLabel = "Zapamiętam – test jutro",
            ) { WordCards(words) }
        }
        f.day >= today -> StepScaffold(
            step = 0, header = "Pięć nowych słów", title = "Słowa na dziś",
            instruction = "Użyj dziś choć jednego z nich w rozmowie albo wiadomości. Test będzie czekał jutro.",
            onNext = onBack, nextLabel = "Wróć",
        ) { WordCards(RARE_WORDS.filter { it.cue in f.words }) }
        else -> FiveWordsTest(
            words = remember { RARE_WORDS.filter { it.cue in f.words }.shuffled() },
            onFinish = {
                val next = f.copy(tested = true)
                storage.saveFiveWords(next)
                storage.addPractice(120)
            },
            onMore = { state = storage.fiveWords() },
        )
    }
}

@Composable
private fun WordCards(words: List<PairItem>) {
    words.forEach { w ->
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(w.cue, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(w.target, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun FiveWordsTest(words: List<PairItem>, onFinish: () -> Unit, onMore: () -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    var known by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var sentence by remember { mutableStateOf("") }
    var shown by remember { mutableStateOf(false) }

    if (index >= words.size) {
        StepScaffold(
            step = 0, header = "Pięć nowych słów", title = "Wynik: $known z ${words.size}",
            instruction = "Słowa wracają też w fiszkach (talia „Trudne słowa”) – tam utrwalisz je na dłużej.",
            onNext = onMore, nextLabel = "Poznaj kolejne pięć",
        ) { WordCards(words) }
        return
    }
    val w = words[index]
    fun next(ok: Boolean) {
        if (ok) known++
        input = ""
        sentence = ""
        shown = false
        index++
        if (index == words.size) onFinish()
    }
    StepScaffold(
        step = 0, header = "Pięć nowych słów · test", title = "${index + 1} z ${words.size}",
        instruction = if (shown) "Porównaj swoją odpowiedź i oceń się uczciwie." else "Napisz, co znaczy to słowo, i użyj go w zdaniu. Możesz też powiedzieć to na głos.",
    ) {
        Text(w.cue, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(input, { input = it }, label = { Text("Znaczenie") }, readOnly = shown, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(sentence, { sentence = it }, label = { Text("Moje zdanie") }, readOnly = shown, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        if (!shown) {
            Button(onClick = { shown = true }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Pokaż znaczenie") }
        } else {
            Text(w.target, style = MaterialTheme.typography.titleLarge, color = Palette.Gold)
            Spacer(Modifier.height(12.dp))
            Button(onClick = { next(true) }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("✓ Pamiętałem/am") }
            Spacer(Modifier.height(8.dp))
            androidx.compose.material3.OutlinedButton(onClick = { next(false) }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("✗ Nie pamiętałem/am") }
        }
    }
}
