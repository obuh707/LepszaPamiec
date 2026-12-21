package pl.kognitest

import java.time.LocalDate
import kotlin.random.Random

// ===========================================================================
// Materiały: „Gdzie to odłożyłem?”, „Rozmowa”, „Nazwisko i zawód”; haki, reguły, kalendarz
// ===========================================================================

// ---------------------------------------------------------------------------
// Gdzie to odłożyłem? – użytkownik sam rozkłada przedmioty po pokojach
// ---------------------------------------------------------------------------

val ROOMS = listOf(
    Thing("🍳", "Kuchnia"), Thing("🛋️", "Salon"), Thing("🛏️", "Sypialnia"),
    Thing("🛁", "Łazienka"), Thing("🚪", "Przedpokój"), Thing("💻", "Gabinet"),
)
const val MAX_PER_ROOM = 2

private val HOUSE_ITEMS = listOf(
    Thing("🔑", "klucze"), Thing("👓", "okulary"), Thing("👛", "portfel"), Thing("📱", "telefon"),
    Thing("☂️", "parasol"), Thing("✂️", "nożyczki"), Thing("🔦", "latarka"), Thing("📕", "książka"),
    Thing("💊", "lekarstwo"), Thing("⌚", "zegarek"), Thing("🖊️", "długopis"), Thing("🔌", "ładowarka"),
    Thing("📷", "aparat"), Thing("✉️", "list"), Thing("🔋", "bateria"), Thing("🕯️", "świeczka"),
    Thing("👜", "torba"), Thing("👒", "kapelusz"), Thing("🎧", "słuchawki"), Thing("🔨", "młotek"),
)

/** Przedmioty jeszcze nieodłożone (pole -1). */
fun generatePutAway(n: Int): List<GridItem> =
    HOUSE_ITEMS.shuffled().take(n.coerceAtMost(ROOMS.size * MAX_PER_ROOM)).map { GridItem(it.emoji, it.name, -1) }

fun roomName(i: Int): String = ROOMS.getOrNull(i)?.name ?: ""

// ---------------------------------------------------------------------------
// Rozmowa – kilka zdań ze słuchu, potem pytania o szczegóły
// ---------------------------------------------------------------------------

data class Talk(val id: String, val title: String, val sentences: List<String>, val questions: List<StoryQuestion>)

private fun q(question: String, expected: String, vararg accepts: String) = StoryQuestion(question, expected, accepts.toList())

