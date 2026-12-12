package com.xatabich.chess.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.xatabich.chess.R
import com.xatabich.chess.data.CHESS_USER
import com.xatabich.chess.data.DAILY_GOAL
import com.xatabich.chess.data.Mode
import com.xatabich.chess.data.ModeState
import com.xatabich.chess.data.OpeningRepository
import com.xatabich.chess.data.RatingRepository
import com.xatabich.chess.data.TrainLog
import com.xatabich.chess.data.dailyIndex
import com.xatabich.chess.ui.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

const val ACTION_REFRESH = "com.xatabich.chess.REFRESH"
const val EXTRA_ROUTE = "route"
const val EXTRA_OPENING = "opening_id"

private val GOOD = 0xFF7CE38B.toInt()
private val BAD = 0xFFFF7B7B.toInt()
private val MUTED = 0xFFAEB4C2.toInt()

class RatingWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetScheduler.ensureRunning(context)
        WidgetRenderer.renderAll(context)
    }

    override fun onEnabled(context: Context) {
        WidgetScheduler.ensureRunning(context)
        WidgetRenderer.renderAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            WidgetRenderer.renderAll(context, loading = true)
            WidgetScheduler.refreshNow(context)
        }
    }
}

class RatingWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        withContext(Dispatchers.IO) {
            RatingRepository(applicationContext).refresh()
        }
        WidgetRenderer.renderAll(applicationContext)
        return Result.success()
    }
}

object WidgetScheduler {

    fun ensureRunning(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<RatingWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
            "rating_periodic",
            ExistingPeriodicWorkPolicy.KEEP,
            req
        )
    }

    fun refreshNow(ctx: Context) {
        val req = OneTimeWorkRequestBuilder<RatingWorker>().build()
        WorkManager.getInstance(ctx).enqueueUniqueWork(
            "rating_now",
            ExistingWorkPolicy.REPLACE,
            req
        )
    }
}

object WidgetRenderer {

    fun renderAll(context: Context, loading: Boolean = false) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, RatingWidget::class.java))
        for (id in ids) {
            mgr.updateAppWidget(id, build(context, loading))
        }
    }

    fun build(context: Context, loading: Boolean): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_rating)
        val repo = RatingRepository(context)
        val states = repo.states()
        val done = TrainLog(context).doneToday().size
        val ops = OpeningRepository(context).all()

        val sub = if (loading) "обновляю…" else "$CHESS_USER · ${repo.lastUpdated()}"
        views.setTextViewText(R.id.tv_sub, sub)
        views.setOnClickPendingIntent(R.id.btn_refresh, refreshIntent(context))
        views.setOnClickPendingIntent(R.id.btn_add, openApp(context, "editor", 40))

        tile(views, context, states[Mode.RAPID], loading, R.id.tile_rapid, R.id.t_rapid_val, R.id.t_rapid_diff, 10)
        tile(views, context, states[Mode.BLITZ], loading, R.id.tile_blitz, R.id.t_blitz_val, R.id.t_blitz_diff, 11)
        tile(views, context, states[Mode.BULLET], loading, R.id.tile_bullet, R.id.t_bullet_val, R.id.t_bullet_diff, 12)

        val goal = done.coerceAtMost(DAILY_GOAL)
        val daily = if (ops.isEmpty()) null else ops[dailyIndex(ops.size)]
        views.setTextViewText(R.id.tv_goal, "$goal/$DAILY_GOAL")
        views.setProgressBar(R.id.pb_goal, DAILY_GOAL, goal, false)
        views.setTextViewText(R.id.tv_daily_name, daily?.name ?: "Добавьте дебют")
        val dailyIntent = if (daily != null) {
            openApp(context, "trainer", 20, daily.id)
        } else {
            openApp(context, "editor", 21)
        }
        views.setOnClickPendingIntent(R.id.card_daily, dailyIntent)

        return views
    }

    private fun tile(
        views: RemoteViews,
        context: Context,
        st: ModeState?,
        loading: Boolean,
        tileId: Int,
        valId: Int,
        diffId: Int,
        code: Int
    ) {
        views.setOnClickPendingIntent(tileId, openApp(context, "home", code))
        views.setTextViewText(valId, if (loading) "…" else (st?.rating?.toString() ?: "—"))

        val d = st?.delta ?: 0
        val sign = when {
            d > 0 -> "+$d"
            d < 0 -> "$d"
            else -> "0"
        }
        val text = if (st?.rating == null) "нет данных" else "$sign · игр: ${st?.games ?: 0}"
        views.setTextViewText(diffId, text)
        val color = when {
            d > 0 -> GOOD
            d < 0 -> BAD
            else -> MUTED
        }
        views.setTextColor(diffId, color)
    }

    private fun refreshIntent(context: Context): PendingIntent {
        val i = Intent(context, RatingWidget::class.java).setAction(ACTION_REFRESH)
        return PendingIntent.getBroadcast(
            context,
            30,
            i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun openApp(context: Context, route: String, code: Int, openingId: String? = null): PendingIntent {
        val i = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_ROUTE, route)
            if (openingId != null) putExtra(EXTRA_OPENING, openingId)
        }
        return PendingIntent.getActivity(
            context,
            code,
            i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
