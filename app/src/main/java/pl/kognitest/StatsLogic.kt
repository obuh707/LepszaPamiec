package pl.kognitest

import java.time.Instant
import java.time.ZoneId

// ===========================================================================
// Refleksja po treningu i statystyki „co mi pomaga”
// ===========================================================================

val TECHNIQUES = listOf("Historyjka", "Ścieżka (loci)", "Obrazy i skojarzenia", "Powtarzanie", "Bez techniki")

/** Pora dnia treningu. */
fun timeOfDay(timestamp: Long): String {
    val h = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).hour
    return when (h) {
        in 5..10 -> "Rano"
        in 11..13 -> "Południe"
        in 14..17 -> "Popołudnie"
        else -> "Wieczór"
    }
}

data class StatRow(val label: String, val count: Int, val average: Float)

/** Średni wynik (0..1) w grupach; puste grupy pominięte, najlepsze na górze. */
fun groupStats(sessions: List<Session>, key: (Session) -> String?): List<StatRow> =
    sessions.mapNotNull { s -> key(s)?.let { it to s.ratio } }
        .groupBy({ it.first }, { it.second })
        .map { (k, v) -> StatRow(k, v.size, v.average().toFloat()) }
        .sortedByDescending { it.average }

/** Krótki wniosek, gdy jedna grupa wyraźnie wyprzedza resztę (min. 3 treningi w grupie). */
fun insight(rows: List<StatRow>, what: String): String? {
    val solid = rows.filter { it.count >= 3 }
    if (solid.size < 2) return null
    val best = solid.first()
    val rest = solid.drop(1).map { it.average }.average().toFloat()
    if (best.average - rest < 0.08f) return null
    return "$what: najlepiej wychodzi „${best.label}” (średnio ${(best.average * 100).toInt()}%, " +
        "pozostałe ${(rest * 100).toInt()}%)."
}

// ===========================================================================
// Wyzwanie dnia: drobne nawyki sprzyjające pamięci i myśleniu
// ===========================================================================

val DAILY_CHALLENGES = listOf(
    "Zjedz dziś śniadanie z czymś pełnoziarnistym i garścią orzechów.",
    "Wypij do południa co najmniej 4 szklanki wody.",
    "Zrób 20‑minutowy szybki spacer – najlepiej przed nauką.",
    "Naucz się 5 nowych słów w obcym języku i użyj ich wieczorem w zdaniu.",
    "Umyj zęby drugą ręką. Mózg nie lubi rutyny!",
    "Wróć do domu inną drogą niż zwykle i zapamiętaj 3 rzeczy, które zauważysz.",
    "Policz w pamięci rachunek z zakupów, zanim zobaczysz go na kasie.",
    "Wieczorem przypomnij sobie cały dzień od końca do początku.",
    "Połóż się dziś spać o pół godziny wcześniej niż zwykle.",
    "Zadzwoń do kogoś, z kim dawno nie rozmawiałeś/aś.",
    "Zapamiętaj numer telefonu bliskiej osoby – bez zapisywania.",
    "Przez godzinę nie zaglądaj do telefonu. Zauważ, co robisz zamiast tego.",
    "Naucz kogoś czegoś, co sam/a niedawno poznałeś/aś.",
    "Zrób 10 minut ćwiczeń rozciągających albo jogi.",
    "Zjedz dziś porcję ryby albo garść pestek dyni lub siemienia.",
    "Narysuj z pamięci plan mieszkania lub ulicy, przy której mieszkasz.",
    "Przeczytaj 10 stron książki i opowiedz komuś, o czym były.",
    "Spróbuj nowej potrawy albo przyprawy, której jeszcze nie znasz.",
    "Posłuchaj utworu, którego nie znasz, i nazwij 3 instrumenty.",
    "Rozwiąż krzyżówkę, sudoku albo łamigłówkę w aplikacji.",
    "Wypisz 10 rzeczy, za które jesteś dziś wdzięczny/a.",
    "Zrób 5 minut spokojnego oddychania: wdech na 4, wydech na 8.",
    "Zjedz śniadanie drugą ręką – mózg musi się skupić na zwykłej czynności.",
    "Przy kolejce w sklepie postój chwilę na jednej nodze. Potem na drugiej.",
    "Zmień dziś miejsce, w którym zwykle siedzisz przy stole albo przed telewizorem.",
    "Policz monety w kieszeni lub portfelu bez patrzenia – tylko dotykiem.",
    "Zapamiętaj dziś jedną listę „top 10” (np. najwyższe góry Polski) i powtórz ją wieczorem.",
    "Przed snem przejrzyj w myślach dzisiejszy dzień z jak największą liczbą szczegółów.",
    "Weź do ręki zwykły przedmiot i wymyśl 10 nietypowych zastosowań.",
    "Narysuj z pamięci logo znanej firmy, a potem porównaj z oryginałem.",
    "Spróbuj dogadać się z kimś bez słów – samymi gestami.",
    "Przez 10 minut rób tylko jedną rzecz – bez telefonu i przełączania się.",
    "Zapisz 3 powody do wdzięczności z dzisiejszego dnia.",
    "Wymień w myślach dzieci z Twojej klasy w szkole podstawowej – i za co je pamiętasz.",
    "Rozpoznaj 5 przypraw tylko po zapachu (poproś kogoś o pomoc).",
    "Odkładając klucze, zrób dziwny gest (zasalutuj albo zakręć nadgarstkiem) i powiedz na głos, gdzie leżą.",
    "Wybierz jedną zwykłą czynność – zmywanie, spacer, podlewanie – i zrób ją z pełną uwagą.",
    "Pierwszy łyk herbaty lub kawy wypij powoli: ciepło, zapach, smak. Bez telefonu.",
    "Zatrzymaj się trzy razy dziś na trzy minuty: rano, w południe i wieczorem zauważ oddech.",
    "Opisz w myślach drogę do ulubionego miejsca, ulica po ulicy.",
)

fun challengeFor(epochDay: Long): String = DAILY_CHALLENGES[Math.floorMod(epochDay, DAILY_CHALLENGES.size.toLong()).toInt()]

/** Seria kolejnych dni z wyzwaniem (dziś może jeszcze nie być odhaczone). */
fun challengeStreak(days: Set<Long>, today: Long): Int {
    var d = if (today in days) today else today - 1
    var n = 0
    while (d in days) {
        n++
        d--
    }
    return n
}
