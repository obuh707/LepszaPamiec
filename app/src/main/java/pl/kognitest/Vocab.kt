package pl.kognitest

/**
 * Słówka angielskie z polskim znaczeniem (konkretne, łatwe do wyobrażenia).
 * Kilka poprawnych tłumaczeń oddziela „/”.
 */
val VOCAB_BANK: List<PairItem> = listOf(
    "apple" to "jabłko", "bridge" to "most", "chair" to "krzesło", "cloud" to "chmura", "key" to "klucz",
    "knife" to "nóż", "ladder" to "drabina", "mirror" to "lustro", "needle" to "igła", "pillow" to "poduszka",
    "river" to "rzeka", "roof" to "dach", "sheep" to "owca", "shoe" to "but", "spoon" to "łyżka",
    "star" to "gwiazda", "tooth" to "ząb", "tree" to "drzewo", "wheel" to "koło", "window" to "okno",
    "bottle" to "butelka", "candle" to "świeca", "carrot" to "marchew/marchewka", "castle" to "zamek", "cheese" to "ser",
    "church" to "kościół", "coat" to "płaszcz", "cow" to "krowa", "desk" to "biurko", "door" to "drzwi",
    "egg" to "jajko/jajo", "eye" to "oko", "feather" to "pióro", "fence" to "płot/ogrodzenie", "fire" to "ogień",
    "fish" to "ryba", "flower" to "kwiat", "fork" to "widelec", "frog" to "żaba", "garden" to "ogród",
    "glove" to "rękawiczka", "goat" to "koza", "hammer" to "młotek", "hat" to "kapelusz", "honey" to "miód",
    "horse" to "koń", "island" to "wyspa", "kettle" to "czajnik", "lake" to "jezioro", "leaf" to "liść",
    "lemon" to "cytryna", "moon" to "księżyc", "mountain" to "góra", "mouse" to "mysz", "nail" to "gwóźdź/paznokieć",
    "nest" to "gniazdo", "onion" to "cebula", "owl" to "sowa", "pear" to "gruszka", "pencil" to "ołówek",
    "pig" to "świnia", "plate" to "talerz", "pocket" to "kieszeń", "rope" to "lina/sznur", "sail" to "żagiel",
    "salt" to "sól", "saw" to "piła", "scissors" to "nożyczki", "shell" to "muszla", "ship" to "statek",
    "snail" to "ślimak", "snake" to "wąż", "snow" to "śnieg", "sock" to "skarpeta/skarpetka", "spider" to "pająk",
    "squirrel" to "wiewiórka", "stone" to "kamień", "sugar" to "cukier", "sun" to "słońce", "sword" to "miecz",
    "table" to "stół", "tent" to "namiot", "thread" to "nić/nitka", "tower" to "wieża", "towel" to "ręcznik",
    "wall" to "ściana/mur", "watch" to "zegarek", "wolf" to "wilk", "bread" to "chleb", "bucket" to "wiadro",
    "butterfly" to "motyl", "cage" to "klatka", "cup" to "kubek/filiżanka", "duck" to "kaczka", "hen" to "kura",
    "rain" to "deszcz", "wing" to "skrzydło", "bear" to "niedźwiedź", "boot" to "but/kozak", "box" to "pudełko/skrzynka",
    "broom" to "miotła", "brush" to "szczotka/pędzel", "drum" to "bęben", "flag" to "flaga", "ghost" to "duch",
    "grape" to "winogrono", "lamp" to "lampa", "nut" to "orzech", "paw" to "łapa", "pipe" to "rura/fajka",
).map { (en, pl) -> PairItem(en, pl) }

/** Losuje słówka, omijając te z ostatnich 3 treningów ze słówkami. */
fun pickVocab(count: Int, recent: List<Session>): List<PairItem> {
    val avoid = recent.mapNotNull { (it.material as? Material.Vocab)?.pairs }.take(3).flatten().map { it.cue }.toSet()
    val fresh = VOCAB_BANK.filter { it.cue !in avoid }
    return (if (fresh.size >= count) fresh else VOCAB_BANK).shuffled().take(count)
}
