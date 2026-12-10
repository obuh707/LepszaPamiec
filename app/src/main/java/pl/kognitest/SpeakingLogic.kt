package pl.kognitest

// ===========================================================================
// Schematy wypowiedzi (na podstawie metod mówienia bez przygotowania)
// ===========================================================================

data class SpeechStructure(val name: String, val steps: List<String>)

val STRUCT_WHAT = SpeechStructure(
    "Co? → I co z tego? → Co dalej?",
    listOf("Co? – opisz krótko, o czym mówisz", "I co z tego? – dlaczego to ważne, co z tego wynika", "Co dalej? – wniosek, propozycja albo następny krok"),
)
val STRUCT_PSB = SpeechStructure(
    "Problem → Rozwiązanie → Korzyść",
    listOf("Problem – nazwij go konkretnie", "Rozwiązanie – co proponujesz", "Korzyść – co zyskają słuchacze"),
)
val STRUCT_ANSWER = SpeechStructure(
    "Odpowiedź → Przykład → Korzyść",
    listOf("Odpowiedź – wprost, jednym zdaniem", "Przykład – konkretna sytuacja albo historia", "Korzyść – co z tego ma pytający"),
)
val STRUCT_TOAST = SpeechStructure(
    "Toast: Po co tu jesteśmy → Co nas łączy → Historia → Życzenia",
    listOf("Po co się spotykamy – okazja", "Co Cię łączy z bohaterem", "Krótka historia albo wspomnienie", "Podziękowanie i życzenia – unieś kieliszek"),
)
val STRUCT_FEEDBACK = SpeechStructure(
    "Informacja zwrotna: Fakty → Skutki → Rozmowa → Dalej",
    listOf("Fakty – co konkretnie się wydarzyło", "Skutki – jak to wpływa na Ciebie lub innych", "Zaproszenie – zapytaj o zdanie drugiej strony", "Dalej – co się zmieni i co się stanie, jeśli nie"),
)
val STRUCT_APOLOGY = SpeechStructure(
    "Przeprosiny: Przyznaj → Zrozum skutki → Napraw",
    listOf("Przyznaj, co zrobiłeś, i weź odpowiedzialność", "Pokaż, że rozumiesz, jak to wpłynęło na drugą osobę", "Powiedz, jak to naprawisz i co zrobisz inaczej"),
)

data class SpeechPrompt(val category: String, val text: String, val structure: SpeechStructure)

val SPEECH_PROMPTS: List<SpeechPrompt> = listOf(
    SpeechPrompt("Opowieść", "Opowiedz o książce albo filmie, które ostatnio Cię poruszyły.", STRUCT_WHAT),
    SpeechPrompt("Opowieść", "Opisz swoje ulubione miejsce w okolicy.", STRUCT_WHAT),
    SpeechPrompt("Opowieść", "Jak minął Twój ostatni weekend?", STRUCT_WHAT),
    SpeechPrompt("Opowieść", "Opowiedz o swoim hobby komuś, kto go nie zna.", STRUCT_WHAT),
    SpeechPrompt("Opowieść", "Wynalazek, bez którego trudno Ci żyć.", STRUCT_WHAT),
    SpeechPrompt("Przekonaj", "Przekonaj sąsiadów do założenia wspólnego ogródka.", STRUCT_PSB),
    SpeechPrompt("Przekonaj", "Zaproponuj w pracy albo w rodzinie krótsze, rzadsze spotkania.", STRUCT_PSB),
    SpeechPrompt("Przekonaj", "Namów bliskich na wspólny niedzielny spacer bez telefonów.", STRUCT_PSB),
    SpeechPrompt("Przekonaj", "Zaproponuj jedną zmianę, która ulepszy Twoją okolicę.", STRUCT_PSB),
    SpeechPrompt("Pytanie", "Dlaczego warto trenować pamięć?", STRUCT_ANSWER),
    SpeechPrompt("Pytanie", "Jaką radę dałbyś komuś, kto zaczyna nową pracę?", STRUCT_ANSWER),
    SpeechPrompt("Pytanie", "Jak najlepiej uczyć się języka obcego?", STRUCT_ANSWER),
    SpeechPrompt("Pytanie", "Co pomaga Ci się zrelaksować po trudnym dniu?", STRUCT_ANSWER),
    SpeechPrompt("Toast", "Toast na urodzinach przyjaciela.", STRUCT_TOAST),
    SpeechPrompt("Toast", "Toast na weselu kogoś z rodziny.", STRUCT_TOAST),
    SpeechPrompt("Toast", "Toast na pożegnanie współpracownika, który odchodzi na emeryturę.", STRUCT_TOAST),
    SpeechPrompt("Informacja zwrotna", "Współpracownik regularnie spóźnia się na spotkania.", STRUCT_FEEDBACK),
    SpeechPrompt("Informacja zwrotna", "Sąsiad późnym wieczorem głośno słucha muzyki.", STRUCT_FEEDBACK),
    SpeechPrompt("Przeprosiny", "Zapomniałeś o urodzinach bliskiej osoby.", STRUCT_APOLOGY),
    SpeechPrompt("Przeprosiny", "Spóźniłeś się pół godziny na umówione spotkanie.", STRUCT_APOLOGY),
)

