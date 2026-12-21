package pl.kognitest

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.hypot
import kotlin.math.sqrt
import kotlin.random.Random

// ===========================================================================
// Uważność i skupienie – treści, zapis i logika (bez ekranów)
// ===========================================================================

/** Fragment prowadzonego ćwiczenia: tekst dla lektora i czas razem z ciszą po nim. */
data class Cue(val text: String, val seconds: Int)

private val BODY_UP = listOf(
    "Skup się na stopach. Są ciepłe czy chłodne? Napięte czy luźne?",
    "Przenieś uwagę na kostki i łydki. Zauważ, co czujesz.",
    "Teraz kolana i uda. Poczuj ich ciężar.",
    "Pośladki i biodra. Poczuj miejsce, w którym ciało dotyka podłoża.",
    "Brzuch. Zauważ, jak porusza się z oddechem.",
    "Plecy, od dołu do góry. Czy jest tam jakieś napięcie?",
    "Klatka piersiowa. Poczuj wdech i wydech.",
    "Palce i dłonie. Może czujesz mrowienie albo ciepło.",
    "Przedramiona i ramiona. Niech będą ciężkie.",
    "Barki. Jeśli są uniesione, pozwól im opaść.",
    "Szyja i kark.",
    "Twarz: szczęka, policzki, okolice oczu, czoło.",
    "Czubek głowy.",
)
private val BODY_DOWN = listOf(
    "Teraz wracamy w dół. Głowa i twarz.",
    "Szyja, barki i ramiona.",
    "Dłonie i palce.",
    "Plecy i brzuch.",
    "Biodra i uda.",
    "Łydki i stopy.",
)

/** Skan ciała od stóp do głowy i z powrotem, dopasowany do [minutes] minut. */
fun bodyScanScript(minutes: Int): List<Cue> {
    val intro = listOf(
        Cue("Usiądź albo połóż się wygodnie. Możesz zamknąć oczy.", 10),
        Cue("Weź kilka spokojnych, głębokich oddechów.", 12),
        Cue("Poczuj ciężar całego ciała i to, jak opiera się o podłoże.", 12),
    )
    val outro = listOf(
        Cue("Poczuj teraz całe ciało naraz, od stóp po czubek głowy.", 14),
        Cue("Powoli poruszaj palcami i otwórz oczy. To koniec ćwiczenia.", 8),
    )
    val parts = BODY_UP + BODY_DOWN
    val per = (minutes * 60 - (intro + outro).sumOf { it.seconds }) / parts.size
    val body = parts.flatMap { p ->
        if (per >= 28) {
            listOf(Cue(p, per / 2), Cue("Jeśli myśli odpłynęły, spokojnie wróć do tego miejsca.", per - per / 2))
        } else {
            listOf(Cue(p, per))
        }
    }
    return intro + body + outro
}

val EATING_SCRIPT = listOf(
    Cue("Przygotuj mały kawałek czegoś, co lubisz i możesz jeść: czekolady, owocu albo rodzynkę. Weź kilka głębokich oddechów.", 25),
    Cue("Weź kawałek w palce. Obejrzyj go, jak coś widzianego pierwszy raz w życiu.", 25),
    Cue("Dotknij go. Jest gładki czy szorstki? Twardy czy miękki?", 25),
    Cue("Przybliż go do nosa i powąchaj. Zauważ, jak reaguje Twoje ciało.", 25),
    Cue("Powoli połóż go na języku. Jeszcze nie gryź.", 25),
    Cue("Dotykaj go językiem. Jaki ma smak, jaki kształt?", 30),
    Cue("Zacznij powoli gryźć. Zauważ, jak zmienia się smak.", 30),
    Cue("Zauważ chęć przełknięcia, zanim przełkniesz.", 25),
    Cue("Przełknij powoli. Jaki smak zostaje w ustach?", 25),
    Cue("Jeśli masz ochotę, weź drugi kawałek równie powoli.", 50),
    Cue("Koniec ćwiczenia. Pomyśl, czym różniło się to od zwykłego jedzenia.", 15),
)