val TALK_BANK: List<Talk> = listOf(
    Talk(
        "urlop", "Urlop Renaty",
        listOf(
            "W sobotę wracam z Kołobrzegu, byliśmy tam z mężem dziewięć dni.",
            "Prawie codziennie padało, więc graliśmy w szachy w pensjonacie.",
            "Raz wybraliśmy się na latarnię morską, ale zgubiłam tam szalik.",
            "Teraz muszę jeszcze oddać kota sąsiadce, bo jej kotka właśnie wróciła do domu.",
        ),
        listOf(
            q("W jakim mieście był urlop?", "Kołobrzeg", "kolobrzeg"),
            q("Ile dni trwał?", "9", "9", "dziewie"),
            q("W co grali?", "w szachy", "szach"),
            q("Co zginęło na latarni?", "szalik", "szal"),
        ),
    ),
    Talk(
        "obiad", "Zaproszenie na obiad",
        listOf(
            "Wpadnijcie do nas w niedzielę o czternastej, robię pierogi.",
            "Będzie też mój brat Leszek, ten, który hoduje pszczoły.",
            "Weźcie ze sobą coś słodkiego, najlepiej sernik.",
            "Tylko pamiętajcie, że domofon nie działa, trzeba zadzwonić na telefon.",
        ),
        listOf(
            q("O której jest obiad?", "o 14", "14", "czternast", "drug"),
            q("Jak ma na imię brat?", "Leszek", "lesz"),
            q("Co hoduje brat?", "pszczoły", "pszcz"),
            q("Co jest zepsute?", "domofon", "domofon"),
        ),
    ),
    Talk(
        "lekarz", "Wizyta w przychodni",
        listOf(
            "Pani doktor Zawadzka przyjmuje w środę, w gabinecie numer sześć.",
            "Proszę przyjść na czczo i zabrać poprzednie wyniki badań.",
            "Najpierw trzeba podejść do okienka numer dwa po kartę.",
            "Parking jest za budynkiem, wjazd od ulicy Lipowej.",
        ),
        listOf(
            q("W jaki dzień przyjmuje lekarka?", "w środę", "srod"),
            q("Który gabinet?", "6", "6", "szes", "szost"),
            q("Co zabrać ze sobą?", "wyniki badań", "wynik", "badan"),
            q("Od jakiej ulicy jest wjazd?", "od Lipowej", "lipow"),
        ),
    ),
    Talk(
        "rower", "Rower dla wnuczki",
        listOf(
            "Kupiłem wnuczce rower, zielony, z koszykiem na lalkę.",
            "Kosztował czterysta złotych, bo był z drugiej ręki.",
            "Zuzia kończy w maju pięć lat i jeszcze o niczym nie wie.",
            "Schowałem go u sąsiada w piwnicy, żeby się nie wydało.",
        ),
        listOf(
            q("Jaki kolor ma rower?", "zielony", "ziel"),
            q("Ile kosztował?", "400 zł", "400", "czteryst"),
            q("Ile lat kończy Zuzia?", "5", "5", "piec", "piat"),
            q("Gdzie jest schowany?", "w piwnicy u sąsiada", "piwnic", "sasiad"),
        ),
    ),
    Talk(
        "praca", "Nowa praca Darka",
        listOf(
            "Darek zaczął w poniedziałek nową pracę w drukarni.",
            "Dojeżdża tramwajem numer osiem, zajmuje mu to pół godziny.",
            "Najbardziej podoba mu się, że w piątki kończy już o trzynastej.",
            "Jego szefowa ma na imię Bożena i podobno świetnie śpiewa.",
        ),
        listOf(
            q("Gdzie pracuje Darek?", "w drukarni", "drukar"),
            q("Jakim tramwajem jeździ?", "8", "8", "osiem", "osm"),
            q("O której kończy w piątki?", "o 13", "13", "trzynast", "pierwsz"),
            q("Jak ma na imię szefowa?", "Bożena", "bozen"),
        ),
    ),
    Talk(
        "remont", "Remont łazienki",
        listOf(
            "Remont łazienki miał trwać dwa tygodnie, a trwa już pięć.",
            "Płytki przyjechały w złym kolorze, zamiast szarych są niebieskie.",
            "Hydraulik, pan Edward, przychodzi dopiero po osiemnastej.",
            "Na razie kąpiemy się u teściowej, dwie ulice dalej.",
            "Obiecali nam, że skończą przed Wielkanocą.",
        ),
        listOf(
            q("Ile tygodni trwa już remont?", "5", "5", "piec", "piat"),
            q("W jakim kolorze przyjechały płytki?", "niebieskie", "niebiesk"),
            q("Jak ma na imię hydraulik?", "Edward", "edward"),
            q("U kogo się kąpią?", "u teściowej", "tesciow"),
        ),
    ),
    Talk(
        "dzialka", "Działka Ireny",
        listOf(
            "W tym roku na działce posadziłam dwanaście krzaków pomidorów.",
            "Połowę zjadły ślimaki, więc dosadziłam cukinię.",
            "Sąsiad poradził mi, żeby rozsypać dookoła skorupki jajek.",
            "W sierpniu zapraszam wszystkich na ognisko.",
            "Tylko trzeba przynieść własne krzesła, bo mam jedynie trzy.",
        ),
        listOf(
            q("Ile było krzaków pomidorów?", "12", "12", "dwanas"),
            q("Co zjadło pomidory?", "ślimaki", "slimak"),
            q("Co poradził sąsiad?", "skorupki jajek", "skorup", "jaj"),
            q("Co trzeba przynieść na ognisko?", "krzesła", "krzes"),
        ),
    ),
    Talk(
        "pociag", "Zmiana pociągu",
        listOf(
            "Mój pociąg do Poznania jest odwołany, pojadę następnym, o siedemnastej dziesięć.",
            "Będę więc na miejscu około dwudziestej.",
            "Mam ze sobą dużą czerwoną walizkę, poznasz mnie z daleka.",
            "Czekaj, proszę, przy kasach, a nie na peronie.",
            "Gdyby coś się zmieniło, zadzwoni moja siostra Grażyna.",
        ),
        listOf(
            q("Dokąd jedzie pociąg?", "do Poznania", "poznan"),
            q("O której odjeżdża następny?", "17:10", "17", "siedemnast"),
            q("Jaka jest walizka?", "duża, czerwona", "czerwon"),
            q("Gdzie czekać?", "przy kasach", "kas"),
        ),
    ),
    Talk(
        "pies", "Pies Bruno",
        listOf(
            "Bruno skończył siedem lat i nadal boi się odkurzacza.",
            "Wczoraj uciekł przez dziurę w płocie i wrócił cały w błocie.",
            "Weterynarz mówi, że jest zdrowy, ale musi schudnąć dwa kilo.",
            "Dostaje teraz marchewkę zamiast ciastek.",
            "Jeśli możesz, wyprowadź go w czwartek, bo jadę do Łodzi.",
        ),
        listOf(
            q("Czego boi się Bruno?", "odkurzacza", "odkurz"),
            q("Ile kilo ma schudnąć?", "2", "2", "dwa", "dwoch"),
            q("Co dostaje zamiast ciastek?", "marchewkę", "marchew"),
            q("W jaki dzień trzeba go wyprowadzić?", "w czwartek", "czwart"),
        ),
    ),
    Talk(
        "chor", "Koncert chóru",
        listOf(
            "Nasz chór śpiewa w piątek w bibliotece na Ogrodowej.",
            "Początek o osiemnastej, ale lepiej przyjść kwadrans wcześniej.",
            "Śpiewamy jedenaście piosenek, w tym dwie po włosku.",
            "Wstęp jest wolny, zbieramy tylko na nowe pianino.",
            "Po koncercie będzie herbata i szarlotka pani Wandy.",
        ),
        listOf(
            q("Gdzie jest koncert?", "w bibliotece", "bibliot"),
            q("Ile będzie piosenek?", "11", "11", "jedenas"),
            q("Na co zbierają pieniądze?", "na pianino", "pianin"),
            q("Kto upiekł szarlotkę?", "pani Wanda", "wand"),
        ),
    ),
    Talk(
        "mieszkanie", "Mieszkanie do wynajęcia",
        listOf(
            "Oglądałam dziś mieszkanie na trzecim piętrze, bez windy.",
            "Ma dwa pokoje, balkon od wschodu i bardzo małą kuchnię.",
            "Właściciel, pan Roman, chce tysiąc dziewięćset złotych miesięcznie.",
            "Można wprowadzić się od pierwszego października.",
            "Naprzeciwko jest szkoła, więc rano bywa głośno.",
            "Mam się zdecydować do wtorku.",
        ),
        listOf(
            q("Na którym piętrze jest mieszkanie?", "na trzecim", "3", "trzec"),
            q("Ile kosztuje miesięcznie?", "1900 zł", "1900", "tysiac dziewiecset"),
            q("Co jest naprzeciwko?", "szkoła", "szkol"),
            q("Do kiedy trzeba się zdecydować?", "do wtorku", "wtor"),
        ),
    ),
    Talk(
        "wesele", "Wesele Kasi",
        listOf(
            "Kasia wychodzi za mąż dwudziestego czerwca w Kazimierzu.",
            "Jej narzeczony Oskar jest strażakiem i gra na trąbce.",
            "Gości będzie osiemdziesięciu, w tym rodzina z Kanady.",
            "Zamiast kwiatów proszą o książki dla szpitala.",
            "Nocleg mamy w hotelu Pod Wierzbą.",
            "Autobus powrotny rusza w niedzielę o jedenastej.",
        ),
        listOf(
            q("W jakim miesiącu jest ślub?", "w czerwcu", "czerw"),
            q("Kim z zawodu jest Oskar?", "strażakiem", "straz"),
            q("O co proszą zamiast kwiatów?", "o książki", "ksiaz"),
            q("Skąd przyjeżdża rodzina?", "z Kanady", "kanad"),
        ),
    ),
    Talk(
        "samochod", "Samochód w warsztacie",
        listOf(
            "Samochód stoi w warsztacie od czwartku, padł akumulator.",
            "Mechanik znalazł przy okazji zużyte klocki hamulcowe.",
            "Wszystko razem ma kosztować siedemset pięćdziesiąt złotych.",
            "Do tego czasu jeżdżę do pracy rowerem, dziewięć kilometrów.",
            "Odbiór w poniedziałek po piętnastej.",
            "Kluczyki zostawią u pani Eli w recepcji.",
        ),
        listOf(
            q("Co się zepsuło najpierw?", "akumulator", "akumul"),
            q("Ile kosztuje naprawa?", "750 zł", "750", "siedemset"),
            q("Ile kilometrów jest do pracy?", "9", "9", "dziewie"),
            q("U kogo będą kluczyki?", "u pani Eli", "eli", "ela", "elzb"),
        ),
    ),
    Talk(
        "kurs", "Kurs gotowania",
        listOf(
            "Zapisałam się na kurs gotowania, zajęcia są we wtorki.",
            "Prowadzi je kucharz z Portugalii, ma na imię Miguel.",
            "Na pierwszej lekcji robiliśmy zupę z dyni i imbiru.",
            "Przypaliłam grzanki, ale nikt się nie śmiał.",
            "Za tydzień będzie ryba w soli.",
            "Trzeba przynieść fartuch i trzy cytryny.",
        ),
        listOf(
            q("Z jakiego kraju jest kucharz?", "z Portugalii", "portug"),
            q("Z czego była zupa?", "z dyni i imbiru", "dyni", "dyn", "imbir"),
            q("Co się przypaliło?", "grzanki", "grzan"),
            q("Ile cytryn trzeba przynieść?", "3", "3", "trzy", "trzech"),
        ),
    ),
    Talk(
        "sasiad", "Paczka od sąsiada",
        listOf(
            "Dzień dobry, mówi Henryk spod czternastki.",
            "Kurier zostawił u mnie paczkę dla państwa, dość ciężką.",
            "Jestem w domu do siedemnastej, potem idę na basen.",
            "Jutro wyjeżdżam na trzy dni do Torunia.",
            "W razie czego klucz ma moja córka Alicja.",
            "Aha, i proszę uważać na schody, bo są świeżo umyte.",
        ),
        listOf(
            q("Pod jakim numerem mieszka Henryk?", "14", "14", "czternast"),
            q("Dokąd idzie po siedemnastej?", "na basen", "basen"),
            q("Do jakiego miasta wyjeżdża?", "do Torunia", "torun"),
            q("Jak ma na imię córka?", "Alicja", "alicj", "ala"),
        ),
    ),
)

