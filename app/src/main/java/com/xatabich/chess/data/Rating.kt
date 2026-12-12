package com.xatabich.chess.data

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

const val CHESS_USER = "xatabich01"

enum class Mode(val statKey: String, val timeClass: String, val title: String) {
    RAPID("chess_rapid", "rapid", "Рапид"),
    BLITZ("chess_blitz", "blitz", "Блиц"),
    BULLET("chess_bullet", "bullet", "Пуля")
}

data class ModeState(val rating: Int?, val delta: Int, val games: Int)

class RatingRepository(context: Context) {
    private val prefs = context.getSharedPreferences("ratings", Context.MODE_PRIVATE)

    fun lastUpdated(): String = prefs.getString("updated", "--:--") ?: "--:--"

    fun states(): Map<Mode, ModeState> = Mode.entries.associateWith { m ->
        val last = if (prefs.contains("last_${m.name}")) prefs.getInt("last_${m.name}", 0) else null
        val base = if (prefs.contains("base_${m.name}")) prefs.getInt("base_${m.name}", 0) else null
        val delta = if (last != null && base != null) last - base else 0
        ModeState(last, delta, prefs.getInt("games_${m.name}", 0))
    }

    /** Загружает рейтинги и партии за сегодня. Возвращает false при ошибке сети. */
    fun refresh(): Boolean = try {
        val stats = JSONObject(get("https://api.chess.com/pub/player/$CHESS_USER/stats"))
        val today = LocalDate.now()
        val dayStart = today.atStartOfDay(ZoneId.systemDefault()).toEpochSecond()
        val newDay = prefs.getString("day", "") != today.toString()

        val games = runCatching { fetchGames(today) }.getOrDefault(emptyList()).toMutableList()
        if (today.dayOfMonth == 1) {
            games += runCatching { fetchGames(today.minusMonths(1)) }.getOrDefault(emptyList())
        }

        val ed = prefs.edit()
        for (m in Mode.entries) {
            val rating = stats.optJSONObject(m.statKey)?.optJSONObject("last")
                ?.optInt("rating", 0)?.takeIf { it > 0 }
            if (rating != null) {
                if (newDay) {
                    // База для «+/-»: последний рейтинг, который видели до наступления нового дня
                    val prev = if (prefs.contains("last_${m.name}")) prefs.getInt("last_${m.name}", rating) else rating
                    ed.putInt("base_${m.name}", prev)
                }
                ed.putInt("last_${m.name}", rating)
            }
            val count = games.count {
                it.optString("time_class") == m.timeClass && it.optLong("end_time") >= dayStart
            }
            ed.putInt("games_${m.name}", count)
        }
        ed.putString("day", today.toString())
        ed.putString("updated", LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")))
        ed.apply()
        true
    } catch (e: Exception) {
        false
    }

    private fun fetchGames(month: LocalDate): List<JSONObject> {
        val url = "https://api.chess.com/pub/player/$CHESS_USER/games/%d/%02d"
            .format(month.year, month.monthValue)
        val arr = JSONObject(get(url)).optJSONArray("games") ?: return emptyList()
        return (0 until arr.length()).map { arr.getJSONObject(it) }
    }

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.setRequestProperty("User-Agent", "ChessTrainer/1.0")
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            if (conn.responseCode != 200) throw IllegalStateException("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
