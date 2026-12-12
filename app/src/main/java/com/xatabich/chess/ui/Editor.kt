package com.xatabich.chess.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xatabich.chess.chess.Board
import com.xatabich.chess.chess.Side
import com.xatabich.chess.data.Opening
import com.xatabich.chess.data.OpeningRepository
import com.xatabich.chess.widget.WidgetRenderer

@Composable
fun EditorScreen(look: Look, onSaved: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("Мои дебюты") }
    var side by remember { mutableStateOf(Side.WHITE) }
    var moves by remember { mutableStateOf(listOf<String>()) }
    var board by remember { mutableStateOf(Board.start()) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var last by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var error by remember { mutableStateOf("") }

    fun rebuild(list: List<String>) {
        val b = Board.start()
        list.forEach { b.play(it) }
        board = b
        moves = list
        selected = null
        last = list.lastOrNull()?.let { u ->
            Board.index(u.substring(0, 2)) to Board.index(u.substring(2, 4))
        }
    }

    fun clickSquare(i: Int) {
        error = ""
        val p = board.sq[i]
        if (p != null && p.side == board.turn) {
            selected = i
            return
        }
        val sel = selected ?: return
        val uci = Board.name(sel) + Board.name(i)
        val trial = board.copy()
        if (!trial.play(uci)) {
            error = "Такой ход недопустим."
            selected = null
            return
        }
        rebuild(moves + uci)
    }

    fun undo() {
        error = ""
        if (moves.isNotEmpty()) rebuild(moves.dropLast(1))
    }

    fun save() {
        error = ""
        if (name.isBlank()) {
            error = "Введите название"
            return
        }
        if (moves.isEmpty()) {
            error = "Сделайте хотя бы один ход"
            return
        }
        val op = Opening(
            id = "custom-${System.currentTimeMillis()}",
            group = group.ifBlank { "Мои дебюты" },
            name = name.trim(),
            side = side,
            moves = moves,
            custom = true
        )
        OpeningRepository(ctx).addCustom(op)
        WidgetRenderer.renderAll(ctx)
        onSaved()
    }

    ScreenBg {
        TopBar(title = "Новый дебют", sub = "РЕДАКТОР", onBack = onBack)
        GlassCard {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Название") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = group,
                onValueChange = { group = it },
                label = { Text("Группа") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Eyebrow("Цвет")
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipBtn("За белых", side == Side.WHITE, { if (moves.isEmpty()) side = Side.WHITE })
                ChipBtn("За чёрных", side == Side.BLACK, { if (moves.isEmpty()) side = Side.BLACK })
            }
            if (moves.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text("Цвет меняется только до первого хода.", color = MutedC, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        ChessBoard(
            board = board,
            flipped = side == Side.BLACK,
            theme = look.board,
            style = look.piece,
            selected = selected,
            last = last,
            hint = null,
            onSquare = { clickSquare(it) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Ход: " + (if (board.turn == Side.WHITE) "белых" else "чёрных"),
            color = MutedC,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(10.dp))
        GlassCard {
            Eyebrow("Ходы · ${moves.size}")
            Spacer(Modifier.height(6.dp))
            Text(
                if (moves.isEmpty()) "Пока нет ходов" else "",
                color = MutedC,
                fontSize = 13.sp
            )
            if (moves.isNotEmpty()) {
                Text(lineText(moves, moves.size), fontSize = 13.sp, color = MutedC, lineHeight = 20.sp)
            }
            if (error.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(error, color = BadC, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallBtn("Отменить ход", { undo() }, modifier = Modifier.weight(1f))
            SmallBtn("Сохранить", { save() }, filled = true, modifier = Modifier.weight(1f))
        }
    }
}
