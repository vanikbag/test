package com.example.batteryinfo.alerts

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import com.example.batteryinfo.MainActivity
import com.example.batteryinfo.R
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.data.BatteryInfo

object NotificationHelper {
    const val CHANNEL_ID = "battery_alerts"
    const val ACTION_CHECK_ALERTS = "com.example.batteryinfo.action.CHECK_ALERTS"
    const val LOW_LEVEL = 15
    const val HIGH_TEMPERATURE = 45f

    private const val PREFS_NAME = "battery_alerts"
    private const val KEY_LAST_LOW = "last_low"
    private const val KEY_LAST_HOT = "last_hot"
    private const val KEY_NOTIFIED_80 = "notified_80"
    private const val KEY_NOTIFIED_100 = "notified_100"
    private const val COOLDOWN_MS = 30 * 60 * 1000L
    private const val INTERVAL_MS = 15 * 60 * 1000L
    private const val ID_LOW = 1001
    private const val ID_HOT = 1002
    private const val ID_CHARGE_80 = 1003
    private const val ID_CHARGE_100 = 1004

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_description)
            }
            context.getSystemService(NotificationManager::class.java)
                ?.createNotificationChannel(channel)
        }
    }

    /** Периодическая проверка каждые 15 минут, даже когда приложение закрыто. */
    fun scheduleChecks(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, BatteryAlertReceiver::class.java).setAction(ACTION_CHECK_ALERTS),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setInexactRepeating(
            AlarmManager.ELAPSED_REALTIME,
            SystemClock.elapsedRealtime() + INTERVAL_MS,
            INTERVAL_MS,
            pending
        )
    }

    fun checkAndNotify(context: Context, info: BatteryInfo) {
        if (!AppSettings.notificationsEnabled(context)) return

        val lowLevel = AppSettings.lowBatteryLevel(context)
        val highTemperature = AppSettings.highTemperature(context)

        if (info.level in 1..lowLevel && !info.isCharging) {
            notifyOnce(
                context,
                KEY_LAST_LOW,
                ID_LOW,
                context.getString(R.string.notif_low_title),
                context.getString(R.string.notif_low_text, info.level)
            )
        }
        if (info.temperature >= highTemperature) {
            notifyOnce(
                context,
                KEY_LAST_HOT,
                ID_HOT,
                context.getString(R.string.notif_hot_title),
                context.getString(R.string.notif_hot_text, info.temperature)
            )
        }
        if (AppSettings.chargeRemindersEnabled(context)) {
            checkChargingReminder(context, info)
        }
    }

    /** Напоминание снять с зарядки на 80 % и 100 % (один раз за сессию зарядки). */
    private fun checkChargingReminder(context: Context, info: BatteryInfo) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!info.isCharging) {
            prefs.edit().remove(KEY_NOTIFIED_80).remove(KEY_NOTIFIED_100).apply()
            return
        }
        if (info.level in 80..99 && !prefs.getBoolean(KEY_NOTIFIED_80, false)) {
            val posted = post(
                context,
                ID_CHARGE_80,
                context.getString(R.string.notif_charge_80_title),
                context.getString(R.string.notif_charge_80_text)
            )
            if (posted) prefs.edit().putBoolean(KEY_NOTIFIED_80, true).apply()
        }
        if (info.level >= 100 && !prefs.getBoolean(KEY_NOTIFIED_100, false)) {
            val posted = post(
                context,
                ID_CHARGE_100,
                context.getString(R.string.notif_charge_100_title),
                context.getString(R.string.notif_charge_100_text)
            )
            if (posted) prefs.edit().putBoolean(KEY_NOTIFIED_100, true).apply()
        }
    }

    private fun notifyOnce(
        context: Context,
        key: String,
        id: Int,
        title: String,
        text: String
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - prefs.getLong(key, 0L) < COOLDOWN_MS) return
        if (post(context, id, title, text)) {
            prefs.edit().putLong(key, now).apply()
        }
    }

    private fun post(context: Context, id: Int, title: String, text: String): Boolean {
        if (!canNotify(context)) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        manager.notify(id, buildNotification(context, title, text))
        return true
    }

    private fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

    @Suppress("DEPRECATION")
    private fun buildNotification(context: Context, title: String, text: String): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_ID)
        } else {
            Notification.Builder(context)
        }
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return builder
            .setSmallIcon(R.drawable.ic_stat_battery)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
    }
}
