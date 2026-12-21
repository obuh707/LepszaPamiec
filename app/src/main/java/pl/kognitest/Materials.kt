package pl.kognitest

import org.json.JSONArray
import org.json.JSONObject

// ---------------------------------------------------------------------------
// Rodzaje materiału do zapamiętania
// ---------------------------------------------------------------------------

/** [inRotation] = false: rodzaj uruchamiany osobno (np. własna lista), nie losowany w treningu. */
enum class Content(val label: String, val allowOverride: Boolean, val inRotation: Boolean = true) {
    WORDS("Słowa", false),
    STORY("Tekst", true),
    PAIRS("Pary skojarzeń", true),
    GRID("Gdzie co leżało", false),
    PLAN("Plan dnia", true),
    ORDER("Kolejność", false),
    NUMBERS("Liczby", false),
    FACES("Imiona i twarze", true),
    VOCAB("Słówka angielskie", true),
    SPOKEN("Cyfry ze słuchu", false),
    DATES("Daty", true),
    CARDS("Karty do gry", false),
    IMAGES("Obrazy abstrakcyjne", false),
    PASSWORD("Hasła", false),
    CONTACTS("Kontakty", true),
    FACTS("Fakty o osobie", true),
    ROUTE("Trasa", false),
    RARE("Trudne słowa", true),
    VERBATIM("Tekst dosłownie", false),
    COMMANDS("Polecenia ze słuchu", false),
    SCENE("Szczegóły obrazka", true),
    CATWORDS("Słowa z kategorii", false),
    PUTAWAY("Gdzie to odłożyłem?", false),
    TALK("Rozmowa", true),
    PEOPLE("Nazwisko i zawód", true),
    MYLIST("Moja lista", true, inRotation = false),
}

data class PairItem(val cue: String, val target: String)
data class GridItem(val emoji: String, val name: String, val cell: Int)
data class PlanEntry(val task: String, val day: String, val time: String)

sealed interface Material {
    data class Words(val words: List<String>) : Material
    data class Text(val storyId: String) : Material
    data class Pairs(val pairs: List<PairItem>) : Material
    data class Grid(val size: Int, val items: List<GridItem>) : Material
    data class Plan(val entries: List<PlanEntry>) : Material
    data class Order(val sequence: List<String>) : Material
    data class Number(val digits: String) : Material
    data class Faces(val people: List<FaceItem>) : Material
    data class Vocab(val pairs: List<PairItem>) : Material
    data class Spoken(val digits: String) : Material
    data class Dates(val events: List<DateItem>) : Material
    data class Cards(val cards: List<String>) : Material
    data class Abstract(val seeds: List<String>) : Material
    data class Password(val text: String) : Material
    data class Contacts(val people: List<ContactItem>) : Material
    data class MyList(val title: String, val items: List<String>) : Material
    data class Facts(val name: String, val facts: List<Fact>) : Material
    data class Route(val path: List<Int>) : Material
    data class Rare(val pairs: List<PairItem>) : Material
    data class Verbatim(val textId: String) : Material
    data class Commands(val items: List<String>) : Material
    data class Scene(val cells: List<String>, val questions: List<SceneQuestion>) : Material
    data class CatWords(val words: List<String>, val categories: List<String>) : Material

    /** Przedmioty rozłożone przez użytkownika; [GridItem.cell] = numer pokoju, -1 = jeszcze nieodłożony. */
    data class PutAway(val items: List<GridItem>) : Material
    data class Conversation(val talkId: String) : Material
    data class People(val people: List<PersonItem>) : Material
}

data class DateItem(val year: Int, val event: String)
data class ContactItem(val name: String, val phone: String) {
    val formatted: String get() = phone.chunked(3).joinToString(" ")
}

