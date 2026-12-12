package com.xatabich.chess.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xatabich.chess.chess.Board
import com.xatabich.chess.chess.Side
import com.xatabich.chess.data.DAILY_GOAL
import com.xatabich.chess.data.Opening
import com.xatabich.chess.data.TrainLog
import com.xatabich.chess.data.dailyIndex
import com.xatabich.chess.data.todayIndex
import com.xatabich.chess.widget.WidgetRenderer
import kotlinx.coroutines.delay

private const val FINISH_TEXT = "Линия пройдена! Можно начать заново."

internal fun sideTxt(s: Side): String = if (s == Side.WHITE) "За белых" else "За чёрных"

internal fun prettyMove(u: String): String = u.substring(0, 2) + "–" + u.substring(2, 4)

internal fun lineText(moves: List<String>, done: Int): AnnotatedString = buildAnnotatedString {
    moves.forEachIndexed { i, m ->
        if (i > 0) append("  ")
        if (i % 2 == 0) append("${i / 2 + 1}. ")
        val passed = i < done
        withStyle(
            SpanStyle(
                color = if (passed) PinkC else MutedC,
                fontWeight = if (passed) FontWeight.Bold else FontWeight.Normal
            )
        ) {
            append(prettyMove(m))
        }
    }
}

private fun fromUci(u: String): Pair<Int, Int> =
    Board.index(u.substring(0, 2)) to Board.index(u.substring(2, 4))

@Composable
internal fun ScreenBg(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgBot)))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState()),
        content = content
    )
}

@Composable
internal fun TopBar(
    title: String,
    sub: String,
    onBack: (() -> Unit)?,
    right: @Composable () -> Unit = {}
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            SmallBtn("←", onBack)
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = PinkC, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(sub, color = MutedC, fontSize = 11.sp, letterSpacing = 1.5.sp)
        }
        right()
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
internal fun SmallBtn(
    text: String,
    onClick: () -> Unit,
    filled: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (filled) PinkC else InnerC)
            .border(1.dp, BorderC, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (filled) Color(0xFF1A1020) else TextC,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardC)
            .border(1.dp, BorderC, RoundedCornerShape(18.dp))
            .padding(14.dp),
        content = content
    )
}

@Composable
internal fun Eyebrow(text: String) {
    Text(
        text.uppercase(),
        color = MutedC,
        fontSize = 10.sp,
        letterSpacing = 2.sp,
        fontWeight = FontWeight.Medium
    )
}

