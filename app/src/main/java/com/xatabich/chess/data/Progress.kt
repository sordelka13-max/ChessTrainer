package com.xatabich.chess.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

const val DAILY_GOAL = 3

fun todayIndex(): Int = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7

fun dailyIndex(size: Int): Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % size

class TrainLog(context: Context) {
    private val prefs = context.getSharedPreferences("train_log", Context.MODE_PRIVATE)

    fun doneToday(): Set<String> = prefs.getStringSet("done_${todayKey()}", emptySet()) ?: emptySet()

    fun markDone(openingId: String) {
        val key = "done_${todayKey()}"
        val set = HashSet(prefs.getStringSet(key, emptySet()) ?: emptySet())
        set.add(openingId)
        val days = HashSet(prefs.getStringSet("days", emptySet()) ?: emptySet())
        days.add(todayKey())
        prefs.edit().putStringSet(key, set).putStringSet("days", days).apply()
    }

    fun weekTrained(): List<Boolean> {
        val days = prefs.getStringSet("days", emptySet()) ?: emptySet()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val monday = Calendar.getInstance()
        monday.add(Calendar.DAY_OF_YEAR, -todayIndex())
        return (0..6).map { i ->
            val c = monday.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, i)
            fmt.format(c.time) in days
        }
    }
}