internal fun JSONArray.stringList(): List<String> = (0 until length()).map { getString(it) }
internal fun JSONArray.objectList(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
private fun <T> List<T>.toJsonArray(f: (T) -> Any): JSONArray = JSONArray().also { a -> forEach { a.put(f(it)) } }

fun Material.toJson(): JSONObject = when (this) {
    is Material.Words -> JSONObject().put("type", "words").put("words", JSONArray(words))
    is Material.Text -> JSONObject().put("type", "text").put("storyId", storyId)
    is Material.Pairs -> JSONObject().put("type", "pairs")
        .put("pairs", pairs.toJsonArray { JSONObject().put("c", it.cue).put("t", it.target) })
    is Material.Grid -> JSONObject().put("type", "grid").put("size", size)
        .put("items", items.toJsonArray { JSONObject().put("e", it.emoji).put("n", it.name).put("c", it.cell) })
    is Material.Plan -> JSONObject().put("type", "plan")
        .put("entries", entries.toJsonArray { JSONObject().put("task", it.task).put("day", it.day).put("time", it.time) })
    is Material.Order -> JSONObject().put("type", "order").put("sequence", JSONArray(sequence))
    is Material.Number -> JSONObject().put("type", "number").put("digits", digits)
    is Material.Faces -> JSONObject().put("type", "faces")
        .put("people", people.toJsonArray { JSONObject().put("f", it.spec).put("n", it.name) })
    is Material.Vocab -> JSONObject().put("type", "vocab")
        .put("pairs", pairs.toJsonArray { JSONObject().put("c", it.cue).put("t", it.target) })
    is Material.Spoken -> JSONObject().put("type", "spoken").put("digits", digits)
    is Material.Dates -> JSONObject().put("type", "dates")
        .put("events", events.toJsonArray { JSONObject().put("y", it.year).put("e", it.event) })
    is Material.Cards -> JSONObject().put("type", "cards").put("cards", JSONArray(cards))
    is Material.Abstract -> JSONObject().put("type", "abstract").put("seeds", JSONArray(seeds))
    is Material.Password -> JSONObject().put("type", "password").put("text", text)
    is Material.Contacts -> JSONObject().put("type", "contacts")
        .put("people", people.toJsonArray { JSONObject().put("n", it.name).put("p", it.phone) })
    is Material.MyList -> JSONObject().put("type", "mylist").put("title", title).put("items", JSONArray(items))
    is Material.Facts -> JSONObject().put("type", "facts").put("name", name)
        .put("facts", facts.toJsonArray {
            JSONObject().put("s", it.statement).put("q", it.question).put("a", it.answer)
                .put("acc", JSONArray(it.accepts)).also { o -> it.digits?.let { d -> o.put("d", d) } }
        })
    is Material.Route -> JSONObject().put("type", "route").put("path", JSONArray(path))
    is Material.Rare -> JSONObject().put("type", "rare")
        .put("pairs", pairs.toJsonArray { JSONObject().put("c", it.cue).put("t", it.target) })
    is Material.Verbatim -> JSONObject().put("type", "verbatim").put("textId", textId)
    is Material.Commands -> JSONObject().put("type", "commands").put("items", JSONArray(items))
    is Material.Scene -> JSONObject().put("type", "scene").put("cells", JSONArray(cells))
        .put("questions", questions.toJsonArray { JSONObject().put("p", it.prompt).put("e", it.expected).put("acc", JSONArray(it.accepts)) })
    is Material.CatWords -> JSONObject().put("type", "catwords").put("words", JSONArray(words)).put("cats", JSONArray(categories))
    is Material.PutAway -> JSONObject().put("type", "putaway")
        .put("items", items.toJsonArray { JSONObject().put("e", it.emoji).put("n", it.name).put("c", it.cell) })
    is Material.Conversation -> JSONObject().put("type", "talk").put("talkId", talkId)
    is Material.People -> JSONObject().put("type", "people")
        .put("people", people.toJsonArray { JSONObject().put("f", it.spec).put("n", it.name).put("s", it.surname).put("j", it.job) })
}

fun materialFromJson(o: JSONObject): Material = when (o.getString("type")) {
    "words" -> Material.Words(o.getJSONArray("words").stringList())
    "text" -> Material.Text(o.getString("storyId"))
    "pairs" -> Material.Pairs(o.getJSONArray("pairs").objectList().map { PairItem(it.getString("c"), it.getString("t")) })
    "grid" -> Material.Grid(
        o.getInt("size"),
        o.getJSONArray("items").objectList().map { GridItem(it.getString("e"), it.getString("n"), it.getInt("c")) },
    )
    "plan" -> Material.Plan(
        o.getJSONArray("entries").objectList().map { PlanEntry(it.getString("task"), it.getString("day"), it.getString("time")) },
    )
    "number" -> Material.Number(o.getString("digits"))
    "faces" -> Material.Faces(o.getJSONArray("people").objectList().map { FaceItem(it.getString("f"), it.getString("n")) })
    "vocab" -> Material.Vocab(o.getJSONArray("pairs").objectList().map { PairItem(it.getString("c"), it.getString("t")) })
    "spoken" -> Material.Spoken(o.getString("digits"))
    "dates" -> Material.Dates(o.getJSONArray("events").objectList().map { DateItem(it.getInt("y"), it.getString("e")) })
    "cards" -> Material.Cards(o.getJSONArray("cards").stringList())
    "abstract" -> Material.Abstract(o.getJSONArray("seeds").stringList())
    "password" -> Material.Password(o.getString("text"))
    "contacts" -> Material.Contacts(o.getJSONArray("people").objectList().map { ContactItem(it.getString("n"), it.getString("p")) })
    "mylist" -> Material.MyList(o.getString("title"), o.getJSONArray("items").stringList())
    "facts" -> Material.Facts(
        o.getString("name"),
        o.getJSONArray("facts").objectList().map {
            Fact(it.getString("s"), it.getString("q"), it.getString("a"), it.getJSONArray("acc").stringList(), it.optString("d", "").ifEmpty { null })
        },
    )
    "route" -> Material.Route(o.getJSONArray("path").let { a -> (0 until a.length()).map { a.getInt(it) } })
    "rare" -> Material.Rare(o.getJSONArray("pairs").objectList().map { PairItem(it.getString("c"), it.getString("t")) })
    "verbatim" -> Material.Verbatim(o.getString("textId"))
    "commands" -> Material.Commands(o.getJSONArray("items").stringList())
    "scene" -> Material.Scene(
        o.getJSONArray("cells").stringList(),
        o.getJSONArray("questions").objectList().map { SceneQuestion(it.getString("p"), it.getString("e"), it.getJSONArray("acc").stringList()) },
    )
    "catwords" -> Material.CatWords(o.getJSONArray("words").stringList(), o.getJSONArray("cats").stringList())
    "putaway" -> Material.PutAway(
        o.getJSONArray("items").objectList().map { GridItem(it.getString("e"), it.getString("n"), it.getInt("c")) },
    )
    "talk" -> Material.Conversation(o.getString("talkId"))
    "people" -> Material.People(
        o.getJSONArray("people").objectList().map { PersonItem(it.getString("f"), it.getString("n"), it.getString("s"), it.getString("j")) },
    )
    else -> Material.Order(o.getJSONArray("sequence").stringList())
}

// ---------------------------------------------------------------------------
// Banki treści
// ---------------------------------------------------------------------------

private val FEMALE = listOf("Anna", "Ewa", "Zofia", "Krystyna", "Halina", "Barbara", "Joanna", "Teresa", "Agnieszka", "Magdalena")
private val MALE = listOf("Marek", "Tomasz", "Jan", "Piotr", "Andrzej", "Krzysztof", "Paweł", "Józef", "Stanisław", "Wojciech")
private val JOBS_F = listOf(
    "fryzjerka", "nauczycielka", "pielęgniarka", "kucharka", "aptekarka",
    "sprzedawczyni", "lekarka", "krawcowa", "księgowa", "bibliotekarka",
)
private val JOBS_M = listOf(
    "piekarz", "stolarz", "mechanik", "ogrodnik", "kierowca",
    "listonosz", "rybak", "malarz", "elektryk", "hydraulik",
)

data class Thing(val emoji: String, val name: String)

/** Emoji z Unicode ≤ 9 – wyświetlają się także na starszych telefonach. */
val THINGS = listOf(
    Thing("🔑", "klucz"), Thing("☂️", "parasol"), Thing("🍎", "jabłko"), Thing("📕", "książka"),
    Thing("🎸", "gitara"), Thing("⏰", "budzik"), Thing("🎩", "kapelusz"), Thing("🚲", "rower"),
    Thing("🌵", "kaktus"), Thing("🐟", "ryba"), Thing("🍌", "banan"), Thing("⚽", "piłka"),
    Thing("🎁", "prezent"), Thing("📷", "aparat"), Thing("💡", "żarówka"), Thing("✂️", "nożyczki"),
    Thing("🍄", "grzyb"), Thing("🐌", "ślimak"), Thing("🎈", "balon"), Thing("🍇", "winogrona"),
)

private val PLAN_TASKS = listOf(
    "dentysta", "fryzjer", "odebrać paczkę", "spotkanie z Ewą", "zapłacić rachunek", "urodziny mamy",
    "przegląd samochodu", "basen", "zebranie w szkole", "wizyta u lekarza", "kino z wnukiem",
    "zakupy na targu", "telefon do banku", "odebrać leki",
)

val DAYS = listOf("poniedziałek", "wtorek", "środa", "czwartek", "piątek", "sobota", "niedziela")
private val DAY_STEMS = mapOf(
    "poniedziałek" to "poniedz", "wtorek" to "wtor", "środa" to "srod", "czwartek" to "czwart",
    "piątek" to "piat", "sobota" to "sobot", "niedziela" to "niedziel",
)
private val TIMES = listOf("8:30", "9:15", "10:00", "11:45", "13:30", "15:00", "16:45", "18:15", "19:30")

// ---------------------------------------------------------------------------
// Poziomy trudności
// ---------------------------------------------------------------------------

data class Params(val count: Int, val seconds: Int)

object Levels {
    private val WORDS = listOf(
        Params(3, 20), Params(5, 30), Params(5, 20), Params(7, 30),
        Params(7, 20), Params(10, 40), Params(10, 30), Params(12, 30),
    )
    private val STORY = listOf(150, 120, 90, 75, 60, 45).map { Params(5, it) }
    private val PAIRS = (3..8).map { Params(it, it * 8) }
    private val GRID = (3..8).map { Params(it, 6 + it * 3) }
    private val PLAN = (2..5).map { Params(it, it * 10) }
    private val ORDER = (4..9).map { Params(it, it * 4) }
    private val NUMBERS = listOf(4, 5, 6, 7, 8, 9, 10, 12).map { Params(it, 4 + it * 3) }
    private val FACES = (2..8).map { Params(it, it * 8) }
    private val VOCAB = (3..10).map { Params(it, it * 7) }
    private val SPOKEN = listOf(4, 5, 6, 7, 8, 9, 10, 12).map { Params(it, it) }
    private val DATES = listOf(2, 3, 4, 5, 6, 8).map { Params(it, it * 12) }
    private val CARDS = listOf(4, 5, 6, 8, 10, 13, 16, 20).map { Params(it, it * 5) }
    private val IMAGES = listOf(3, 4, 5, 6, 8, 10).map { Params(it, it * 6) }
    private val PASSWORD = listOf(4, 5, 6, 7, 8, 10, 12).map { Params(it, 10 + it * 4) }
    private val CONTACTS = (1..5).map { Params(it, it * 20) }
    private val MYLIST = listOf(Params(10, 60))
    private val FACTS = (4..10).map { Params(it, it * 8) }
    private val ROUTE = listOf(4, 5, 6, 7, 8, 9, 10, 12).map { Params(it, 4 + it * 2) }
    private val RARE = (3..8).map { Params(it, it * 10) }
    private val VERBATIM = listOf(Params(2, 60), Params(3, 75), Params(3, 60), Params(4, 90), Params(4, 70), Params(4, 55))
    private val COMMANDS = (2..8).map { Params(it, 0) }
    private val SCENE = listOf(Params(3, 25), Params(4, 20), Params(5, 20), Params(5, 15), Params(6, 15), Params(7, 12))
    private val CATWORDS = listOf(6, 8, 9, 10, 12, 14, 16).map { Params(it, 10 + it * 3) }
    private val PUTAWAY = listOf(4, 5, 6, 7, 8, 10, 12).map { Params(it, 0) }
    private val TALK = (4..6).map { Params(it, 0) }
    private val PEOPLE = (2..6).map { Params(it, it * 15) }

    private fun table(c: Content) = when (c) {
        Content.WORDS -> WORDS
        Content.STORY -> STORY
        Content.PAIRS -> PAIRS
        Content.GRID -> GRID
        Content.PLAN -> PLAN
        Content.ORDER -> ORDER
        Content.NUMBERS -> NUMBERS
        Content.FACES -> FACES
        Content.VOCAB -> VOCAB
        Content.SPOKEN -> SPOKEN
        Content.DATES -> DATES
        Content.CARDS -> CARDS
        Content.IMAGES -> IMAGES
        Content.PASSWORD -> PASSWORD
        Content.CONTACTS -> CONTACTS
        Content.MYLIST -> MYLIST
        Content.FACTS -> FACTS
        Content.ROUTE -> ROUTE
        Content.RARE -> RARE
        Content.VERBATIM -> VERBATIM
        Content.COMMANDS -> COMMANDS
        Content.SCENE -> SCENE
        Content.CATWORDS -> CATWORDS
        Content.PUTAWAY -> PUTAWAY
        Content.TALK -> TALK
        Content.PEOPLE -> PEOPLE
    }

    fun max(c: Content) = table(c).size

    /** Poziom startowy (numeracja od 1). */
    fun default(c: Content) = when (c) {
        Content.WORDS -> 4 // 7 słów, 30 s
        Content.STORY -> 3 // 90 s
        Content.PAIRS -> 3 // 5 par
        Content.GRID -> 2 // 4 przedmioty
        Content.PLAN -> 2 // 3 sprawy
        Content.ORDER -> 2 // 5 słów
        Content.NUMBERS -> 3 // 6 cyfr
        Content.FACES -> 3 // 4 osoby
        Content.VOCAB -> 3 // 5 słówek
        Content.SPOKEN -> 3 // 6 cyfr
        Content.DATES -> 2 // 3 daty
        Content.CARDS -> 3 // 6 kart
        Content.IMAGES -> 2 // 4 obrazy
        Content.PASSWORD -> 2 // 5 znaków
        Content.CONTACTS -> 1 // 1 numer
        Content.MYLIST -> 1
        Content.FACTS -> 2 // 5 faktów
        Content.ROUTE -> 2 // 5 kroków
        Content.RARE -> 1 // 3 słowa
        Content.VERBATIM -> 1
        Content.COMMANDS -> 2 // 3 polecenia
        Content.SCENE -> 1
        Content.CATWORDS -> 2 // 8 słów
        Content.PUTAWAY -> 3 // 6 rzeczy
        Content.TALK -> 1 // 4 zdania
        Content.PEOPLE -> 1 // 2 osoby
    }

    fun params(c: Content, level: Int) = table(c)[level.coerceIn(1, max(c)) - 1]

    /** Komplet → poziom w górę, poniżej połowy → w dół. */
    fun adjust(c: Content, level: Int, ratio: Float) = when {
        ratio >= 0.999f -> level + 1
        ratio < 0.5f -> level - 1
        else -> level
    }.coerceIn(1, max(c))

    fun describe(c: Content, p: Params) = when (c) {
        Content.WORDS, Content.ORDER -> "${plural(p.count, "słowo", "słowa", "słów")}, ${p.seconds} s"
        Content.STORY -> "${p.seconds} s na czytanie"
        Content.PAIRS -> "${plural(p.count, "para", "pary", "par")}, ${p.seconds} s"
        Content.GRID -> "${plural(p.count, "przedmiot", "przedmioty", "przedmiotów")}, ${p.seconds} s"
        Content.PLAN -> "${plural(p.count, "sprawa", "sprawy", "spraw")}, ${p.seconds} s"
        Content.NUMBERS -> "${plural(p.count, "cyfra", "cyfry", "cyfr")}, ${p.seconds} s"
        Content.FACES -> "${plural(p.count, "osoba", "osoby", "osób")}, ${p.seconds} s"
        Content.VOCAB -> "${plural(p.count, "słówko", "słówka", "słówek")}, ${p.seconds} s"
        Content.SPOKEN -> "${plural(p.count, "cyfra", "cyfry", "cyfr")} ze słuchu"
        Content.DATES -> "${plural(p.count, "data", "daty", "dat")}, ${p.seconds} s"
        Content.CARDS -> "${plural(p.count, "karta", "karty", "kart")}, ${p.seconds} s"
        Content.IMAGES -> "${plural(p.count, "obraz", "obrazy", "obrazów")}, ${p.seconds} s"
        Content.PASSWORD -> "${plural(p.count, "znak", "znaki", "znaków")}, ${p.seconds} s"
        Content.CONTACTS -> "${plural(p.count, "numer", "numery", "numerów")}, ${p.seconds} s"
        Content.MYLIST -> "własna lista"
        Content.FACTS -> "${plural(p.count, "fakt", "fakty", "faktów")}, ${p.seconds} s"
        Content.ROUTE -> "${plural(p.count, "krok", "kroki", "kroków")}, ${p.seconds} s"
        Content.RARE -> "${plural(p.count, "słowo", "słowa", "słów")}, ${p.seconds} s"
        Content.VERBATIM -> "do ${plural(p.count, "wersu", "wersów", "wersów")}, ${p.seconds} s"
        Content.COMMANDS -> plural(p.count, "polecenie", "polecenia", "poleceń") + " ze słuchu"
        Content.SCENE -> "${plural(p.count, "pytanie", "pytania", "pytań")}, ${p.seconds} s"
        Content.CATWORDS -> "${plural(p.count, "słowo", "słowa", "słów")}, ${p.seconds} s"
        Content.PUTAWAY -> plural(p.count, "rzecz", "rzeczy", "rzeczy") + " do odłożenia"
        Content.TALK -> plural(p.count, "zdanie", "zdania", "zdań") + " ze słuchu"
        Content.PEOPLE -> "${plural(p.count, "osoba", "osoby", "osób")}, ${p.seconds} s"
    }
}

/** Parametry przy wyłączonym automatycznym poziomie. */
fun manualParams(c: Content, s: Settings): Params = when (c) {
    Content.WORDS -> Params(s.wordCount, s.memorizeSeconds)
    Content.STORY -> Params(5, s.storySeconds)
    else -> Levels.params(c, Levels.default(c))
}

/** Kolejny rodzaj materiału – po kolei spośród zaznaczonych. */
fun nextContent(selected: Set<Content>, last: Content?): Content {
    val list = Content.entries.filter { it in selected && it.inRotation }.ifEmpty { listOf(Content.WORDS) }
    val i = if (last == null) -1 else list.indexOf(last)
    return list[(i + 1) % list.size]
}

// ---------------------------------------------------------------------------
// Losowanie materiału
// ---------------------------------------------------------------------------

fun generateMaterial(c: Content, p: Params, recent: List<Session>): Material = when (c) {
    Content.WORDS -> Material.Words(pickWords(p.count, recent))
    Content.STORY -> Material.Text(pickStory(recent).id)
    Content.PAIRS -> Material.Pairs(generatePairs(p.count))
    Content.GRID -> Material.Grid(
        4,
        THINGS.shuffled().take(p.count).zip((0 until 16).shuffled()).map { (t, cell) -> GridItem(t.emoji, t.name, cell) },
    )
    Content.PLAN -> Material.Plan(
        PLAN_TASKS.shuffled().take(p.count.coerceAtMost(DAYS.size))
            .zip(DAYS.shuffled())
            .map { (task, day) -> PlanEntry(task, day, TIMES.random()) }
            .sortedBy { DAYS.indexOf(it.day) },
    )
    Content.ORDER -> Material.Order(pickWords(p.count, recent))
    Content.NUMBERS -> Material.Number((1..p.count).map { (0..9).random() }.joinToString(""))
    Content.FACES -> Material.Faces(generateFaces(p.count))
    Content.VOCAB -> Material.Vocab(pickVocab(p.count, recent))
    Content.SPOKEN -> Material.Spoken((1..p.count).map { (0..9).random() }.joinToString(""))
    Content.DATES -> Material.Dates(generateDates(p.count))
    Content.CARDS -> Material.Cards(FULL_DECK.shuffled().take(p.count))
    Content.IMAGES -> Material.Abstract(generateSeeds(p.count))
    Content.PASSWORD -> Material.Password(generatePassword(p.count))
    Content.CONTACTS -> Material.Contacts(generateContacts(p.count))
    Content.MYLIST -> Material.MyList("Lista", emptyList())
    Content.FACTS -> generateFacts(p.count).let { (name, facts) -> Material.Facts(name, facts) }
    Content.ROUTE -> Material.Route(generateRoute(p.count))
    Content.RARE -> Material.Rare(pickRare(p.count, recent))
    Content.VERBATIM -> Material.Verbatim(pickVerbatim(p.count, recent).id)
    Content.COMMANDS -> Material.Commands(COMMAND_BANK.shuffled().take(p.count))
    Content.SCENE -> generateScene(p.count).let { (cells, qs) -> Material.Scene(cells, qs) }
    Content.CATWORDS -> generateCatWords(p.count).let { (w, c) -> Material.CatWords(w, c) }
    Content.PUTAWAY -> Material.PutAway(generatePutAway(p.count))
    Content.TALK -> Material.Conversation(pickTalk(p.count, recent).id)
    Content.PEOPLE -> Material.People(generatePeople(p.count))
}

// ---------------------------------------------------------------------------
// Daty, karty, obrazy, hasła, kontakty
// ---------------------------------------------------------------------------

private data class Subject(val name: String, val female: Boolean)

private val DATE_SUBJECTS = listOf(
    Subject("pingwin", false), Subject("krowa", true), Subject("listonosz", false), Subject("babcia", true),
    Subject("robot", false), Subject("wiewiórka", true), Subject("kapitan statku", false), Subject("królowa", true),
    Subject("ślimak", false), Subject("żyrafa", true), Subject("astronauta", false), Subject("księżniczka", true),
    Subject("smok", false), Subject("pszczoła", true), Subject("kucharz", false), Subject("nauczycielka", true),
)
private val DATE_ACTIONS = listOf(
    "otworzył pocztę" to "otworzyła pocztę", "wygrał konkurs tańca" to "wygrała konkurs tańca",
    "zbudował most z makaronu" to "zbudowała most z makaronu", "przepłynął jezioro w wannie" to "przepłynęła jezioro w wannie",
    "zjadł tort weselny" to "zjadła tort weselny", "wynalazł latający parasol" to "wynalazła latający parasol",
    "zgubił złoty klucz" to "zgubiła złoty klucz", "namalował portret kota" to "namalowała portret kota",
    "zaśpiewał w operze" to "zaśpiewała w operze", "wspiął się na wieżę" to "wspięła się na wieżę",
    "założył cyrk" to "założyła cyrk", "sprzedał księżyc" to "sprzedała księżyc",
)
private val DATE_PLACES = listOf(
    "w Krakowie", "na Marsie", "w Gdańsku", "nad Bałtykiem", "w Paryżu", "na biegunie", "w Zakopanem",
    "w Tokio", "pod Wawelem", "na pustyni", "w Lublinie", "na Księżycu",
)

/** Zmyślone wydarzenia z latami (jak w konkurencji „daty historyczne i przyszłe”). */
fun generateDates(n: Int): List<DateItem> {
    val years = (1000..2099).shuffled().take(n)
    val subjects = DATE_SUBJECTS.shuffled()
    val actions = DATE_ACTIONS.shuffled()
    return years.mapIndexed { i, y ->
        val s = subjects[i % subjects.size]
        val a = actions[i % actions.size]
        DateItem(y, "${s.name} ${if (s.female) a.second else a.first} ${DATE_PLACES.random()}")
    }
}

val FULL_DECK: List<String> = listOf("♠", "♥", "♦", "♣").flatMap { suit ->
    listOf("A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K").map { "$it$suit" }
}

fun generateSeeds(n: Int): List<String> = (1..999_999).shuffled().take(n).map { it.toString() }

private const val PW_LOWER = "abcdefghjkmnpqrstuvwxyz"
private const val PW_UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ"
private const val PW_DIGITS = "23456789"

/** Losowe hasło bez mylących znaków (l/1, O/0); od 6 znaków także wielkie litery. */
fun generatePassword(len: Int): String {
    val pool = if (len >= 6) PW_LOWER + PW_UPPER + PW_DIGITS else PW_LOWER + PW_DIGITS
    while (true) {
        val pw = (1..len).map { pool.random() }.joinToString("")
        val hasDigit = pw.any { it.isDigit() }
        val hasUpper = len < 6 || pw.any { it.isUpperCase() }
        if (hasDigit && hasUpper) return pw
    }
}

fun generateContacts(n: Int): List<ContactItem> {
    val names = (FACE_NAMES_F + FACE_NAMES_M).shuffled().take(n)
    return names.map { name -> ContactItem(name, "${(5..8).random()}" + (1..8).map { (0..9).random() }.joinToString("")) }
}

// ---------------------------------------------------------------------------
// Cyfry z mowy / wpisu
// ---------------------------------------------------------------------------

private val SPOKEN_DIGITS = mapOf(
    "zero" to '0', "jeden" to '1', "jedynka" to '1', "dwa" to '2', "trzy" to '3', "cztery" to '4',
    "piec" to '5', "szesc" to '6', "siedem" to '7', "osiem" to '8', "dziewiec" to '9',
)

/** Zamienia wypowiedź/wpis na cyfry: „3 1 2”, „312”, „trzy jeden dwa”. */
fun digitsFromText(text: String): String = buildString {
    normalizeWord(text).split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }.forEach { t ->
        if (t.all { it.isDigit() }) append(t) else SPOKEN_DIGITS[t]?.let { append(it) }
    }
}

