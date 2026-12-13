package com.devinefon.roulettepro

data class FonGroupStat(val name: String, val numbers: List<Int>, val hits: Int, val recentHits: Int, val total: Int) {
    val rate: Double get() = if (total == 0) 0.0 else hits * 100.0 / total
}

data class FonPatternResult(
    val name: String,
    val groupName: String,
    val status: String,
    val detail: String
)

object FonAnalysis {
    // Provisional working groups carried forward from the current v14 source.
    // These are not independently verified against the lesson videos.
    val groups = listOf(
        "BASE 1" to listOf(1, 6, 10, 15, 29, 33),
        "BASE 2" to listOf(2, 7, 11, 16, 20, 25, 24, 29, 34),
        "BASE 3" to listOf(3, 8, 12, 18, 21, 26, 30, 35),
        "REAL FACE 11" to listOf(11, 16, 24, 29),
        "BASE 12" to listOf(12, 21, 26, 17),
        "NUMBER 5 / ZERO" to listOf(5, 0, 10, 14),
        "BRACKET EXAMPLE" to listOf(5, 12, 22, 10)
    )

    val patternChecklist = listOf(
        "REPEATING RUN", "ONE-CUT REPEAT", "BRACKET",
        "BRACKET VARIATION", "FALSE BREAK / RE-CLOSE",
        "BREAKOUT", "ALTERNATING COMBINATION"
    )

    fun groupStats(history: List<Int>): List<FonGroupStat> = groups.map { (name, numbers) ->
        FonGroupStat(name, numbers, history.count { it in numbers },
            history.takeLast(12).count { it in numbers }, history.size)
    }.sortedWith(compareByDescending<FonGroupStat> { it.recentHits }
        .thenByDescending { it.hits }.thenBy { it.name })

    // Pattern rules below are explicitly provisional, model-defined interpretations
    // of the named pattern types, not certified rules from the unavailable lessons.
    fun detectPatterns(history: List<Int>): List<FonPatternResult> {
        if (history.isEmpty()) return emptyList()
        val recent = history.takeLast(8)
        val out = mutableListOf<FonPatternResult>()
        groups.forEach { (groupName, nums) ->
            val flags = recent.map { it in nums }
            fun add(name: String, condition: Boolean, detail: String) {
                if (condition) out.add(FonPatternResult(name, groupName, "DETECTED", detail))
            }
            add("REPEATING RUN", flags.takeLast(2).size == 2 && flags.takeLast(2).all { it },
                "Two consecutive recent results landed in this group.")
            add("ONE-CUT REPEAT", flags.size >= 3 && flags.takeLast(3) == listOf(true, false, true),
                "Group hit, one result outside, then group hit.")
            add("BRACKET", flags.size >= 3 && flags.takeLast(3) == listOf(true, false, true),
                "A hit is bracketed by another hit with one intervening result.")
            add("BRACKET VARIATION", flags.size >= 4 && flags.takeLast(4) == listOf(true, false, false, true),
                "Group hit, two results outside, then group hit.")
            add("FALSE BREAK / RE-CLOSE", flags.size >= 3 && flags.takeLast(3) == listOf(true, false, true),
                "A one-result break was followed by a return to the group.")
            add("BREAKOUT", flags.size >= 4 && flags.takeLast(4) == listOf(false, false, false, true),
                "A group result followed at least three recent results outside it.")
            add("ALTERNATING COMBINATION", flags.size >= 4 &&
                (flags.takeLast(4) == listOf(true, false, true, false) ||
                 flags.takeLast(4) == listOf(false, true, false, true)),
                "Membership alternated inside/outside this group over four results.")
        }
        return out.distinctBy { it.name to it.groupName }
            .sortedWith(compareBy<FonPatternResult> { it.name }.thenBy { it.groupName })
    }

    // Always return all seven named checks so the dashboard never hides a category.
    // A category is DETECTED only when the provisional detector has a matching result.
    fun patternChecklistStatus(history: List<Int>): List<Pair<String, List<String>>> {
        val detected = detectPatterns(history).groupBy { it.name }
        return patternChecklist.map { name ->
            name to (detected[name]?.map { it.groupName }?.distinct().orEmpty())
        }
    }

    // Straight-up candidates only: each selected pocket is a separate straight bet.
    // Ranking is by historical frequency in the supplied sample, not a forecast.
    fun straightCandidates(history: List<Int>, count: Int): List<OutcomeStat> {
        val allowed = setOf(1, 3, 4, 5, 6)
        if (count !in allowed) return emptyList()
        return (0..36).map { n ->
            OutcomeStat("STRAIGHT $n", history.count { it == n }, 1, history.size)
        }.sortedWith(compareByDescending<OutcomeStat> { it.hits }.thenBy { it.label.removePrefix("STRAIGHT ").toInt() })
            .take(count)
    }

    // FON outside view: rank every standard outside bet by observed hits in the
    // recent sample. These are historical frequencies, not next-spin probabilities.
    fun outsidePatternCandidates(history: List<Int>): List<OutcomeStat> {
        val sample = history.takeLast(12)
        val labels = listOf(
            "RED", "BLACK", "ODD", "EVEN", "LOW 1–18", "HIGH 19–36",
            "DOZEN 1", "DOZEN 2", "DOZEN 3", "COLUMN 1", "COLUMN 2", "COLUMN 3"
        )
        val sets = mapOf(
            "RED" to (1..36).filter { RouletteMath.color(it) == "RED" }.toSet(),
            "BLACK" to (1..36).filter { RouletteMath.color(it) == "BLACK" }.toSet(),
            "ODD" to (1..36).filter { it % 2 == 1 }.toSet(),
            "EVEN" to (1..36).filter { it % 2 == 0 }.toSet(),
            "LOW 1–18" to (1..18).toSet(), "HIGH 19–36" to (19..36).toSet(),
            "DOZEN 1" to (1..12).toSet(), "DOZEN 2" to (13..24).toSet(), "DOZEN 3" to (25..36).toSet(),
            "COLUMN 1" to (1..36).filter { (it - 1) % 3 == 0 }.toSet(),
            "COLUMN 2" to (1..36).filter { (it - 1) % 3 == 1 }.toSet(),
            "COLUMN 3" to (1..36).filter { (it - 1) % 3 == 2 }.toSet()
        )
        return labels.map { label ->
            val covered = sets.getValue(label)
            OutcomeStat(label, sample.count { it in covered }, covered.size, sample.size)
        }.sortedWith(compareByDescending<OutcomeStat> { it.hits }.thenBy { it.label })
    }
}
