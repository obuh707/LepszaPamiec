package pl.kognitest

import kotlin.random.Random

// ===========================================================================
// Nowe rodzaje materiału: fakty o osobie, trasa, trudne słowa, tekst dosłownie,
// polecenia ze słuchu, szczegóły obrazka, słowa z kategorii.
// ===========================================================================

data class Fact(val statement: String, val question: String, val answer: String, val accepts: List<String>, val digits: String? = null)

/** Komórka sceny: emoji albo pusta (""). */
data class SceneQuestion(val prompt: String, val expected: String, val accepts: List<String>)

// ---------------------------------------------------------------------------
// Liczby słownie – akceptowane odpowiedzi „3”, „trzy”, „troje”, „trzech”
// ---------------------------------------------------------------------------

private val NUMBER_STEMS = mapOf(
    0 to listOf("zero", "zad", "nie ma", "brak"),
    1 to listOf("jed", "jedn"),
    2 to listOf("dwa", "dwie", "dwoj", "dwoch"),
    3 to listOf("trzy", "troj", "trzech"),
    4 to listOf("czter", "czwor"),
    5 to listOf("piec", "pieci", "piecio"),
    6 to listOf("szesc", "szesci", "szescio"),
    7 to listOf("siedem", "siedmi"),
    8 to listOf("osiem", "osmi"),
)

fun numberAccepts(n: Int): List<String> = listOf("$n") + (NUMBER_STEMS[n] ?: emptyList())

// ---------------------------------------------------------------------------
// Fakty o osobie (zmyślona biografia)
// ---------------------------------------------------------------------------

private val FACT_CITIES = listOf("Kraków", "Gdańsk", "Lublin", "Poznań", "Wrocław", "Toruń", "Zakopane", "Białystok", "Opole", "Szczecin", "Kielce", "Sopot")
private val FACT_JOBS_M = listOf("piekarz", "pilot", "zegarmistrz", "weterynarz", "listonosz", "kucharz", "architekt", "ogrodnik", "strażak", "fotograf")
private val FACT_JOBS_F = listOf("piekarka", "pilotka", "weterynarka", "kucharka", "architektka", "ogrodniczka", "fotografka", "aptekarka", "krawcowa", "bibliotekarka")
private val FACT_HOBBIES = listOf(
    "gra na saksofonie" to "saksof", "łowi ryby" to "ryb", "zbiera znaczki" to "znacz", "hoduje pszczoły" to "pszcz",
    "tańczy tango" to "tang", "piecze pierniki" to "piern", "jeździ konno" to "kon", "maluje akwarele" to "akwar",
    "gra w szachy" to "szach", "chodzi po górach" to "gor",
)
private val FACT_PETS = listOf("Burek", "Pusia", "Kajtek", "Fiona", "Bambo", "Mruczek", "Figa", "Reksio")
private val FACT_PET_KINDS = listOf("psa", "kota", "papugę", "żółwia", "chomika")
private val FACT_COLORS = listOf("zielony", "fioletowy", "pomarańczowy", "granatowy", "żółty", "bordowy")
private val FACT_VEHICLES = listOf("rowerem" to "rower", "tramwajem" to "tramwa", "hulajnogą" to "hulajn", "skuterem" to "skuter", "autobusem" to "autobus")
private val FACT_DISLIKES = listOf("szpinaku" to "szpinak", "burzy" to "burz", "kolejek" to "kolej", "pająków" to "paj", "hałasu" to "hałas", "zimna" to "zimn")
private val FACT_FOODS = listOf("pierogi z jagodami" to "pierog", "zupę pomidorową" to "pomidor", "naleśniki" to "nales", "sernik" to "sernik", "bigos" to "bigos")

/** Rdzenie ważnych słów odpowiedzi (≥3 litery). */
fun answerStems(answer: String): List<String> =
    answer.split(Regex("[\\s,]+")).filter { normalizeWord(it).length >= 3 }.map { stemOf(it) }.ifEmpty { listOf(normalizeWord(answer)) }

