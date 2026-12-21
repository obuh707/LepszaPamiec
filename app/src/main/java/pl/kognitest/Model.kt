package pl.kognitest

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import kotlin.math.min

// ---------------------------------------------------------------------------
// Porównywanie wpisanych słów (wielkość liter, polskie znaki, drobne literówki)
// ---------------------------------------------------------------------------

private val PL = Locale.forLanguageTag("pl-PL")

private fun stripDiacritics(s: String): String = buildString {
    s.forEach { c ->
        append(
            when (c) {
                'ą' -> 'a'; 'ć' -> 'c'; 'ę' -> 'e'; 'ł' -> 'l'; 'ń' -> 'n'
                'ó' -> 'o'; 'ś' -> 's'; 'ź' -> 'z'; 'ż' -> 'z'
                else -> c
            }
        )
    }
}

fun normalizeWord(s: String): String = stripDiacritics(s.trim().lowercase(PL))

private fun levenshtein(a: String, b: String): Int {
    val dp = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        var prev = dp[0]
        dp[0] = i
        for (j in 1..b.length) {
            val tmp = dp[j]
            dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + if (a[i - 1] == b[j - 1]) 0 else 1)
            prev = tmp
        }
    }
    return dp[b.length]
}

/** Słowo uznane: bez względu na wielkość liter i polskie znaki; przy słowach ≥5 liter dopuszczalna 1 literówka. */
fun answerMatches(answer: String, word: String): Boolean {
    val a = normalizeWord(answer)
    val w = normalizeWord(word)
    if (a.isEmpty()) return false
    if (a == w) return true
    return w.length >= 5 && levenshtein(a, w) <= 1
}

// ---------------------------------------------------------------------------
// Wyniki
// ---------------------------------------------------------------------------

data class ExerciseResult(
    val id: String,
    val title: String,
    val score: Int,
    val max: Int,
    val note: String = "",
)

/** Jedna oceniana pozycja: słowo z listy, pytanie, para, przedmiot na planszy, miejsce w kolejności. */
data class Item(val prompt: String, val expected: String, val answer: String, val correct: Boolean)

/** Wynik testu rozpoznawania (po przypominaniu słów). */
data class Recognition(val selected: List<String>, val hits: Int, val falseAlarms: Int, val targets: Int)

const val MS_MINUTE = 60_000L
const val MS_HOUR = 3_600_000L
const val MS_DAY = 24 * MS_HOUR

/**
 * Powtórka (odroczone przypomnienie) – ten sam materiał po czasie.
 * doneAt: 0 = czeka, > 0 = wykonana, < 0 = pominięta (przyszła już następna).
 */
data class Review(
    val dueAt: Long,
    val doneAt: Long = 0L,
    val items: List<Item> = emptyList(),
    val extra: List<String> = emptyList(),
) {
    val done: Boolean get() = doneAt > 0
    val pending: Boolean get() = doneAt == 0L
    val score: Int get() = items.count { it.correct }
    val total: Int get() = items.size
}

/** „15 min”, „3 h”, „1 dzień”, „7 dni”. */
fun offsetLabel(ms: Long): String = when {
    ms < MS_HOUR -> "${(ms / MS_MINUTE).coerceAtLeast(1)} min"
    ms < MS_DAY -> "${ms / MS_HOUR} h"
    else -> plural((ms / MS_DAY).toInt(), "dzień", "dni", "dni")
}

/** Słowa: dla każdego słowa z listy szukamy pasującej odpowiedzi; reszta to słowa spoza listy. */
fun wordOutcome(words: List<String>, answers: List<String>): RecallOutcome = RecallOutcome(
    items = words.map { w ->
        val a = answers.firstOrNull { answerMatches(it, w) }
        Item("", w, a ?: "", a != null)
    },
    extra = answers.filter { a -> words.none { answerMatches(a, it) } },
)

