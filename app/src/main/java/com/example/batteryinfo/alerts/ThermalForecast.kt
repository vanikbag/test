package com.example.batteryinfo.alerts

import android.content.Context
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.data.BatteryHistory
import com.example.batteryinfo.data.BatteryInfo
import com.example.batteryinfo.data.BatterySample

/**
 * Тепловой прогноз: по линейной регрессии температуры за последние
 * `thermal_window_min` минут оценивает, когда будет достигнут текущий
 * порог перегрева. Уведомляет не раньше, чем за `thermal_warn_minutes`.
 *
 * Флаг «уже уведомили» сбрасывается, когда температура опускается на
 * несколько градусов ниже порога, — так предупреждение приходит один раз
 * за сессию нагрева и не спамит.
 */
object ThermalForecast {
    private const val PREFS_NAME = "battery_alerts"
    private const val KEY_SENT = "thermal_forecast_sent"
    private const val RESET_HYSTERESIS = 3f
    private const val MIN_SLOPE = 0.005f

    /** Минуты до порога, если стоит показать предупреждение; иначе null. */
    fun check(context: Context, info: BatteryInfo): Int? {
        if (!AppSettings.thermalForecastEnabled(context)) return null

        val threshold = AppSettings.highTemperature(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (info.temperature < threshold - RESET_HYSTERESIS) {
            prefs.edit().remove(KEY_SENT).apply()
        }
        // Обычное уведомление о перегреве уже срабатывает при достижении порога.
        if (info.temperature >= threshold) return null
        if (prefs.getBoolean(KEY_SENT, false)) return null

        val windowMinutes = AppSettings.thermalWindowMin(context).coerceIn(5, 240)
        val now = System.currentTimeMillis()
        val windowMs = windowMinutes * 60_000L
        val samples = BatteryHistory.load(context).filter {
            it.time <= now && now - it.time <= windowMs
        }
        if (samples.size < 2) return null

        val slope = slopePerMinute(samples) ?: return null
        if (slope <= MIN_SLOPE) return null

        val minutes = (threshold - info.temperature) / slope
        if (minutes <= 0f) return null
        val warnMinutes = AppSettings.thermalWarnMinutes(context).coerceIn(1, 180)
        if (minutes > warnMinutes) return null

        prefs.edit().putBoolean(KEY_SENT, true).apply()
        return minutes.toInt().coerceAtLeast(1)
    }

    /** Линейная регрессия температуры по времени, °C/мин. */
    private fun slopePerMinute(samples: List<BatterySample>): Float? {
        val start = samples.first().time
        var sumX = 0.0
        var sumY = 0.0
        var sumXY = 0.0
        var sumXX = 0.0
        samples.forEach { sample ->
            val x = (sample.time - start) / 60_000.0
            val y = sample.temperature.toDouble()
            sumX += x
            sumY += y
            sumXY += x * y
            sumXX += x * x
        }
        val n = samples.size.toDouble()
        val denominator = n * sumXX - sumX * sumX
        if (denominator <= 0.0) return null
        val slope = (n * sumXY - sumX * sumY) / denominator
        return slope.toFloat()
    }
}
