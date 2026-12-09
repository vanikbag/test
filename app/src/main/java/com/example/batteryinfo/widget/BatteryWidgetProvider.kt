package com.example.batteryinfo.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.example.batteryinfo.MainActivity
import com.example.batteryinfo.R
import com.example.batteryinfo.data.BatteryEstimator
import com.example.batteryinfo.data.BatteryForecast
import com.example.batteryinfo.data.BatteryStatus
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.appPalette

class BatteryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // Check if widget is enabled via admin flag
        if (!AppSettings.widgetEnabled(context)) {
            // Widget is disabled - show placeholder
            appWidgetIds.forEach { id ->
                appWidgetManager.updateAppWidget(id, disabledViews(context))
            }
        } else {
            appWidgetIds.forEach { id ->
                appWidgetManager.updateAppWidget(id, buildViews(context))
            }
        }
        scheduleRefresh(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleRefresh(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) refresh(context)
    }

    companion object {
        const val ACTION_REFRESH = "com.example.batteryinfo.widget.REFRESH"
        private const val INTERVAL_MS = 15 * 60 * 1000L

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(
                ComponentName(context, BatteryWidgetProvider::class.java)
            )
            ids.forEach { id ->
                manager.updateAppWidget(id, buildViews(context))
            }
        }

        private fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_battery)
            val info = BatteryStatus.read(context)
            val eta = BatteryEstimator.minutesToFull(context, info)

            applyGlassPalette(context, views)

            // Show widget_enabled status
            if (!AppSettings.widgetEnabled(context)) {
                views.setTextViewText(R.id.widget_level, context.getString(R.string.widget_disabled))
            } else {
                views.setTextViewText(R.id.widget_level, "${info.level}%")
            }

            views.setTextViewText(
                R.id.widget_status,
                if (info.isCharging) {
                    context.getString(R.string.widget_charging, info.chargingSource)
                } else {
                    context.getString(R.string.widget_discharging)
                }
            )

            // Temperature
            views.setTextViewText(R.id.widget_temperature, "${info.temperature} °C")

            // Forecast - show "до ЧЧ:ММ" using BatteryForecast
            val forecastResult = BatteryForecast.get(context, info)
            if (forecastResult != null) {
                val minutes = (forecastResult.targetTimeMs - System.currentTimeMillis()) / 60000
                if (minutes > 0) {
                    val hours = minutes / 60
                    val mins = minutes % 60
                    val forecastStr = if (hours > 0) {
                        context.getString(R.string.widget_forecast_two, hours, mins)
                    } else {
                        context.getString(R.string.widget_forecast_one, mins)
                    }
                    views.setTextViewText(R.id.widget_eta, forecastStr)
                    views.setViewVisibility(R.id.widget_eta, View.VISIBLE)
                } else {
                    views.setViewVisibility(R.id.widget_eta, View.VISIBLE)
                    views.setTextViewText(R.id.widget_eta, context.getString(R.string.widget_eta_full))
                }
            } else {
                views.setViewVisibility(R.id.widget_eta, View.GONE)
            }

            if (eta != null && AppSettings.widgetEnabled(context)) {
                views.setTextViewText(
                    R.id.widget_eta,
                    context.getString(
                        R.string.widget_eta,
                        BatteryEstimator.format(context, eta)
                    )
                )
            }

            val openApp = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openApp)
            return views
        }

        /** Views for disabled widget state. */
        private fun disabledViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_battery)
            applyGlassPalette(context, views)
            views.setTextViewText(R.id.widget_level, context.getString(R.string.widget_disabled))
            views.setViewVisibility(R.id.widget_status, View.GONE)
            views.setViewVisibility(R.id.widget_temperature, View.GONE)
            views.setViewVisibility(R.id.widget_eta, View.GONE)
            return views
        }

        /** Стеклянный фон виджета и цвета текста из текущей палитры темы. */
        private fun applyGlassPalette(context: Context, views: RemoteViews) {
            val isDark = ThemeHelper.resolveDark(context)
            val palette = appPalette(isDark)
            views.setInt(
                R.id.widget_root,
                "setBackgroundResource",
                if (isDark) R.drawable.widget_background else R.drawable.widget_background_light
            )
            views.setTextColor(R.id.widget_level, palette.textPrimary)
            views.setTextColor(R.id.widget_status, palette.textSecondary)
            views.setTextColor(R.id.widget_temperature, palette.accent)
            views.setTextColor(R.id.widget_eta, palette.textSecondary)
        }

        private fun scheduleRefresh(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            alarmManager.setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + INTERVAL_MS,
                INTERVAL_MS,
                refreshIntent(context)
            )
        }

        private fun cancelRefresh(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            alarmManager.cancel(refreshIntent(context))
        }

        private fun refreshIntent(context: Context): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                1,
                Intent(context, BatteryWidgetProvider::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
    }
}
