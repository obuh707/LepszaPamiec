package pl.kognitest

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
    inhaleSec: Int = 4,
    exhaleSec: Int = 8,
    holdSec: Int = 0,
) {
    val scale = remember { Animatable(0.45f) }
    var cycle by remember { mutableIntStateOf(0) }
    var inhale by remember { mutableStateOf(true) }
    var hold by remember { mutableStateOf(false) }
    var count by remember { mutableIntStateOf(inhaleSec) }
    var running by remember { mutableStateOf(false) }
    val finished = cycle >= cycles

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (cycle < cycles) {
            inhale = true
            count = inhaleSec
            val grow = launch { for (i in inhaleSec downTo 1) { count = i; delay(1000) } }
            scale.animateTo(1f, tween(inhaleSec * 1000, easing = LinearEasing))
            grow.join()
            if (holdSec > 0) {
                hold = true
                for (i in holdSec downTo 1) { count = i; delay(1000) }
                hold = false
            }
            inhale = false
            count = exhaleSec
            val shrink = launch { for (i in exhaleSec downTo 1) { count = i; delay(1000) } }
            scale.animateTo(0.45f, tween(exhaleSec * 1000, easing = LinearEasing))
            shrink.join()
            cycle++
        }
        running = false
    }

    StepScaffold(
        step = 0, header = header, title = if (holdSec > 0) "Oddech 4–4–4" else if (inhaleSec == exhaleSec) "Oddech 6 na minutę" else "Spokojny oddech",
        instruction = if (holdSec > 0) {
            "Wdech przez $inhaleSec sekundy, zatrzymanie przez $holdSec, wydech przez $exhaleSec. Trzy razy – około pół minuty. " +
                "Jeśli zatrzymanie oddechu jest nieprzyjemne, po prostu oddychaj spokojnie."
        } else if (inhaleSec == exhaleSec) {
            "Wdech przez $inhaleSec sekund, wydech przez $exhaleSec – około 6 oddechów na minutę. Takie tempo wyrównuje " +
                "rytm serca i uspokaja. $cycles oddechów to około ${(cycles * (inhaleSec + exhaleSec) + 30) / 60} min."
        } else {
            "Wdech nosem przez $inhaleSec sekundy, wydech ustami przez $exhaleSec – dłuższy wydech uspokaja. " +
                "$cycles oddechów to około minuty. Usiądź wygodnie i patrz na koło."
        },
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
                    else -> "${if (hold) "Zatrzymaj" else if (inhale) "Wdech" else "Wydech"}\n$count"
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
fun BodyScreen(storage: Storage, onBack: () -> Unit) {
    var mode by remember { mutableIntStateOf(0) }
    var run by remember { mutableIntStateOf(0) }
    var startedAt by remember { mutableStateOf(0L) }
    BackHandler { if (mode == 0) onBack() else mode = 0 }
    val done = {
        if (startedAt > 0) storage.addPractice(((System.currentTimeMillis() - startedAt) / 1000).toInt())
        mode = 0
    }
    LaunchedEffect(mode) { if (mode != 0) startedAt = System.currentTimeMillis() }
    key(mode, run) {
        when (mode) {
            1 -> BreathingScreen(onDone = done)
            2 -> MoveScreen(onDone = done)
            3 -> BreathingScreen(onDone = done, cycles = 18, inhaleSec = 5, exhaleSec = 5)
            4 -> BreathingScreen(onDone = done, cycles = 3, holdSec = 4, exhaleSec = 4)
            else -> HubList(
                "🌬️ Oddech i ruch",
                "Krótkie przygotowanie przed nauką: spokojny oddech wycisza, a ruch naprzemienny pobudza. " +
                    "Możesz włączyć je też na początku każdego treningu w ustawieniach.",
                onBack,
            ) {
                HubCard("🌬️", "Oddech 4–8", "6 spokojnych oddechów z animowanym kołem – około minuty") { mode = 1 }
                HubCard("🤸", "Minuta ruchu", "Ćwiczenia naprzemienne: łokieć–kolano, dłoń–pięta, ósemki") { mode = 2 }
                HubCard("💓", "Oddech 6 na minutę", "5 s wdech, 5 s wydech przez 3 minuty – tempo wyciszające serce") { mode = 3 }
                HubCard("⏹️", "Oddech 4–4–4", "Wdech, zatrzymanie, wydech – pół minuty na szybkie skupienie") { mode = 4 }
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

// ---------------------------------------------------------------------------
// Liczenie oddechów (uważność)
// ---------------------------------------------------------------------------

@Composable
fun BreathCountScreen(onDone: () -> Unit) {
    val total = 180
    var left by remember { mutableIntStateOf(total) }
    var running by remember { mutableStateOf(false) }
    var count by remember { mutableIntStateOf(0) }
    var rounds by remember { mutableIntStateOf(0) }
    var drifts by remember { mutableIntStateOf(0) }
    val finished = left == 0

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (left > 0) {
            delay(1000)
            left--
        }
        running = false
    }

    StepScaffold(
        step = 0, header = "Uważność", title = "Liczenie oddechów",
        instruction = "Oddychaj naturalnie. Po każdym wydechu dotknij koła i policz w myślach: 1, 2, 3… aż do 10, potem od nowa. " +
            "Gdy złapiesz się na tym, że myśli odpłynęły – bez oceniania dotknij „Rozproszyłem/am się” i zacznij od 1. " +
            "To trening uwagi: zauważanie rozproszeń jest sukcesem, nie porażką.",
        onNext = onDone,
        nextLabel = if (finished) "Zakończ" else "Przerwij",
        scrollable = false,
    ) {
        Text("%d:%02d".format(left / 60, left % 60), style = MaterialTheme.typography.headlineMedium)
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(220.dp).clip(CircleShape).background(Palette.Blue.copy(alpha = 0.45f))
                    .clickable(enabled = running) {
                        if (count >= 10) {
                            count = 1
                            rounds++
                        } else {
                            count++
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    when {
                        finished -> "✓"
                        !running -> "▶"
                        else -> "$count"
                    },
                    fontSize = 72.sp, fontWeight = FontWeight.Bold,
                )
            }
        }
        Text("Pełne dziesiątki: $rounds · rozproszenia zauważone: $drifts", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        if (!running && !finished) {
            androidx.compose.material3.Button(onClick = { running = true }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Start (3 min)") }
        } else if (running) {
            androidx.compose.material3.OutlinedButton(onClick = {
                drifts++
                count = 0
            }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Rozproszyłem/am się – od 1") }
        }
    }
}
