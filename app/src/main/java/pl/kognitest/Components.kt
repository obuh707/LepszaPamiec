package pl.kognitest

import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

/**
 * Wspólny układ kroku treningu: postęp, nagłówek, instrukcja, treść, opcjonalny przycisk „Dalej”.
 * [compact] – instrukcja schowana pod „ⓘ Instrukcja”, żeby zostało miejsce na planszę.
 * [onStart] – najpierw sama instrukcja z przyciskiem „Zaczynam”, a treść (już w układzie compact) dopiero po nim.
 */
@Composable
fun StepScaffold(
    step: Int,
    header: String,
    title: String,
    instruction: String?,
    onNext: (() -> Unit)? = null,
    nextEnabled: Boolean = true,
    nextLabel: String = "Dalej",
    scrollable: Boolean = true,
    compact: Boolean = false,
    onStart: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    KeepScreenOn()
    var started by remember { mutableStateOf(onStart == null) }
    var showInfo by remember { mutableStateOf(false) }
    val small = compact || (onStart != null && started)
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        if (step > 0) {
            LinearProgressIndicator(progress = { step / 3f }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (step > 0) "Krok $step z 3 · $header" else header,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            if (small && instruction != null) {
                Text(
                    if (showInfo) "ⓘ Ukryj" else "ⓘ Instrukcja",
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { showInfo = !showInfo }.padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }
        Text(
            title, fontWeight = FontWeight.SemiBold,
            style = if (small) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
        )
        if (instruction != null && (!small || showInfo)) {
            Spacer(Modifier.height(8.dp))
            InstructionCard(instruction)
        }
        if (!started) {
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    started = true
                    onStart?.invoke()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text("Zaczynam", fontSize = 18.sp) }
            return@Column
        }
        Spacer(Modifier.height(if (small) 6.dp else 12.dp))
        val inner = if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
        Column(Modifier.weight(1f).fillMaxWidth().then(inner)) {
            content()
        }
        if (onNext != null) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onNext,
                enabled = nextEnabled,
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text(nextLabel, fontSize = 18.sp) }
        }
    }
}

/**
 * Plansza w całości widoczna: szerokość dopasowana do wolnego miejsca ([ratio] = szerokość / wysokość).
 * Działa tylko w układzie bez przewijania (scrollable = false).
 */
@Composable
fun ColumnScope.FitBoard(ratio: Float = 1f, content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.width(minOf(maxWidth, maxHeight * ratio))) { content() }
    }
}

@Composable
fun InstructionCard(text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyLarge)
    }
}

/**
 * Wybór jednej opcji – przełącznik segmentowy („pigułka” podzielona na równe części).
 * Etykiety zawsze w jednej linii, zaznaczona część wypełniona kolorem.
 */
@Composable
fun <T> ChoiceRow(label: String, options: List<T>, selected: T, text: (T) -> String, onSelect: (T) -> Unit) {
    val shape = RoundedCornerShape(50)
    val outline = MaterialTheme.colorScheme.outline
    Column {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(shape)
                .border(1.dp, outline, shape),
        ) {
            options.forEachIndexed { i, o ->
                val isSelected = o == selected
                if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(outline))
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(o) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (if (isSelected) "✓ " else "") + text(o),
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}

/** Słupki wyników (0..1), najstarszy po lewej; ostatni wyróżniony złotem. */
@Composable
fun ScoreChart(values: List<Float>, modifier: Modifier = Modifier, slots: Int = 14) {
    val bar = Palette.Blue
    val last = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier) {
        val gap = 4.dp.toPx()
        val bw = (size.width - gap * (slots - 1)) / slots
        listOf(0f, 0.5f, 1f).forEach { f ->
            val y = size.height * (1f - f)
            drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        val shown = values.takeLast(slots)
        shown.forEachIndexed { i, v ->
            val h = max(size.height * v.coerceIn(0f, 1f), 3.dp.toPx())
            drawRoundRect(
                color = if (i == shown.lastIndex) last else bar,
                topLeft = Offset(i * (bw + gap), size.height - h),
                size = Size(bw, h),
                cornerRadius = CornerRadius(4.dp.toPx()),
            )
        }
    }
}

/** Krzywa zapominania: wynik od razu i po kolejnych powtórkach (0..1). */
@Composable
fun RetentionChart(points: List<Pair<String, Float>>, modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val hole = MaterialTheme.colorScheme.surface
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(110.dp)) {
            val n = points.size
            if (n == 0) return@Canvas
            val pad = 8.dp.toPx()
            val h = size.height - 2 * pad
            listOf(0f, 0.5f, 1f).forEach { f ->
                val y = pad + h * (1f - f)
                drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }
            val pts = points.mapIndexed { i, (_, v) ->
                Offset(size.width * (i + 0.5f) / n, pad + h * (1f - v.coerceIn(0f, 1f)))
            }
            for (i in 1 until pts.size) drawLine(line, pts[i - 1], pts[i], 3.dp.toPx(), StrokeCap.Round)
            pts.forEach {
                drawCircle(line, 6.dp.toPx(), it)
                drawCircle(hole, 3.dp.toPx(), it)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            points.forEach { (label, v) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${(v * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Animowany pierścień wyniku z liczbą w środku. */
@Composable
fun ScoreRing(score: Int, total: Int, modifier: Modifier = Modifier) {
    val target = if (total == 0) 0f else score.toFloat() / total
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val progress by animateFloatAsState(
        targetValue = if (started) target else 0f,
        animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
        label = "ring",
    )
    val track = MaterialTheme.colorScheme.surfaceVariant
    val fill = if (target >= 1f) Palette.Good else MaterialTheme.colorScheme.primary
    Box(modifier.size(190.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = 16.dp.toPx()
            val topLeft = Offset(sw / 2, sw / 2)
            val arcSize = Size(size.width - sw, size.height - sw)
            drawArc(track, -90f, 360f, false, topLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
            if (progress > 0f) {
                drawArc(fill, -90f, 360f * progress, false, topLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${(score * (progress / target.coerceAtLeast(0.0001f))).roundToInt().coerceIn(0, score)}",
                fontSize = 56.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface,
            )
            Text("z $total", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Napis „Komplet!” z efektem sprężystego pojawienia się. */
@Composable
fun PerfectBadge(text: String) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(900)
        started = true
    }
    val scale by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.35f, stiffness = 300f),
        label = "badge",
    )
    Box(
        Modifier
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(RoundedCornerShape(50))
            .background(Palette.Good)
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Text(text, color = Color(0xFF04342C), fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

/** Karta sekcji z tytułem (ustawienia, wynik). */
@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}