fun talkById(id: String): Talk = TALK_BANK.firstOrNull { it.id == id } ?: TALK_BANK.first()

fun pickTalk(sentences: Int, recent: List<Session>): Talk {
    val avoid = recent.mapNotNull { (it.material as? Material.Conversation)?.talkId }.take(4).toSet()
    val pool = TALK_BANK.filter { it.sentences.size == sentences }.ifEmpty { TALK_BANK }
    return pool.filter { it.id !in avoid }.ifEmpty { pool }.random()
}

/** Czas na wysłuchanie zdania (ms): lektor + chwila na wyobrażenie sobie sceny. */
fun sentenceMs(s: String): Long = maxOf(3500L, s.length * 80L + 1500L)

// ---------------------------------------------------------------------------
// Imię, nazwisko i zawód – nazwiska brzmią jak zawody
// ---------------------------------------------------------------------------

data class PersonItem(val spec: String, val name: String, val surname: String, val job: String)

private val JOB_SURNAMES = listOf(
    "Piekarz", "Kowal", "Krawiec", "Rybak", "Młynarz", "Szewc", "Stolarz", "Bednarz", "Cieśla", "Murarz",
    "Garncarz", "Owczarz", "Sołtys", "Ogrodnik", "Tokarz", "Kucharz",
)
private val JOB_PAIRS = listOf(
    "kucharka" to "kucharz", "krawcowa" to "krawiec", "piekarka" to "piekarz", "ogrodniczka" to "ogrodnik",
    "nauczycielka" to "nauczyciel", "lekarka" to "lekarz", "fryzjerka" to "fryzjer", "aptekarka" to "aptekarz",
    "tłumaczka" to "tłumacz", "malarka" to "malarz", "kelnerka" to "kelner", "listonoszka" to "listonosz",
)

