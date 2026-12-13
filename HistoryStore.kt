package com.devinefon.roulettepro

import android.content.Context

class HistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("devine_history", Context.MODE_PRIVATE)
    fun load(): List<Int> = prefs.getString("spins", "").orEmpty()
        .split(",").mapNotNull { it.toIntOrNull() }.filter { RouletteMath.isValid(it) }
    fun save(values: List<Int>) {
        prefs.edit().putString("spins", values.joinToString(",")).apply()
    }
}
