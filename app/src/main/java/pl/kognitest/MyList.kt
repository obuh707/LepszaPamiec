package pl.kognitest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class ListPhase { INPUT, MEMORIZE, RECALL }

private data class ListTemplate(val label: String, val title: String, val hint: String)

private val TEMPLATES = listOf(
    ListTemplate("🛒 Zakupy", "Zakupy", "chleb\nmleko\njabłka\nproszek do prania\nbaterie"),
    ListTemplate("✅ Sprawy", "Sprawy na jutro", "zadzwonić do banku\nodebrać paczkę\npodlać kwiaty"),
    ListTemplate("🚗 Parking", "Gdzie zaparkowałem", "poziom -2, sektor C, obok windy"),
)

/**
 * Moja lista: własne, prawdziwe rzeczy do zapamiętania (zakupy, sprawy, miejsce parkowania).
 * Zapamiętujesz, od razu sprawdzasz, a powtórki przypomną o liście później.
 */
@Composable
fun MyListScreen(storage: Storage, onFinish: (Session) -> Unit, onBack: () -> Unit) {
    val settings = remember { storage.settings() }
    var phase by remember { mutableStateOf(ListPhase.INPUT) }
    var title by remember { mutableStateOf("Zakupy") }
    var text by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf(TEMPLATES.first().hint) }
    val items = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val material = remember(phase) { Material.MyList(title.ifBlank { "Lista" }, items) }
    val seconds = 20 + 8 * items.size

    BackHandler { if (phase == ListPhase.INPUT) onBack() else phase = ListPhase.INPUT }

    when (phase) {
        ListPhase.INPUT -> Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz") }
                Text("🛒 Moja lista", style = MaterialTheme.typography.headlineSmall)
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                InstructionCard(
                    "Wpisz prawdziwe rzeczy, które chcesz zapamiętać – listę zakupów, sprawy na jutro albo miejsce " +
                        "parkowania. Zapamiętasz je techniką obrazów (albo na swojej ścieżce), od razu sprawdzisz, " +
                        "a powtórki przypomną Ci o liście później – np. gdy będziesz w sklepie."
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TEMPLATES.forEach { t ->
                        OutlinedButton(onClick = {
                            title = t.title
                            hint = t.hint
                        }, modifier = Modifier.weight(1f)) { Text(t.label, maxLines = 1) }
                    }
                }
                OutlinedTextField(
                    value = title, onValueChange = { title = it.take(40) },
                    label = { Text("Nazwa listy") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    label = { Text("Pozycje – każda w nowej linii") },
                    placeholder = { Text(hint) },
                    minLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "Pozycji: ${items.size}" + if (settings.activeLoci.isNotEmpty()) " · rozłożysz je na swojej ścieżce" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = { phase = ListPhase.MEMORIZE },
                enabled = items.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().padding(16.dp).height(60.dp),
            ) { Text("Zapamiętuję", fontSize = 20.sp) }
        }

        ListPhase.MEMORIZE -> MemorizeFor(material, seconds, settings, step = 0, headerText = "Moja lista") {
            phase = ListPhase.RECALL
        }

        ListPhase.RECALL -> RecallFor(material, -3, settings) { o ->
            val now = System.currentTimeMillis()
            onFinish(
                Session(
                    timestamp = now,
                    content = Content.MYLIST,
                    material = material,
                    seconds = seconds,
                    exercise = ExerciseResult("NONE", "—", 0, 0),
                    items = o.items,
                    extraAnswers = o.extra,
                    reviews = reviewOffsets(settings).ifEmpty { listOf(MS_HOUR) }.map { Review(now + it) },
                )
            )
        }
    }
}
