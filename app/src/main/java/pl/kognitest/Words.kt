package pl.kognitest

/** Bank konkretnych, łatwych do wyobrażenia rzeczowników. Słowa losowane są bez powtórzeń. */
val WORD_BANK: List<String> = listOf(
    "OKNO", "MOTYL", "CHLEB", "RZEKA", "ZEGAR", "KRZESŁO", "LAMPA", "ROWER", "JABŁKO", "MŁOTEK",
    "PARASOL", "KSIĄŻKA", "DRABINA", "KOSZYK", "ŻABA", "SÓL", "KOMIN", "WIADRO", "LATARKA", "PODUSZKA",
    "CYTRYNA", "GITARA", "KAPELUSZ", "MOST", "STATEK", "ŚWIECA", "TALERZ", "BALON", "KLUCZ", "SOWA",
    "MARCHEW", "DZWON", "PIÓRO", "KUBEK", "WIEWIÓRKA", "SKRZYNIA", "TRAMWAJ", "ŁÓDKA", "GRUSZKA", "SZALIK",
    "KOMPAS", "WIATRAK", "PIEC", "LUSTRO", "KRAWAT", "ŻÓŁW", "KACZKA", "NOŻYCZKI", "SŁOIK", "DYWAN",
    "MASZT", "OGÓREK", "KOTWICA", "WALIZKA", "MUSZLA", "TRĄBKA", "LIZAK", "ŁAWKA", "PŁOT", "STUDNIA",
    "KORONA", "PIRAMIDA", "SZACHY", "RAKIETA", "TULIPAN", "SZCZOTKA", "GRZYB", "MIOTŁA", "BĘBEN", "FOTEL",
    "KALOSZ", "WAZON", "CEBULA", "SKRZYPCE", "POCIĄG", "LODÓWKA", "OBRAZ", "KOGUT", "WIEŻA", "ŚLIMAK",
    "BURSZTYN", "ANANAS", "KAKTUS", "ŻYRAFA", "PINGWIN", "KANAPA", "TELESKOP", "SKARPETA", "ŁYŻKA", "MAPA",
    "WIOSŁO", "NAMIOT", "OGNISKO", "PAPUGA", "CZAJNIK", "ŚLIWKA", "KAMIEŃ", "PIŁKA", "MIKSER", "AGRAFKA",
    "DELFIN", "SANKI", "TORBA", "LATAWIEC", "ORZECH", "KIELICH", "WIDELEC", "SKAKANKA", "DŁUTO", "PĘDZEL",
    "PSZCZOŁA", "BUTELKA", "KAPUSTA", "SZAFA", "TRAKTOR", "JEŻ", "LIS", "MIÓD", "ŚNIEG", "PORTFEL",
).distinct()
