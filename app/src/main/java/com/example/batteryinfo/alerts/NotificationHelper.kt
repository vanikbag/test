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
    const val CHANNEL_ALARM_ID = "charge_alarm"
    const val CHANNEL_WIFI_ID = "wifi_monitor"
    const val ACTION_CHECK_ALERTS = "com.example.batteryinfo.action.CHECK_ALERTS"
    const val LOW_LEVEL = 15
    const val HIGH_TEMPERATURE = 45f

    private const val PREFS_NAME = "battery_alerts"
    private const val KEY_LAST_LOW = "last_low"
    private const val KEY_LAST_HOT = "last_hot"
    private const val KEY_NOTIFIED_80 = "notified_80"
    private const val KEY_NOTIFIED_100 = "notified_100"
    private const val KEY_ALARM_DONE = "charge_alarm_done"
    private const val KEY_NIGHT_DONE = "night_charge_done"
    private const val COOLDOWN_MS = 30 * 60 * 1000L
    private const val INTERVAL_MS = 15 * 60 * 1000L
    private const val ID_LOW = 1001
    private const val ID_HOT = 1002
    private const val ID_CHARGE_80 = 1003
    private const val ID_CHARGE_100 = 1004
    private const val ID_ALARM = 1005
    private const val ID_WIFI_LOST = 1006
    private const val ID_WIFI_BACK = 1007
    private const val ID_THERMAL = 1008
    private const val ID_NIGHT = 1009
    private const val ID_RULE_TEMP = 1010
    private const val ID_RULE_LOW = 1011
    private const val ID_RULE_CHARGE = 1012
    private const val KEY_RULE_TEMP = "rule_temp"
    private const val KEY_RULE_LOW = "rule_low"
    private const val KEY_RULE_CHARGE = "rule_charge"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_description)
            }
            manager?.createNotificationChannel(channel)

            val alarmChannel = NotificationChannel(
                CHANNEL_ALARM_ID,
                context.getString(R.string.notif_alarm_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_alarm_channel_description)
                enableVibration(true)
            }
            manager?.createNotificationChannel(alarmChannel)

            val wifiChannel = NotificationChannel(
                CHANNEL_WIFI_ID,
                context.getString(R.string.notif_wifi_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_wifi_channel_description)
            }
            manager?.createNotificationChannel(wifiChannel)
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
        if (AppSettings.thermalForecastEnabled(context)) {
            val minutes = ThermalForecast.check(context, info)
            if (minutes != null) {
                post(
                    context,
                    ID_THERMAL,
                    context.getString(R.string.notif_thermal_title),
                    context.getString(R.string.notif_thermal_text, minutes)
                )
            }
        }
        if (AppSettings.chargeRemindersEnabled(context)) {
            checkChargingReminder(context, info)
        }
        checkNightCharge(context, info)
        checkChargeAlarm(context, info)
        if (AppSettings.rulesEnabled(context)) checkRules(context, info)
    }

    /** Пользовательские правила: пороги берутся из админского конфига. */
    private fun checkRules(context: Context, info: BatteryInfo) {
        val tempThreshold = AppSettings.ruleTempThreshold(context)
        if (info.temperature > tempThreshold) {
            notifyOnce(
                context,
                KEY_RULE_TEMP,
                ID_RULE_TEMP,
                context.getString(R.string.rule_temp_title),
                context.getString(R.string.rule_temp_text, info.temperature.toInt(), tempThreshold)
            )
        }
        val lowThreshold = AppSettings.ruleLowThreshold(context)
        if (info.level < lowThreshold && !info.isCharging) {
            notifyOnce(
                context,
                KEY_RULE_LOW,
                ID_RULE_LOW,
                context.getString(R.string.rule_low_title),
                context.getString(R.string.rule_low_text, info.level, lowThreshold)
            )
        }
        val chargeThreshold = AppSettings.ruleChargeThreshold(context)
        if (info.isCharging && info.level >= chargeThreshold) {
            notifyOnce(
                context,
                KEY_RULE_CHARGE,
                ID_RULE_CHARGE,
                context.getString(R.string.rule_charge_title),
                context.getString(R.string.rule_charge_text, info.level)
            )
        }
    }

    /** «Разбуди, когда зарядится»: один раз за сессию зарядки. */
    private fun checkChargeAlarm(context: Context, info: BatteryInfo) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!AppSettings.chargeAlarmEnabled(context) || !info.isCharging) {
            prefs.edit().remove(KEY_ALARM_DONE).apply()
            return
        }
        val target = AppSettings.chargeAlarmLevel(context).coerceIn(1, 100)
        if (info.level >= target && !prefs.getBoolean(KEY_ALARM_DONE, false)) {
            val posted = post(
                context,
                ID_ALARM,
                context.getString(R.string.notif_alarm_title, info.level),
                context.getString(R.string.notif_alarm_text),
                CHANNEL_ALARM_ID
            )
            if (posted) prefs.edit().putBoolean(KEY_ALARM_DONE, true).apply()
        }
    }

    /** Уведомление монитора сети: online = true — интернет вернулся. */
    fun notifyWifi(context: Context, online: Boolean) {
        post(
            context,
            if (online) ID_WIFI_BACK else ID_WIFI_LOST,
            context.getString(
                if (online) R.string.notif_wifi_back_title else R.string.notif_wifi_lost_title
            ),
            context.getString(
                if (online) R.string.notif_wifi_back_text else R.string.notif_wifi_lost_text
            ),
            CHANNEL_WIFI_ID
        )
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

    /** Ночной контроль: один раз за ночь при достижении лимита заряда. */
    private fun checkNightCharge(context: Context, info: BatteryInfo) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!AppSettings.nightChargeEnabled(context) || !isNight(context)) {
            // Ночь закончилась или функция выключена — сбрасываем состояние.
            prefs.edit().remove(KEY_NIGHT_DONE).apply()
            return
        }
        if (!info.isCharging) return

        val limit = AppSettings.nightChargeLimit(context).coerceIn(1, 100)
        if (info.level < limit) return
        if (prefs.getBoolean(KEY_NIGHT_DONE, false)) return

        val posted = post(
            context,
            ID_NIGHT,
            context.getString(R.string.notif_night_title, info.level),
            context.getString(R.string.notif_night_text)
        )
        if (posted) prefs.edit().putBoolean(KEY_NIGHT_DONE, true).apply()
    }

    /** Ночной интервал из конфига; корректно обрабатывает переход через полночь. */
    private fun isNight(context: Context): Boolean {
        val start = parseMinutes(AppSettings.nightStart(context), 22 * 60)
        val end = parseMinutes(AppSettings.nightEnd(context), 7 * 60)
        val calendar = java.util.Calendar.getInstance()
        val nowMinutes = calendar.get(java.util.Calendar.HOUR_OF_DAY) * 60 +
                calendar.get(java.util.Calendar.MINUTE)
        return when {
            start == end -> true
            start < end -> nowMinutes in start until end
            else -> nowMinutes >= start || nowMinutes < end
        }
    }

    private fun parseMinutes(value: String, default: Int): Int {
        val parts = value.trim().split(":")
        if (parts.size != 2) return default
        val hour = parts[0].toIntOrNull() ?: return default
        val minute = parts[1].toIntOrNull() ?: return default
        if (hour !in 0..23 || minute !in 0..59) return default
        return hour * 60 + minute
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

    private fun post(
        context: Context,
        id: Int,
        title: String,
        text: String,
        channelId: String = CHANNEL_ID
    ): Boolean {
        if (!canNotify(context)) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        manager.notify(id, buildNotification(context, title, text, channelId))
        return true
    }

    private fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

    @Suppress("DEPRECATION")
    private fun buildNotification(
        context: Context,
        title: String,
        text: String,
        channelId: String = CHANNEL_ID
    ): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, channelId)
        } else {
            Notification.Builder(context)
        }
        if (channelId == CHANNEL_ALARM_ID) {
            builder.setPriority(Notification.PRIORITY_HIGH)
                .setDefaults(Notification.DEFAULT_SOUND or Notification.DEFAULT_VIBRATE)
                .setCategory(Notification.CATEGORY_ALARM)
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
