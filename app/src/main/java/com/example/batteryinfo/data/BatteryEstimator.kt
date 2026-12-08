package com.example.batteryinfo.data

import android.content.Context
import android.os.BatteryManager
import com.example.batteryinfo.R
import kotlin.math.abs

/** Оценка времени до полного заряда. */
object BatteryEstimator {
    private const val MAX_MINUTES = 24 * 60
    private const val MIN_CURRENT_UA = 10_000
    private const val HISTORY_WINDOW_MS = 3 * 60 * 60 * 1000L

    fun minutesToFull(context: Context, info: BatteryInfo): Int? {
        if (!info.isCharging || info.level <= 0 || info.level >= 100) return null

        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        if (batteryManager != null) {
            val currentUa = abs(
                batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            )
            val chargeUah = batteryManager.getLongProperty(
                BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER
            )
            if (currentUa > MIN_CURRENT_UA && chargeUah > 1000) {
                val fullUah = chargeUah * 100.0 / info.level
                val remainingUah = (fullUah - chargeUah).coerceAtLeast(0.0)
                val minutes = (remainingUah / currentUa * 60).toInt()
                if (minutes in 1..MAX_MINUTES) return minutes
            }
        }

        return estimateFromHistory(context, info.level)
    }

    /** Запасной вариант: скорость роста заряда по сохранённой истории. */
    private fun estimateFromHistory(context: Context, level: Int): Int? {
        val now = System.currentTimeMillis()
        val recent = BatteryHistory.getLast24h(context)
            .filter { now - it.time <= HISTORY_WINDOW_MS }
        val first = recent.firstOrNull() ?: return null
        val last = recent.lastOrNull() ?: return null
        val deltaLevel = last.level - first.level
        val deltaMs = last.time - first.time
        if (deltaLevel <= 0 || deltaMs <= 0) return null

        val minutesPerLevel = deltaMs / 60000.0 / deltaLevel
        return ((100 - level) * minutesPerLevel).toInt().takeIf { it in 1..MAX_MINUTES }
    }

    fun format(context: Context, minutes: Int): String {
        val hours = minutes / 60
        val rest = minutes % 60
        return when {
            hours > 0 && rest > 0 -> context.getString(R.string.time_hours_minutes, hours, rest)
            hours > 0 -> context.getString(R.string.time_hours, hours)
            else -> context.getString(R.string.time_minutes, rest)
        }
    }
}
