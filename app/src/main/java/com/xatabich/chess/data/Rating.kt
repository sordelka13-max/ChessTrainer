package com.xatabich.chess.data

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

const val CHESS_USER = "xatabich01"

enum class Mode(val statKey: String, val timeClass: String, val title: String) {
    RAPID("chess_rapid", "rapid", "Рапид"),
    BLITZ("chess_blitz", "blitz", "Блиц"),
    BULLET("chess_bullet", "bullet", "Пуля")
}

data class ModeState(val rating: Int?, val delta: Int, val games: Int)

fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun startOfTodayMillis(): Long {
    val c = Calendar.getInstance()
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
}

class RatingRepository(context: Context) {
    private val prefs = context.getSharedPreferences("ratings", Context.MODE_PRIVATE)

    fun lastUpdated(): String = prefs.getString("updated", "") ?: ""

    fun states(): Map<Mode, ModeState> {
        val sameDay = prefs.getString("day", "") == todayKey()
        return Mode.values().associateWith { m ->
            val last = if (prefs.contains("last_${m.name}")) prefs.getInt("last_${m.name}", 0) else null
            val base = if (prefs.contains("base_${m.name}")) prefs.getInt("base_${m.name}", 0) else null
            val delta = if (last != null && base != null) last - base else 0
            val games = if (sameDay) prefs.getInt("games_${m.name}", 0) else 0
            ModeState(last, delta, games)
        }
    }

    fun refresh(): Boolean {
        return try {
            val stats = JSONObject(httpGet("https://api.chess.com/pub/player/$CHESS_USER/stats"))
            val today = todayKey()
            val newDay = prefs.getString("day", "") != today
            val games = countGamesToday()
            val ed = prefs.edit()
            for (m in Mode.values()) {
                val rating = stats.optJSONObject(m.statKey)?.optJSONObject("last")?.optInt("rating", -1) ?: -1
                if (rating > 0) {
                    ed.putInt("last_${m.name}", rating)
                    if (newDay || !prefs.contains("base_${m.name}")) ed.putInt("base_${m.name}", rating)
                }
                ed.putInt("games_${m.name}", games[m] ?: 0)
            }
            ed.putString("day", today)
            ed.putString("updated", SimpleDateFormat("HH:mm", Locale.US).format(Date()))
            ed.apply()
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun countGamesToday(): Map<Mode, Int> {
        val counts = mutableMapOf<Mode, Int>()
        try {
            val cal = Calendar.getInstance()
            val months = mutableListOf(cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1))
            if (cal.get(Calendar.DAY_OF_MONTH) == 1) {
                cal.add(Calendar.MONTH, -1)
                months.add(cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1))
            }
            val start = startOfTodayMillis() / 1000
            for ((y, mo) in months) {
                val url = "https://api.chess.com/pub/player/$CHESS_USER/games/$y/${"%02d".format(mo)}"
                val arr = JSONObject(httpGet(url)).optJSONArray("games") ?: continue
                for (i in 0 until arr.length()) {
                    val g = arr.getJSONObject(i)
                    if (g.optLong("end_time", 0) >= start) {
                        val tc = g.optString("time_class")
                        Mode.values().firstOrNull { it.timeClass == tc }?.let {
                            counts[it] = (counts[it] ?: 0) + 1
                        }
                    }
                }
            }
        } catch (e: Exception) {
        }
        return counts
    }

    private fun httpGet(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10000
        conn.readTimeout = 10000
        conn.setRequestProperty("User-Agent", "ChessTrainer/1.0")
        try {
            if (conn.responseCode != 200) throw IllegalStateException("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