/** Etap przypominania z podpowiedzią: ile dodatkowych pozycji przypomniano dzięki podpowiedzi. */
data class HintStage(val label: String, val added: Int)

data class RecallOutcome(val items: List<Item>, val extra: List<String> = emptyList(), val hints: List<HintStage> = emptyList())

data class Session(
    val timestamp: Long,
    val content: Content,
    val material: Material,
    val seconds: Int,
    val exercise: ExerciseResult,
    val items: List<Item>,
    val extraAnswers: List<String> = emptyList(),
    val recognition: Recognition? = null,
    val level: Int? = null,
    val levelAfter: Int? = null,
    val reviews: List<Review> = emptyList(),
    val technique: String? = null,
    val energy: Int? = null,
    val hints: List<HintStage> = emptyList(),
    /** Przewidywany wynik (przed przypominaniem). */
    val predicted: Int? = null,
    /** Wyrazistość wyobrażeń 1–5 (z refleksji). */
    val vividness: Int? = null,
    /** Czas trwania treningu w sekundach. */
    val durationSec: Int? = null,
    /** Zadanie „Pamiętaj, żeby…” i czy zostało wykonane. */
    val intention: String? = null,
    val intentionDone: Boolean? = null,
) {
    val score: Int get() = items.count { it.correct }
    val total: Int get() = items.size
    val ratio: Float get() = if (total == 0) 0f else score.toFloat() / total
    val reviewsDone: Int get() = reviews.count { it.done }
    val nextPendingReview: Review? get() = reviews.firstOrNull { it.pending }

    /** Powtórka do wykonania teraz: najpóźniejsza zaległa (nie starsza niż 7 dni), albo -1. */
    fun dueReviewIndex(now: Long): Int {
        val i = reviews.indexOfLast { it.pending && it.dueAt <= now }
        return if (i >= 0 && now - reviews[i].dueAt < 7 * MS_DAY) i else -1
    }

    /** Zapisuje wynik powtórki [index]; wcześniejsze niewykonane oznacza jako pominięte. */
    fun withReview(index: Int, items: List<Item>, extra: List<String>, now: Long): Session = copy(
        reviews = reviews.mapIndexed { k, r ->
            when {
                k == index -> r.copy(doneAt = now, items = items, extra = extra)
                k < index && r.pending -> r.copy(doneAt = -1L)
                else -> r
            }
        }
    )

    val title: String
        get() = when (val m = material) {
            is Material.Text -> "Tekst: „${storyById(m.storyId).title}”"
            is Material.MyList -> "Moja lista: ${m.title}"
            is Material.Facts -> "Fakty o osobie: ${m.name}"
            is Material.Conversation -> "Rozmowa: ${talkById(m.talkId).title}"
            is Material.Verbatim -> "Tekst dosłownie: ${verbatimById(m.textId).title}"
            else -> content.label
        }

    fun date(): LocalDate = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()

    fun dateLabel(): String =
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))

    fun toJson(): JSONObject = JSONObject()
        .put("v", 2)
        .put("timestamp", timestamp)
        .put("content", content.name)
        .put("material", material.toJson())
        .put("seconds", seconds)
        .put("exercise", exerciseToJson(exercise))
        .put("items", itemsToJson(items))
        .put("extra", JSONArray(extraAnswers))
        .put(
            "reviews",
            JSONArray().also { arr ->
                reviews.forEach { r ->
                    arr.put(
                        JSONObject().put("due", r.dueAt).put("done", r.doneAt)
                            .put("items", itemsToJson(r.items)).put("extra", JSONArray(r.extra))
                    )
                }
            },
        )
        .also { o ->
            level?.let { o.put("level", it) }
            levelAfter?.let { o.put("levelAfter", it) }
            technique?.let { o.put("technique", it) }
            energy?.let { o.put("energy", it) }
            predicted?.let { o.put("predicted", it) }
            vividness?.let { o.put("vividness", it) }
            durationSec?.let { o.put("duration", it) }
            intention?.let { o.put("intention", it) }
            intentionDone?.let { o.put("intentionDone", it) }
            if (hints.isNotEmpty()) {
                o.put("hints", JSONArray().also { a -> hints.forEach { h -> a.put(JSONObject().put("l", h.label).put("n", h.added)) } })
            }
            recognition?.let {
                o.put(
                    "recognition",
                    JSONObject().put("selected", JSONArray(it.selected)).put("hits", it.hits)
                        .put("false", it.falseAlarms).put("targets", it.targets),
                )
            }
        }

    companion object {
        private fun exerciseToJson(e: ExerciseResult) = JSONObject()
            .put("id", e.id).put("title", e.title).put("score", e.score).put("max", e.max).put("note", e.note)

        private fun exerciseFromJson(e: JSONObject) = ExerciseResult(
            e.getString("id"), e.getString("title"), e.getInt("score"), e.getInt("max"), e.optString("note", ""),
        )

        private fun itemsToJson(items: List<Item>) = JSONArray().also { arr ->
            items.forEach {
                arr.put(JSONObject().put("p", it.prompt).put("e", it.expected).put("a", it.answer).put("c", it.correct))
            }
        }

        private fun itemsFromJson(arr: JSONArray) = arr.objectList().map {
            Item(it.optString("p", ""), it.getString("e"), it.optString("a", ""), it.getBoolean("c"))
        }

        fun fromJson(o: JSONObject): Session {
            val exercise = exerciseFromJson(o.getJSONObject("exercise"))
            if (!o.has("content")) return fromLegacy(o, exercise)
            return Session(
                timestamp = o.getLong("timestamp"),
                content = Content.valueOf(o.getString("content")),
                material = materialFromJson(o.getJSONObject("material")),
                seconds = o.optInt("seconds", 30),
                exercise = exercise,
                items = itemsFromJson(o.getJSONArray("items")),
                extraAnswers = o.optJSONArray("extra")?.stringList() ?: emptyList(),
                recognition = o.optJSONObject("recognition")?.let {
                    Recognition(it.getJSONArray("selected").stringList(), it.getInt("hits"), it.getInt("false"), it.getInt("targets"))
                },
                level = if (o.has("level")) o.getInt("level") else null,
                levelAfter = if (o.has("levelAfter")) o.getInt("levelAfter") else null,
                reviews = o.optJSONArray("reviews")?.objectList()?.map { r ->
                    Review(
                        r.getLong("due"), r.optLong("done", 0L), itemsFromJson(r.getJSONArray("items")),
                        r.optJSONArray("extra")?.stringList() ?: emptyList(),
                    )
                } ?: legacyReviews(o),
                technique = o.optString("technique", "").ifEmpty { null },
                energy = if (o.has("energy")) o.getInt("energy") else null,
                hints = o.optJSONArray("hints")?.objectList()?.map { HintStage(it.getString("l"), it.getInt("n")) } ?: emptyList(),
                predicted = if (o.has("predicted")) o.getInt("predicted") else null,
                vividness = if (o.has("vividness")) o.getInt("vividness") else null,
                durationSec = if (o.has("duration")) o.getInt("duration") else null,
                intention = o.optString("intention", "").ifEmpty { null },
                intentionDone = if (o.has("intentionDone")) o.getBoolean("intentionDone") else null,
            )
        }

        /** Jedno odroczone przypomnienie z poprzedniej wersji aplikacji. */
        private fun legacyReviews(o: JSONObject): List<Review> {
            val due = o.optLong("delayedDueAt", 0L)
            if (due <= 0L) return emptyList()
            val d = o.optJSONObject("delayed")
            return listOf(
                Review(
                    due,
                    d?.getLong("timestamp") ?: 0L,
                    d?.let { itemsFromJson(it.getJSONArray("items")) } ?: emptyList(),
                    d?.optJSONArray("extra")?.stringList() ?: emptyList(),
                )
            )
        }

        /** Zapis z poprzedniej wersji aplikacji (słowa albo tekst). */
        private fun fromLegacy(o: JSONObject, exercise: ExerciseResult): Session {
            val ts = o.getLong("timestamp")
            val secs = o.optInt("memorizeSeconds", 30)
            val story = o.optJSONObject("story")
            if (story != null) {
                return Session(
                    ts, Content.STORY, Material.Text(story.getString("id")), secs, exercise,
                    story.getJSONArray("items").objectList().map {
                        Item(it.getString("q"), it.getString("e"), it.optString("a", ""), it.getBoolean("c"))
                    },
                )
            }
            val words = o.getJSONArray("words").stringList()
            val outcome = wordOutcome(words, o.getJSONArray("answers").stringList())
            return Session(ts, Content.WORDS, Material.Words(words), secs, exercise, outcome.items, outcome.extra)
        }
    }
}

