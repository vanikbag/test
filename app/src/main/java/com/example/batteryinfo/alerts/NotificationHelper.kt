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
import android.graphics.drawable.Icon
import android.os.Build
import android.os.SystemClock
import android.util.Log
import com.example.batteryinfo.MainActivity
import com.example.batteryinfo.R
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.data.BatteryInfo

object NotificationHelper {
    const val CHANNEL_ID = "battery_alerts"
    const val CHANNEL_ALARM_ID = "charge_alarm"
    const val CHANNEL_WIFI_ID = "wifi_monitor"
    const val CHANNEL_NIGHT_ID = "night_charge"
    const val CHANNEL_LIMIT_ID = "charge_limiter"
    const val CHANNEL_UPDATE_ID = "updates"
    const val ACTION_CHECK_ALERTS = "com.example.batteryinfo.action.CHECK_ALERTS"
    const val LOW_LEVEL = 15
    const val HIGH_TEMPERATURE = 45f

    private const val TAG = "NotificationHelper"
    private const val PREFS_NAME = "battery_alerts"
    private const val KEY_LAST_LOW = "last_low"
    private const val KEY_LAST_HOT = "last_hot"
    private const val KEY_NOTIFIED_80 = "notified_80"
    private const val KEY_NOTIFIED_100 = "notified_100"
    private const val KEY_ALARM_DONE = "charge_alarm_done"
    // Ключ ночной сессии (дата+время начала окна), а не boolean:
    // старая булева запись осталась под своим именем и просто удаляется.
    private const val KEY_NIGHT_SESSION = "night_charge_session"
    private const val KEY_NIGHT_DONE_LEGACY = "night_charge_done"
    private const val KEY_LIMIT_LAST = "charge_limit_last"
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
    private const val ID_CHARGE_LIMIT = 1013
    private const val REQUEST_BATTERY_SETTINGS = 21
    // Не публичная константа SDK: строка действия системной страницы батареи.
    private const val ACTION_POWER_USAGE_SUMMARY = "android.intent.action.POWER_USAGE_SUMMARY"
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

            val nightChannel = NotificationChannel(
                CHANNEL_NIGHT_ID,
                context.getString(R.string.notif_night_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_night_channel_description)
            }
            manager?.createNotificationChannel(nightChannel)

            // Ограничитель заряда: важное напоминание со звуком и вибрацией.
            val limitChannel = NotificationChannel(
                CHANNEL_LIMIT_ID,
                context.getString(R.string.notif_limit_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_limit_channel_description)
                enableVibration(true)
            }
            manager?.createNotificationChannel(limitChannel)