/** Zawód nie może powtarzać nazwiska tej samej osoby („Kucharz” – „kucharka”). */
fun generatePeople(n: Int): List<PersonItem> {
    val faces = generateFaces(n)
    val surnames = JOB_SURNAMES.shuffled()
    val jobs = JOB_PAIRS.shuffled().toMutableList()
    return faces.mapIndexed { i, f ->
        val surname = surnames[i]
        val root = normalizeWord(surname).take(4)
        val pick = jobs.firstOrNull { !normalizeWord(it.second).startsWith(root) } ?: jobs.first()
        jobs.remove(pick)
        PersonItem(f.spec, f.name, surname, if (FaceSpec.decode(f.spec).female) pick.first else pick.second)
    }
}

/** Rdzeń zawodu wspólny dla obu form („krawcowa” / „krawiec” → „kraw”). */
fun jobStem(job: String): String {
    val pair = JOB_PAIRS.firstOrNull { it.first == job || it.second == job } ?: return stemOf(job)
    return normalizeWord(pair.first).commonPrefixWith(normalizeWord(pair.second)).take(6)
}

// ---------------------------------------------------------------------------
// Haki: ciało i dni tygodnia
// ---------------------------------------------------------------------------

val BODY_PEGS = listOf(
    "czubek głowy", "oczy", "nos", "usta", "ramiona", "dłonie", "brzuch", "biodra", "kolana", "stopy",
)

