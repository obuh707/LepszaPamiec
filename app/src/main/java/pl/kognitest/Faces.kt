package pl.kognitest

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Wygląd zmyślonej osoby (rysowanej, nie zdjęcie).
 * hair: 0 łysy, 1 krótkie, 2 długie, 3 kręcone, 4 kok, 5 bob
 * beard: 0 brak, 1 wąsy, 2 broda
 */
data class FaceSpec(
    val female: Boolean,
    val skin: Int,
    val hair: Int,
    val hairColor: Int,
    val glasses: Boolean,
    val beard: Int,
    val shirt: Int,
) {
    fun encode(): String =
        listOf(if (female) 1 else 0, skin, hair, hairColor, if (glasses) 1 else 0, beard, shirt).joinToString(",")

    /** Cechy, po których odróżniamy twarze w jednym zestawie. */
    val signature: String get() = "$hair-$hairColor-$glasses-$beard"

    companion object {
        fun decode(s: String): FaceSpec {
            val v = s.split(",").map { it.trim().toInt() }
            return FaceSpec(v[0] == 1, v[1], v[2], v[3], v[4] == 1, v[5], v[6])
        }
    }
}

data class FaceItem(val spec: String, val name: String)

private val SKIN = listOf(Color(0xFFF6D3B3), Color(0xFFE8B48E), Color(0xFFC68B62), Color(0xFF8D5A3B))
private val HAIR = listOf(Color(0xFF2B2523), Color(0xFF6B4226), Color(0xFFE2C275), Color(0xFFB5512B), Color(0xFFB9B9B9))
private val SHIRT = listOf(
    Color(0xFF378ADD), Color(0xFFD85A30), Color(0xFF1D9E75), Color(0xFF7F77DD), Color(0xFFD4537E), Color(0xFFBA7517),
)

val FACE_NAMES_F = listOf(
    "Anna", "Ewa", "Zofia", "Halina", "Barbara", "Joanna", "Teresa", "Agnieszka",
    "Magdalena", "Krystyna", "Małgorzata", "Beata", "Irena", "Dorota", "Kinga", "Lucyna",
)
val FACE_NAMES_M = listOf(
    "Marek", "Tomasz", "Piotr", "Andrzej", "Krzysztof", "Paweł", "Józef", "Stanisław",
    "Wojciech", "Grzegorz", "Jerzy", "Michał", "Bogdan", "Leszek", "Zbigniew", "Ryszard",
)

private fun randomSpec(female: Boolean): FaceSpec = FaceSpec(
    female = female,
    skin = SKIN.indices.random(),
    hair = if (female) listOf(2, 3, 4, 5).random() else listOf(0, 1, 1, 3).random(),
    hairColor = HAIR.indices.random(),
    glasses = (0..2).random() == 0,
    beard = if (female) 0 else listOf(0, 0, 1, 2).random(),
    shirt = SHIRT.indices.random(),
)

/** n osób o wyraźnie różnym wyglądzie i różnych imionach. */
fun generateFaces(n: Int): List<FaceItem> {
    val out = mutableListOf<FaceItem>()
    val signatures = mutableSetOf<String>()
    val f = FACE_NAMES_F.shuffled().iterator()
    val m = FACE_NAMES_M.shuffled().iterator()
    var guard = 0
    while (out.size < n && guard++ < 500) {
        val female = out.size % 2 == 0
        val spec = randomSpec(female)
        if (!signatures.add(spec.signature)) continue
        out += FaceItem(spec.encode(), if (female) f.next() else m.next())
    }
    return out.shuffled()
}

@Composable
fun FaceView(spec: String, size: Dp = 110.dp, modifier: Modifier = Modifier) {
    val s = remember(spec) { FaceSpec.decode(spec) }
    Canvas(modifier.size(size).clip(CircleShape)) { drawFace(s) }
}