            val updateChannel = NotificationChannel(
                CHANNEL_UPDATE_ID,
                context.getString(R.string.notif_update_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_update_channel_description)
            }
            manager?.createNotificationChannel(updateChannel)
        }
    }

    /**
     * Самоперепланирующийся одноразовый аларм каждые 15 минут.
     * ELAPSED_REALTIME_WAKEUP будит устройство в Doze — иначе ночью
     * проверка не срабатывает. Следующий аларм ставится в
     * [BatteryAlertReceiver] после каждой проверки.
     */
    fun scheduleChecks(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = checkPendingIntent(context)
        val trigger = SystemClock.elapsedRealtime() + INTERVAL_MS
        try {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        alarmManager.canScheduleExactAlarms() ->
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP, trigger, pending
                    )
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ->
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP, trigger, pending
                    )
                else -> alarmManager.set(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP, trigger, pending
                )
            }
        } catch (_: SecurityException) {
            // Точные алармы запрещены настройками системы — ставим обычный WAKEUP.
            alarmManager.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, trigger, pending)
        }
    }

    fun cancelChecks(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = checkPendingIntent(context)
        alarmManager.cancel(pending)
        pending.cancel()
    }

    private fun checkPendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, BatteryAlertReceiver::class.java).setAction(ACTION_CHECK_ALERTS),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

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
        checkChargeLimit(context, info)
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
        val enabled = AppSettings.chargeAlarmEnabled(context)
        val target = AppSettings.chargeAlarmLevel(context).coerceIn(1, 100)
        if (!enabled || !info.isCharging) {
            prefs.edit().remove(KEY_ALARM_DONE).apply()
            Log.d(
                TAG,
                "alarm enabled=$enabled charging=${info.isCharging} level=${info.level} " +
                        "target=$target posted=false"
            )
            return
        }
        var posted = false
        if (info.level >= target && !prefs.getBoolean(KEY_ALARM_DONE, false)) {
            posted = post(
                context,
                ID_ALARM,
                context.getString(R.string.notif_alarm_title, info.level),
                context.getString(R.string.notif_alarm_text),
                CHANNEL_ALARM_ID
            )
            if (posted) prefs.edit().putBoolean(KEY_ALARM_DONE, true).apply()
        }
        Log.d(
            TAG,
            "alarm enabled=$enabled charging=${info.isCharging} level=${info.level} " +
                    "target=$target posted=$posted"
        )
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

    /**
     * Мягкий ограничитель заряда. Приложение без root не может отключить
     * зарядку физически, поэтому при заряде выше лимита показывает важное
     * уведомление и повторяет его, пока телефон не отключат от сети.
     */
    private fun checkChargeLimit(context: Context, info: BatteryInfo) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val enabled = AppSettings.chargeLimitEnabled(context)
        val limit = AppSettings.chargeLimitLevel(context)
        if (!enabled || !info.isCharging || info.level < limit) {
            // Зарядка прекращена, лимит поднят или функция выключена —
            // снимаем напоминание и сбрасываем таймер повтора.
            prefs.edit().remove(KEY_LIMIT_LAST).apply()
            context.getSystemService(NotificationManager::class.java)?.cancel(ID_CHARGE_LIMIT)
            Log.d(
                TAG,
                "limit enabled=$enabled charging=${info.isCharging} level=${info.level} " +
                        "limit=$limit posted=false"
            )
            return
        }
        val repeatMs = AppSettings.chargeLimitRepeatMin(context) * 60_000L
        val now = System.currentTimeMillis()
        if (now - prefs.getLong(KEY_LIMIT_LAST, 0L) < repeatMs) return
        val posted = post(
            context,
            ID_CHARGE_LIMIT,
            context.getString(R.string.notif_limit_title, info.level),
            context.getString(R.string.notif_limit_text, limit),
            CHANNEL_LIMIT_ID,
            showBatterySettings = true
        )
        if (posted) prefs.edit().putLong(KEY_LIMIT_LAST, now).apply()
        Log.d(
            TAG,
            "limit enabled=$enabled charging=${info.isCharging} level=${info.level} " +
                    "limit=$limit posted=$posted"
        )
    }

    /** Снять напоминание ограничителя (например, когда его выключили в настройках). */
    fun cancelChargeLimit(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().remove(KEY_LIMIT_LAST).apply()
        context.getSystemService(NotificationManager::class.java)?.cancel(ID_CHARGE_LIMIT)
    }

    /** Ночной контроль: один раз за ночь при достижении лимита заряда. */
    private fun checkNightCharge(context: Context, info: BatteryInfo) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val enabled = AppSettings.nightChargeEnabled(context)
        val limit = AppSettings.nightChargeLimit(context).coerceIn(1, 100)
        if (!enabled || !isNight(context)) {
            // Ночь закончилась или функция выключена — сбрасываем состояние.
            prefs.edit()
                .remove(KEY_NIGHT_SESSION)
                .remove(KEY_NIGHT_DONE_LEGACY)
                .apply()
            Log.d(
                TAG,
                "night enabled=$enabled charging=${info.isCharging} level=${info.level} " +
                        "limit=$limit posted=false"
            )
            return
        }

        // Одна сессия = одна ночь (окно может пересекать полночь).
        val session = nightSessionKey(context)
        val doneSession = prefs.getString(KEY_NIGHT_SESSION, null)
        if (doneSession != null && doneSession != session) {
            prefs.edit().remove(KEY_NIGHT_SESSION).apply()
        }

        var posted = false
        if (info.isCharging && info.level >= limit && doneSession != session) {
            posted = post(
                context,
                ID_NIGHT,
                context.getString(R.string.notif_night_title, info.level),
                context.getString(R.string.notif_night_text),
                CHANNEL_NIGHT_ID
            )
            if (posted) prefs.edit().putString(KEY_NIGHT_SESSION, session).apply()
        }
        Log.d(
            TAG,
            "night enabled=$enabled charging=${info.isCharging} level=${info.level} " +
                    "limit=$limit posted=$posted session=$session"
        )
    }

    /**
     * Ключ текущей ночной сессии: дата и время начала окна.
     * Если окно пересекает полночь и сейчас раньше его конца,
     * значит сессия началась вчера.
     */
    private fun nightSessionKey(context: Context): String {
        val start = parseMinutes(AppSettings.nightStart(context), 22 * 60)
        val end = parseMinutes(AppSettings.nightEnd(context), 7 * 60)
        val now = java.util.Calendar.getInstance()
        val nowMinutes = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 +
                now.get(java.util.Calendar.MINUTE)
        val sessionStart = (now.clone() as java.util.Calendar).apply {
            set(java.util.Calendar.HOUR_OF_DAY, start / 60)
            set(java.util.Calendar.MINUTE, start % 60)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val crossesMidnight = start >= end
        if (crossesMidnight && nowMinutes < end) {
            sessionStart.add(java.util.Calendar.DAY_OF_YEAR, -1)
        }
        val format = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
        return format.format(sessionStart.time)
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
        channelId: String = CHANNEL_ID,
        showBatterySettings: Boolean = false
    ): Boolean {
        if (!canNotify(context)) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        manager.notify(
            id,
            buildNotification(context, title, text, channelId, showBatterySettings)
        )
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
        channelId: String = CHANNEL_ID,
        showBatterySettings: Boolean = false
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
        } else if (channelId == CHANNEL_LIMIT_ID) {
            builder.setPriority(Notification.PRIORITY_HIGH)
                .setDefaults(Notification.DEFAULT_SOUND or Notification.DEFAULT_VIBRATE)
                .setCategory(Notification.CATEGORY_REMINDER)
                .setOnlyAlertOnce(false)
                .setWhen(System.currentTimeMillis())
        }
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (showBatterySettings) {
            builder.addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.ic_settings),
                    context.getString(R.string.notif_limit_action_settings),
                    PendingIntent.getActivity(
                        context,
                        REQUEST_BATTERY_SETTINGS,
                        Intent(ACTION_POWER_USAGE_SUMMARY),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                ).build()
            )
        }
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
