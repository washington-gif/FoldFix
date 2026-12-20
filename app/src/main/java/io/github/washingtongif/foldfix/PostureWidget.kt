package io.github.washingtongif.foldfix

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/**
 * Home-screen widget: a status line and three posture buttons.
 * Manual mode: Folded / Unfolded / Tabletop. Sensor modes: Auto / Tabletop / Tent.
 * Tip: in manual mode, put one on the inner AND the outer home screen, so the way
 * back is always on the screen you are looking at.
 */
class PostureWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        WidgetUpdater.refresh(ctx)
    }
}

object WidgetUpdater {
    private val buttonIds = intArrayOf(R.id.widget_btn1, R.id.widget_btn2, R.id.widget_btn3)

    fun refresh(ctx: Context) {
        try {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, PostureWidget::class.java))
            if (ids.isNotEmpty()) mgr.updateAppWidget(ids, build(ctx))
        } catch (e: Throwable) {
        }
    }

    private fun build(ctx: Context): RemoteViews {
        val manual = Prefs(ctx).mode == "manual"
        val current = FoldService.posture
        val views = RemoteViews(ctx.packageName, R.layout.widget_posture)

        val state = if (FoldService.running) FoldService.statusText else "Off — tap a button to start"
        views.setTextViewText(R.id.widget_status, "FoldFix · $state")

        FoldService.choices(manual).forEachIndexed { i, p ->
            val id = buttonIds[i]
            views.setTextViewText(id, FoldService.label(p))
            val active = FoldService.running && p == current
            views.setInt(
                id, "setBackgroundResource",
                if (active) R.drawable.widget_btn_active else R.drawable.widget_btn
            )
            val intent = Intent(ctx, FoldService::class.java)
                .setAction(FoldService.ACTION_POSTURE)
                .putExtra(FoldService.EXTRA_POSTURE, p)
            // getForegroundService: a tap may need to start the service, and widget taps are allowed to.
            val pi = PendingIntent.getForegroundService(
                ctx, 100 + i, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(id, pi)
        }
        return views
    }
}