/** Obrazy dni od poniedziałku do niedzieli – skojarzone z brzmieniem nazwy. */
val DEFAULT_DAY_PEGS = listOf(
    "⏰ dzwoniący budzik", "🎒 wypchany worek", "🎯 środek tarczy", "🐎 czwórka koni",
    "✋ przybita piątka", "👯 sobowtór", "🐻 niedźwiedź",
)

// ---------------------------------------------------------------------------
// Fluencja z podwójną regułą
// ---------------------------------------------------------------------------

/** [check] = null: spełnienie reguły ocenia użytkownik (usuwa złe słowa). Słowo jest bez polskich znaków. */
data class DoubleRule(val label: String, val check: ((String) -> Boolean)? = null)

val DOUBLE_RULES = listOf(
    DoubleRule("czerwone owoce i warzywa"),
    DoubleRule("zwierzęta, które żyją w wodzie"),
    DoubleRule("metalowe rzeczy w kuchni"),
    DoubleRule("ubrania na zimę"),
    DoubleRule("zielone rzeczy do jedzenia"),
    DoubleRule("zwierzęta na literę K") { it.startsWith("k") },
    DoubleRule("jedzenie na literę S") { it.startsWith("s") },
    DoubleRule("zawody na literę P") { it.startsWith("p") },
    DoubleRule("słowa na 4 litery, które kończą się na K") { it.length == 4 && it.endsWith("k") },
    DoubleRule("słowa, które zaczynają się na S i kończą na A") { it.startsWith("s") && it.endsWith("a") },
    DoubleRule("słowa na 5 liter, które zaczynają się na K") { it.length == 5 && it.startsWith("k") },
    DoubleRule("słowa, które zaczynają się na P i kończą na K") { it.startsWith("p") && it.endsWith("k") },
    DoubleRule("słowa na M, które mają co najmniej 7 liter") { it.length >= 7 && it.startsWith("m") },
)