/** Własna lista: pozycja zaliczona, gdy odpowiedź pasuje do całości albo do rdzenia któregoś ważnego słowa. */
fun myListOutcome(items: List<String>, answers: List<String>): RecallOutcome {
    fun matches(a: String, item: String): Boolean =
        answerMatches(a, item) || gradeAnswer(a, item.split(Regex("\\s+")).filter { normalizeWord(it).length >= 3 }.map { stemOf(it) })
    return RecallOutcome(
        items = items.map { item ->
            val a = answers.firstOrNull { matches(it, item) }
            Item("", item, a ?: "", a != null)
        },
        extra = answers.filter { a -> items.none { matches(a, it) } },
    )
}

private fun generatePairs(n: Int): List<PairItem> {
    val people = (n + 1) / 2
    val f = FEMALE.shuffled()
    val m = MALE.shuffled()
    val jf = JOBS_F.shuffled()
    val jm = JOBS_M.shuffled()
    val out = mutableListOf<PairItem>()
    for (i in 0 until people) {
        out += if (i % 2 == 0) PairItem("Pani ${f[i / 2]}", jf[i / 2]) else PairItem("Pan ${m[i / 2]}", jm[i / 2])
    }
    val words = WORD_BANK.shuffled().take((n - people) * 2)
    for (i in 0 until n - people) out += PairItem(words[2 * i], words[2 * i + 1].lowercase())
    return out.shuffled()
}

