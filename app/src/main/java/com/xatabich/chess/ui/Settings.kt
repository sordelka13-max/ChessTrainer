package com.xatabich.chess.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xatabich.chess.chess.Piece
import com.xatabich.chess.chess.PieceType
import com.xatabich.chess.chess.Side
import com.xatabich.chess.widget.WidgetScheduler

@Composable
fun SettingsScreen(look: Look, onLook: (Look) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current

    ScreenBg {
        TopBar(title = "Вид", sub = "ТЕМЫ И ФИГУРЫ", onBack = onBack)

        GlassCard {
            Eyebrow("Тема доски")
            Spacer(Modifier.height(8.dp))
            BOARD_THEMES.forEach { t ->
                ChoiceRow(
                    selected = t.name == look.board.name,
                    onClick = { onLook(Look(t, look.piece)) }
                ) {
                    MiniBoard(t)
                    Spacer(Modifier.width(12.dp))
                    Text(t.name, color = TextC, fontSize = 15.sp, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(12.dp))

        GlassCard {
            Eyebrow("Стиль фигур")
            Spacer(Modifier.height(8.dp))
            PIECE_STYLES.forEach { s ->
                ChoiceRow(
                    selected = s.name == look.piece.name,
                    onClick = { onLook(Look(look.board, s)) }
                ) {
                    Text(s.name, color = TextC, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    PieceGlyph(Piece(Side.WHITE, PieceType.KING), s, 26.sp)
                    Spacer(Modifier.width(6.dp))
                    PieceGlyph(Piece(Side.BLACK, PieceType.QUEEN), s, 26.sp)
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(12.dp))

        GlassCard {
            Eyebrow("Виджет")
            Spacer(Modifier.height(6.dp))
            Text(
                "Добавить: пустое место на экране → Виджеты → Chess Trainer → размер 4×2.",
                color = MutedC,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Spacer(Modifier.height(10.dp))
            SmallBtn(
                "Обновить рейтинг сейчас",
                { WidgetScheduler.refreshNow(ctx) },
                filled = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ChoiceRow(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) InnerC else Color.Transparent)
            .border(1.dp, if (selected) PinkC else BorderC, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
        Spacer(Modifier.width(10.dp))
        Text(
            if (selected) "✓" else " ",
            color = PinkC,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}
