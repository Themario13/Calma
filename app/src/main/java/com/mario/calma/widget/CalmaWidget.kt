package com.mario.calma.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.mario.calma.MainActivity
import com.mario.calma.R
import com.mario.calma.data.Store

class CalmaWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        Store.init(context)
        ids.forEach { manager.updateAppWidget(it, views(context)) }
    }

    companion object {
        fun updateAll(ctx: Context) {
            val m = AppWidgetManager.getInstance(ctx)
            val ids = m.getAppWidgetIds(ComponentName(ctx, CalmaWidget::class.java))
            if (ids.isEmpty()) return
            val v = views(ctx)
            ids.forEach { m.updateAppWidget(it, v) }
        }

        private fun open(ctx: Context, what: String, code: Int): PendingIntent {
            val i = Intent(ctx, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra("open", what)
            return PendingIntent.getActivity(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun views(ctx: Context): RemoteViews {
            val streak = Store.streak()
            val written = Store.entryFor(Store.diaryDate().toString()) != null
            val v = RemoteViews(ctx.packageName, R.layout.widget_calma)
            v.setTextViewText(
                R.id.w_status,
                (if (streak > 0) "🔥 $streak ${if (streak == 1) "día" else "días"}" else "Empieza hoy") +
                    "  ·  " + (if (written) "Diario ✓" else "Diario pendiente")
            )
            v.setOnClickPendingIntent(R.id.w_title, open(ctx, "diary", 301))
            v.setOnClickPendingIntent(R.id.w_quick, open(ctx, "quick", 302))
            v.setOnClickPendingIntent(R.id.w_safe, open(ctx, "safe", 303))
            v.setOnClickPendingIntent(R.id.w_sos, open(ctx, "sos", 304))
            return v
        }
    }
}