// ---------------------------------------------------------------------------
// Ustawienia
// ---------------------------------------------------------------------------

/** delayedHours = SERIES → seria powtórek: po 15 min, 1 dniu, 3, 7 i 30 dniach. */
const val SERIES = -1

/** Domyślna „dziesiątka” – obrazy kojarzące się z kształtem cyfr (można zmienić na własne). */
val DEFAULT_DIGIT_IMAGES = listOf(
    "obwarzanek", "świeca", "łabędź", "kajdanki", "żagiel",
    "dłoń", "wiśnia", "kosa", "okulary", "lizak",
)

/** Domyślne zakładki godzinowe 7:00–22:00 (można zmienić na własne). */
val DEFAULT_HOUR_PEGS = listOf(
    "🚿 prysznic", "🍞 chleb", "🚌 autobus", "☕ kawa", "🍎 jabłko", "🔔 dzwon", "🍲 zupa", "🛋 kanapa",
    "📬 skrzynka", "🛒 wózek", "🐕 pies", "🍽 talerz", "📻 radio", "🛁 wanna", "🌙 księżyc", "🛏 łóżko",
)

data class Settings(
    val contents: Set<Content> = setOf(Content.WORDS),
    val adaptive: Boolean = true,
    val recognition: Boolean = true,
    val delayedHours: Int = 0,
    val wordCount: Int = 7,
    val memorizeSeconds: Int = 30,
    val storySeconds: Int = 90,
    val exercises: Set<Exercise> = Exercise.entries.toSet(),
    val lociPlaces: List<String> = emptyList(),
    val useLoci: Boolean = false,
    val digitImages: List<String> = DEFAULT_DIGIT_IMAGES,
    val showDigitImages: Boolean = true,
    val hourPegs: List<String> = DEFAULT_HOUR_PEGS,
    val usePegs: Boolean = true,
    val warmup: Boolean = false,
    val useGsp: Boolean = false,
    val gspKey: List<String> = DEFAULT_GSP_KEY,
    val gspImages: Map<String, String> = emptyMap(),
    val breathBefore: Boolean = false,
    val moveBefore: Boolean = false,
    val askReflection: Boolean = true,
    /** Przypominanie słów z podpowiedziami (kategorie, pierwsze litery). */
    val cuedRecall: Boolean = true,
    /** Przed przypominaniem: „Ile zapamiętałeś/aś?”. */
    val askPrediction: Boolean = true,
    /** Przy zapamiętywaniu: pytanie „Dlaczego? Po co?” przy każdej pozycji. */
    val askWhy: Boolean = false,
    /** Przy zapamiętywaniu list: pierwsze litery do ułożenia akronimu. */
    val showAcronym: Boolean = false,
    /** Haki na ciele zamiast własnej ścieżki. */
    val useBodyPegs: Boolean = false,
    /** Obrazy dni tygodnia (poniedziałek–niedziela) w planie dnia. */
    val dayPegs: List<String> = DEFAULT_DAY_PEGS,
    /** Zadanie „Pamiętaj, żeby…” w trakcie treningu. */
    val intentions: Boolean = true,
    /** Zachęta do czytania materiału na głos. */
    val readAloud: Boolean = false,
    /** Pół minuty oddechu 4–4–4 przed treningiem. */
    val breath444: Boolean = false,
) {
    /** Miejsca ścieżki, jeśli metoda jest włączona i ścieżka ma przynajmniej 3 miejsca. */
    val activeLoci: List<String> get() = when {
        useBodyPegs -> BODY_PEGS
        useLoci && lociPlaces.size >= 3 -> lociPlaces
        else -> emptyList()
    }

    /** Zakładka dla godziny (7–22) albo null. */
    fun pegFor(hour: Int): String? = if (usePegs && hour in 7..22) hourPegs.getOrNull(hour - 7) else null

    /** Hak dla dnia tygodnia albo null. */
    fun dayPegFor(day: String): String? = if (usePegs) dayPegs.getOrNull(DAYS.indexOf(day)) else null
}