@Composable
internal fun ChipBtn(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) PinkC else InnerC)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (selected) Color(0xFF1A1020) else TextC,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun HomeScreen(
    ops: List<Opening>,
    onTrain: (String) -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    onDelete: (String) -> Unit
) {
    val ctx = LocalContext.current
    val log = remember { TrainLog(ctx) }
    val done = log.doneToday()
    val week = log.weekTrained()
    val today = todayIndex()
    val daily = if (ops.isEmpty()) null else ops[dailyIndex(ops.size)]

    ScreenBg {
        TopBar(
            title = "✦ CHESS TRAINER ✦",
            sub = "ДЕБЮТЫ · ТРЕНИРОВКА",
            onBack = null,
            right = { SmallBtn("Вид", onSettings) }
        )
        DailyCard(daily, onTrain)
        Spacer(Modifier.height(10.dp))
        WeekStrip(week, today)
        Spacer(Modifier.height(10.dp))
        GoalBar(done.size)
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(PinkC)
                .clickable(onClick = onAdd)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("+ Новый дебют", color = Color(0xFF1A1020), fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        if (ops.isEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("Пока нет дебютов. Добавьте свой.", color = MutedC, fontSize = 13.sp)
        }
        ops.groupBy { it.group }.forEach { (group, list) ->
            Spacer(Modifier.height(14.dp))
            Eyebrow(group)
            Spacer(Modifier.height(6.dp))
            list.forEachIndexed { i, op ->
                OpeningCard(i + 1, op, op.id in done, onTrain, onDelete)
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun DailyCard(daily: Opening?, onTrain: (String) -> Unit) {
    GlassCard {
        Text("ДЕБЮТ ДНЯ", color = PinkC, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(daily?.name ?: "Добавьте дебют", color = TextC, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        if (daily != null) {
            Text(sideTxt(daily.side) + " · ходов: " + daily.moves.size, color = MutedC, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            SmallBtn("▶ Тренировать", { onTrain(daily.id) }, filled = true, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun WeekStrip(week: List<Boolean>, today: Int) {
    val names = listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        names.forEachIndexed { i, n ->
            val isToday = i == today
            val trained = week.getOrElse(i) { false }
            val dot = when {
                !trained -> Color.Transparent
                isToday -> Color(0xFF1A1020)
                else -> PinkC
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isToday) PinkC else CardC)
                    .border(1.dp, BorderC, RoundedCornerShape(12.dp))
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    n,
                    color = if (isToday) Color(0xFF1A1020) else MutedC,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Box(Modifier.size(6.dp).clip(CircleShape).background(dot))
            }
        }
    }
}

@Composable
private fun GoalBar(done: Int) {
    val pct = (done * 100 / DAILY_GOAL).coerceAtMost(100)
    GlassCard {
        Text(
            "ВЫПОЛНЕНО ${done.coerceAtMost(DAILY_GOAL)}/$DAILY_GOAL · $pct%",
            color = TextC,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(InnerC)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(pct / 100f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(PinkC)
            )
        }
    }
}

@Composable
private fun OpeningCard(num: Int, op: Opening, done: Boolean, onTrain: (String) -> Unit, onDelete: (String) -> Unit) {
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(num.toString().padStart(2, '0'), color = PinkC, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(op.name, color = TextC, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                val extra = (if (op.custom) " · своя линия" else "") + (if (done) " · пройдено ✓" else "")
                Text(sideTxt(op.side) + extra, color = if (done) GoodC else MutedC, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallBtn("▶ Тренировать", { onTrain(op.id) }, filled = true)
            if (op.custom) SmallBtn("Удалить", { onDelete(op.id) })
        }
    }
}

private data class Game(
    val board: Board,
    val idx: Int,
    val selected: Int? = null,
    val last: Pair<Int, Int>? = null,
    val hint: Int? = null,
    val status: String = "",
    val finished: Boolean = false
)

@Composable
fun TrainerScreen(op: Opening, look: Look, onDelete: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val me = op.side
    var version by remember(op.id) { mutableStateOf(0) }
    var g by remember(op.id, version) { mutableStateOf(Game(Board.start(), 0)) }

    // Ход соперника
    LaunchedEffect(op.id, version, g.idx) {
        val cur = g
        if (!cur.finished && cur.idx < op.moves.size && cur.board.turn != me) {
            delay(700)
            val uci = op.moves[cur.idx]
            val nb = cur.board.copy()
            if (nb.play(uci)) {
                val ni = cur.idx + 1
                val end = ni >= op.moves.size
                g = Game(nb, ni, null, fromUci(uci), null, if (end) FINISH_TEXT else "Ваш ход", end)
                if (end) {
                    TrainLog(ctx).markDone(op.id)
                    WidgetRenderer.renderAll(ctx)
                }
            } else {
                g = cur.copy(status = "Ошибка в линии дебюта.")
            }
        }
    }

    fun clickSquare(i: Int) {
        val cur = g
        if (cur.finished || cur.board.turn != me) return
        val p = cur.board.sq[i]
        if (p != null && p.side == me) {
            g = cur.copy(selected = i, hint = null, status = "")
            return
        }
        val sel = cur.selected ?: return
        val uci = Board.name(sel) + Board.name(i)
        val trial = cur.board.copy()
        if (!trial.play(uci)) {
            g = cur.copy(selected = null, status = "Ход недопустим.")
            return
        }
        if (cur.idx >= op.moves.size || uci != op.moves[cur.idx]) {
            g = cur.copy(selected = null, status = "Не тот ход. Попробуйте ещё раз.")
            return
        }
        val ni = cur.idx + 1
        val end = ni >= op.moves.size
        g = Game(trial, ni, null, sel to i, null, if (end) FINISH_TEXT else "Верно", end)
        if (end) {
            TrainLog(ctx).markDone(op.id)
            WidgetRenderer.renderAll(ctx)
        }
    }

    fun hint() {
        val cur = g
        if (cur.finished || cur.idx >= op.moves.size || cur.board.turn != me) return
        g = cur.copy(
            hint = Board.index(op.moves[cur.idx].substring(0, 2)),
            selected = null,
            status = "Подсказка: ходите фигурой на подсвеченной клетке."
        )
    }

    fun restart() {
        version++
    }

    val shown = when {
        g.finished -> g.status
        g.board.turn != me -> "Ход соперника…"
        g.status.isNotEmpty() -> g.status
        else -> "Ваш ход"
    }
    val shownColor = when {
        g.finished -> GoodC
        shown.startsWith("Не ") || shown.startsWith("Ход недоп") || shown.startsWith("Ошибка") -> BadC
        else -> TextC
    }

    ScreenBg {
        TopBar(title = op.name, sub = sideTxt(op.side).uppercase(), onBack = onBack)
        GlassCard {
            Text(shown, color = shownColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
        ChessBoard(
            board = g.board,
            flipped = me == Side.BLACK,
            theme = look.board,
            style = look.piece,
            selected = g.selected,
            last = g.last,
            hint = g.hint,
            onSquare = { clickSquare(it) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        GlassCard {
            Eyebrow("Линия · ходов ${g.idx} из ${op.moves.size}")
            Spacer(Modifier.height(6.dp))
            Text(lineText(op.moves, g.idx), fontSize = 13.sp, color = MutedC, lineHeight = 20.sp)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallBtn("Подсказка", { hint() }, modifier = Modifier.weight(1f))
            SmallBtn("Заново", { restart() }, modifier = Modifier.weight(1f))
        }
        if (op.custom) {
            Spacer(Modifier.height(8.dp))
            SmallBtn("Удалить дебют", onDelete, modifier = Modifier.fillMaxWidth())
        }
    }
}
