package com.example.batteryinfo.data

import android.content.Context
import android.os.Build

/** Приблизительная оценка состояния батареи (State of Health). */
data class BatteryHealthReport(
    val sohPercent: Int,
    val cycles: Int,
    val drainPerHour: Float,
    val referenceDrainPerHour: Float,
    val ageDays: Int,
    val model: String
)

/**
 * Грубая оценка SOH по истории батареи: средний расход %/час сравнивается
 * с офлайн-каталогом типичных значений для модели, плюс учитываются
 * эквивалентные циклы заряда и возраст устройства.
 *
 * Все данные читаются из истории один раз за вызов; результат кэшируется
 * на 10 минут, чтобы не нагружать диск.
 */
object BatteryHealth {
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private const val CACHE_MS = 10 * 60 * 1000L
    private const val FALLBACK_DRAIN = 10f

    private data class CatalogEntry(val keyword: String, val drain: Float)

    // Небольшой офлайн-каталог: типичный расход %/час для популярных линеек.
    private val CATALOG = listOf(
        CatalogEntry("pixel", 12f),
        CatalogEntry("sm-", 11f),
        CatalogEntry("samsung", 11f),
        CatalogEntry("galaxy", 11f),
        CatalogEntry("oneplus", 11f),
        CatalogEntry("nothing", 11f),
        CatalogEntry("redmi", 10f),
        CatalogEntry("poco", 10f),
        CatalogEntry("xiaomi", 10f),
        CatalogEntry("oppo", 10f),
        CatalogEntry("realme", 10f),
        CatalogEntry("vivo", 10f),
        CatalogEntry("huawei", 10f),
        CatalogEntry("honor", 10f),
        CatalogEntry("motorola", 10f),
        CatalogEntry("moto", 10f),
        CatalogEntry("asus", 10f),
        CatalogEntry("lenovo", 10f),
        CatalogEntry("sony", 10f),
        CatalogEntry("nokia", 9f),
        CatalogEntry("tecno", 9f),
        CatalogEntry("infinix", 9f),
        CatalogEntry("zte", 9f),
        CatalogEntry("meizu", 9f)
    )

    @Volatile
    private var cacheTime = 0L

    @Volatile
    private var cache: BatteryHealthReport? = null

    fun invalidate() {
        cache = null
        cacheTime = 0L
    }

    fun evaluate(context: Context): BatteryHealthReport? {
        val now = System.currentTimeMillis()
        if (cacheTime != 0L && now - cacheTime < CACHE_MS) {
            return cache
        }
        val report = compute(context, now)
        cache = report
        cacheTime = now
        return report
    }

    private fun compute(context: Context, now: Long): BatteryHealthReport? {
        val samples = BatteryHistory.load(context)
        if (samples.size < 2) return null

        val first = samples.first()
        val last = samples.last()
        if (last.time - first.time <= 0L) return null

        var drainPercent = 0f
        var drainHours = 0f
        var chargeGain = 0
        for (i in 1 until samples.size) {
            val previous = samples[i - 1]
            val current = samples[i]
            val hours = (current.time - previous.time).toDouble() / 3_600_000.0
            if (hours <= 0.0) continue
            val delta = current.level - previous.level
            if (delta < 0) {
                drainPercent += -delta.toFloat()
                drainHours += hours.toFloat()
            } else if (delta > 0) {
                chargeGain += delta
            }
        }

        val drainPerHour = if (drainHours > 0f) drainPercent / drainHours else 0f
        val cycles = chargeGain / 100
        val reference = referenceDrain()
        val ageDays = ageDays(context, first.time, now)

        val ageYears = ageDays / 365.0
        val cycleLoss = cycles * 0.02
        val ageLoss = ageYears * 2.0
        val drainPenalty = if (drainPerHour > 0f && reference > 0f) {
            ((drainPerHour / reference - 1.0).coerceAtLeast(0.0) * 20.0).coerceAtMost(15.0)
        } else {
            0.0
        }
        val soh = (100.0 - cycleLoss - ageLoss - drainPenalty)
            .coerceIn(50.0, 100.0)
            .toInt()

        return BatteryHealthReport(
            sohPercent = soh,
            cycles = cycles,
            drainPerHour = drainPerHour,
            referenceDrainPerHour = reference,
            ageDays = ageDays,
            model = Build.MODEL.orEmpty()
        )
    }

    private fun referenceDrain(): Float {
        val name = (Build.MODEL.orEmpty() + " " + Build.MANUFACTURER.orEmpty()).lowercase()
        return CATALOG.firstOrNull { name.contains(it.keyword) }?.drain ?: FALLBACK_DRAIN
    }

    @Suppress("DEPRECATION")
    private fun ageDays(context: Context, firstSampleTime: Long, now: Long): Int {
        val installTime = try {
            context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
        } catch (_: Exception) {
            0L
        }
        val start = when {
            installTime in 1 until now -> installTime
            firstSampleTime in 1 until now -> firstSampleTime
            else -> return 0
        }
        return ((now - start) / DAY_MS).toInt().coerceAtLeast(0)
    }
}