/** Polska odmiana: 1 słowo, 2–4 słowa, 5+ słów (12–14 → słów). */
fun plural(n: Int, one: String, few: String, many: String): String {
    val w = when {
        n == 1 -> one
        n % 10 in 2..4 && n % 100 !in 12..14 -> few
        else -> many
    }
    return "$n $w"
}

fun cellLabel(idx: Int, size: Int) = "${'A' + idx / size}${idx % size + 1}"

// ---------------------------------------------------------------------------
// Pytania (tekst, pary, plan dnia) i ocena odpowiedzi
// ---------------------------------------------------------------------------

/** [face] – zakodowany wygląd osoby, jeśli pytanie dotyczy twarzy. */
data class Question(
    val prompt: String,
    val expected: String,
    val accepts: List<String>,
    val isTime: Boolean = false,
    val face: String? = null,
    /** Odpowiedź musi zawierać dokładnie te cyfry (rok, numer telefonu). */
    val exactDigits: String? = null,
)

/** Rdzeń słowa odporny na końcówki: „fryzjerka” → „fryzje”, „morze” → „morz”. */
fun stemOf(w: String): String {
    val n = normalizeWord(w)
    val k = when {
        n.length <= 5 -> n.length - 1
        n.length <= 7 -> n.length - 2
        else -> n.length - 3 // „paznokieć” → „paznok” (zalicza też „paznokcie”)
    }
    return n.take(maxOf(3, k))
}