// ---------------------------------------------------------------------------
// Jaki to dzień tygodnia?
// ---------------------------------------------------------------------------

val MONTH_CODES = listOf(5, 1, 1, 4, 6, 2, 4, 0, 3, 5, 1, 3)
val MONTHS_GEN = listOf(
    "stycznia", "lutego", "marca", "kwietnia", "maja", "czerwca", "lipca", "sierpnia",
    "września", "października", "listopada", "grudnia",
)
val MONTHS_SHORT = listOf("sty", "lut", "mar", "kwi", "maj", "cze", "lip", "sie", "wrz", "paź", "lis", "gru")

/** 0 = niedziela, 1 = poniedziałek … 6 = sobota. */
val DAY_BY_CODE = listOf("niedziela") + DAYS.dropLast(1)

/** Kod roku tak dobrany, że (kod miesiąca + dzień + kod roku) mod 7 daje dzień tygodnia. */
fun yearCode(year: Int): Int = Math.floorMod(LocalDate.of(year, 3, 1).dayOfWeek.value % 7 - 1 - MONTH_CODES[2], 7)

/** W roku przestępnym styczeń i luty mają kod o 1 mniejszy. */
fun monthCode(year: Int, month: Int): Int {
    val leap = LocalDate.of(year, 1, 1).isLeapYear
    return Math.floorMod(MONTH_CODES[month - 1] - if (leap && month <= 2) 1 else 0, 7)
}

fun dayCode(d: LocalDate): Int = (monthCode(d.year, d.monthValue) + d.dayOfMonth + yearCode(d.year)) % 7

fun randomDates(n: Int, year: Int, random: Random = Random.Default): List<LocalDate> =
    generateSequence { LocalDate.of(year + random.nextInt(2), 1, 1).plusDays(random.nextLong(365)) }.distinct().take(n).toList()

// ---------------------------------------------------------------------------
// Pamiętaj, żeby… – pamięć o zamiarach
// ---------------------------------------------------------------------------

/** [symbol] – obrazek, na który trzeba zareagować, albo [word] – słowo do wpisania po przerywniku. */
data class Intention(val symbol: String? = null, val word: String? = null) {
    val text: String
        get() = if (symbol != null) {
            "Gdy w pasku na dole pojawi się $symbol, dotknij go. Innych obrazków nie dotykaj."
        } else {
            "Dopiero po ćwiczeniu przerywnikowym dotknij na dole „✍️ Notatka” i wpisz słowo $word."
        }
    val short: String get() = if (symbol != null) "dotknąć $symbol" else "wpisać słowo $word po przerywniku"
}

val INTENT_SYMBOLS = listOf("🔔", "⭐", "🎈", "🍀", "🐞", "☂️")
private val INTENT_WORDS = listOf("KLUCZ", "LAMPA", "RZEKA", "PIÓRO", "ZEGAR", "MOTYL")

fun randomIntention(): Intention =
    if (Random.nextBoolean()) Intention(symbol = INTENT_SYMBOLS.random()) else Intention(word = INTENT_WORDS.random())

/** Kolejność obrazków w pasku: właściwy na 2. lub 3. miejscu i jeszcze raz później. */
fun symbolSequence(target: String, random: Random = Random.Default): List<String> {
    val others = INTENT_SYMBOLS.filter { it != target }
    val first = 1 + random.nextInt(2)
    val second = first + 3 + random.nextInt(2)
    return (0..second + 2).map { if (it == first || it == second) target else others.random(random) }
}