val LISTENING_SCRIPT = listOf(
    Cue("Usiądź wygodnie. Możesz włączyć muzykę bez słów albo słuchać tego, co jest wokół.", 20),
    Cue("Zauważ dźwięk, który jest najbliżej Ciebie.", 25),
    Cue("Teraz znajdź dźwięk, który dochodzi z największej odległości.", 30),
    Cue("Wybierz jeden dźwięk i słuchaj tylko jego. Jest wysoki czy niski? Równy czy zmienny?", 40),
    Cue("Nie musisz go oceniać ani nazywać. Po prostu słuchaj.", 35),
    Cue("Przenieś uwagę na inny dźwięk, taki, którego wcześniej nie było słychać.", 40),
    Cue("Jeśli myśli odpłynęły, wróć do słuchania.", 30),
    Cue("Teraz spróbuj usłyszeć wszystkie dźwięki naraz.", 40),
    Cue("Zauważ ciszę między dźwiękami.", 25),
    Cue("Koniec ćwiczenia.", 5),
)

val KINDNESS_SCRIPT = listOf(
    Cue("Usiądź wygodnie i weź kilka spokojnych oddechów.", 20),
    Cue("Pomyśl o sobie z życzliwością, tak jak o dobrym przyjacielu.", 20),
    Cue("Powiedz w myślach: życzę sobie spokoju. Życzę sobie zdrowia.", 30),
    Cue("Przywołaj kogoś bliskiego. Zobacz jego twarz.", 20),
    Cue("Powiedz w myślach: życzę Ci spokoju. Życzę Ci, żeby było Ci dobrze.", 30),
    Cue("Pomyśl o kimś, kogo tylko mijasz, na przykład o sąsiedzie albo sprzedawcy.", 20),
    Cue("Jemu też życz dobrego dnia, spokoju i zdrowia.", 30),
    Cue("Jeśli chcesz, pomyśl o kimś, z kim jest Ci trudniej. Jeśli nie, zostań przy bliskiej osobie.", 25),
    Cue("Życz tej osobie spokoju. Nie musisz się z nią zgadzać.", 30),
    Cue("Na koniec obejmij myślą wszystkich naraz, siebie też.", 30),
    Cue("Zauważ, jak się teraz czujesz. Koniec ćwiczenia.", 15),
)

val THREE_MINUTES_SCRIPT = listOf(
    Cue("Zatrzymaj się. Usiądź prosto i zauważ, jak się teraz czujesz.", 25),
    Cue("Jakie myśli są teraz w głowie? Zauważ je i zostaw.", 30),
    Cue("Przenieś uwagę na oddech. Poczuj wdech i wydech.", 25),
    Cue("Oddychaj zwyczajnie. Gdy uwaga ucieknie, wróć do oddechu.", 40),
    Cue("Teraz poczuj całe ciało: stopy, plecy, ramiona, twarz.", 30),
    Cue("Zauważ, co widzisz i słyszysz wokół siebie.", 20),
    Cue("Wybierz jedną rzecz, którą zrobisz teraz z pełną uwagą. Koniec.", 10),
)

// ---------------------------------------------------------------------------
// 5-4-3-2-1
// ---------------------------------------------------------------------------

data class SenseStep(val count: Int, val emoji: String, val what: String, val hint: String)

val SENSE_STEPS = listOf(
    SenseStep(5, "👀", "5 rzeczy, które widzisz", "Szukaj drobiazgów: cień, rysa, kolor okładki."),
    SenseStep(4, "👂", "4 dźwięki, które słyszysz", "Także ciche: zegar, wiatr, własny oddech."),
    SenseStep(3, "✋", "3 rzeczy, które czujesz dotykiem", "Oparcie krzesła, materiał ubrania, chłód powietrza."),
    SenseStep(2, "👃", "2 zapachy", "Jeśli nic nie czujesz, przypomnij sobie dwa ulubione zapachy."),
    SenseStep(1, "👅", "1 smak", "Jaki smak masz teraz w ustach? Możesz też wypić łyk wody."),
)