fun questionsFor(m: Material): List<Question> = when (m) {
    is Material.Text -> storyById(m.storyId).questions.map { Question(it.question, it.expected, it.accepts) }
    is Material.Pairs -> m.pairs.map { Question("${it.cue} – ?", it.target, listOf(stemOf(it.target))) }
    is Material.Plan -> m.entries.flatMap { e ->
        listOf(
            Question("W jaki dzień: ${e.task}?", e.day, listOf(DAY_STEMS.getValue(e.day))),
            Question("O której godzinie: ${e.task}?", e.time, emptyList(), isTime = true),
        )
    }
    is Material.Faces -> m.people.map { Question("Jak ma na imię ta osoba?", it.name, listOf(stemOf(it.name)), face = it.spec) }
    is Material.Vocab -> m.pairs.map { p ->
        Question("${p.cue} = ?", p.target.replace("/", " / "), p.target.split("/").map { stemOf(it.trim()) })
    }
    is Material.Dates -> m.events.map { e ->
        Question("W którym roku ${e.event}?", e.year.toString(), emptyList(), exactDigits = e.year.toString())
    }
    is Material.Contacts -> m.people.map { c ->
        Question("Numer telefonu: ${c.name}", c.formatted, emptyList(), exactDigits = c.phone)
    }
    is Material.Facts -> m.facts.map { f -> Question(f.question, f.answer, f.accepts, exactDigits = f.digits) }
    is Material.Rare -> m.pairs.map { p -> Question("Słowo oznaczające: ${p.target}", p.cue, listOf(stemOf(p.cue))) }
    is Material.Scene -> m.questions.map { q -> Question(q.prompt, q.expected, q.accepts) }
    is Material.Conversation -> talkById(m.talkId).questions.map { Question(it.question, it.expected, it.accepts) }
    is Material.People -> m.people.flatMap { p ->
        listOf(
            Question("Jak ma na imię?", p.name, listOf(stemOf(p.name)), face = p.spec),
            Question("Jak się nazywa (nazwisko)?", p.surname, listOf(stemOf(p.surname)), face = p.spec),
            Question("Kim jest z zawodu?", p.job, listOf(jobStem(p.job)), face = p.spec),
        )
    }
    else -> emptyList()
}