/** Odstępy powtórek od zakończenia treningu. */
fun reviewOffsets(s: Settings): List<Long> = when (s.delayedHours) {
    0 -> emptyList()
    SERIES -> listOf(15 * MS_MINUTE, MS_DAY, 3 * MS_DAY, 7 * MS_DAY, 30 * MS_DAY)
    else -> listOf(s.delayedHours * MS_HOUR)
}

/**
 * Klucz GSP (system par cyfr): spółgłoski dla cyfr 0–9.
 * Domyślnie popularny wariant: 0 s/z, 1 t/d, 2 n, 3 m, 4 r, 5 l, 6 j/sz/cz, 7 k/g, 8 f/w, 9 p/b.
 */
val DEFAULT_GSP_KEY = listOf("s z", "t d", "n", "m", "r", "l", "j sz cz", "k g", "f w", "p b")

/** Wynik szybkiego czytania. */
data class ReadingResult(val timestamp: Long, val wpm: Int, val correct: Int, val total: Int)

/** Wynik w trybie zawodów. */
data class ContestResult(val timestamp: Long, val discipline: String, val minutes: Int, val score: Int, val max: Int)

/** Liczba kolejnych dni z treningiem (kończąc dziś lub wczoraj). */
fun streakDays(sessions: List<Session>): Int {
    val days = sessions.map { it.date() }.toSet()
    var d = LocalDate.now()
    if (d !in days) d = d.minusDays(1)
    var n = 0
    while (d in days) {
        n++
        d = d.minusDays(1)
    }
    return n
}

