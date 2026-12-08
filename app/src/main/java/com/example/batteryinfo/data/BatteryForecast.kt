package com.example.batteryinfo.data

import android.content.Context

/** Абсолютное время, к которому батарея разрядится или зарядится. */
data class ForecastResult(
    val targetTimeMs: Long,
    val approximate: Boolean
)

/**
 * Прогноз времени работы по истории батареи.
 *
 * Скорость разряда/заряда считается как взвешенная средняя по отрезкам
 * внутри окна `forecast_hours`: свежие и длинные отрезки весят больше.
 * Результат кэшируется на 10 минут и сбрасывается при смене статуса,
 * чтобы не дёргать интерфейс и не читать файл истории слишком часто.
 */
object BatteryForecast {
    private const val CACHE_MS = 10 * 60 * 1000L
    private const val STEP_MS = 5 * 60 * 1000L
    private const val MAX_HORIZON_MS = 7L * 24 * 60 * 60 * 1000L
    private const val MIN_RATE = 0.05
    private const val CONFIDENT_SAMPLES = 4
    private const val CONFIDENT_SPAN_MS = 60 * 60 * 1000L

    private data class Cache(
        val charging: Boolean,
        val time: Long,
        val result: ForecastResult?
    )

    @Volatile
    private var cache: Cache? = null

    fun invalidate() {
        cache = null
    }

    fun get(context: Context, info: BatteryInfo): ForecastResult? {
        if (!AppSettings.forecastEnabled(context)) return null
        val now = System.currentTimeMillis()
        val current = cache
        if (current != null && current.charging == info.isCharging &&
            now - current.time < CACHE_MS
        ) {
            return current.result
        }
        val result = compute(context, info, now)
        cache = Cache(info.isCharging, now, result)
        return result
    }

    private fun compute(context: Context, info: BatteryInfo, now: Long): ForecastResult? {
        if (info.level <= 0) return null
        if (info.isCharging && info.level >= 100) return null

        val hours = AppSettings.forecastHours(context).coerceIn(1, 72)
        val windowMs = hours * 3_600_000L
        val samples = BatteryHistory.load(context).filter {
            it.time <= now && now - it.time <= windowMs
        }
        if (samples.size < 2) return null

        var weightedRate = 0.0
        var weightSum = 0.0
        for (i in 1 until samples.size) {
            val previous = samples[i - 1]
            val current = samples[i]
            val deltaMs = current.time - previous.time
            if (deltaMs <= 0L) continue
            val deltaHours = deltaMs / 3_600_000.0
            val rate = if (info.isCharging) {
                (current.level - previous.level) / deltaHours
            } else {
                (previous.level - current.level) / deltaHours
            }
            if (rate <= MIN_RATE) continue

            // Чем свежее отрезок и чем он длиннее, тем больше его вес.
            val age = (now - current.time).toDouble() / windowMs
            val recency = (1.0 - age.coerceIn(0.0, 1.0)).coerceAtLeast(0.05)
            val weight = recency * recency * deltaHours.coerceAtMost(2.0)
            weightedRate += rate * weight
            weightSum += weight
        }
        if (weightSum <= 0.0) return null

        val ratePerHour = weightedRate / weightSum
        if (ratePerHour <= MIN_RATE) return null

        val remainingHours = if (info.isCharging) {
            (100 - info.level) / ratePerHour
        } else {
            info.level / ratePerHour
        }
        if (remainingHours <= 0.0) return null

        val remainingMs = (remainingHours * 3_600_000.0).toLong()
        if (remainingMs > MAX_HORIZON_MS) return null

        // Округляем до 5 минут: «хватит до 21:30», а не «до 21:27».
        val target = now + remainingMs
        val rounded = ((target + STEP_MS / 2) / STEP_MS) * STEP_MS
        val spanMs = samples.last().time - samples.first().time
        val approximate = samples.size < CONFIDENT_SAMPLES || spanMs < CONFIDENT_SPAN_MS
        return ForecastResult(rounded, approximate)
    }
}
