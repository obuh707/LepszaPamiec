package pl.kognitest

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Styl „wieczorny”: granat + złoty akcent. */
object Palette {
    val Navy = Color(0xFF14213A)      // tło
    val NavyCard = Color(0xFF1E2F4F)  // karty
    val NavyHigh = Color(0xFF26395E)  // pola, kafelki, tor pierścienia
    val NavyLine = Color(0xFF3A5078)  // obramowania
    val Gold = Color(0xFFFAC775)      // akcent: przyciski, seria, wynik
    val GoldDeep = Color(0xFF412402)  // tekst na złotym
    val Blue = Color(0xFF378ADD)      // słupki wykresu
    val BlueLight = Color(0xFF85B7EB) // etykiety
    val BlueText = Color(0xFFB5D4F4)  // tekst pomocniczy
    val Good = Color(0xFF5DCAA5)      // poprawne
    val Bad = Color(0xFFF09595)       // błędne
    val Text = Color(0xFFF1F4F9)
}

private val Scheme = darkColorScheme(
    primary = Palette.Gold,
    onPrimary = Palette.GoldDeep,
    primaryContainer = Color(0xFF3A2E12),
    onPrimaryContainer = Palette.Gold,
    secondary = Palette.BlueLight,
    onSecondary = Color(0xFF042C53),
    secondaryContainer = Color(0xFF1E3A5F),
    onSecondaryContainer = Palette.BlueText,
    tertiary = Palette.Good,
    onTertiary = Color(0xFF04342C),
    tertiaryContainer = Color(0xFF3A2E12),
    onTertiaryContainer = Palette.Gold,
    background = Palette.Navy,
    onBackground = Palette.Text,
    surface = Palette.Navy,
    onSurface = Palette.Text,
    surfaceVariant = Palette.NavyHigh,
    onSurfaceVariant = Palette.BlueText,
    surfaceTint = Palette.Gold,
    surfaceContainerLowest = Palette.Navy,
    surfaceContainerLow = Palette.NavyCard,
    surfaceContainer = Palette.NavyCard,
    surfaceContainerHigh = Palette.NavyCard,
    surfaceContainerHighest = Palette.NavyCard,
    outline = Palette.NavyLine,
    outlineVariant = Color(0xFF2C3F63),
    error = Palette.Bad,
    onError = Color(0xFF501313),
    errorContainer = Color(0xFF4A1F24),
    onErrorContainer = Color(0xFFF7C1C1),
)

private val AppTypography = Typography().run {
    copy(
        headlineLarge = headlineLarge.copy(fontWeight = FontWeight.SemiBold),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.SemiBold),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KogniTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = AppTypography, shapes = AppShapes, content = content)
}

/** Ikona rodzaju zapamiętywania (emoji wyglądają dobrze na granatowym tle). */
val Content.emoji: String
    get() = when (this) {
        Content.WORDS -> "📝"
        Content.STORY -> "📖"
        Content.PAIRS -> "🔗"
        Content.GRID -> "🗺️"
        Content.PLAN -> "📅"
        Content.ORDER -> "🔀"
        Content.NUMBERS -> "🔢"
        Content.FACES -> "🙂"
        Content.VOCAB -> "🔤"
        Content.SPOKEN -> "👂"
        Content.DATES -> "📜"
        Content.CARDS -> "🃏"
        Content.IMAGES -> "🎨"
        Content.PASSWORD -> "🔐"
        Content.CONTACTS -> "📞"
        Content.MYLIST -> "🛒"
        Content.FACTS -> "🪪"
        Content.ROUTE -> "🧭"
        Content.RARE -> "📚"
        Content.VERBATIM -> "✍️"
        Content.COMMANDS -> "🗣️"
        Content.SCENE -> "🏞️"
        Content.CATWORDS -> "🗂️"
        Content.PUTAWAY -> "🏠"
        Content.TALK -> "💬"
        Content.PEOPLE -> "👥"
    }