// ---------------------------------------------------------------------------
// Zapis lokalny
// ---------------------------------------------------------------------------

/** Minimalny zapis klucz–wartość: na Androidzie SharedPreferences, na Windows plik w %APPDATA%. */
interface KeyValueStore {
    fun getString(key: String, default: String?): String?
    fun getInt(key: String, default: Int): Int
    fun getBoolean(key: String, default: Boolean): Boolean
    fun edit(): Editor

    interface Editor {
        fun putString(key: String, value: String?): Editor
        fun putInt(key: String, value: Int): Editor
        fun putBoolean(key: String, value: Boolean): Editor
        fun remove(key: String): Editor
        fun apply()
    }
}

/** Ćwiczenia z pierwszej wersji – pozostałe są „nowe” dla starszych zapisów ustawień. */
private val LEGACY_EXERCISES = setOf(
    "TRAIL", "VIGILANCE", "SUBTRACTION", "DIGITS", "FLUENCY", "LETTERS", "LADDER", "TARGET", "SERIES", "SUDOKU", "WRONGNAME",
)

class Storage(private val prefs: KeyValueStore) {

    private fun readArray(): JSONArray =
        runCatching { JSONArray(prefs.getString(KEY, "[]") ?: "[]") }.getOrDefault(JSONArray())