/** Kroki szkieletu opowieści (ćwiczenie z improwizacji). */
val STORY_SPINE = listOf(
    "Pewnego razu…", "Każdego dnia…", "Aż pewnego dnia…", "Z tego powodu…", "Z tego powodu…", "Aż w końcu…", "I od tamtej pory…",
)

// ===========================================================================
// Analiza wypowiedzi
// ===========================================================================

/** Wtrącenia, które rozpoznawanie mowy zwykle zapisuje (część „yyy” może zostać pominięta). */
val FILLERS = listOf(
    "yyy", "yy", "eee", "ee", "eem", "mmm", "hmm", "jakby", "generalnie", "wiesz", "znaczy", "po prostu", "w sumie", "tak jakby",
)

private fun tokens(text: String) = normalizeWord(text).split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

fun wordCount(text: String): Int = tokens(text).size

/** Liczba wystąpień każdego wtrącenia (frazy dwuwyrazowe liczone jako całość). */
fun countFillers(text: String): Map<String, Int> {
    val norm = " " + tokens(text).joinToString(" ") + " "
    val out = linkedMapOf<String, Int>()
    var rest = norm
    FILLERS.sortedByDescending { it.length }.forEach { f ->
        val key = " ${normalizeWord(f)} "
        var count = 0
        var idx = rest.indexOf(key)
        while (idx >= 0) {
            count++
            rest = rest.substring(0, idx) + " " + rest.substring(idx + key.length - 1)
            idx = rest.indexOf(key)
        }
        if (count > 0) out[f] = count
    }
    return out
}

private val STOPWORDS = setOf(
    "przez", "jego", "jej", "oraz", "tylko", "bardzo", "ponieważ", "jeszcze", "potem", "zaraz", "swoja", "swoje", "swoj",
    "mimo", "jako", "ktory", "ktora", "ktore", "ktorzy", "byla", "bylo", "byly", "jest", "beda", "ktos", "jakis", "sobie",
    "tego", "temu", "tych", "tamtej", "wszyscy", "wszystko", "kiedy", "gdzie",
)

/** Rdzenie słów kluczowych zdania (słowa od 4 liter, bez słów pomocniczych). */
fun keywordStems(sentence: String): List<String> =
    tokens(sentence).filter { it.length >= 4 && it !in STOPWORDS && !it.all(Char::isDigit) }.map { stemOf(it) }.distinct() +
        tokens(sentence).filter { it.all(Char::isDigit) }

/** Ile rdzeni pojawia się w odpowiedzi. */
fun keywordsFound(answer: String, stems: List<String>): List<String> =
    stems.filter { st -> tokens(answer).any { it.startsWith(st) } }

/** Prawie dosłowne powtórzenie zamiast parafrazy. */
fun isVerbatim(answer: String, sentence: String): Boolean {
    val a = tokens(answer)
    val s = tokens(sentence)
    if (a.isEmpty() || s.isEmpty()) return false
    if (a == s) return true
    val sameOrder = a.zip(s).count { (x, y) -> x == y }
    return sameOrder >= (s.size * 0.8) && a.size in (s.size * 0.85).toInt()..(s.size * 1.15 + 1).toInt()
}

/** Które kluczowe informacje tekstu (odpowiedzi na pytania) są w streszczeniu. */
fun summaryFacts(summary: String, story: Story): List<Pair<String, Boolean>> =
    story.questions.map { q -> q.expected to gradeAnswer(summary, q.accepts) }

/** Wynik zapisany po ćwiczeniu mówienia. */
data class SpeakingResult(
    val timestamp: Long,
    val kind: String,
    val words: Int,
    val wpm: Int,
    val fillers: Int,
    val score: Int,
    val max: Int,
)