fun generateFacts(n: Int): Pair<String, List<Fact>> {
    val female = Random.nextBoolean()
    val name = (if (female) FACE_NAMES_F else FACE_NAMES_M).random()
    fun g(m: String, f: String) = if (female) f else m
    val city = FACT_CITIES.random()
    val year = Random.nextInt(1941, 1996)
    val job = (if (female) FACT_JOBS_F else FACT_JOBS_M).random()
    val (hobby, hobbyStem) = FACT_HOBBIES.random()
    val pet = FACT_PETS.random()
    val petKind = FACT_PET_KINDS.random()
    val color = FACT_COLORS.random()
    val (vehicle, vehicleStem) = FACT_VEHICLES.random()
    val (dislike, dislikeStem) = FACT_DISLIKES.random()
    val siblings = Random.nextInt(0, 5)
    val floor = Random.nextInt(1, 10)
    val (food, foodStem) = FACT_FOODS.random()
    val sib = when (siblings) {
        0 -> "nie ma rodzeństwa"
        1 -> "ma jedno rodzeństwo"
        2 -> "ma dwoje rodzeństwa"
        3 -> "ma troje rodzeństwa"
        else -> "ma czworo rodzeństwa"
    }
    val all = listOf(
        Fact("$name ${g("urodził", "urodziła")} się w mieście $city.", "Gdzie ${g("urodził", "urodziła")} się $name?", city, listOf(stemOf(city))),
        Fact("${g("Urodził", "Urodziła")} się w $year roku.", "W którym roku ${g("urodził", "urodziła")} się $name?", "$year", emptyList(), "$year"),
        Fact("Z zawodu jest $job.", "Jaki zawód ma $name?", job, listOf(stemOf(job).take(5))),
        Fact("W wolnym czasie $hobby.", "Co $name robi w wolnym czasie?", hobby, listOf(hobbyStem)),
        Fact("Ma $petKind o imieniu $pet.", "Jak ma na imię zwierzak, którego ma $name?", pet, listOf(stemOf(pet))),
        Fact("Ulubiony kolor: $color.", "Jaki jest ulubiony kolor osoby: $name?", color, listOf(stemOf(color))),
        Fact("Do pracy jeździ $vehicle.", "Czym $name jeździ do pracy?", vehicle, listOf(vehicleStem)),
        Fact("Nie znosi $dislike.", "Czego nie znosi $name?", dislike, listOf(dislikeStem)),
        Fact("${sib.replaceFirstChar { it.uppercase() }}.", "Ile rodzeństwa ma $name?", "$siblings", numberAccepts(siblings)),
        Fact("Mieszka na $floor. piętrze.", "Na którym piętrze mieszka $name?", "$floor", emptyList(), "$floor"),
        Fact("Najbardziej lubi $food.", "Jakie danie najbardziej lubi $name?", food, listOf(foodStem)),
    )
    // pierwsze dwa fakty (miejsce i rok) zawsze, reszta losowo
    return name to (all.take(2) + all.drop(2).shuffled()).take(n.coerceIn(3, all.size))
}

// ---------------------------------------------------------------------------
// Trasa na planszy
// ---------------------------------------------------------------------------

const val ROUTE_SIZE = 5

fun routeNeighbors(c: Int): List<Int> {
    val r = c / ROUTE_SIZE
    val col = c % ROUTE_SIZE
    return listOfNotNull(
        (c - ROUTE_SIZE).takeIf { r > 0 }, (c + ROUTE_SIZE).takeIf { r < ROUTE_SIZE - 1 },
        (c - 1).takeIf { col > 0 }, (c + 1).takeIf { col < ROUTE_SIZE - 1 },
    )
}

/** Losowa trasa bez powrotów: [moves] kroków, czyli moves+1 pól. */
fun generateRoute(moves: Int): List<Int> {
    repeat(200) {
        val path = mutableListOf(Random.nextInt(ROUTE_SIZE * ROUTE_SIZE))
        while (path.size <= moves) {
            val opts = routeNeighbors(path.last()).filter { it !in path }
            if (opts.isEmpty()) break
            path += opts.random()
        }
        if (path.size == moves + 1) return path
    }
    return (0..moves).toList()
}

/** „prosto”, „w prawo”, „w lewo” dla kolejnych zakrętów – do podsumowania. */
fun routeDirections(path: List<Int>): String {
    fun dir(a: Int, b: Int) = when (b - a) {
        1 -> "→"
        -1 -> "←"
        ROUTE_SIZE -> "↓"
        else -> "↑"
    }
    return path.zipWithNext { a, b -> dir(a, b) }.joinToString(" ")
}

// ---------------------------------------------------------------------------
// Trudne słowa (słowo – znaczenie)
// ---------------------------------------------------------------------------

