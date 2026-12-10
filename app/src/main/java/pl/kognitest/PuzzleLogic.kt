package pl.kognitest

import kotlin.math.abs
import kotlin.random.Random

// ===========================================================================
// Drabinka liczbowa: start + kolejne działania liczone w pamięci
// ===========================================================================

data class Ladder(val start: Int, val steps: List<String>, val results: List<Int>) {
    val answer: Int get() = results.last()
}

fun generateLadder(length: Int, hard: Boolean = false): Ladder {
    var cur = if (hard) (10..60).random() else (5..30).random()
    val start = cur
    val steps = mutableListOf<String>()
    val results = mutableListOf<Int>()
    repeat(length) {
        val options = mutableListOf<Pair<String, Int>>()
        val add = (2..if (hard) 40 else 20).random()
        options += "+ $add" to cur + add
        if (cur - add > 0) options += "− $add" to cur - add
        val mul = (2..if (hard) 6 else 4).random()
        if (cur * mul <= (if (hard) 600 else 300)) options += "× $mul" to cur * mul
        (2..9).filter { cur % it == 0 && cur / it > 1 }.randomOrNull()?.let { options += "÷ $it" to cur / it }
        if (cur % 2 == 0 && cur > 2) options += "połowa" to cur / 2
        if (cur <= 150) options += "podwój" to cur * 2
        if (hard && cur in 2..15) options += "do kwadratu" to cur * cur
        val (label, value) = options.random()
        steps += label
        results += value
        cur = value
    }
    return Ladder(start, steps, results)
}

// ===========================================================================
// Cel liczbowy: użyj wszystkich liczb i działań, by otrzymać cel
// ===========================================================================

data class TargetPuzzle(val numbers: List<Int>, val target: Int, val solution: String)

fun generateTarget(count: Int = 4): TargetPuzzle {
    while (true) {
        val numbers = (1..count).map { if (Random.nextInt(5) == 0) listOf(10, 12, 15, 20, 25).random() else (1..9).random() }
        // drzewo: łączymy losowe pary aż zostanie jedna wartość
        val pool = numbers.map { it to it.toString() }.toMutableList()
        var ok = true
        while (pool.size > 1) {
            val a = pool.removeAt(Random.nextInt(pool.size))
            val b = pool.removeAt(Random.nextInt(pool.size))
            val ops = mutableListOf<Pair<Int, String>>()
            ops += (a.first + b.first) to "(${a.second} + ${b.second})"
            ops += (a.first * b.first) to "${wrap(a.second)} × ${wrap(b.second)}"
            if (a.first > b.first) ops += (a.first - b.first) to "(${a.second} − ${b.second})"
            if (b.first > a.first) ops += (b.first - a.first) to "(${b.second} − ${a.second})"
            if (b.first > 1 && a.first % b.first == 0) ops += (a.first / b.first) to "${wrap(a.second)} ÷ ${wrap(b.second)}"
            if (a.first > 1 && b.first % a.first == 0) ops += (b.first / a.first) to "${wrap(b.second)} ÷ ${wrap(a.second)}"
            val pick = ops.filter { it.first in 1..2000 }.randomOrNull()
            if (pick == null) { ok = false; break }
            pool += pick
        }
        val target = pool.firstOrNull()?.first ?: continue
        if (!ok || target < 10 || target > 500 || target in numbers) continue
        return TargetPuzzle(numbers, target, stripOuter(pool.first().second))
    }
}

private fun wrap(s: String) = if (s.all { it.isDigit() } || (s.startsWith("(") && s.endsWith(")"))) s else "($s)"
private fun stripOuter(s: String) = if (s.startsWith("(") && s.endsWith(")") && depthOk(s.substring(1, s.length - 1))) s.substring(1, s.length - 1) else s
private fun depthOk(s: String): Boolean {
    var d = 0
    for (c in s) {
        if (c == '(') d++
        if (c == ')') d--
        if (d < 0) return false
    }
    return d == 0
}

