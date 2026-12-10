package pl.kognitest

/**
 * Pytanie do tekstu.
 * [accepts] – rdzenie słów (bez polskich znaków) uznawane za poprawną odpowiedź; wystarczy, że jedno
 * słowo odpowiedzi zaczyna się od któregoś rdzenia („sandomier” zalicza „Sandomierz”, „w Sandomierzu”).
 * Rdzeń ze spacją musi wystąpić w odpowiedzi w całości.
 */
data class StoryQuestion(val question: String, val expected: String, val accepts: List<String>)

data class Story(val id: String, val title: String, val sentences: List<String>, val questions: List<StoryQuestion>) {
    val text: String get() = sentences.joinToString(" ")
}

/** Ocena odpowiedzi: odporna na odmianę przez przypadki, wielkość liter i brak polskich znaków. */
fun gradeAnswer(answer: String, accepts: List<String>): Boolean {
    val norm = normalizeWord(answer)
    val tokens = norm.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
    return accepts.any { acc ->
        val a = normalizeWord(acc)
        if (a.contains(' ')) norm.contains(a) else tokens.any { it.startsWith(a) }
    }
}

/** Losuje tekst, omijając te z 3 ostatnich treningów tekstowych. */
fun pickStory(recent: List<Session>): Story {
    val avoid = recent.mapNotNull { (it.material as? Material.Text)?.storyId }.take(3).toSet()
    return STORY_BANK.filter { it.id !in avoid }.ifEmpty { STORY_BANK }.random()
}

fun storyById(id: String): Story = STORY_BANK.firstOrNull { it.id == id } ?: STORY_BANK.first()

