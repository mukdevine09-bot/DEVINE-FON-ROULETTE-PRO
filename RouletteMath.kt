package com.devinefon.roulettepro

object RouletteMath {
    val redNumbers = setOf(1,3,5,7,9,12,14,16,18,19,21,23,25,27,30,32,34,36)
    fun isValid(n: Int) = n in 0..36
    fun color(n: Int): String = when { n == 0 -> "GREEN"; n in redNumbers -> "RED"; else -> "BLACK" }
    fun parity(n: Int): String = when { n == 0 -> "NONE"; n % 2 == 0 -> "EVEN"; else -> "ODD" }
    fun range(n: Int): String = when { n == 0 -> "NONE"; n <= 18 -> "LOW"; else -> "HIGH" }
    fun dozen(n: Int): Int? = when { n == 0 -> null; n <= 12 -> 1; n <= 24 -> 2; else -> 3 }
    fun column(n: Int): Int? = if (n == 0) null else ((n - 1) % 3) + 1
    fun wheelNeighbors(n: Int, radius: Int = 2): List<Int> {
        val wheel = listOf(0,32,15,19,4,21,2,25,17,34,6,27,13,36,11,30,8,23,10,5,24,16,33,1,20,14,31,9,22,18,29,7,28,12,35,3,26)
        val i = wheel.indexOf(n)
        if (i < 0) return emptyList()
        return (-radius..radius).map { wheel[(i + it + wheel.size) % wheel.size] }
    }
    fun straightNetProfit(stake: Double, won: Boolean): Double =
        if (won) stake * 35.0 else -stake
    fun evenMoneyNetProfit(stake: Double, won: Boolean): Double =
        if (won) stake else -stake
    fun dozenNetProfit(stake: Double, won: Boolean): Double =
        if (won) stake * 2.0 else -stake
}