val RARE_WORDS: List<PairItem> = listOf(
    PairItem("efemeryczny", "krótkotrwały, przelotny"),
    PairItem("apodyktyczny", "narzucający innym swoje zdanie"),
    PairItem("pedantyczny", "przesadnie dokładny i drobiazgowy"),
    PairItem("ambiwalentny", "mający mieszane, sprzeczne uczucia"),
    PairItem("lapidarny", "zwięzły, wyrażony w niewielu słowach"),
    PairItem("prokrastynacja", "odkładanie spraw na później"),
    PairItem("sybaryta", "osoba lubiąca luksus i wygody"),
    PairItem("filantrop", "osoba bezinteresownie wspierająca potrzebujących"),
    PairItem("mizantrop", "osoba niechętna ludziom, stroniąca od nich"),
    PairItem("eklektyczny", "łączący różne style i elementy"),
    PairItem("egzaltowany", "przesadnie uczuciowy, przejęty"),
    PairItem("hermetyczny", "szczelnie zamknięty; niedostępny dla obcych"),
    PairItem("kakofonia", "nieprzyjemne zestawienie dźwięków"),
    PairItem("kuriozalny", "dziwaczny, osobliwy"),
    PairItem("nostalgia", "tęsknota za przeszłością"),
    PairItem("oksymoron", "połączenie słów o sprzecznym znaczeniu"),
    PairItem("pragmatyczny", "praktyczny, nastawiony na skutki"),
    PairItem("trywialny", "banalny, oczywisty"),
    PairItem("wernisaż", "uroczyste otwarcie wystawy"),
    PairItem("abnegat", "osoba niedbająca o swój wygląd"),
    PairItem("adorator", "wielbiciel, zalotnik"),
    PairItem("akronim", "skrót utworzony z pierwszych liter"),
    PairItem("bibliofil", "miłośnik i zbieracz książek"),
    PairItem("chimeryczny", "kapryśny, zmienny"),
    PairItem("dygresja", "zboczenie z głównego tematu"),
    PairItem("elokwentny", "wymowny, swobodnie się wysławiający"),
    PairItem("empatia", "wczuwanie się w uczucia innych"),
    PairItem("hipochondryk", "osoba przesadnie zatroskana o swoje zdrowie"),
    PairItem("indolencja", "nieudolność, brak umiejętności"),
    PairItem("konsternacja", "zakłopotanie, zmieszanie"),
    PairItem("malkontent", "osoba wiecznie niezadowolona"),
    PairItem("megaloman", "osoba z manią wielkości"),
    PairItem("neofita", "nowy zwolennik czegoś, nowicjusz"),
    PairItem("plagiat", "przywłaszczenie cudzego utworu"),
    PairItem("synekura", "dobrze płatne stanowisko bez obowiązków"),
    PairItem("ultimatum", "ostateczne żądanie pod groźbą konsekwencji"),
    PairItem("arachnofobia", "lęk przed pająkami"),
    PairItem("akrofobia", "lęk wysokości"),
    PairItem("ornitologia", "nauka o ptakach"),
    PairItem("dendrologia", "nauka o drzewach i krzewach"),
    PairItem("audiofil", "miłośnik bardzo dobrej jakości dźwięku"),
    PairItem("kaligrafia", "sztuka starannego, ozdobnego pisania"),
    PairItem("anegdota", "krótka, zabawna historyjka"),
    PairItem("eufemizm", "łagodne określenie czegoś przykrego"),
    PairItem("frazes", "wyświechtany, pusty zwrot"),
    PairItem("lakoniczny", "bardzo krótki, ograniczony do minimum"),
)

fun pickRare(n: Int, recent: List<Session>): List<PairItem> {
    val avoid = recent.take(3).flatMap { (it.material as? Material.Rare)?.pairs?.map { p -> p.cue } ?: emptyList() }.toSet()
    return RARE_WORDS.filter { it.cue !in avoid }.ifEmpty { RARE_WORDS }.shuffled().take(n)
}

// ---------------------------------------------------------------------------
// Tekst dosłownie (utwory z domeny publicznej i przysłowia)
// ---------------------------------------------------------------------------

data class VerbatimText(val id: String, val title: String, val lines: List<String>) {
    val text: String get() = lines.joinToString("\n")
}

