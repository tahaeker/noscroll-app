package com.noscroll.app.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.noscroll.app.R
import com.noscroll.app.data.AppSettings
import com.noscroll.app.data.MetricsFormatter
import com.noscroll.app.service.ShortsBlockerService
import com.noscroll.app.ui.MainActivity

/**
 * Minimalist Ana Ekran Widget'ı (AppWidgetProvider).
 * Dış uygulamalardan erişilebilen özel broadcast yerine uygulama içi AppWidgetManager ile güvenli güncellenir.
 */
class NoScrollWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun requestUpdate(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, NoScrollWidgetProvider::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            for (widgetId in allWidgetIds) {
                updateAppWidget(context, appWidgetManager, widgetId)
            }
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val appSettings = AppSettings.getInstance(context)
            val isServiceEnabled = MainActivity.isAccessibilityServiceEnabled(context, ShortsBlockerService::class.java)

            val views = RemoteViews(context.packageName, R.layout.widget_no_scroll)

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            when {
                !isServiceEnabled -> {
                    views.setTextViewText(R.id.tv_widget_status, "Kapalı")
                    views.setTextColor(R.id.tv_widget_status, context.getColor(R.color.status_inactive))
                }
                appSettings.isPaused -> {
                    views.setTextViewText(R.id.tv_widget_status, "Mola (15dk)")
                    views.setTextColor(R.id.tv_widget_status, context.getColor(R.color.text_secondary))
                }
                else -> {
                    views.setTextViewText(R.id.tv_widget_status, "Aktif")
                    views.setTextColor(R.id.tv_widget_status, context.getColor(R.color.status_active))
                }
            }

            val blockedCount = appSettings.getBlockedScrollCount()
            views.setTextViewText(R.id.tv_widget_blocked_count, "$blockedCount Oturum")
            views.setTextViewText(R.id.tv_widget_saved_time, MetricsFormatter.formatWidgetSavedTime(blockedCount))

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