val STORY_BANK: List<Story> = listOf(
    Story(
        "piekarnia", "Poranek w piekarni",
        listOf(
            "Pan Tadeusz Kowalczyk otwiera swoją piekarnię w Sandomierzu codziennie o piątej rano.",
            "We wtorek jako pierwsza przyszła pani Halina, która kupiła dwa bochenki chleba żytniego.",
            "Zaraz po niej do sklepu wbiegł mały chłopiec w czerwonej czapce.",
            "Chłopiec chciał kupić drożdżówkę z serem, ale zabrakło mu złotówki.",
            "Piekarz uśmiechnął się i dał mu drożdżówkę za darmo.",
            "Po południu do piekarni dostarczono nowy piec z Niemiec.",
            "Wieczorem pan Tadeusz upiekł w nim pierwszą szarlotkę.",
        ),
        listOf(
            StoryQuestion("W jakim mieście jest piekarnia?", "W Sandomierzu", listOf("sandomier")),
            StoryQuestion("O której godzinie otwierana jest piekarnia?", "O piątej rano", listOf("piat", "5")),
            StoryQuestion("Ile bochenków chleba kupiła pani Halina?", "Dwa", listOf("dwa", "dwoch", "2")),
            StoryQuestion("Jakiego koloru czapkę miał chłopiec?", "Czerwoną", listOf("czerwon")),
            StoryQuestion("Co piekarz upiekł w nowym piecu?", "Szarlotkę", listOf("szarlot", "jablecznik", "ciasto z jabl")),
        ),
    ),
    Story(
        "jezioro", "Wycieczka nad jezioro",
        listOf(
            "W sobotę rodzina Nowaków pojechała pociągiem nad jezioro Wigry.",
            "Podróż trwała trzy godziny, a dzieci przez całą drogę grały w karty.",
            "Na miejscu wypożyczyli niebieski kajak i popłynęli na małą wyspę.",
            "Na wyspie zobaczyli parę łabędzi z czwórką młodych.",
            "Tata zrobił im zdjęcie, ale zapomniał zdjąć osłonę z obiektywu.",
            "W drodze powrotnej zaczął padać deszcz.",
            "Wieczorem wszyscy zjedli w schronisku zupę grzybową.",
        ),
        listOf(
            StoryQuestion("Czym rodzina pojechała nad jezioro?", "Pociągiem", listOf("pocia", "kolej")),
            StoryQuestion("Jak nazywało się jezioro?", "Wigry", listOf("wigr")),
            StoryQuestion("Ile godzin trwała podróż?", "Trzy", listOf("trzy", "trzech", "3")),
            StoryQuestion("Jakie ptaki zobaczyli na wyspie?", "Łabędzie", listOf("labedz")),
            StoryQuestion("Jaką zupę zjedli wieczorem?", "Grzybową", listOf("grzyb")),
        ),
    ),
    Story(
        "biblioteka", "Zguba w bibliotece",
        listOf(
            "Pani Zofia od dwudziestu lat pracuje w bibliotece miejskiej w Lublinie.",
            "W czwartek jakiś czytelnik zostawił na stoliku zielony parasol i okulary w skórzanym etui.",
            "Pani Zofia schowała oba przedmioty do szuflady z rzeczami znalezionymi.",
            "Następnego dnia zadzwonił starszy pan, który przedstawił się jako Marian Wójcik.",
            "Powiedział, że bez okularów nie może czytać gazety.",
            "Po zgubę przyjechał na rowerze jego wnuk.",
            "W podziękowaniu przywiózł bibliotekarce bukiet żółtych tulipanów.",
        ),
        listOf(
            StoryQuestion("W jakim mieście jest biblioteka?", "W Lublinie", listOf("lublin")),
            StoryQuestion("Jakiego koloru był zostawiony parasol?", "Zielony", listOf("zielon")),
            StoryQuestion("Jak nazywał się starszy pan?", "Marian Wójcik", listOf("marian", "wojcik")),
            StoryQuestion("Kto przyjechał po zgubę?", "Wnuk", listOf("wnuk")),
            StoryQuestion("Jakie kwiaty dostała bibliotekarka?", "Żółte tulipany", listOf("tulipan")),
        ),
    ),
    Story(
        "dzialka", "Działka pana Józefa",
        listOf(
            "Pan Józef ma za miastem działkę, na której uprawia pomidory, ogórki i fasolę.",
            "W tym roku po raz pierwszy posadził też dynię.",
            "W maju ktoś ukradł mu z altanki zieloną konewkę.",
            "Sąsiadka, pani Krystyna, pożyczyła mu swoją, metalową.",
            "We wrześniu dynia ważyła aż dwanaście kilogramów.",
            "Pan Józef ugotował z niej zupę dla całej ulicy.",
            "Na pamiątkę sąsiedzi zrobili mu zdjęcie z dynią.",
        ),
        listOf(
            StoryQuestion("Co pan Józef posadził w tym roku po raz pierwszy?", "Dynię", listOf("dyn")),
            StoryQuestion("Co zginęło z altanki?", "Konewka", listOf("konew")),
            StoryQuestion("Jak miała na imię sąsiadka?", "Krystyna", listOf("krysty")),
            StoryQuestion("Ile kilogramów ważyła dynia?", "Dwanaście", listOf("dwanasc", "12")),
            StoryQuestion("W którym miesiącu dynia ważyła tyle kilogramów?", "We wrześniu", listOf("wrzes")),
        ),
    ),
    Story(
        "lotnisko", "Opóźniony lot",
        listOf(
            "Ewa leciała z Gdańska do Rzymu na ślub swojej przyjaciółki Marty.",
            "Samolot miał wylecieć o dziesiątej, ale z powodu mgły odlot przesunięto o dwie godziny.",
            "Na lotnisku Ewa poznała starszą panią, która leciała odwiedzić syna.",
            "Pani miała ze sobą klatkę z małym kanarkiem.",
            "Razem wypiły kawę i zjadły kanapki z serem.",
            "W samolocie usiadły obok siebie przy oknie.",
            "W Rzymie Ewa zgubiła walizkę, ale odnalazła się po jednym dniu.",
        ),
        listOf(
            StoryQuestion("Skąd leciała Ewa?", "Z Gdańska", listOf("gdans")),
            StoryQuestion("Dokąd leciała Ewa?", "Do Rzymu", listOf("rzym")),
            StoryQuestion("Dlaczego odlot był opóźniony?", "Z powodu mgły", listOf("mgl")),
            StoryQuestion("Jakie zwierzę miała starsza pani?", "Kanarka", listOf("kanar")),
            StoryQuestion("Co Ewa zgubiła w Rzymie?", "Walizkę", listOf("waliz", "bagaz")),
        ),
    ),
    Story(
        "bursztyn", "Pies na spacerze",
        listOf(
            "Każdego ranka pani Barbara wychodzi na spacer z psem o imieniu Bursztyn.",
            "Bursztyn to duży, rudy pies, który uwielbia przynosić patyki.",
            "W niedzielę w parku pies nagle pobiegł w stronę stawu.",
            "Okazało się, że w trzcinach zaplątała się mała kaczka.",
            "Pani Barbara zadzwoniła po straż miejską, która uwolniła ptaka.",
            "Wieczorem o tym zdarzeniu mówiono w lokalnym radiu.",
            "Od tego dnia sąsiedzi nazywają Bursztyna bohaterem.",
        ),
        listOf(
            StoryQuestion("Jak nazywa się pies?", "Bursztyn", listOf("bursztyn")),
            StoryQuestion("Jakiego koloru jest pies?", "Rudy", listOf("rud")),
            StoryQuestion("W jaki dzień tygodnia wydarzyła się ta historia?", "W niedzielę", listOf("niedziel")),
            StoryQuestion("Jakie zwierzę zaplątało się w trzcinach?", "Kaczka", listOf("kacz")),
            StoryQuestion("Gdzie mówiono o tym zdarzeniu?", "W lokalnym radiu", listOf("radi")),
        ),
    ),
    Story(
        "kuchnia", "Remont kuchni",
        listOf(
            "Państwo Zielińscy postanowili wyremontować kuchnię przed świętami.",
            "Ściany pomalowali na jasnożółty kolor.",
            "Nowe szafki zamówili w stolarni w Radomiu.",
            "Stolarz obiecał, że szafki będą gotowe za trzy tygodnie, ale spóźnił się o tydzień.",
            "W tym czasie rodzina gotowała na kuchence turystycznej w salonie.",
            "Najbardziej narzekał na to kot Filemon, który bał się syczącego gazu.",
            "Remont zakończył się dzień przed Wigilią.",
        ),
        listOf(
            StoryQuestion("Jak nazywała się rodzina?", "Zielińscy", listOf("zielin")),
            StoryQuestion("Na jaki kolor pomalowano ściany?", "Jasnożółty", listOf("zolt", "jasnozolt")),
            StoryQuestion("W jakim mieście zamówiono szafki?", "W Radomiu", listOf("radom")),
            StoryQuestion("O ile spóźnił się stolarz?", "O tydzień", listOf("tydz", "tygod", "siedem dni", "7 dni")),
            StoryQuestion("Jak miał na imię kot?", "Filemon", listOf("filemon")),
        ),
    ),
)
