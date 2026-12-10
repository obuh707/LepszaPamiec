package pl.kognitest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private enum class ReadPhase { SETUP, READ, QUESTIONS, RESULT }

private val WPM_OPTIONS = listOf(150, 200, 250, 300, 400, 500)

/**
 * Szybkie czytanie z prowadzeniem wzroku: tekst podświetla się słowo po słowie w wybranym tempie,
 * potem pytania sprawdzają zrozumienie.
 */
@Composable
fun ReadingScreen(storage: Storage, onBack: () -> Unit) {
    var phase by remember { mutableStateOf(ReadPhase.SETUP) }
    var results by remember { mutableStateOf(storage.readingResults()) }
    var wpm by remember { mutableIntStateOf(results.firstOrNull()?.wpm ?: 200) }
    var story by remember { mutableStateOf(STORY_BANK.first()) }
    var correct by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }

    BackHandler { if (phase == ReadPhase.SETUP || phase == ReadPhase.RESULT) onBack() else phase = ReadPhase.SETUP }

    when (phase) {
        ReadPhase.SETUP -> Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz") }
                Text("📖 Szybkie czytanie", style = MaterialTheme.typography.headlineSmall)
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                InstructionCard(
                    "Złote podświetlenie prowadzi wzrok po tekście w wybranym tempie – nie cofaj się i nie czytaj w myślach " +
                        "każdego słowa na głos. Po przeczytaniu odpowiesz na pytania. Gdy rozumiesz co najmniej 80%, " +
                        "zwiększ tempo."
                )
                ChoiceRow("Tempo (słów na minutę)", WPM_OPTIONS, wpm, { "$it" }) { wpm = it }
                SectionCard("Twoje wyniki") {
                    if (results.isEmpty()) {
                        Text("Jeszcze nie ćwiczyłeś/aś.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        val best = results.filter { it.total > 0 && it.correct * 10 >= it.total * 8 }.maxOfOrNull { it.wpm }
                        Text(
                            "Najszybsze tempo ze zrozumieniem ≥ 80%: ${best?.let { "$it słów/min" } ?: "—"}",
                            style = MaterialTheme.typography.bodyLarge, color = Palette.Gold,
                        )
                        results.take(5).forEach { r ->
                            Text(
                                "${r.wpm} słów/min · zrozumienie ${r.correct}/${r.total}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Button(
                onClick = {
                    story = STORY_BANK.filter { it.id != storage.lastReadingStory() }.random()
                    storage.setLastReadingStory(story.id)
                    phase = ReadPhase.READ
                },
                modifier = Modifier.fillMaxWidth().padding(16.dp).height(60.dp),
            ) { Text("▶  Czytaj", fontSize = 20.sp) }
        }

        ReadPhase.READ -> {
            val words = remember(story) { story.text.split(" ") }
            var index by remember { mutableIntStateOf(-1) }
            LaunchedEffect(story) {
                delay(1200)
                for (i in words.indices) {
                    index = i
                    delay(60_000L / wpm)
                }
                delay(500)
                phase = ReadPhase.QUESTIONS
            }
            val highlight = MaterialTheme.colorScheme.primary
            val done = MaterialTheme.colorScheme.onSurfaceVariant
            StepScaffold(
                step = 0, header = "Szybkie czytanie · $wpm słów/min", title = story.title,
                instruction = null,
            ) {
                LinearProgressIndicator(
                    progress = { (index + 1).coerceAtLeast(0).toFloat() / words.size },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    buildAnnotatedString {
                        words.forEachIndexed { i, w ->
                            when {
                                i == index -> withStyle(SpanStyle(background = highlight, color = Palette.GoldDeep, fontWeight = FontWeight.Bold)) { append(w) }
                                i < index -> withStyle(SpanStyle(color = done)) { append(w) }
                                else -> append(w)
                            }
                            append(" ")
                        }
                    },
                    style = MaterialTheme.typography.titleLarge.copy(lineHeight = 36.sp),
                )
            }
        }

        ReadPhase.QUESTIONS -> QuestionsScreen(
            questionsFor(Material.Text(story.id)), -2, "Pytania do tekstu",
            "Odpowiedz krótko – sprawdzamy, ile zrozumiałeś/aś przy tym tempie.",
        ) { outcome ->
            correct = outcome.items.count { it.correct }
            total = outcome.items.size
            storage.saveReading(ReadingResult(System.currentTimeMillis(), wpm, correct, total))
            results = storage.readingResults()
            phase = ReadPhase.RESULT
        }

        ReadPhase.RESULT -> Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Szybkie czytanie · $wpm słów/min", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
            ScoreRing(correct, total)
            val pct = if (total == 0) 0 else 100 * correct / total
            Text(
                when {
                    pct >= 80 -> "Zrozumienie $pct% – spróbuj następnym razem szybszego tempa."
                    pct >= 60 -> "Zrozumienie $pct% – zostań przy tym tempie, aż przekroczysz 80%."
                    else -> "Zrozumienie $pct% – zwolnij o jeden stopień i skup się na wyobrażaniu sobie sceny."
                },
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(onClick = {
                if (pct >= 80) wpm = WPM_OPTIONS.firstOrNull { it > wpm } ?: wpm
                phase = ReadPhase.SETUP
            }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(if (pct >= 80 && wpm < WPM_OPTIONS.last()) "Szybciej" else "Jeszcze raz", fontSize = 18.sp)
            }
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Menu") }
        }
    }
}
