package com.xatabich.chess.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.widget.RemoteViews
import androidx.work.*
import com.xatabich.chess.R
import com.xatabich.chess.data.Mode
import com.xatabich.chess.data.ModeState
import com.xatabich.chess.data.RatingRepository
import java.util.concurrent.TimeUnit

class RatingWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetRenderer.render(context, manager, appWidgetIds)
        WidgetScheduler.ensureRunning(context)
    }
}

class RatingWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): ListenableWorker.Result {
        RatingRepository(applicationContext).refresh()
        WidgetRenderer.renderAll(applicationContext)
        WidgetScheduler.scheduleNext(applicationContext)
        return ListenableWorker.Result.success()
    }
}

object WidgetScheduler {
    private const val CHAIN = "rating_chain"

    private fun net() = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    /** Запускает цепочку обновлений, если её ещё нет */
    fun ensureRunning(context: Context) {
        val req = OneTimeWorkRequestBuilder<RatingWorker>().setConstraints(net()).build()
        WorkManager.getInstance(context).enqueueUniqueWork(CHAIN, ExistingWorkPolicy.KEEP, req)
    }

    /** Обновить прямо сейчас (кнопка в настройках) */
    fun refreshNow(context: Context) {
        val req = OneTimeWorkRequestBuilder<RatingWorker>().setConstraints(net()).build()
        WorkManager.getInstance(context).enqueueUniqueWork(CHAIN, ExistingWorkPolicy.REPLACE, req)
    }

    /** Следующее обновление через 10 минут */
    fun scheduleNext(context: Context) {
        val req = OneTimeWorkRequestBuilder<RatingWorker>()
            .setConstraints(net())
            .setInitialDelay(10, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(CHAIN, ExistingWorkPolicy.APPEND_OR_REPLACE, req)
    }
}

object WidgetRenderer {
    private val GREEN = 0xFF7CFC8A.toInt()
    private val RED = 0xFFFF6B6B.toInt()
    private val GREY = 0xFFAEB4C2.toInt()

    fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val repo = RatingRepository(context)
        val st = repo.states()
        val views = RemoteViews(context.packageName, R.layout.widget_rating)
        views.setTextViewText(R.id.tv_rapid, column(Mode.RAPID, st.getValue(Mode.RAPID)))
        views.setTextViewText(R.id.tv_blitz, column(Mode.BLITZ, st.getValue(Mode.BLITZ)))
        views.setTextViewText(R.id.tv_bullet, column(Mode.BULLET, st.getValue(Mode.BULLET)))
        views.setTextViewText(R.id.tv_updated, "Обновл.\n" + repo.lastUpdated())
        manager.updateAppWidget(ids, views)
    }

    fun renderAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, RatingWidget::class.java))
        if (ids.isNotEmpty()) render(context, manager, ids)
    }

    private fun column(mode: Mode, s: ModeState): CharSequence {
        val sb = SpannableStringBuilder()
        sb.append(mode.title)
        sb.setSpan(ForegroundColorSpan(GREY), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.append("\n")
        val start = sb.length
        sb.append(s.rating?.toString() ?: "—")
        sb.setSpan(StyleSpan(Typeface.BOLD), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.append("\n")
        val dStart = sb.length
        sb.append("${if (s.delta > 0) "+" else ""}${s.delta} · ${s.games} парт.")
        val color = when {
            s.delta > 0 -> GREEN
            s.delta < 0 -> RED
            else -> GREY
        }
        sb.setSpan(ForegroundColorSpan(color), dStart, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return sb
    }
}