/** Wynik sprawdzenia działania wpisanego przez użytkownika. */
data class TargetCheck(val ok: Boolean, val value: Double?, val message: String)

fun checkTarget(expr: String, puzzle: TargetPuzzle): TargetCheck {
    val normalized = expr.replace('×', '*').replace('x', '*').replace('X', '*').replace('·', '*')
        .replace('÷', '/').replace(':', '/').replace('−', '-').replace(',', '.')
    val value = runCatching { ExprParser(normalized).parse() }.getOrNull()
        ?: return TargetCheck(false, null, "Nie rozumiem działania – użyj liczb, + − × ÷ i nawiasów.")
    val used = Regex("\\d+").findAll(normalized).map { it.value.toInt() }.toList().sorted()
    if (used != puzzle.numbers.sorted()) {
        return TargetCheck(false, value, "Użyj każdej liczby dokładnie raz: ${puzzle.numbers.joinToString(", ")}.")
    }
    return if (abs(value - puzzle.target) < 1e-9) {
        TargetCheck(true, value, "Brawo! Wynik: ${puzzle.target}.")
    } else {
        TargetCheck(false, value, "Twoje działanie daje ${fmt(value)}, a cel to ${puzzle.target}.")
    }
}

private fun fmt(v: Double) = if (v == Math.floor(v)) v.toLong().toString() else "%.2f".format(v)

/** Prosty parser: + − * / i nawiasy. */
private class ExprParser(private val s: String) {
    private var i = 0
    fun parse(): Double {
        val v = expr()
        skip()
        require(i == s.length)
        return v
    }
    private fun skip() { while (i < s.length && s[i] == ' ') i++ }
    private fun expr(): Double {
        var v = term()
        while (true) {
            skip()
            if (i < s.length && (s[i] == '+' || s[i] == '-')) {
                val op = s[i++]
                val r = term()
                v = if (op == '+') v + r else v - r
            } else return v
        }
    }
    private fun term(): Double {
        var v = factor()
        while (true) {
            skip()
            if (i < s.length && (s[i] == '*' || s[i] == '/')) {
                val op = s[i++]
                val r = factor()
                require(op == '*' || r != 0.0)
                v = if (op == '*') v * r else v / r
            } else return v
        }
    }
    private fun factor(): Double {
        skip()
        require(i < s.length)
        if (s[i] == '(') {
            i++
            val v = expr()
            skip()
            require(i < s.length && s[i] == ')')
            i++
            return v
        }
        if (s[i] == '-') {
            i++
            return -factor()
        }
        val start = i
        while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
        require(i > start)
        return s.substring(start, i).toDouble()
    }
}

// ===========================================================================
// Brakująca liczba w ciągu
// ===========================================================================

data class NumberSeries(val shown: List<Int?>, val answer: Int, val rule: String)

fun generateSeries(level: Int): NumberSeries {
    val n = 6
    val kinds = when {
        level <= 1 -> listOf(0, 1)
        level == 2 -> listOf(0, 1, 2, 3)
        else -> listOf(1, 2, 3, 4, 5, 6)
    }
    val terms: List<Int>
    val rule: String
    when (kinds.random()) {
        0 -> {
            val a = (1..20).random(); val d = (2..9).random()
            terms = List(n) { a + it * d }; rule = "co krok + $d"
        }
        1 -> {
            val a = (1..5).random(); val r = (2..3).random()
            terms = List(n) { var x = a; repeat(it) { x *= r }; x }; rule = "co krok × $r"
        }
        2 -> {
            val a = (1..10).random(); val d = (1..4).random()
            val t = mutableListOf(a); for (k in 1 until n) t += t.last() + d + (k - 1)
            terms = t; rule = "różnice rosną o 1 (+$d, +${d + 1}, +${d + 2}…)"
        }
        3 -> {
            val a = (1..9).random(); val p = (2..6).random(); val m = 2
            val t = mutableListOf(a); for (k in 1 until n) t += if (k % 2 == 1) t.last() + p else t.last() * m
            terms = t; rule = "na zmianę + $p i × $m"
        }
        4 -> {
            val a = (1..5).random(); val b = (1..6).random()
            val t = mutableListOf(a, b); while (t.size < n) t += t[t.size - 1] + t[t.size - 2]
            terms = t; rule = "każda liczba to suma dwóch poprzednich"
        }
        5 -> {
            val c = (0..5).random()
            val s = (1..4).random()
            terms = List(n) { (it + s) * (it + s) + c }; rule = "kwadraty kolejnych liczb" + if (c > 0) " + $c" else ""
        }
        else -> {
            val a = (1..6).random()
            val t = mutableListOf(a); for (k in 1 until n) t += t.last() * 2 + 1
            terms = t; rule = "× 2 i + 1"
        }
    }
    val missing = if (level >= 3 && Random.nextBoolean()) (2..n - 2).random() else n - 1
    return NumberSeries(terms.mapIndexed { i, v -> if (i == missing) null else v }, terms[missing], rule)
}