fun gradeQuestion(q: Question, answer: String): Boolean = when {
    q.exactDigits != null -> digitsFromText(answer) == q.exactDigits
    q.isTime -> timeMatches(answer, q.expected)
    else -> gradeAnswer(answer, q.accepts)
}

/** „10:30”, „10.30”, „10 30”, „1030”, „wpół do 11” (= 10:30), także zapis 12-godzinny („4:45” = 16:45). */
fun timeMatches(answer: String, expected: String): Boolean {
    val (h, m) = expected.split(":").map { it.toInt() }
    val norm = normalizeWord(answer)
    val candidates = mutableListOf<Pair<Int, Int>>()
    Regex("wpol do (\\d{1,2})").findAll(norm).forEach { candidates += (it.groupValues[1].toInt() - 1) to 30 }
    val nums = Regex("\\d+").findAll(norm.replace(Regex("wpol do \\d{1,2}"), " ")).map { it.value.toInt() }.toList()
    nums.forEachIndexed { i, n ->
        if (n >= 100) {
            candidates += (n / 100) to (n % 100)
        } else {
            val next = nums.getOrNull(i + 1)
            candidates += n to (if (next != null && next < 60) next else 0)
        }
    }
    return candidates.any { (ah, am) -> (ah == h || (ah in 1..12 && ah % 12 == h % 12)) && am == m }
}
