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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Edycja listy (ścieżka pamięciowa, obrazy cyfr, zakładki godzinowe). */
@Composable
fun ListSetupScreen(
    title: String,
    intro: String,
    labels: List<String>,
    initial: List<String>,
    placeholders: List<String>,
    onSave: (List<String>) -> Unit,
    onBack: () -> Unit,
    onDefaults: (() -> List<String>)? = null,
) {
    val values = remember { labels.indices.map { initial.getOrElse(it) { "" } }.toMutableStateList() }
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz") }
            Text(title, style = MaterialTheme.typography.headlineSmall)
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InstructionCard(intro)
            Spacer(Modifier.height(4.dp))
            labels.forEachIndexed { i, label ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        label, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(64.dp),
                    )
                    OutlinedTextField(
                        value = values[i],
                        onValueChange = { values[i] = it.replace("\n", "").take(40) },
                        placeholder = { Text(placeholders.getOrElse(i) { "" }) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (onDefaults != null) {
                TextButton(onClick = {
                    val d = onDefaults()
                    labels.indices.forEach { values[it] = d.getOrElse(it) { "" } }
                }) { Text("Przywróć propozycje") }
            }
            Spacer(Modifier.height(8.dp))
        }
        Button(
            onClick = { onSave(values.map { it.trim() }) },
            modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp),
        ) { Text("Zapisz", fontSize = 18.sp) }
    }
}

private val LOCI_EXAMPLES = listOf(
    "drzwi wejściowe", "wieszak", "szafka na buty", "lustro", "włącznik światła", "dywan",
    "kanapa", "telewizor", "okno", "parapet", "stół", "lodówka",
)

@Composable
fun LociSetupScreen(storage: Storage, onBack: () -> Unit) {
    val s = remember { storage.settings() }
    ListSetupScreen(
        title = "Moja ścieżka",
        intro = "Wybierz 10–12 charakterystycznych miejsc w swoim mieszkaniu, w stałej kolejności – np. idąc od drzwi " +
            "zgodnie z ruchem wskazówek zegara. Muszą być łatwe do wyobrażenia z zamkniętymi oczami. Podczas " +
            "zapamiętywania „położysz” w nich kolejne słowa, a przypominając sobie, przejdziesz ścieżkę w myślach.",
        labels = (1..12).map { "$it." },
        initial = s.lociPlaces,
        placeholders = LOCI_EXAMPLES,
        onSave = { list ->
            val places = list.filter { it.isNotBlank() }
            storage.saveSettings(s.copy(lociPlaces = places, useLoci = places.size >= 3))
            onBack()
        },
        onBack = onBack,
    )
}

@Composable
fun DigitImagesSetupScreen(storage: Storage, onBack: () -> Unit) {
    val s = remember { storage.settings() }
    ListSetupScreen(
        title = "Moja dziesiątka",
        intro = "Każdej cyfrze przypisz jeden obraz – przedmiot, który kojarzy Ci się z jej kształtem, brzmieniem albo " +
            "czymkolwiek osobistym. Obrazy powinny wyraźnie się od siebie różnić. Najlepsze są Twoje własne skojarzenia.",
        labels = (0..9).map { "$it" },
        initial = s.digitImages,
        placeholders = DEFAULT_DIGIT_IMAGES,
        onSave = { list ->
            val images = list.mapIndexed { i, v -> v.ifBlank { DEFAULT_DIGIT_IMAGES[i] } }
            storage.saveSettings(s.copy(digitImages = images))
            onBack()
        },
        onBack = onBack,
        onDefaults = { DEFAULT_DIGIT_IMAGES },
    )
}

@Composable
fun DayPegsSetupScreen(storage: Storage, onBack: () -> Unit) {
    val s = remember { storage.settings() }
    ListSetupScreen(
        title = "Haki na dni tygodnia",
        intro = "Każdemu dniowi przypisz stały obraz – propozycje brzmią podobnie do nazwy dnia (wtorek – worek, " +
            "niedziela – niedźwiedź). Sprawę łączysz w wyobraźni z obrazem dnia i godziny: dentysta wyskakuje z worka.",
        labels = listOf("pon.", "wt.", "śr.", "czw.", "pt.", "sob.", "nd."),
        initial = s.dayPegs,
        placeholders = DEFAULT_DAY_PEGS,
        onSave = { list ->
            storage.saveSettings(s.copy(dayPegs = list.mapIndexed { i, v -> v.ifBlank { DEFAULT_DAY_PEGS[i] } }))
            onBack()
        },
        onBack = onBack,
        onDefaults = { DEFAULT_DAY_PEGS },
    )
}

@Composable
fun HourPegsSetupScreen(storage: Storage, onBack: () -> Unit) {
    val s = remember { storage.settings() }
    ListSetupScreen(
        title = "Zakładki godzinowe",
        intro = "Każdej godzinie dnia przypisz stały obraz, najlepiej związany z tym, co zwykle wtedy robisz. " +
            "Sprawę zaplanowaną na daną godzinę łączysz w wyobraźni z jej zakładką – np. o 10 (kawa) dentysta wierci w kubku.",
        labels = (7..22).map { "$it:00" },
        initial = s.hourPegs,
        placeholders = DEFAULT_HOUR_PEGS,
        onSave = { list ->
            val pegs = list.mapIndexed { i, v -> v.ifBlank { DEFAULT_HOUR_PEGS[i] } }
            storage.saveSettings(s.copy(hourPegs = pegs))
            onBack()
        },
        onBack = onBack,
        onDefaults = { DEFAULT_HOUR_PEGS },
    )
}