private fun DrawScope.drawFace(f: FaceSpec) {
    val w = size.width
    val cx = w / 2f
    val skin = SKIN[f.skin % SKIN.size]
    val hair = HAIR[f.hairColor % HAIR.size]
    val shirt = SHIRT[f.shirt % SHIRT.size]

    // tło
    drawCircle(Palette.NavyHigh, radius = w / 2f, center = Offset(cx, w / 2f))

    val headCy = w * 0.44f
    val rx = w * 0.22f
    val ry = w * 0.27f

    // włosy z tyłu (długie, bob, kok)
    when (f.hair) {
        2 -> drawRoundRect(hair, Offset(cx - rx * 1.25f, headCy - ry * 0.9f), Size(rx * 2.5f, ry * 2.25f), CornerRadius(rx))
        5 -> drawRoundRect(hair, Offset(cx - rx * 1.2f, headCy - ry * 1.0f), Size(rx * 2.4f, ry * 1.65f), CornerRadius(rx))
        4 -> drawCircle(hair, radius = rx * 0.55f, center = Offset(cx, headCy - ry * 1.15f))
    }

    // ubranie i szyja
    drawRoundRect(
        shirt, Offset(cx - w * 0.34f, w * 0.80f), Size(w * 0.68f, w * 0.35f),
        CornerRadius(w * 0.18f),
    )
    drawRect(skin, Offset(cx - rx * 0.35f, headCy + ry * 0.8f), Size(rx * 0.7f, w * 0.12f))

    // uszy i głowa
    drawCircle(skin, radius = rx * 0.22f, center = Offset(cx - rx, headCy + ry * 0.05f))
    drawCircle(skin, radius = rx * 0.22f, center = Offset(cx + rx, headCy + ry * 0.05f))
    drawOval(skin, Offset(cx - rx, headCy - ry), Size(rx * 2, ry * 2))

    // broda (pod oczami, na dole twarzy)
    if (f.beard == 2) {
        val p = Path().apply {
            moveTo(cx - rx * 0.98f, headCy + ry * 0.05f)
            quadraticBezierTo(cx - rx * 0.9f, headCy + ry * 1.25f, cx, headCy + ry * 1.12f)
            quadraticBezierTo(cx + rx * 0.9f, headCy + ry * 1.25f, cx + rx * 0.98f, headCy + ry * 0.05f)
            quadraticBezierTo(cx, headCy + ry * 0.55f, cx - rx * 0.98f, headCy + ry * 0.05f)
            close()
        }
        drawPath(p, hair)
    }

    // włosy z przodu
    val top = Offset(cx - rx * 1.05f, headCy - ry * 1.08f)
    val capSize = Size(rx * 2.1f, ry * 1.25f)
    when (f.hair) {
        1 -> drawArc(hair, 180f, 180f, true, top, capSize)
        2, 5 -> {
            drawArc(hair, 180f, 180f, true, top, capSize)
            drawRect(hair, Offset(cx - rx * 1.05f, headCy - ry * 0.5f), Size(rx * 0.3f, ry * 0.9f))
            drawRect(hair, Offset(cx + rx * 0.75f, headCy - ry * 0.5f), Size(rx * 0.3f, ry * 0.9f))
        }
        3 -> for (i in 0..6) {
            val a = Math.toRadians((180 + i * 30).toDouble())
            drawCircle(
                hair, radius = rx * 0.32f,
                center = Offset(cx + (rx * 0.95f * Math.cos(a)).toFloat(), headCy - ry * 0.35f + (ry * 0.75f * Math.sin(a)).toFloat()),
            )
        }
        4 -> drawArc(hair, 180f, 180f, true, top, Size(capSize.width, capSize.height * 0.9f))
    }

    // oczy, brwi, nos, usta
    val eyeY = headCy + ry * 0.05f
    val eyeDx = rx * 0.42f
    val ink = Color(0xFF2C2C2A)
    drawCircle(ink, radius = w * 0.022f, center = Offset(cx - eyeDx, eyeY))
    drawCircle(ink, radius = w * 0.022f, center = Offset(cx + eyeDx, eyeY))
    val browW = 3.dp.toPx()
    val browColor = if (f.hair == 0) Color(0xFF6B4226) else hair
    drawLine(browColor, Offset(cx - eyeDx - rx * 0.18f, eyeY - ry * 0.22f), Offset(cx - eyeDx + rx * 0.18f, eyeY - ry * 0.26f), browW, StrokeCap.Round)
    drawLine(browColor, Offset(cx + eyeDx - rx * 0.18f, eyeY - ry * 0.26f), Offset(cx + eyeDx + rx * 0.18f, eyeY - ry * 0.22f), browW, StrokeCap.Round)
    drawLine(ink.copy(alpha = 0.35f), Offset(cx, eyeY + ry * 0.05f), Offset(cx - rx * 0.06f, eyeY + ry * 0.3f), 2.dp.toPx(), StrokeCap.Round)
    if (f.beard == 1) {
        drawRoundRect(hair, Offset(cx - rx * 0.4f, eyeY + ry * 0.36f), Size(rx * 0.8f, ry * 0.13f), CornerRadius(rx * 0.1f))
    }
    drawArc(
        Color(0xFF993C1D), 20f, 140f, false,
        Offset(cx - rx * 0.32f, eyeY + ry * 0.3f), Size(rx * 0.64f, ry * 0.35f),
        style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round),
    )

    // okulary
    if (f.glasses) {
        val gw = 2.5.dp.toPx()
        val r = rx * 0.27f
        drawCircle(ink, radius = r, center = Offset(cx - eyeDx, eyeY), style = Stroke(gw))
        drawCircle(ink, radius = r, center = Offset(cx + eyeDx, eyeY), style = Stroke(gw))
        drawLine(ink, Offset(cx - eyeDx + r, eyeY), Offset(cx + eyeDx - r, eyeY), gw)
    }
}
