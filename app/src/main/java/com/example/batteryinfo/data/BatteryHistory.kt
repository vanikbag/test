package com.example.batteryinfo.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.abs

data class BatterySample(
    val time: Long,
    val level: Int,
    val temperature: Float,
    val voltage: Int,
    val status: String = BatteryHistory.STATUS_UNKNOWN
)

/** Сводка по истории за окно наблюдения. */
data class BatteryStats(
    val minTemperature: Float,
    val maxTemperature: Float,
    val minLevel: Int,
    val maxLevel: Int,
    val avgPercentPerHour: Float,
    val samples: Int
)

/**
 * История заряда батареи: JSON-lines в filesDir.
 *
 * Запись не чаще одного раза в 15 минут либо при изменении уровня,
 * температуры (≥ 0.1 °C) или статуса, но не чаще раза в минуту.
 * Глубина хранения задаётся админским параметром `history_days`.
 */
object BatteryHistory {
    const val STATUS_CHARGING = "charging"
    const val STATUS_DISCHARGING = "discharging"
    const val STATUS_FULL = "full"
    const val STATUS_UNKNOWN = "unknown"

    private const val FILE_NAME = "battery_history.jsonl"
    private const val LEGACY_PREFS = "battery_history"
    private const val LEGACY_KEY = "samples"
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private const val MIN_INTERVAL_MS = 15L * 60L * 1000L
    private const val MIN_CHANGE_INTERVAL_MS = 60L * 1000L
    private const val TEMP_CHANGE = 0.1f

    private val lock = Any()

    fun statusOf(info: BatteryInfo): String = when {
        info.level >= 100 -> STATUS_FULL
        info.isCharging -> STATUS_CHARGING
        else -> STATUS_DISCHARGING
    }

    fun addSample(context: Context, info: BatteryInfo) {
        addSample(
            context,
            BatterySample(
                time = System.currentTimeMillis(),
                level = info.level,
                temperature = info.temperature,
                voltage = info.voltage,
                status = statusOf(info)
            )
        )
    }

    fun addSample(context: Context, sample: BatterySample) {
        synchronized(lock) {
            val retention = retentionMs(context)
            val cutoff = sample.time - retention
            val samples = readFile(context)
                .filter { it.time >= cutoff }
                .toMutableList()
            val last = samples.lastOrNull()
            val changed = last != null && (
                    last.level != sample.level ||
                            abs(last.temperature - sample.temperature) >= TEMP_CHANGE ||
                            last.status != sample.status
                    )
            val shouldAdd = last == null ||
                    sample.time - last.time >= MIN_INTERVAL_MS ||
                    (changed && sample.time - last.time >= MIN_CHANGE_INTERVAL_MS)
            if (!shouldAdd) return
            samples.add(sample)
            writeFile(context, samples)
        }
    }

    /** Все сохранённые сэмплы в пределах ретеншена, по возрастанию времени. */
    fun load(context: Context): List<BatterySample> {
        val now = System.currentTimeMillis()
        val retention = retentionMs(context)
        return synchronized(lock) {
            readFile(context)
                .filter { now - it.time <= retention }
                .sortedBy { it.time }
        }
    }

    fun getLast24h(context: Context): List<BatterySample> = getLastDays(context, 1)

    fun getLastDays(context: Context, days: Int): List<BatterySample> {
        val now = System.currentTimeMillis()
        val window = days.coerceAtLeast(1) * DAY_MS
        return synchronized(lock) {
            readFile(context)
                .filter { now - it.time <= window }
                .sortedBy { it.time }
        }
    }

    /**
     * Статистика за окно (по умолчанию — последние сутки).
     * avgPercentPerHour — средний расход при разряде, %/час.
     */
    fun getStats(context: Context, days: Int = 1): BatteryStats? {
        val samples = getLastDays(context, days)
        if (samples.isEmpty()) return null

        var drainPercent = 0f
        var drainHours = 0f
        for (i in 1 until samples.size) {
            val previous = samples[i - 1]
            val current = samples[i]
            val hours = (current.time - previous.time).toDouble() / 3_600_000.0
            if (hours <= 0.0) continue
            if (current.level < previous.level) {
                drainPercent += (previous.level - current.level).toFloat()
                drainHours += hours.toFloat()
            }
        }

        return BatteryStats(
            minTemperature = samples.minOf { it.temperature },
            maxTemperature = samples.maxOf { it.temperature },
            minLevel = samples.minOf { it.level },
            maxLevel = samples.maxOf { it.level },
            avgPercentPerHour = if (drainHours > 0f) drainPercent / drainHours else 0f,
            samples = samples.size
        )
    }

    /** Восстановление истории из резервной копии. */
    fun restore(context: Context, array: JSONArray) {
        val samples = (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            BatterySample(
                time = item.optLong("t"),
                level = item.optInt("l"),
                temperature = item.optDouble("temp").toFloat(),
                voltage = item.optInt("v"),
                status = item.optString("s", STATUS_UNKNOWN)
            )
        }.sortedBy { it.time }
        synchronized(lock) {
            writeFile(context, samples)
        }
    }

    private fun retentionMs(context: Context): Long =
        AppSettings.historyDays(context).coerceIn(1, 365) * DAY_MS

    private fun readFile(context: Context): List<BatterySample> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return migrateLegacy(context)
        return try {
            file.useLines { lines ->
                lines.mapNotNull { parseLine(it) }.toList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Однократный перенос старых данных из SharedPreferences в файл. */
    private fun migrateLegacy(context: Context): List<BatterySample> {
        val prefs = context.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(LEGACY_KEY, null) ?: return emptyList()
        val samples = try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                BatterySample(
                    time = item.optLong("t"),
                    level = item.optInt("l"),
                    temperature = item.optDouble("temp").toFloat(),
                    voltage = item.optInt("v"),
                    status = item.optString("s", STATUS_UNKNOWN)
                )
            }.sortedBy { it.time }
        } catch (_: Exception) {
            emptyList()
        }
        if (samples.isNotEmpty()) {
            writeFile(context, samples)
            prefs.edit().remove(LEGACY_KEY).apply()
        }
        return samples
    }

    private fun parseLine(line: String): BatterySample? {
        val text = line.trim()
        if (text.isEmpty()) return null
        return try {
            val item = JSONObject(text)
            BatterySample(
                time = item.optLong("t"),
                level = item.optInt("l"),
                temperature = item.optDouble("temp").toFloat(),
                voltage = item.optInt("v"),
                status = item.optString("s", STATUS_UNKNOWN)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun writeFile(context: Context, samples: List<BatterySample>) {
        val file = File(context.filesDir, FILE_NAME)
        val tmp = File(context.filesDir, "$FILE_NAME.tmp")
        val builder = StringBuilder()
        samples.forEach { sample ->
            builder.append(
                JSONObject().apply {
                    put("t", sample.time)
                    put("l", sample.level)
                    put("temp", sample.temperature.toDouble())
                    put("v", sample.voltage)
                    put("s", sample.status)
                }.toString()
            ).append('\n')
        }
        try {
            tmp.writeText(builder.toString())
            if (file.exists()) file.delete()
            if (!tmp.renameTo(file)) {
                file.writeText(builder.toString())
                tmp.delete()
            }
        } catch (_: Exception) {
            tmp.delete()
        }
    }
}
