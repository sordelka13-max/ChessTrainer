package com.xatabich.chess.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xatabich.chess.chess.Board
import com.xatabich.chess.chess.Side
import com.xatabich.chess.data.Opening
import com.xatabich.chess.data.OpeningRepository
import com.xatabich.chess.widget.WidgetScheduler
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF9CCC65),
                    background = Color(0xFF14171F),
                    surface = Color(0xFF1F2533),
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    App()
                }
            }
        }
    }
}

sealed class Screen {
    object Home : Screen()
    object Editor : Screen()
    object Settings : Screen()
    data class Trainer(val opening: Opening) : Screen()
}

data class Look(val board: Int, val piece: Int)

private fun loadLook(ctx: Context): Look {
    val p = ctx.getSharedPreferences("look", Context.MODE_PRIVATE)
    return Look(p.getInt("board", 0), p.getInt("piece", 0))
}

private fun saveLook(ctx: Context, look: Look) {
    ctx.getSharedPreferences("look", Context.MODE_PRIVATE).edit()
        .putInt("board", look.board)
        .putInt("piece", look.piece)
        .apply()
}

private fun sideName(s: Side) = if (s == Side.WHITE) "белых" else "чёрных"

@Composable
fun App() {
    val ctx = LocalContext.current
    val repo = remember { OpeningRepository(ctx) }
    var openings by remember { mutableStateOf(repo.all()) }
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var look by remember { mutableStateOf(loadLook(ctx)) }

    BackHandler(enabled = screen != Screen.Home) { screen = Screen.Home }

    when (val s = screen) {
        Screen.Home -> HomeScreen(
            openings = openings,
            onTrain = { screen = Screen.Trainer(it) },
            onNew = { screen = Screen.Editor },
            onSettings = { screen = Screen.Settings },
            onDelete = { repo.deleteCustom(it); openings = repo.all() }
        )
        Screen.Editor -> EditorScreen(
            look = look,
            repo = repo,
            onDone = { openings = repo.all(); screen = Screen.Home }
        )
        Screen.Settings -> SettingsScreen(
            look = look,
            onLook = { look = it; saveLook(ctx, it) },
            onBack = { screen = Screen.Home }
        )
        is Screen.Trainer -> TrainerScreen(
            op = s.opening,
            look = look,
            onBack = { screen = Screen.Home }
        )
    }
}

@Composable
fun HomeScreen(
    openings: List<Opening>,
    onTrain: (Opening) -> Unit,
    onNew: () -> Unit,
    onSettings: () -> Unit,
    onDelete: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Дебюты",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onSettings) { Text("Вид") }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            openings.groupBy { it.group }.forEach { (group, list) ->
                item {
                    Text(
                        group,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                items(list) { op -> OpeningCard(op, onTrain, onDelete) }
            }
        }
        Button(onClick = onNew, modifier = Modifier.fillMaxWidth()) { Text("+ Новый дебют") }
    }
}

@Composable
fun OpeningCard(op: Opening, onTrain: (Opening) -> Unit, onDelete: (String) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(op.name, style = MaterialTheme.typography.titleSmall)
            Text(
                if (op.side == Side.WHITE) "За белых" else "За чёрных",
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onTrain(op) }) { Text("Тренировать") }
                if (op.custom) {
                    OutlinedButton(onClick = { onDelete(op.id) }) { Text("Удалить") }
                }
            }
        }
    }
}

@Composable
fun TrainerScreen(op: Opening, look: Look, onBack: () -> Unit) {
    val userSide = op.side
    var board by remember { mutableStateOf(Board.start()) }
    var idx by remember { mutableStateOf(0) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var last by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var hint by remember { mutableStateOf<Int?>(null) }
    var message by remember { mutableStateOf("Ходи за ${sideName(userSide)}") }
    val finished = idx >= op.moves.size

    // Ход соперника: делается автоматически по линии дебюта
    LaunchedEffect(board, idx) {
        if (!finished && board.turn != userSide) {
            delay(700)
            val uci = op.moves[idx]
            val nb = board.copy()
            if (nb.play(uci)) {
                last = Board.index(uci.substring(0, 2)) to Board.index(uci.substring(2, 4))
                board = nb
                idx++
            }
        }
    }

    fun restart() {
        board = Board.start()
        idx = 0
        selected = null
        last = null
        hint = null
        message = "Ходи за ${sideName(userSide)}"
    }

    fun tap(i: Int) {
        if (finished || board.turn != userSide) return
        val p = board.sq[i]
        if (p != null && p.side == userSide) {
            selected = i
            return
        }
        val sel = selected ?: return
        selected = null
        val uci = Board.name(sel) + Board.name(i)
        if (op.moves[idx].startsWith(uci)) {
            val nb = board.copy()
            nb.play(op.moves[idx])
            board = nb
            last = sel to i
            hint = null
            idx++
            message = if (idx >= op.moves.size) "Отлично, линия пройдена!" else "Верно"
        } else {
            message = "Не тот ход. Попробуй ещё или нажми «Подсказка»"
        }
    }

    fun showHint() {
        if (finished || board.turn != userSide) return
        val from = op.moves[idx].substring(0, 2)
        hint = Board.index(from)
        message = "Подсказка: ход фигуры с $from"
    }

    Column(
        Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Назад") }
            Text(op.name, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(8.dp))
        ChessBoard(
            board = board,
            flipped = userSide == Side.BLACK,
            theme = BOARD_THEMES[look.board],
            pieceStyle = PIECE_STYLES[look.piece],
            selected = selected,
            last = last,
            hint = hint,
            onSquare = { tap(it) }
        )
        Spacer(Modifier.height(12.dp))
        Text(
            if (finished) "Линия пройдена!" else message,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { showHint() }) { Text("Подсказка") }
            Button(onClick = { restart() }) { Text("Заново") }
        }
    }
}

