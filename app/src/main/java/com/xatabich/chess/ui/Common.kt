package com.xatabich.chess.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val PinkC = Color(0xFFF0678A)
val BgTop = Color(0xFF1A1F2E)
val BgBot = Color(0xFF0B0E15)
val CardC = Color(0xFF1C2233)
val InnerC = Color(0xFF2A3146)
val BorderC = Color(0xFF333C54)
val TextC = Color(0xFFF2F4F8)
val MutedC = Color(0xFF8E96AB)
val GoodC = Color(0xFF7CE38B)
val BadC = Color(0xFFFF7B7B)

val AppColors = darkColorScheme(
    primary = PinkC,
    onPrimary = Color(0xFF1A1020),
    background = BgTop,
    onBackground = TextC,
    surface = CardC,
    onSurface = TextC,
    surfaceVariant = InnerC,
    onSurfaceVariant = MutedC,
    outline = BorderC
)

data class Look(val board: BoardTheme, val piece: PieceStyle)

object LookStore {
    private const val FILE = "look_v3"

    fun load(context: Context): Look {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val b = BOARD_THEMES.firstOrNull { it.name == p.getString("board", null) } ?: BOARD_THEMES[0]
        val s = PIECE_STYLES.firstOrNull { it.name == p.getString("piece", null) } ?: PIECE_STYLES[0]
        return Look(b, s)
    }

    fun save(context: Context, look: Look) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString("board", look.board.name)
            .putString("piece", look.piece.name)
            .apply()
    }
}

@Composable
fun MiniBoard(t: BoardTheme) {
    Column(
        Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(t.frame)
            .padding(3.dp)
    ) {
        for (r in 0 until 2) {
            Row(Modifier.weight(1f).fillMaxWidth()) {
                for (c in 0 until 2) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if ((r + c) % 2 == 0) t.light else t.dark)
                    )
                }
            }
        }
    }
}
