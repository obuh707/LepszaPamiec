package pl.kognitest

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Checkbox
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

// ---------------------------------------------------------------------------
// Oddech 4–8
// ---------------------------------------------------------------------------

@Composable
fun BreathingScreen(
    onDone: () -> Unit,
    cycles: Int = 6,
    header: String = "Oddech",
    onSkip: (() -> Unit)? = null,
) {
    val scale = remember { Animatable(0.45f) }
    var cycle by remember { mutableIntStateOf(0) }
    var inhale by remember { mutableStateOf(true) }
    var count by remember { mutableIntStateOf(4) }
    var running by remember { mutableStateOf(false) }
    val finished = cycle >= cycles

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (cycle < cycles) {
            inhale = true
            count = 4
            val grow = launch { for (i in 4 downTo 1) { count = i; delay(1000) } }
            scale.animateTo(1f, tween(4000, easing = LinearEasing))
            grow.join()
            inhale = false
            count = 8
            val shrink = launch { for (i in 8 downTo 1) { count = i; delay(1000) } }
            scale.animateTo(0.45f, tween(8000, easing = LinearEasing))
            shrink.join()
            cycle++
        }
        running = false
    }

    StepScaffold(
        step = 0, header = header, title = "Spokojny oddech",
        instruction = "Wdech nosem przez 4 sekundy, wydech ustami przez 8 – dłuższy wydech uspokaja. " +
            "$cycles oddechów to około minuty. Usiądź wygodnie i patrz na koło.",
        onNext = if (finished || onSkip == null) onDone else onSkip,
        nextEnabled = true,
        nextLabel = if (finished) "Dalej" else if (onSkip != null) "Pomiń" else "Zakończ",
        scrollable = false,
    ) {
        Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(260.dp).scale(scale.value).clip(CircleShape)
                    .background(if (inhale) Palette.Blue.copy(alpha = 0.55f) else Palette.Gold.copy(alpha = 0.45f)),
            )
            Text(
                when {
                    finished -> "✓"
                    !running -> "▶"
                    else -> "${if (inhale) "Wdech" else "Wydech"}\n$count"
                },
                fontSize = 32.sp, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineMedium.copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            )
        }
        LinearProgressIndicator(progress = { cycle.toFloat() / cycles }, modifier = Modifier.fillMaxWidth())
        Text("Oddech ${minOf(cycle + 1, cycles)} z $cycles", style = MaterialTheme.typography.bodyMedium)
        if (!running && !finished) {
            androidx.compose.material3.Button(
                onClick = { running = true },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text("Zaczynam") }
        }
    }
}

// ---------------------------------------------------------------------------
// Ruch naprzemienny przed nauką
// ---------------------------------------------------------------------------

private val MOVES = listOf(
    "🙋 Prawy łokieć do lewego kolana, potem lewy łokieć do prawego. Powoli i rytmicznie.",
    "🦶 Prawa dłoń dotyka lewej pięty za plecami, potem lewa dłoń – prawej pięty.",
    "👂 Lewą ręką chwyć prawe ucho, prawą ręką – czubek nosa. Klaśnij i zamień ręce.",
    "✋ Rysuj w powietrzu oburącz duże, leżące ósemki – raz w jedną, raz w drugą stronę.",
    "🚶 Maszeruj w miejscu, wysoko unosząc kolana i dotykając każdego kolana przeciwną dłonią.",
    "🙌 Prawa ręka głaszcze brzuch w kółko, lewa klepie głowę. Po chwili zamień.",
)

@Composable
fun MoveScreen(onDone: () -> Unit, header: String = "Ruch", onSkip: (() -> Unit)? = null) {
    val moves = remember { MOVES.shuffled() }
    var elapsed by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    val total = 60
    val finished = elapsed >= total

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (elapsed < total) {
            delay(1000)
            elapsed++
        }
        running = false
    }

    StepScaffold(
        step = 0, header = header, title = "Minuta ruchu",
        instruction = "Ruchy naprzemienne (prawa ręka – lewa noga) pobudzają i pomagają się skupić. " +
            "Instrukcja zmienia się co 10 sekund. Wstań, jeśli możesz.",
        onNext = if (finished || onSkip == null) onDone else onSkip,
        nextLabel = if (finished) "Dalej" else if (onSkip != null) "Pomiń" else "Zakończ",
    ) {
        if (!running && !finished) {
            androidx.compose.material3.Button(
                onClick = { running = true },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text("▶  Start (60 s)") }
        } else {
            Text(
                if (finished) "✓ Gotowe!" else "${total - elapsed} s",
                fontSize = 44.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            LinearProgressIndicator(progress = { elapsed.toFloat() / total }, modifier = Modifier.fillMaxWidth())
            if (!finished) {
                Card(Modifier.fillMaxWidth()) {
                    Text(
                        moves[(elapsed / 10).coerceAtMost(moves.lastIndex)],
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Hub „Oddech i ruch”
// ---------------------------------------------------------------------------

@Composable
fun BodyScreen(onBack: () -> Unit) {
    var mode by remember { mutableIntStateOf(0) }
    var run by remember { mutableIntStateOf(0) }
    BackHandler { if (mode == 0) onBack() else mode = 0 }
    key(mode, run) {
        when (mode) {
            1 -> BreathingScreen(onDone = { mode = 0 })
            2 -> MoveScreen(onDone = { mode = 0 })
            else -> HubList(
                "🧘 Oddech i ruch",
                "Krótkie przygotowanie przed nauką: spokojny oddech wycisza, a ruch naprzemienny pobudza. " +
                    "Możesz włączyć je też na początku każdego treningu w ustawieniach.",
                onBack,
            ) {
                HubCard("🌬️", "Oddech 4–8", "6 spokojnych oddechów z animowanym kołem – około minuty") { mode = 1 }
                HubCard("🤸", "Minuta ruchu", "Ćwiczenia naprzemienne: łokieć–kolano, dłoń–pięta, ósemki") { mode = 2 }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Wyzwanie dnia (karta na ekranie głównym)
// ---------------------------------------------------------------------------

@Composable
fun DailyChallengeCard(storage: Storage) {
    val today = remember { LocalDate.now().toEpochDay() }
    var days by remember { mutableStateOf(storage.challengeDays()) }
    val done = today in days
    val streak = challengeStreak(days, today)
    Card(Modifier.fillMaxWidth()) {
        androidx.compose.foundation.layout.Column(Modifier.padding(16.dp)) {
            Text("☀️ Wyzwanie dnia", style = MaterialTheme.typography.titleMedium, color = Palette.Gold)
            Spacer(Modifier.height(6.dp))
            Text(challengeFor(today), style = MaterialTheme.typography.bodyLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = done, onCheckedChange = {
                    storage.setChallengeDone(today, it)
                    days = storage.challengeDays()
                })
                Text(if (done) "Zrobione!" else "Odhacz, gdy zrobisz", style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f))
                if (streak > 1) Text("🔥 $streak dni", color = Palette.Gold, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