// ---------------------------------------------------------------------------
// Jedna czynność uważnie, obserwacja przedmiotu, miejsce do skupienia
// ---------------------------------------------------------------------------

val MINDFUL_ACTIVITIES = listOf(
    "Zmywanie: poczuj temperaturę wody, zapach płynu i kształt każdego naczynia.",
    "Mycie zębów: licz ruchy, zauważ smak pasty i dotyk szczoteczki.",
    "Krótki spacer: poczuj każdy krok od pięty po palce i to, co mijasz.",
    "Podlewanie kwiatów: obejrzyj każdy liść i posłuchaj wody.",
    "Picie herbaty lub kawy: ciepło kubka, zapach, pierwszy łyk – bez telefonu.",
    "Składanie prania: faktura tkanin, kolory, równe brzegi.",
    "Mycie rąk: piana, ciepło wody i każdy palec po kolei.",
    "Krojenie warzyw: dźwięk noża, kolor, zapach. Powoli i ostrożnie.",
    "Ścielenie łóżka: ruch rąk, miękkość pościeli, wygładzanie fałd.",
    "Rozmowa: przez 5 minut tylko słuchaj, bez układania w głowie odpowiedzi.",
)

val OBJECT_QUESTIONS = listOf(
    "Jaki ma kształt i wielkość?",
    "Jakie ma kolory?",
    "Z czego jest zrobiony i jaki jest w dotyku?",
    "Jakie ma napisy, znaki albo wzory?",
    "Jakie ma rysy, plamki albo ślady używania?",
    "Jaki szczegół udało Ci się dostrzec dopiero teraz?",
)

val PLACE_HELPS = listOf(
    "Dobre światło", "Porządek na blacie", "Cisza albo spokojna muzyka", "Wygodne krzesło", "Woda pod ręką",
    "Świeże powietrze", "Telefon w innym pokoju", "Domownicy wiedzą, że teraz nie przeszkadzać",
)
val PLACE_HINDERS = listOf(
    "Telefon w zasięgu ręki", "Powiadomienia w komputerze", "Hałas", "Bałagan", "Za ciepło albo za zimno",
    "Telewizor w tle", "Ktoś często przerywa", "Niewygodna pozycja",
)

// ---------------------------------------------------------------------------
// Test uważności: 5 stwierdzeń, skala 1 (prawie zawsze) – 6 (prawie nigdy)
// ---------------------------------------------------------------------------

val MINDFUL_STATEMENTS = listOf(
    "Potrącam, upuszczam albo rozlewam coś, bo myślami jestem gdzie indziej.",
    "Idę prosto do celu i prawie nie zauważam, co mijam po drodze.",
    "Napięcie albo zmęczenie w ciele zauważam dopiero, gdy jest już silne.",
    "Imię nowo poznanej osoby ucieka mi zaraz po przedstawieniu.",
    "Gdy ktoś do mnie mówi, robię w tym czasie coś innego.",
)

data class DatedScore(val day: Long, val score: Int)

fun Storage.mindfulTests(): List<DatedScore> = runCatching {
    JSONArray(rawString("mindTests") ?: "[]").objectList().map { DatedScore(it.getLong("d"), it.getInt("s")) }
}.getOrDefault(emptyList())

fun Storage.saveMindfulTest(r: DatedScore) {
    val out = JSONArray()
    (mindfulTests().filter { it.day != r.day } + r).forEach { out.put(JSONObject().put("d", it.day).put("s", it.score)) }
    putRaw("mindTests", out.toString())
}

data class PlaceAudit(val day: Long, val helps: Set<String>, val hinders: Set<String>, val change: String)

