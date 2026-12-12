package com.xatabich.chess.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.xatabich.chess.chess.Board
import com.xatabich.chess.chess.PieceType
import com.xatabich.chess.chess.Side

data class BoardTheme(val name: String, val light: Color, val dark: Color, val last: Color, val selected: Color)

data class PieceStyle(val name: String, val white: Color, val black: Color)

val BOARD_THEMES = listOf(
    BoardTheme("Зелёная", Color(0xFFEEEED2), Color(0xFF769656), Color(0x80F6F669), Color(0x80FF8C42)),
    BoardTheme("Дерево", Color(0xFFF0D9B5), Color(0xFFB58863), Color(0x80CDD26A), Color(0x80FF8C42)),
    BoardTheme("Синяя", Color(0xFFDEE3E6), Color(0xFF8CA2AD), Color(0x80B7D3F0), Color(0x80FFB300)),
    BoardTheme("Ночная", Color(0xFF4A4F5C), Color(0xFF2B2F3A), Color(0x809CCC65), Color(0x80FFB300))
)

val PIECE_STYLES = listOf(
    PieceStyle("Классика", Color(0xFFFFFFFF), Color(0xFF1A1A1A)),
    PieceStyle("Янтарь", Color(0xFFFFD27F), Color(0xFF6B3E12)),
    PieceStyle("Неон", Color(0xFF7CFFF5), Color(0xFFFF4FD8))
)

private val HINT_COLOR = Color(0x6600B0FF)

private fun glyph(t: PieceType): String = when (t) {
    PieceType.KING -> "\u265A"
    PieceType.QUEEN -> "\u265B"
    PieceType.ROOK -> "\u265C"
    PieceType.BISHOP -> "\u265D"
    PieceType.KNIGHT -> "\u265E"
    PieceType.PAWN -> "\u265F"
}

@Composable
fun ChessBoard(
    board: Board,
    flipped: Boolean,
    theme: BoardTheme,
    pieceStyle: PieceStyle,
    selected: Int?,
    last: Pair<Int, Int>?,
    hint: Int?,
    onSquare: (Int) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f)) {
        val cell = maxWidth / 8
        Column {
            for (row in 0 until 8) {
                Row {
                    for (col in 0 until 8) {
                        val rank = if (flipped) row else 7 - row
                        val file = if (flipped) 7 - col else col
                        val idx = rank * 8 + file
                        val light = (file + rank) % 2 == 1
                        val bg = when {
                            idx == selected -> theme.selected
                            idx == hint -> HINT_COLOR
                            last != null && (idx == last.first || idx == last.second) -> theme.last
                            light -> theme.light
                            else -> theme.dark
                        }
                        Box(
                            Modifier.size(cell).background(bg).clickable { onSquare(idx) },
                            contentAlignment = Alignment.Center
                        ) {
                            val p = board.sq[idx]
                            if (p != null) {
                                Text(
                                    text = glyph(p.type) + "\uFE0E",
                                    color = if (p.side == Side.WHITE) pieceStyle.white else pieceStyle.black,
                                    fontSize = (cell.value * 0.8f).sp,
                                    style = TextStyle(
                                        shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(2f, 2f), 4f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