val VERBATIM_BANK = listOf(
    VerbatimText(
        "zdrowie", "Jan Kochanowski, „Na zdrowie” (początek)",
        listOf("Szlachetne zdrowie,", "Nikt się nie dowie,", "Jako smakujesz,", "Aż się zepsujesz."),
    ),
    VerbatimText(
        "litwo", "Adam Mickiewicz, „Pan Tadeusz” (początek)",
        listOf(
            "Litwo! Ojczyzno moja! ty jesteś jak zdrowie.", "Ile cię trzeba cenić, ten tylko się dowie,",
            "Kto cię stracił. Dziś piękność twą w całej ozdobie", "Widzę i opisuję, bo tęsknię po tobie.",
        ),
    ),
    VerbatimText(
        "pawel", "Aleksander Fredro, „Paweł i Gaweł” (początek)",
        listOf(
            "Paweł i Gaweł w jednym stali domu,", "Paweł na górze, a Gaweł na dole;",
            "Paweł, spokojny, nie wadził nikomu,", "Gaweł najdziksze wymyślał swawole.",
        ),
    ),
    VerbatimText(
        "stepy", "Adam Mickiewicz, „Stepy akermańskie” (początek)",
        listOf(
            "Wpłynąłem na suchego przestwór oceanu,", "Wóz nurza się w zieloność i jak łódka brodzi,",
            "Śród fali łąk szumiących, śród kwiatów powodzi,", "Omijam koralowe ostrowy burzanu.",
        ),
    ),
    VerbatimText(
        "zale", "Adam Asnyk, „Daremne żale” (początek)",
        listOf("Daremne żale – próżny trud,", "Bezsilne złorzeczenia!", "Przeżytych kształtów żaden cud", "Nie wróci do istnienia."),
    ),
    VerbatimText(
        "tren", "Jan Kochanowski, „Tren VIII” (początek)",
        listOf("Wielkieś mi uczyniła pustki w domu moim,", "Moja droga Orszulo, tym zniknienim swoim."),
    ),
    VerbatimText(
        "przyslowia1", "Przysłowia",
        listOf("Gdzie kucharek sześć, tam nie ma co jeść.", "Kto rano wstaje, temu Pan Bóg daje.", "Lepszy wróbel w garści niż gołąb na dachu."),
    ),
    VerbatimText(
        "przyslowia2", "Przysłowia",
        listOf("Nie chwal dnia przed zachodem słońca.", "Gdy kota nie ma, myszy harcują.", "Co ma wisieć, nie utonie."),
    ),
    VerbatimText(
        "przyslowia3", "Przysłowia",
        listOf("Kropla drąży skałę.", "Prawdziwych przyjaciół poznaje się w biedzie.", "Apetyt rośnie w miarę jedzenia.", "Darowanemu koniowi w zęby się nie zagląda."),
    ),
    VerbatimText(
        "przyslowia4", "Przysłowia o pogodzie",
        listOf("Kwiecień plecień, bo przeplata trochę zimy, trochę lata.", "W marcu jak w garncu.", "Jedna jaskółka wiosny nie czyni."),
    ),
)

fun verbatimById(id: String): VerbatimText = VERBATIM_BANK.firstOrNull { it.id == id } ?: VERBATIM_BANK.first()

fun pickVerbatim(maxLines: Int, recent: List<Session>): VerbatimText {
    val avoid = recent.mapNotNull { (it.material as? Material.Verbatim)?.textId }.take(4).toSet()
    val fit = VERBATIM_BANK.filter { it.lines.size <= maxLines }.ifEmpty { VERBATIM_BANK }
    return fit.filter { it.id !in avoid }.ifEmpty { fit }.random()
}

private fun verbatimTokens(s: String) = normalizeWord(s).split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

/** Ocena słowo po słowie: najdłuższy wspólny podciąg (kolejność ma znaczenie, odmiana – nie). */
fun verbatimOutcome(text: String, answer: String): RecallOutcome {
    val orig = text.split(Regex("\\s+")).filter { it.any(Char::isLetterOrDigit) }
    val o = orig.map { verbatimTokens(it).joinToString("") }
    val a = verbatimTokens(answer)
    val dp = Array(o.size + 1) { IntArray(a.size + 1) }
    for (i in o.indices.reversed()) for (j in a.indices.reversed()) {
        dp[i][j] = if (o[i] == a[j] || (o[i].length >= 5 && a[j].length >= 4 && o[i].take(4) == a[j].take(4))) {
            dp[i + 1][j + 1] + 1
        } else {
            maxOf(dp[i + 1][j], dp[i][j + 1])
        }
    }
    val matched = BooleanArray(o.size)
    var i = 0
    var j = 0
    while (i < o.size && j < a.size) {
        val eq = o[i] == a[j] || (o[i].length >= 5 && a[j].length >= 4 && o[i].take(4) == a[j].take(4))
        when {
            eq && dp[i][j] == dp[i + 1][j + 1] + 1 -> {
                matched[i] = true
                i++
                j++
            }
            dp[i + 1][j] >= dp[i][j + 1] -> i++
            else -> j++
        }
    }
    return RecallOutcome(orig.mapIndexed { k, w -> Item("${k + 1}.", w, if (matched[k]) w else "", matched[k]) })
}

