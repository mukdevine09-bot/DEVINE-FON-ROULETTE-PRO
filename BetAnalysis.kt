package com.devinefon.roulettepro

data class OutcomeStat(val label: String, val hits: Int, val covered: Int, val total: Int) {
    val rate: Double get() = if (total == 0) 0.0 else hits * 100.0 / total
}

data class BacktestReport(val tested: Int, val hits: Int) {
    val rate: Double get() = if (tested == 0) 0.0 else hits * 100.0 / tested
}

object BetAnalysis {
    private val wheel = listOf(0,32,15,19,4,21,2,25,17,34,6,27,13,36,11,30,8,23,10,5,24,16,33,1,20,14,31,9,22,18,29,7,28,12,35,3,26)
    private fun stat(label: String, covered: Set<Int>, history: List<Int>) = OutcomeStat(label, history.count { it in covered }, covered.size, history.size)
    private fun combinations(values: List<Int>, size: Int): List<List<Int>> {
        if (size == 0) return listOf(emptyList())
        if (values.size < size) return emptyList()
        val out = mutableListOf<List<Int>>()
        for (i in 0..values.size-size) for (tail in combinations(values.drop(i+1), size-1)) out.add(listOf(values[i]) + tail)
        return out
    }
    fun outside(history: List<Int>): List<OutcomeStat> {
        val groups = listOf(
            "RED" to (1..36).filter { RouletteMath.color(it)=="RED" }.toSet(),
            "BLACK" to (1..36).filter { RouletteMath.color(it)=="BLACK" }.toSet(),
            "ODD" to (1..36).filter { it%2==1 }.toSet(),
            "EVEN" to (1..36).filter { it%2==0 }.toSet(),
            "LOW 1–18" to (1..18).toSet(), "HIGH 19–36" to (19..36).toSet(),
            "DOZEN 1" to (1..12).toSet(), "DOZEN 2" to (13..24).toSet(), "DOZEN 3" to (25..36).toSet(),
            "COLUMN 1" to (1..36).filter { (it-1)%3==0 }.toSet(),
            "COLUMN 2" to (1..36).filter { (it-1)%3==1 }.toSet(),
            "COLUMN 3" to (1..36).filter { (it-1)%3==2 }.toSet()
        )
        return groups.map { stat(it.first, it.second, history) } + stat("ZERO", setOf(0), history)
    }
    fun inside(history: List<Int>, size: Int, limit: Int = 5): List<OutcomeStat> {
        val sets = when(size) {
            1 -> (0..36).map { setOf(it) }
            2 -> buildList {
                for (n in 1..36) {
                    if (n%3 != 0) add(setOf(n,n+1))
                    if (n<=33) add(setOf(n,n+3))
                }
                add(setOf(0,1)); add(setOf(0,2)); add(setOf(0,3))
            }
            3 -> (0..11).map { r -> setOf(r*3+1,r*3+2,r*3+3) }
            4 -> (0..10).flatMap { r -> (0..1).map { c -> val n=r*3+c+1; setOf(n,n+1,n+3,n+4) } }
            6 -> (0..10).map { r -> setOf(r*3+1,r*3+2,r*3+3,(r+1)*3+1,(r+1)*3+2,(r+1)*3+3) }
            else -> emptyList()
        }
        val name = when(size) { 1->"STRAIGHT"; 2->"SPLIT"; 3->"STREET"; 4->"CORNER"; else->"SIX LINE" }
        return sets.map { stat("$name ${it.sorted().joinToString("-")}", it, history) }
            .sortedWith(compareByDescending<OutcomeStat>{it.hits}.thenBy{it.label}).take(limit)
    }
    fun topNumbers(history: List<Int>, limit: Int): List<OutcomeStat> = (0..36)
        .map { n -> stat("NUMBER $n", setOf(n), history) }
        .sortedWith(compareByDescending<OutcomeStat>{it.hits}.thenBy{it.label}).take(limit)
    fun neighbors(history: List<Int>): List<Int> = history.lastOrNull()?.let { RouletteMath.wheelNeighbors(it,2) } ?: emptyList()
    fun wheelOrder() = wheel

    // Descriptive candidate rankings from the entered history. These are not
    // probabilities of the next independent spin and must not be presented as guarantees.
    fun rankedOutside(history: List<Int>): List<OutcomeStat> = outside(history)
        .filter { it.label != "ZERO" }
        .sortedWith(compareByDescending<OutcomeStat> { it.rate }.thenByDescending { it.hits }.thenBy { it.label })

    fun candidateNumbers(history: List<Int>, limit: Int): List<OutcomeStat> = topNumbers(history, limit)

    fun baselineFor(label: String): String = when {
        label.startsWith("RED") || label.startsWith("BLACK") || label.startsWith("ODD") || label.startsWith("EVEN") || label.startsWith("LOW") || label.startsWith("HIGH") -> "18/37 = 48.65% theoretical coverage"
        label.startsWith("DOZEN") || label.startsWith("COLUMN") -> "12/37 = 32.43% theoretical coverage"
        label.startsWith("ZERO") -> "1/37 = 2.70% theoretical coverage"
        else -> "Coverage depends on the selected bet"
    }

    // Strict chronological walk-forward baseline: each test spin is ranked using only prior spins.
    fun backtestTopNumbers(history: List<Int>, topK: Int = 5, lookback: Int = 20): BacktestReport {
        if (history.size <= lookback || topK <= 0) return BacktestReport(0, 0)
        var tested = 0
        var hits = 0
        for (index in lookback until history.size) {
            val prior = history.subList(index - lookback, index)
            val selected = (0..36).map { n -> n to prior.count { it == n } }
                .sortedWith(compareByDescending<Pair<Int, Int>> { it.second }.thenBy { it.first })
                .take(topK).map { it.first }.toSet()
            tested++
            if (history[index] in selected) hits++
        }
        return BacktestReport(tested, hits)
    }
}