fun Storage.placeAudit(): PlaceAudit? = rawString("placeAudit")?.let { raw ->
    runCatching {
        val o = JSONObject(raw)
        PlaceAudit(o.getLong("d"), o.getJSONArray("h").stringList().toSet(), o.getJSONArray("x").stringList().toSet(), o.optString("c", ""))
    }.getOrNull()
}

fun Storage.savePlaceAudit(a: PlaceAudit) = putRaw(
    "placeAudit",
    JSONObject().put("d", a.day).put("h", JSONArray(a.helps.toList())).put("x", JSONArray(a.hinders.toList())).put("c", a.change).toString(),
)

/** Raz w miesiącu: jeszcze nigdy albo minęło 30 dni. */
fun monthlyDue(lastDay: Long?, today: Long): Boolean = lastDay == null || today - lastDay >= 30

// ---------------------------------------------------------------------------
// Dni z uważnością i „3 × 3 minuty”
// ---------------------------------------------------------------------------

const val MINDFUL_WEEK_GOAL = 3

fun Storage.mindfulDays(): Set<Long> =
    (rawString("mindDays") ?: "").split(",").mapNotNull { it.toLongOrNull() }.toSet()

fun Storage.addMindfulDay(day: Long) =
    putRaw("mindDays", (mindfulDays() + day).filter { it > day - 400 }.sorted().joinToString(","))

/** Liczba dni z ćwiczeniem w tygodniu (od poniedziałku), do którego należy [today]. */
fun daysInWeek(days: Set<Long>, today: Long): Int {
    val monday = today - (LocalDate.ofEpochDay(today).dayOfWeek.value - 1)
    return days.count { it in monday..(monday + 6) }
}

val SLOT_NAMES = listOf("Rano", "W południe", "Wieczorem")

/** Pora dnia dla ćwiczenia 3 × 3 minuty: 0 rano, 1 południe, 2 wieczór. */
fun slotForHour(hour: Int): Int = when {
    hour < 11 -> 0
    hour < 17 -> 1
    else -> 2
}

fun Storage.slotsDone(day: Long): Set<Int> {
    val raw = rawString("mindSlots") ?: return emptySet()
    val (d, s) = raw.split(":").takeIf { it.size == 2 } ?: return emptySet()
    return if (d.toLongOrNull() == day) s.split(",").mapNotNull { it.toIntOrNull() }.toSet() else emptySet()
}

fun Storage.markSlot(day: Long, slot: Int) =
    putRaw("mindSlots", "$day:" + (slotsDone(day) + slot).sorted().joinToString(","))

/** Godziny przypomnień (rano, południe, wieczór); pusta lista = wyłączone. */
fun Storage.mindfulReminders(): List<Int> =
    (rawString("mindReminders") ?: "").split(",").mapNotNull { it.toIntOrNull() }.takeIf { it.size == 3 } ?: emptyList()

fun Storage.saveMindfulReminders(hours: List<Int>) = putRaw("mindReminders", hours.joinToString(","))

// ---------------------------------------------------------------------------
// Rosnące bloki skupienia
// ---------------------------------------------------------------------------

val FOCUS_BLOCKS = listOf(10, 15, 25)

fun breakFor(minutes: Int) = when {
    minutes <= 10 -> 2
    minutes <= 15 -> 3
    else -> 5
}

fun Storage.focusBlocks(): Map<Int, Int> = runCatching {
    val o = JSONObject(rawString("focusBlocks") ?: "{}")
    FOCUS_BLOCKS.associateWith { o.optInt("$it", 0) }
}.getOrDefault(emptyMap())

fun Storage.addFocusBlock(minutes: Int) {
    val o = JSONObject()
    focusBlocks().forEach { (k, v) -> o.put("$k", v + if (k == minutes) 1 else 0) }
    putRaw("focusBlocks", o.toString())
}