// ---------------------------------------------------------------------------
// Polecenia ze słuchu
// ---------------------------------------------------------------------------

val COMMAND_BANK = listOf(
    "zadzwoń do Ewy", "kup chleb", "podlej kwiaty", "wyrzuć śmieci", "odbierz paczkę", "zapłać rachunek za prąd",
    "nakarm kota", "wyślij kartkę do babci", "umów wizytę u fryzjera", "oddaj książkę do biblioteki", "kup znaczki",
    "naładuj telefon", "zamknij okno w kuchni", "przynieś drabinę z piwnicy", "zanieś buty do szewca",
    "zrób zdjęcie ogrodu", "sprawdź skrzynkę na listy", "wyjmij pranie z pralki", "zgaś światło w garażu", "kup baterie",
    "zapisz się na basen", "odkurz dywan", "zamów taksówkę na piątek", "przypomnij Markowi o urodzinach",
)

// ---------------------------------------------------------------------------
// Szczegóły obrazka (scena z emoji)
// ---------------------------------------------------------------------------

private data class SceneThing(val emoji: String, val one: String, val manyGen: String)

/** Emoji z Unicode ≤ 9. */
private val SCENE_THINGS = listOf(
    SceneThing("🌳", "drzewo", "drzew"), SceneThing("☁️", "chmura", "chmur"), SceneThing("🐕", "pies", "psów"),
    SceneThing("🐈", "kot", "kotów"), SceneThing("🚗", "samochód", "samochodów"), SceneThing("🌸", "kwiat", "kwiatów"),
    SceneThing("🚲", "rower", "rowerów"), SceneThing("🐦", "ptak", "ptaków"), SceneThing("🎈", "balon", "balonów"),
    SceneThing("🏠", "dom", "domów"), SceneThing("🌲", "świerk", "świerków"), SceneThing("🍄", "grzyb", "grzybów"),
    SceneThing("🐌", "ślimak", "ślimaków"), SceneThing("⛲", "fontanna", "fontann"), SceneThing("🚌", "autobus", "autobusów"),
)

const val SCENE_COLS = 4
const val SCENE_ROWS = 3

private val CORNERS = listOf(0 to "w lewym górnym rogu", SCENE_COLS - 1 to "w prawym górnym rogu",
    SCENE_COLS * (SCENE_ROWS - 1) to "w lewym dolnym rogu", SCENE_COLS * SCENE_ROWS - 1 to "w prawym dolnym rogu")

private fun stemFor(t: SceneThing) = listOf(stemOf(t.one))