    /** Najnowsze najpierw. */
    fun load(): List<Session> {
        val arr = readArray()
        return (0 until arr.length())
            .mapNotNull { runCatching { Session.fromJson(arr.getJSONObject(it)) }.getOrNull() }
            .sortedByDescending { it.timestamp }
    }

    fun find(timestamp: Long): Session? = load().firstOrNull { it.timestamp == timestamp }

    fun save(session: Session) {
        val arr = readArray()
        arr.put(session.toJson())
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    /** Zastępuje zapisany trening o tym samym znaczniku czasu. */
    fun update(session: Session) {
        val arr = readArray()
        val out = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.put(if (o.optLong("timestamp") == session.timestamp) session.toJson() else o)
        }
        prefs.edit().putString(KEY, out.toString()).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY).apply()
    }

    fun level(c: Content): Int = prefs.getInt("level_${c.name}", Levels.default(c))

    fun setLevel(c: Content, level: Int) {
        prefs.edit().putInt("level_${c.name}", level).apply()
    }

    fun resetLevels() {
        val e = prefs.edit()
        Content.entries.forEach { e.remove("level_${it.name}") }
        e.apply()
    }

    fun settings(): Settings {
        val exercises = prefs.getString("exercises", null)
            ?.split(",")
            ?.mapNotNull { n -> Exercise.entries.firstOrNull { it.name == n } }
            ?.toSet()
            ?.ifEmpty { null }
            ?.let { saved ->
                // nowe ćwiczenia (dodane po zapisaniu ustawień) są domyślnie włączone
                val known = prefs.getString("exercisesKnown", null)?.split(",")?.toSet() ?: LEGACY_EXERCISES
                saved + Exercise.entries.filter { it.name !in known }
            }
            ?: Exercise.entries.toSet()
        val contents = prefs.getString("contents", null)
            ?.split(",")
            ?.mapNotNull { n -> Content.entries.firstOrNull { it.name == n } }
            ?.toSet()
            ?.ifEmpty { null }
            ?: when (prefs.getString("mode", null)) { // ustawienie z poprzedniej wersji
                "STORY" -> setOf(Content.STORY)
                "ALTERNATE" -> setOf(Content.WORDS, Content.STORY)
                else -> setOf(Content.WORDS)
            }
        return Settings(
            contents = contents,
            adaptive = prefs.getBoolean("adaptive", true),
            recognition = prefs.getBoolean("recognition", true),
            delayedHours = prefs.getInt("delayedHours", 0),
            wordCount = prefs.getInt("wordCount", 7),
            memorizeSeconds = prefs.getInt("memorizeSeconds", 30),
            storySeconds = prefs.getInt("storySeconds", 90),
            exercises = exercises,
            lociPlaces = readList("lociPlaces") ?: emptyList(),
            useLoci = prefs.getBoolean("useLoci", false),
            digitImages = readList("digitImages")?.takeIf { it.size == 10 } ?: DEFAULT_DIGIT_IMAGES,
            showDigitImages = prefs.getBoolean("showDigitImages", true),
            hourPegs = readList("hourPegs")?.takeIf { it.size == 16 } ?: DEFAULT_HOUR_PEGS,
            usePegs = prefs.getBoolean("usePegs", true),
            warmup = prefs.getBoolean("warmup", false),
            useGsp = prefs.getBoolean("useGsp", false),
            gspKey = readList("gspKey")?.takeIf { it.size == 10 } ?: DEFAULT_GSP_KEY,
            gspImages = prefs.getString("gspImages", null)?.let { raw ->
                runCatching {
                    val o = JSONObject(raw)
                    o.keys().asSequence().associateWith { o.getString(it) }.filterValues { it.isNotBlank() }
                }.getOrNull()
            } ?: emptyMap(),
            breathBefore = prefs.getBoolean("breathBefore", false),
            moveBefore = prefs.getBoolean("moveBefore", false),
            askReflection = prefs.getBoolean("askReflection", true),
            cuedRecall = prefs.getBoolean("cuedRecall", true),
            askPrediction = prefs.getBoolean("askPrediction", true),
            askWhy = prefs.getBoolean("askWhy", false),
            showAcronym = prefs.getBoolean("showAcronym", false),
            useBodyPegs = prefs.getBoolean("useBodyPegs", false),
            dayPegs = readList("dayPegs")?.takeIf { it.size == 7 } ?: DEFAULT_DAY_PEGS,
            intentions = prefs.getBoolean("intentions", true),
            readAloud = prefs.getBoolean("readAloud", false),
            breath444 = prefs.getBoolean("breath444", false),
        )
    }

    fun saveSettings(s: Settings) {
        prefs.edit()
            .putString("contents", s.contents.joinToString(",") { it.name })
            .putBoolean("adaptive", s.adaptive)
            .putBoolean("recognition", s.recognition)
            .putInt("delayedHours", s.delayedHours)
            .putInt("wordCount", s.wordCount)
            .putInt("memorizeSeconds", s.memorizeSeconds)
            .putInt("storySeconds", s.storySeconds)
            .putString("exercises", s.exercises.joinToString(",") { it.name })
            .putString("exercisesKnown", Exercise.entries.joinToString(",") { it.name })
            .putString("lociPlaces", JSONArray(s.lociPlaces).toString())
            .putBoolean("useLoci", s.useLoci)
            .putString("digitImages", JSONArray(s.digitImages).toString())
            .putBoolean("showDigitImages", s.showDigitImages)
            .putString("hourPegs", JSONArray(s.hourPegs).toString())
            .putBoolean("usePegs", s.usePegs)
            .putBoolean("warmup", s.warmup)
            .putBoolean("useGsp", s.useGsp)
            .putString("gspKey", JSONArray(s.gspKey).toString())
            .putString("gspImages", JSONObject().also { o -> s.gspImages.forEach { (k, v) -> o.put(k, v) } }.toString())
            .putBoolean("breathBefore", s.breathBefore)
            .putBoolean("moveBefore", s.moveBefore)
            .putBoolean("askReflection", s.askReflection)
            .putBoolean("cuedRecall", s.cuedRecall)
            .putBoolean("askPrediction", s.askPrediction)
            .putBoolean("askWhy", s.askWhy)
            .putBoolean("showAcronym", s.showAcronym)
            .putBoolean("useBodyPegs", s.useBodyPegs)
            .putString("dayPegs", JSONArray(s.dayPegs).toString())
            .putBoolean("intentions", s.intentions)
            .putBoolean("readAloud", s.readAloud)
            .putBoolean("breath444", s.breath444)
            .apply()
    }

    private fun readList(key: String): List<String>? =
        prefs.getString(key, null)?.let { runCatching { JSONArray(it).stringList() }.getOrNull() }

    fun lastReadingStory(): String? = prefs.getString("lastReadingStory", null)

    fun setLastReadingStory(id: String) {
        prefs.edit().putString("lastReadingStory", id).apply()
    }

    fun readingResults(): List<ReadingResult> = runCatching {
        JSONArray(prefs.getString("reading", "[]") ?: "[]").objectList().map {
            ReadingResult(it.getLong("ts"), it.getInt("wpm"), it.getInt("c"), it.getInt("t"))
        }
    }.getOrDefault(emptyList()).sortedByDescending { it.timestamp }

    fun saveReading(r: ReadingResult) {
        val arr = runCatching { JSONArray(prefs.getString("reading", "[]") ?: "[]") }.getOrDefault(JSONArray())
        arr.put(JSONObject().put("ts", r.timestamp).put("wpm", r.wpm).put("c", r.correct).put("t", r.total))
        prefs.edit().putString("reading", arr.toString()).apply()
    }

    fun contestResults(): List<ContestResult> = runCatching {
        JSONArray(prefs.getString("contests", "[]") ?: "[]").objectList().map {
            ContestResult(it.getLong("ts"), it.getString("d"), it.getInt("m"), it.getInt("s"), it.getInt("max"))
        }
    }.getOrDefault(emptyList()).sortedByDescending { it.timestamp }

    fun saveContest(r: ContestResult) {
        val arr = runCatching { JSONArray(prefs.getString("contests", "[]") ?: "[]") }.getOrDefault(JSONArray())
        arr.put(JSONObject().put("ts", r.timestamp).put("d", r.discipline).put("m", r.minutes).put("s", r.score).put("max", r.max))
        prefs.edit().putString("contests", arr.toString()).apply()
    }

    fun speakingResults(): List<SpeakingResult> = runCatching {
        JSONArray(prefs.getString("speaking", "[]") ?: "[]").objectList().map {
            SpeakingResult(
                it.getLong("ts"), it.getString("k"), it.getInt("w"), it.getInt("wpm"), it.getInt("f"),
                it.getInt("s"), it.getInt("max"),
            )
        }
    }.getOrDefault(emptyList()).sortedByDescending { it.timestamp }

    fun saveSpeaking(r: SpeakingResult) {
        val arr = runCatching { JSONArray(prefs.getString("speaking", "[]") ?: "[]") }.getOrDefault(JSONArray())
        arr.put(
            JSONObject().put("ts", r.timestamp).put("k", r.kind).put("w", r.words).put("wpm", r.wpm)
                .put("f", r.fillers).put("s", r.score).put("max", r.max)
        )
        prefs.edit().putString("speaking", arr.toString()).apply()
    }

    /** Dni (epochDay), w których wykonano wyzwanie dnia. */
    fun challengeDays(): Set<Long> =
        prefs.getString("challengeDays", "")!!.split(",").mapNotNull { it.toLongOrNull() }.toSet()

    fun setChallengeDone(day: Long, done: Boolean) {
        val days = challengeDays().let { if (done) it + day else it - day }.filter { it > day - 400 }
        prefs.edit().putString("challengeDays", days.sorted().joinToString(",")).apply()
    }

    /** Surowy zapis (JSON) dla dodatkowych modułów: dziennik, fiszki, test kontrolny. */
    fun rawString(key: String): String? = prefs.getString(key, null)

    fun putRaw(key: String, value: String?) {
        prefs.edit().putString(key, value).apply()
    }

    /** Czas ćwiczeń poza treningiem (łamigłówki, mówienie, oddech) – do licznika godzin. */
    fun addPractice(seconds: Int) {
        if (seconds <= 0) return
        val now = System.currentTimeMillis()
        val arr = runCatching { JSONArray(prefs.getString("practice", "[]") ?: "[]") }.getOrDefault(JSONArray())
        val out = JSONArray()
        arr.objectList().filter { it.getLong("ts") > now - 70 * MS_DAY }.forEach { out.put(it) }
        out.put(JSONObject().put("ts", now).put("s", seconds.coerceAtMost(3600)))
        prefs.edit().putString("practice", out.toString()).apply()
    }

    fun practiceSecondsSince(from: Long): Int = runCatching {
        JSONArray(prefs.getString("practice", "[]") ?: "[]").objectList().filter { it.getLong("ts") >= from }.sumOf { it.getInt("s") }
    }.getOrDefault(0)

    private companion object {
        const val KEY = "sessions"
    }
}

/** Losuje słowa, omijając te z ostatnich treningów (o ile bank na to pozwala). */
fun pickWords(count: Int, recent: List<Session>): List<String> {
    val avoid = recent.take(4).flatMap {
        when (val m = it.material) {
            is Material.Words -> m.words
            is Material.Order -> m.sequence
            is Material.CatWords -> m.words
            else -> emptyList()
        }
    }.toSet()
    val fresh = WORD_BANK.filter { it !in avoid }.shuffled()
    val pool = if (fresh.size >= count) fresh else WORD_BANK.shuffled()
    return pool.take(count)
}
