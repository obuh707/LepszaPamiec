package pl.kognitest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------------------------------------------------------------------------
// Logika GSP (system par cyfr): klucz spółgłosek → kod słowa → propozycje
// ---------------------------------------------------------------------------

val GSP_PAIRS: List<String> = (0..99).map { "%02d".format(it) }

/** Dodatkowe krótkie rzeczowniki dla propozycji GSP. */
private val GSP_EXTRA = listOf(
    "sos", "sadza", "sen", "sum", "ser", "sala", "suszarka", "sok", "sowa", "taca", "tata", "tona", "tama",
    "tur", "tulipan", "teczka", "tygrys", "tafla", "tuba", "nos", "nuta", "niania", "nora", "nil", "noga",
    "nawa", "niebo", "mysz", "meta", "mina", "mama", "mur", "mleko", "mucha", "mak", "mewa", "mapa", "ryż", "rata",
    "rana", "rum", "rura", "rolka", "ryj", "rak", "rower", "ryba", "las", "lody", "lina", "lama", "lara", "lalka",
    "lasso", "lok", "lew", "lupa", "jeż", "szyja", "czapka", "jodła", "szal", "czajnik", "jajo", "szuflada", "czek",
    "szafa", "kosz", "kot", "kino", "kamień", "kura", "kula", "koszyk", "kok", "kawa", "kapa", "gęś", "góra",
    "gol", "fosa", "foka", "fala", "farma", "flet", "woda", "wino", "wór", "wilk", "waza", "pies", "pot", "pan",
    "pomidor", "pera", "palma", "pociąg", "pakunek", "pawian", "papuga", "beza", "but", "bana", "bum", "bar",
    "bal", "beczka", "bok", "bawół", "baba", "zupa", "dom", "dynia", "dama", "deska", "dziób", "gitara",
)

/** Rozbiór klucza: litera/dwuznak → cyfra. */
private fun parseKey(key: List<String>): Map<String, Char> =
    key.flatMapIndexed { d, letters ->
        letters.lowercase().split(Regex("[\\s,]+")).filter { it.isNotBlank() }.map { normalizeWord(it) to ('0' + d) }
    }.toMap()

/** Kod słowa: cyfry pierwszych dwóch spółgłosek z klucza (rz traktujemy jak „z”, ch pomijamy). */
fun gspCode(word: String, key: List<String>): String {
    val map = parseKey(key)
    val w = normalizeWord(word).replace("rz", "z").replace("ch", "h")
    val out = StringBuilder()
    var i = 0
    while (i < w.length && out.length < 2) {
        val two = if (i + 1 < w.length) w.substring(i, i + 2) else ""
        when {
            two.isNotEmpty() && map.containsKey(two) -> {
                out.append(map.getValue(two)); i += 2
            }
            map.containsKey(w[i].toString()) -> {
                out.append(map.getValue(w[i].toString())); i += 1
            }
            else -> i += 1
        }
    }
    return out.toString()
}

private val GSP_CANDIDATES: List<String> by lazy {
    (WORD_BANK.map { it.lowercase() } + VOCAB_BANK.flatMap { it.target.split("/") } + GSP_EXTRA)
        .map { it.trim() }.filter { it.isNotEmpty() && !it.contains(" ") }.distinct()
}

/** Propozycje słów dla pary cyfr wg klucza. */
fun gspSuggestions(pair: String, key: List<String>, limit: Int = 4): List<String> =
    GSP_CANDIDATES.filter { gspCode(it, key) == pair }.take(limit)

// ---------------------------------------------------------------------------
// Kreator: klucz + 100 obrazów
// ---------------------------------------------------------------------------

