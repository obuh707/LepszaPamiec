package pl.kognitest

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.random.Random

// ---------------------------------------------------------------------------
// Przepis na mocny obraz – zasady budowania obrazów pamięciowych
// ---------------------------------------------------------------------------

val STRONG_IMAGE_TIPS = listOf(
    "Ruch – niech rzecz coś robi: skacze, wiruje, ucieka.",
    "Przesada – zrób ją ogromną albo maleńką, albo pomnóż do setki.",
    "Humor – im śmieszniej, tym lepiej zostaje w głowie.",
    "Zmysły – usłysz dźwięk, poczuj zapach, smak, ciepło albo chłód.",
    "Kolor – nadaj mocny, nietypowy kolor (fioletowa marchewka).",
    "Ty w scenie – bądź jej uczestnikiem, nie widzem.",
    "Emocje – zaskoczenie, zachwyt, lekki dreszcz wzmacniają pamięć.",
    "Absurd – połącz rzeczy, które normalnie do siebie nie pasują.",
    "Kolejność i liczba – ustaw rzeczy po kolei albo w liczbie, którą chcesz zapamiętać.",
    "Przyjemność – miłe, wyraziste sceny wracają łatwiej niż nijakie.",
)

// ---------------------------------------------------------------------------
// Karty do gry
// ---------------------------------------------------------------------------

@Composable
fun CardChip(code: String, modifier: Modifier = Modifier, width: Dp = 56.dp) {
    val red = code.endsWith("♥") || code.endsWith("♦")
    Box(
        modifier
            .width(width)
            .size(width, width * 1.36f)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .border(1.dp, Palette.NavyLine, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            code, color = if (red) Color(0xFFC62828) else Palette.Navy,
            fontSize = (width.value * 0.36f).sp, fontWeight = FontWeight.Bold,
        )
    }
}

// ---------------------------------------------------------------------------
// Obrazy abstrakcyjne (generowane z liczby-ziarna, zawsze tak samo)
// ---------------------------------------------------------------------------

private val ABSTRACT_COLORS = listOf(
    Color(0xFFFAC775), Color(0xFF378ADD), Color(0xFFD85A30), Color(0xFF1D9E75),
    Color(0xFF7F77DD), Color(0xFFD4537E), Color(0xFFF1F4F9), Color(0xFF97C459),
)

@Composable
fun AbstractView(seed: String, size: Dp = 72.dp, modifier: Modifier = Modifier) {
    val s = seed.toIntOrNull() ?: 1
    Canvas(
        modifier.size(size).clip(RoundedCornerShape(12.dp)).background(Palette.NavyHigh)
    ) { drawAbstract(s) }
}

private fun DrawScope.drawAbstract(seed: Int) {
    val r = Random(seed)
    val w = size.width
    val h = size.height
    fun pt() = Offset(w * (0.1f + 0.8f * r.nextFloat()), h * (0.1f + 0.8f * r.nextFloat()))
    repeat(3) {
        val color = ABSTRACT_COLORS[r.nextInt(ABSTRACT_COLORS.size)]
        when (r.nextInt(4)) {
            0 -> {
                val n = 3 + r.nextInt(3)
                val path = Path().apply {
                    val p0 = pt()
                    moveTo(p0.x, p0.y)
                    repeat(n - 1) { val p = pt(); lineTo(p.x, p.y) }
                    close()
                }
                drawPath(path, color)
            }
            1 -> {
                val a = pt()
                val b = pt()
                val c = pt()
                val path = Path().apply {
                    moveTo(a.x, a.y)
                    quadraticBezierTo(b.x, b.y, c.x, c.y)
                }
                drawPath(path, color, style = Stroke(w * 0.07f, cap = StrokeCap.Round))
            }
            2 -> {
                val c = pt()
                val rad = w * (0.08f + 0.18f * r.nextFloat())
                if (r.nextBoolean()) drawCircle(color, rad, c) else drawCircle(color, rad, c, style = Stroke(w * 0.05f))
            }
            else -> {
                val path = Path().apply {
                    val p0 = pt()
                    moveTo(p0.x, p0.y)
                    repeat(3) { val p = pt(); lineTo(p.x, p.y) }
                }
                drawPath(path, color, style = Stroke(w * 0.045f, cap = StrokeCap.Round))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Hasło – każdy znak z opisem rodzaju
// ---------------------------------------------------------------------------

@Composable
fun PasswordView(text: String) {
    text.chunked(4).forEach { group ->
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            group.forEach { ch ->
                val (label, color) = when {
                    ch.isDigit() -> "cyfra" to Palette.BlueLight
                    ch.isUpperCase() -> "WIELKA" to Palette.Gold
                    else -> "mała" to Palette.Text
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(ch.toString(), fontSize = 46.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = color)
                    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            repeat(4 - group.length) { Box(Modifier.weight(1f)) }
        }
    }
}

// ---------------------------------------------------------------------------
// Lektor (syntezator mowy) – cyfry ze słuchu
// ---------------------------------------------------------------------------

/** Polski syntezator mowy; [ready] gdy gotowy, [failed] gdy brak polskiego głosu. Silnik dostarcza plik platformy. */
class Speaker {
    var ready by mutableStateOf(false)
        internal set
    var failed by mutableStateOf(false)
        internal set
    internal var sayImpl: (String) -> Unit = {}
    internal var shutdownImpl: () -> Unit = {}

    fun say(text: String) = sayImpl(text)

    fun shutdown() = shutdownImpl()
}