/** Scena 4×3 i pytania do niej. */
fun generateScene(questions: Int): Pair<List<String>, List<SceneQuestion>> {
    val kinds = SCENE_THINGS.shuffled()
    val counted = kinds.take(3)
    val singles = kinds.drop(3).take(2)
    val absent = kinds.drop(5)
    val counts = counted.map { Random.nextInt(1, 4) }
    val placed = mutableListOf<SceneThing>()
    counted.forEachIndexed { i, t -> repeat(counts[i]) { placed += t } }
    placed += singles
    val cells = MutableList(SCENE_COLS * SCENE_ROWS) { "" }
    val slots = cells.indices.shuffled()
    val where = mutableMapOf<SceneThing, MutableList<Int>>()
    placed.forEachIndexed { i, t ->
        cells[slots[i]] = t.emoji
        where.getOrPut(t) { mutableListOf() } += slots[i]
    }
    fun thingAt(c: Int) = SCENE_THINGS.firstOrNull { it.emoji == cells[c] }

    val pool = mutableListOf<SceneQuestion>()
    counted.forEachIndexed { i, t ->
        pool += SceneQuestion("Ile było na obrazku: ${t.manyGen}?", "${counts[i]}", numberAccepts(counts[i]))
    }
    CORNERS.shuffled().forEach { (c, label) ->
        val t = thingAt(c)
        pool += if (t != null) SceneQuestion("Co było $label?", t.one, stemFor(t))
        else SceneQuestion("Co było $label?", "nic (puste pole)", listOf("nic", "pust", "niczego"))
    }
    val askPresent = Random.nextBoolean()
    val present = singles.first()
    pool += if (askPresent) SceneQuestion("Czy na obrazku był: ${present.one}? (tak/nie)", "tak", listOf("tak"))
    else SceneQuestion("Czy na obrazku był: ${absent.first().one}? (tak/nie)", "nie", listOf("nie"))
    singles.forEach { s ->
        val c = where.getValue(s).first()
        val right = if (c % SCENE_COLS < SCENE_COLS - 1) c + 1 else null
        val t = right?.let { thingAt(it) }
        if (t != null) pool += SceneQuestion("Co było tuż na prawo od: ${s.one}?", t.one, stemFor(t))
        val below = if (c / SCENE_COLS < SCENE_ROWS - 1) c + SCENE_COLS else null
        val tb = below?.let { thingAt(it) }
        if (tb != null) pool += SceneQuestion("Co było tuż pod: ${s.one}?", tb.one, stemFor(tb))
    }
    // najpierw liczenie, potem reszta wymieszana
    val qs = (pool.take(counted.size) + pool.drop(counted.size).shuffled()).take(questions).shuffled()
    return cells to qs
}

// ---------------------------------------------------------------------------
// Słowa z kategorii (do przypominania z podpowiedziami)
// ---------------------------------------------------------------------------

val WORD_CATEGORIES: Map<String, List<String>> = linkedMapOf(
    "kwiaty" to listOf("RÓŻA", "TULIPAN", "STOKROTKA", "FIOŁEK", "MAK", "SŁONECZNIK", "BRATEK", "LILIA"),
    "owoce" to listOf("GRUSZKA", "ŚLIWKA", "WIŚNIA", "BANAN", "ANANAS", "MORELA", "ARBUZ", "CYTRYNA"),
    "zwierzęta leśne" to listOf("LIS", "JEŻ", "BORSUK", "SARNA", "ZAJĄC", "WILK", "BÓBR", "ŁOŚ"),
    "narzędzia" to listOf("MŁOTEK", "PIŁA", "ŚRUBOKRĘT", "OBCĘGI", "KIELNIA", "SIEKIERA", "PILNIK", "WIERTARKA"),
    "ubrania" to listOf("SWETER", "PŁASZCZ", "SZALIK", "RĘKAWICZKI", "SPODNIE", "KOSZULA", "KURTKA", "CZAPKA"),
    "meble" to listOf("SZAFA", "KOMODA", "FOTEL", "REGAŁ", "BIURKO", "TAPCZAN", "KREDENS", "TABORET"),
    "pojazdy" to listOf("TRAMWAJ", "AUTOBUS", "HULAJNOGA", "MOTOCYKL", "CIĘŻARÓWKA", "TAKSÓWKA", "TRAKTOR", "ROWER"),
    "w kuchni" to listOf("GARNEK", "PATELNIA", "CHOCHLA", "DURSZLAK", "TARKA", "CZAJNIK", "WAŁEK", "SITKO"),
    "instrumenty" to listOf("SKRZYPCE", "TRĄBKA", "FLET", "BĘBEN", "GITARA", "HARFA", "AKORDEON", "PIANINO"),
    "ptaki" to listOf("WRÓBEL", "SIKORKA", "BOCIAN", "WRONA", "SOWA", "KOS", "DZIĘCIOŁ", "CZAPLA"),
)

/** Słowa z kilku kategorii, wymieszane. Zwraca (słowa, kategorie słów w tej samej kolejności). */
fun generateCatWords(count: Int): Pair<List<String>, List<String>> {
    val nCats = ((count + 3) / 4).coerceIn(2, 5)
    val cats = WORD_CATEGORIES.keys.shuffled().take(nCats)
    val per = IntArray(nCats) { count / nCats }.also { arr -> repeat(count % nCats) { arr[it]++ } }
    val pairs = cats.flatMapIndexed { i, c -> WORD_CATEGORIES.getValue(c).shuffled().take(per[i]).map { it to c } }.shuffled()
    return pairs.map { it.first } to pairs.map { it.second }
}
