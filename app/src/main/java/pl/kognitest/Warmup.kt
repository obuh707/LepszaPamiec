package pl.kognitest

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val VERBS = listOf(
    "maluje", "gryzie", "śpiewa", "tańczy z", "gotuje", "prasuje", "całuje", "zakopuje", "huśta", "podlewa",
    "łaskocze", "pompuje", "myje", "rzuca", "szyje", "pcha", "wącha", "kroi", "wiesza", "goni",
)
private val ADJECTIVES = listOf(
    "ogromny", "maleńki", "złoty", "włochaty", "lodowaty", "świecący", "dziurawy", "różowy", "gumowy",
    "pachnący", "skrzypiący", "śpiący", "kolczasty", "przezroczysty", "pasiasty",
)

private const val ROUND_SECONDS = 20

/** Zestaw słów na rundę: 2 rzeczowniki → rzeczownik + czasownik + rzeczownik → przymiotnik + rzeczownik + czasownik + rzeczownik. */
private fun warmupRound(round: Int): List<String> {
    val nouns = WORD_BANK.shuffled().take(2).map { it.lowercase() }
    return when (round) {
        0 -> nouns
        1 -> listOf(nouns[0], VERBS.random(), nouns[1])
        else -> listOf(ADJECTIVES.random(), nouns[0], VERBS.random(), nouns[1])
    }
}

/**
 * Rozgrzewka wyobraźni: 3 krótkie rundy, w każdej wymyślasz jedną scenę z wylosowanych słów.
 * Nic nie jest oceniane – chodzi o „rozruszanie” wyobraźni przed zapamiętywaniem.
 */
@Composable
fun WarmupScreen(onDone: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    var left by remember { mutableIntStateOf(ROUND_SECONDS) }
    val words = remember(round) { warmupRound(round) }

    LaunchedEffect(round) {
        left = ROUND_SECONDS
        while (left > 0) {
            delay(1000)
            left--
        }
    }

    StepScaffold(
        step = 0, header = "Rozgrzewka wyobraźni · runda ${round + 1} z 3",
        title = "Wyobraź sobie scenę",
        instruction = "Połącz wszystkie słowa w jedną scenę. Zobacz ruch, kolory, usłysz dźwięki. Im dziwniej i zabawniej, " +
            "tym lepiej. Możesz opowiedzieć ją sobie na głos.",
        onNext = { if (round < 2) round++ else onDone() },
        nextLabel = if (round < 2) "Następna runda" else "Gotowe",
    ) {
        Text(
            if (left > 0) "$left s" else "Czas minął – dokończ scenę i idź dalej",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        LinearProgressIndicator(progress = { left.toFloat() / ROUND_SECONDS }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            words.forEach { w ->
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    Text(w, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onDone, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Pomiń rozgrzewkę") }
    }
}