@Composable
fun EditorScreen(look: Look, repo: OpeningRepository, onDone: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("Мои дебюты") }
    var side by remember { mutableStateOf(Side.WHITE) }
    var moves by remember { mutableStateOf(listOf<String>()) }
    var board by remember { mutableStateOf(Board.start()) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var last by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var error by remember { mutableStateOf("") }

    fun tap(i: Int) {
        val p = board.sq[i]
        if (p != null && p.side == board.turn) {
            selected = i
            return
        }
        val sel = selected ?: return
        selected = null
        val uci = Board.name(sel) + Board.name(i)
        val nb = board.copy()
        if (nb.play(uci)) {
            board = nb
            moves = moves + uci
            last = sel to i
            error = ""
        } else {
            error = "Ход недопустим"
        }
    }

    fun undo() {
        if (moves.isEmpty()) return
        val list = moves.dropLast(1)
        val b = Board.start()
        list.forEach { b.play(it) }
        board = b
        moves = list
        selected = null
        last = null
    }

    fun save() {
        when {
            name.isBlank() -> error = "Введи название"
            moves.isEmpty() -> error = "Сделай хотя бы один ход"
            else -> {
                repo.addCustom(
                    Opening(
                        id = "custom-${System.currentTimeMillis()}",
                        group = group.ifBlank { "Мои дебюты" },
                        name = name.trim(),
                        side = side,
                        moves = moves,
                        custom = true
                    )
                )
                onDone()
            }
        }
    }

    Column(
        Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onDone) { Text("← Назад") }
            Text("Новый дебют", style = MaterialTheme.typography.titleMedium)
        }
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Название") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = group,
            onValueChange = { group = it },
            label = { Text("Группа") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = side == Side.WHITE,
                onClick = { side = Side.WHITE },
                label = { Text("За белых") }
            )
            FilterChip(
                selected = side == Side.BLACK,
                onClick = { side = Side.BLACK },
                label = { Text("За чёрных") }
            )
        }
        Spacer(Modifier.height(8.dp))
        ChessBoard(
            board = board,
            flipped = false,
            theme = BOARD_THEMES[look.board],
            pieceStyle = PIECE_STYLES[look.piece],
            selected = selected,
            last = last,
            hint = null,
            onSquare = { tap(it) }
        )
        Spacer(Modifier.height(8.dp))
        Text(movesText(moves), style = MaterialTheme.typography.bodySmall)
        if (error.isNotEmpty()) {
            Text(error, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { undo() }) { Text("Отменить ход") }
            Button(onClick = { save() }) { Text("Сохранить") }
        }
    }
}

private fun movesText(moves: List<String>): String =
    if (moves.isEmpty()) {
        "Ходов пока нет. Нажми фигуру, затем клетку."
    } else {
        moves.mapIndexed { i, m -> if (i % 2 == 0) "${i / 2 + 1}. $m" else m }.joinToString(" ")
    }

@Composable
fun SettingsScreen(look: Look, onLook: (Look) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Назад") }
            Text("Вид", style = MaterialTheme.typography.titleMedium)
        }
        Text("Тема доски", style = MaterialTheme.typography.titleSmall)
        BOARD_THEMES.forEachIndexed { i, t ->
            OptionRow(
                title = t.name,
                selected = look.board == i,
                onClick = { onLook(look.copy(board = i)) }
            ) {
                ThemePreview(t.light, t.dark)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Фигуры", style = MaterialTheme.typography.titleSmall)
        PIECE_STYLES.forEachIndexed { i, s ->
            OptionRow(
                title = s.name,
                selected = look.piece == i,
                onClick = { onLook(look.copy(piece = i)) }
            ) {
                PiecePreview(s)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("Виджет рейтинга", style = MaterialTheme.typography.titleSmall)
        Text(
            "Добавление: пустое место на рабочем столе → Виджеты → Chess Trainer → Рейтинг (размер 4×2). " +
                "Chess.com обновляется не мгновенно, а Android обновляет виджет не чаще раза в 10 минут.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = { WidgetScheduler.refreshNow(ctx) }) { Text("Обновить рейтинг сейчас") }
    }
}

@Composable
fun OptionRow(title: String, selected: Boolean, onClick: () -> Unit, preview: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(title, modifier = Modifier.weight(1f))
        preview()
    }
}

@Composable
fun ThemePreview(light: Color, dark: Color) {
    Column {
        Row {
            Box(Modifier.size(16.dp).background(light)) {}
            Box(Modifier.size(16.dp).background(dark)) {}
        }
        Row {
            Box(Modifier.size(16.dp).background(dark)) {}
            Box(Modifier.size(16.dp).background(light)) {}
        }
    }
}

@Composable
fun PiecePreview(s: PieceStyle) {
    Row(Modifier.background(Color(0xFF8A93A6)).padding(4.dp)) {
        Text("\u265E\uFE0E", color = s.white, fontSize = 24.sp)
        Text("\u265E\uFE0E", color = s.black, fontSize = 24.sp)
    }
}
