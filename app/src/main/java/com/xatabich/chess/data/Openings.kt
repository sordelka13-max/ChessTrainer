package com.xatabich.chess.data

import android.content.Context
import com.xatabich.chess.chess.Side
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Opening(
    val id: String,
    val group: String,
    val name: String,
    val side: Side,          // за какой цвет тренируется пользователь
    val moves: List<String>, // ходы в UCI, оба цвета подряд
    val custom: Boolean = false
)

class OpeningRepository(private val context: Context) {
    private val customFile = File(context.filesDir, "custom_openings.json")

    fun all(): List<Opening> = loadBuiltin() + loadCustom()

    private fun loadBuiltin(): List<Opening> {
        val text = context.assets.open("openings.json").bufferedReader().use { it.readText() }
        return parse(JSONArray(text), custom = false)
    }

    private fun loadCustom(): List<Opening> {
        if (!customFile.exists()) return emptyList()
        return try {
            parse(JSONArray(customFile.readText()), custom = true)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun parse(arr: JSONArray, custom: Boolean): List<Opening> {
        val out = mutableListOf<Opening>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val movesArr = o.getJSONArray("moves")
            out += Opening(
                id = o.getString("id"),
                group = o.getString("group"),
                name = o.getString("name"),
                side = if (o.getString("side") == "black") Side.BLACK else Side.WHITE,
                moves = (0 until movesArr.length()).map { movesArr.getString(it) },
                custom = custom
            )
        }
        return out
    }

    fun addCustom(op: Opening) {
        val list = loadCustom().toMutableList()
        list.add(op)
        save(list)
    }

    fun deleteCustom(id: String) {
        save(loadCustom().filter { it.id != id })
    }

    private fun save(list: List<Opening>) {
        val arr = JSONArray()
        for (op in list) {
            arr.put(JSONObject().apply {
                put("id", op.id)
                put("group", op.group)
                put("name", op.name)
                put("side", if (op.side == Side.BLACK) "black" else "white")
                put("moves", JSONArray(op.moves))
            })
        }
        customFile.writeText(arr.toString())
    }
}