// ===========================================================================
// Mini sudoku (4×4 i 6×6) z jednoznacznym rozwiązaniem
// ===========================================================================

/** Rozmiar n = boxRows × boxCols; 4 = 2×2, 6 = 2×3. */
data class Sudoku(val n: Int, val boxRows: Int, val boxCols: Int, val solution: List<Int>, val givens: List<Int>) {
    fun isGiven(i: Int) = givens[i] != 0
}

fun generateSudoku(n: Int): Sudoku {
    val br = 2
    val bc = n / 2
    // wzór bazowy + przetasowania cyfr, wierszy w pasach, kolumn w stosach
    val digits = (1..n).shuffled()
    val rowOrder = (0 until n / br).shuffled().flatMap { band -> (0 until br).shuffled().map { band * br + it } }
    val colOrder = (0 until n / bc).shuffled().flatMap { stack -> (0 until bc).shuffled().map { stack * bc + it } }
    val solution = MutableList(n * n) { 0 }
    for (r in 0 until n) for (c in 0 until n) {
        val rr = rowOrder[r]
        val cc = colOrder[c]
        val base = (bc * (rr % br) + rr / br + cc) % n
        solution[r * n + c] = digits[base]
    }
    val puzzle = solution.toMutableList()
    val target = if (n == 4) 6 else 14
    for (idx in (0 until n * n).shuffled()) {
        if (puzzle.count { it != 0 } <= target) break
        val keep = puzzle[idx]
        puzzle[idx] = 0
        if (countSolutions(puzzle, n, br, bc, 2) != 1) puzzle[idx] = keep
    }
    return Sudoku(n, br, bc, solution, puzzle)
}

fun sudokuConflicts(cells: List<Int>, n: Int, br: Int, bc: Int): Set<Int> {
    val bad = mutableSetOf<Int>()
    for (i in cells.indices) {
        val v = cells[i]
        if (v == 0) continue
        val r = i / n
        val c = i % n
        for (j in cells.indices) {
            if (j == i || cells[j] != v) continue
            val r2 = j / n
            val c2 = j % n
            if (r == r2 || c == c2 || (r / br == r2 / br && c / bc == c2 / bc)) bad += i
        }
    }
    return bad
}

private fun countSolutions(cells: MutableList<Int>, n: Int, br: Int, bc: Int, limit: Int): Int {
    val idx = cells.indexOf(0)
    if (idx < 0) return 1
    var count = 0
    val r = idx / n
    val c = idx % n
    for (v in 1..n) {
        var ok = true
        for (k in 0 until n) {
            if (cells[r * n + k] == v || cells[k * n + c] == v) { ok = false; break }
        }
        if (ok) {
            val r0 = r / br * br
            val c0 = c / bc * bc
            loop@ for (rr in r0 until r0 + br) for (cc in c0 until c0 + bc) if (cells[rr * n + cc] == v) { ok = false; break@loop }
        }
        if (!ok) continue
        cells[idx] = v
        count += countSolutions(cells, n, br, bc, limit - count)
        cells[idx] = 0
        if (count >= limit) break
    }
    return count
}