@Composable
fun GspSetupScreen(storage: Storage, onBack: () -> Unit, onDrill: () -> Unit) {
    val s = remember { storage.settings() }
    val key = remember { s.gspKey.toMutableStateList() }
    val images = remember { mutableStateMapOf<String, String>().also { it.putAll(s.gspImages) } }
    BackHandler(onBack = onBack)

    fun save() {
        storage.saveSettings(
            storage.settings().copy(
                gspKey = key.toList(),
                gspImages = images.filterValues { it.isNotBlank() }.mapValues { it.value.trim() },
            )
        )
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                save()
                onBack()
            }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz") }
            Text("Obrazy dla par cyfr (GSP)", style = MaterialTheme.typography.headlineSmall)
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                InstructionCard(
                    "Każda cyfra ma swoje spółgłoski (klucz poniżej). Obraz dla pary cyfr to słowo, którego dwie pierwsze " +
                        "spółgłoski dają tę parę – np. przy kluczu 4 = r, 7 = k: 47 → „rak”. Samogłoski się nie liczą. " +
                        "Wypełniaj stopniowo, po 10 par dziennie; propozycje możesz wybrać dotknięciem."
                )
                Spacer(Modifier.height(8.dp))
                Text("Klucz spółgłosek", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            items((0..9).toList()) { d ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$d", fontSize = 20.sp, modifier = Modifier.width(36.dp), color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(
                        value = key[d], onValueChange = { key[d] = it.take(20) },
                        singleLine = true, modifier = Modifier.weight(1f),
                    )
                }
            }
            item {
                TextButton(onClick = { DEFAULT_GSP_KEY.forEachIndexed { i, v -> key[i] = v } }) { Text("Przywróć klucz domyślny") }
                Text(
                    "Twoje obrazy: ${images.count { it.value.isNotBlank() }} / 100",
                    style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
                )
            }
            items(GSP_PAIRS) { pair ->
                Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(pair, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(48.dp))
                        OutlinedTextField(
                            value = images[pair] ?: "",
                            onValueChange = { images[pair] = it.take(30) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    val sugg = remember(pair, key.toList()) { gspSuggestions(pair, key.toList()) }
                    if (sugg.isNotEmpty() && (images[pair] ?: "").isBlank()) {
                        Row(Modifier.padding(start = 48.dp)) {
                            sugg.forEach { w -> TextButton(onClick = { images[pair] = w }) { Text(w) } }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = {
                save()
                onDrill()
            }, modifier = Modifier.weight(1f).height(56.dp)) { Text("Ćwicz") }
            Button(onClick = {
                save()
                onBack()
            }, modifier = Modifier.weight(1f).height(56.dp)) { Text("Zapisz") }
        }
    }
}

// ---------------------------------------------------------------------------
// Fiszki: para cyfr ↔ obraz
// ---------------------------------------------------------------------------

@Composable
fun GspDrillScreen(storage: Storage, onBack: () -> Unit) {
    val images = remember { storage.settings().gspImages }
    val deck = remember { images.keys.shuffled().take(20) }
    val reverse = remember { deck.map { (0..1).random() == 1 } }
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var known by remember { mutableIntStateOf(0) }
    BackHandler(onBack = onBack)

    if (deck.isEmpty()) {
        StepScaffold(
            step = 0, header = "Fiszki GSP", title = "Brak obrazów",
            instruction = "Najpierw wpisz obrazy dla par cyfr w kreatorze GSP – potem wróć tutaj ćwiczyć.",
            onNext = onBack, nextLabel = "Wróć",
        ) {}
        return
    }

    if (index >= deck.size) {
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Fiszki GSP", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
            ScoreRing(known, deck.size)
            Text(
                if (known == deck.size) "Wszystkie obrazy masz w głowie!" else "Powtarzaj codziennie kilka minut – obrazy zaczną pojawiać się same.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Gotowe") }
        }
        return
    }

    val pair = deck[index]
    val image = images.getValue(pair)
    val rev = reverse[index]
    StepScaffold(
        step = 0, header = "Fiszki GSP · ${index + 1} z ${deck.size}",
        title = if (rev) "Jaka to liczba?" else "Jaki to obraz?",
        instruction = null,
    ) {
        Spacer(Modifier.height(32.dp))
        Text(
            if (rev) image else pair,
            fontSize = 64.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(24.dp))
        if (!revealed) {
            Button(onClick = { revealed = true }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Pokaż odpowiedź") }
        } else {
            Text(
                if (rev) pair else image,
                fontSize = 40.sp, modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = {
                    revealed = false
                    index++
                }, modifier = Modifier.weight(1f).height(56.dp)) { Text("✗ Nie wiedziałem/am") }
                Button(onClick = {
                    known++
                    revealed = false
                    index++
                }, modifier = Modifier.weight(1f).height(56.dp)) { Text("✓ Wiedziałem/am") }
            }
        }
    }
}