/** Propozycja długości: po 3 ukończonych blokach danej długości – dłuższy. */
fun suggestedBlock(done: Map<Int, Int>): Int = FOCUS_BLOCKS.firstOrNull { (done[it] ?: 0) < 3 } ?: FOCUS_BLOCKS.last()

// ---------------------------------------------------------------------------
// Śledzenie kulek
// ---------------------------------------------------------------------------

/** Kulki odbijające się w kwadracie 0..1; współrzędne to środki kulek. */
class BallField(count: Int, private val speed: Float, private val random: Random = Random.Default) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    private val vx = FloatArray(count)
    private val vy = FloatArray(count)

    init {
        for (i in 0 until count) {
            var tries = 0
            do {
                x[i] = RADIUS + random.nextFloat() * (1 - 2 * RADIUS)
                y[i] = RADIUS + random.nextFloat() * (1 - 2 * RADIUS)
            } while (tries++ < 2000 && (0 until i).any { hypot(x[i] - x[it], y[i] - y[it]) < 2.3f * RADIUS })
            val a = random.nextFloat() * 6.2831855f
            vx[i] = speed * kotlin.math.cos(a)
            vy[i] = speed * kotlin.math.sin(a)
        }
    }

    fun step(dt: Float) {
        for (i in x.indices) {
            x[i] += vx[i] * dt
            y[i] += vy[i] * dt
            if (x[i] < RADIUS) { x[i] = RADIUS; vx[i] = -vx[i] }
            if (x[i] > 1 - RADIUS) { x[i] = 1 - RADIUS; vx[i] = -vx[i] }
            if (y[i] < RADIUS) { y[i] = RADIUS; vy[i] = -vy[i] }
            if (y[i] > 1 - RADIUS) { y[i] = 1 - RADIUS; vy[i] = -vy[i] }
        }
        for (i in x.indices) for (j in i + 1 until x.size) collide(i, j)
    }

    private fun collide(i: Int, j: Int) {
        val dx = x[j] - x[i]
        val dy = y[j] - y[i]
        val d = sqrt(dx * dx + dy * dy)
        if (d >= 2 * RADIUS || d < 1e-5f) return
        val nx = dx / d
        val ny = dy / d
        val push = (2 * RADIUS - d) / 2
        x[i] -= nx * push; y[i] -= ny * push
        x[j] += nx * push; y[j] += ny * push
        val rel = (vx[i] - vx[j]) * nx + (vy[i] - vy[j]) * ny
        if (rel <= 0) return
        vx[i] -= rel * nx; vy[i] -= rel * ny
        vx[j] += rel * nx; vy[j] += rel * ny
        normalize(i)
        normalize(j)
    }

    /** Stała prędkość każdej kulki – zderzenia zmieniają tylko kierunek. */
    private fun normalize(i: Int) {
        val v = sqrt(vx[i] * vx[i] + vy[i] * vy[i])
        if (v < 1e-5f) {
            vx[i] = speed
            vy[i] = 0f
        } else {
            vx[i] *= speed / v
            vy[i] *= speed / v
        }
    }

    /** Kulka pod palcem (z zapasem na niedokładne dotknięcie) albo -1. */
    fun hit(px: Float, py: Float): Int {
        val i = x.indices.minByOrNull { hypot(x[it] - px, y[it] - py) } ?: return -1
        return if (hypot(x[i] - px, y[i] - py) < 1.7f * RADIUS) i else -1
    }

    companion object {
        const val RADIUS = 0.055f
    }
}

const val BALLS_MAX_LEVEL = 10
fun ballSpeed(level: Int): Float = 0.14f + 0.035f * level.coerceIn(1, BALLS_MAX_LEVEL)
fun nextBallLevel(level: Int, hits: Int, targets: Int): Int = when {
    hits == targets -> level + 1
    hits * 2 <= targets -> level - 1
    else -> level
}.coerceIn(1, BALLS_MAX_LEVEL)
