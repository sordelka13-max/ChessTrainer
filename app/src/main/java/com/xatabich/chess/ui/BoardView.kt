package com.xatabich.chess.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xatabich.chess.chess.Board
import com.xatabich.chess.chess.Piece
import com.xatabich.chess.chess.PieceType
import com.xatabich.chess.chess.Side

val HINT_COLOR = Color(0x88FFD166)

data class BoardTheme(
    val name: String,
    val frame: Color,
    val light: Color,
    val dark: Color,
    val last: Color,
    val selected: Color
)

data class PieceStyle(
    val name: String,
    val white: Color,
    val black: Color,
    val whiteShadow: Color,
    val blackShadow: Color
)

val BOARD_THEMES = listOf(
    BoardTheme("Ночь", Color(0xFF141826), Color(0xFF4A5578), Color(0xFF262E45), Color(0x665B8BFF), Color(0xAAF0678A)),
    BoardTheme("Роза", Color(0xFF3A1F2C), Color(0xFFF6DCE4), Color(0xFFC77D96), Color(0x66FFE066), Color(0xAAF0678A)),
    BoardTheme("Дерево", Color(0xFF3B2414), Color(0xFFEBCFA4), Color(0xFFA56B3B), Color(0x66FFE066), Color(0xAA7CE38B)),
    BoardTheme("Классика", Color(0xFF2B2B2B), Color(0xFFEEEED2), Color(0xFF769656), Color(0x66FFFF66), Color(0xAAF0678A))
)

val PIECE_STYLES = listOf(
    PieceStyle("Классика", Color(0xFFFFFFFF), Color(0xFF1A1A1A), Color(0xAA000000), Color(0x66FFFFFF)),
    PieceStyle("Неон", Color(0xFF7FE8FF), Color(0xFFF0678A), Color(0xFF00C8FF), Color(0xFFFF2D7A)),
    PieceStyle("Янтарь", Color(0xFFFFE08A), Color(0xFF8A4B12), Color(0xAA5A3300), Color(0x66FFD27A))
)

fun pieceGlyph(piece: Piece): String {
    val c = when (piece.type) {
        PieceType.KING -> '\u265A'
        PieceType.QUEEN -> '\u265B'
        PieceType.ROOK -> '\u265C'
        PieceType.BISHOP -> '\u265D'
        PieceType.KNIGHT -> '\u265E'
        PieceType.PAWN -> '\u265F'
    }
    return c.toString() + "\uFE0E"
}

@Composable
fun PieceGlyph(piece: Piece, style: PieceStyle, size: TextUnit) {
    val white = piece.side == Side.WHITE
    Text(
        text = pieceGlyph(piece),
        color = if (white) style.white else style.black,
        fontSize = size,
        style = TextStyle(shadow = Shadow(
            color = if (white) style.whiteShadow else style.blackShadow,
            offset = Offset(1f, 1f),
            blurRadius = 4f
        ))
    )
}

@Composable
fun ChessBoard(
    board: Board,
    flipped: Boolean,
    theme: BoardTheme,
    style: PieceStyle,
    selected: Int?,
    last: Pair<Int, Int>?,
    hint: Int?,
    onSquare: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(theme.frame)
            .padding(6.dp)
    ) {
        for (dr in 0 until 8) {
            Row(Modifier.weight(1f).fillMaxWidth()) {
                for (dc in 0 until 8) {
                    val rank = if (flipped) dr else 7 - dr
                    val file = if (flipped) 7 - dc else dc
                    val i = rank * 8 + file
                    val isLight = (rank + file) % 2 == 1
                    val labelC = if (isLight) theme.dark else theme.light
                    val piece = board.sq[i]

                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if (isLight) theme.light else theme.dark)
                            .clickable { onSquare(i) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (last != null && (i == last.first || i == last.second)) {
                            Box(Modifier.matchParentSize().background(theme.last))
                        }
                        if (selected == i) {
                            Box(Modifier.matchParentSize().background(theme.selected))
                        }
                        if (hint == i) {
                            Box(Modifier.matchParentSize().background(HINT_COLOR))
                        }
                        if (piece != null) {
                            PieceGlyph(piece, style, 26.sp)
                        }
                        if (dc == 0) {
                            Text(
                                (rank + 1).toString(),
                                color = labelC,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.TopStart).padding(2.dp)
                            )
                        }
                        if (dr == 7) {
                            Text(
                                ('a' + file).toString(),
                                color = labelC,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
