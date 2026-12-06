package com.example.batteryinfo.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class BatterySample(
    val time: Long,
    val level: Int,
    val temperature: Float,
    val voltage: Int
)

object BatteryHistory {
    private const val PREFS_NAME = "battery_history"
    private const val KEY_SAMPLES = "samples"
    private const val MAX_AGE_MS = 24 * 60 * 60 * 1000L
    private const val MIN_INTERVAL_MS = 5 * 60 * 1000L
    private const val MIN_CHANGE_INTERVAL_MS = 60 * 1000L

    fun addSample(context: Context, info: BatteryInfo) {
        val now = System.currentTimeMillis()
        val samples = load(context).filter { now - it.time <= MAX_AGE_MS }.toMutableList()
        val last = samples.lastOrNull()

        val shouldAdd = last == null ||
                now - last.time >= MIN_INTERVAL_MS ||
                (last.level != info.level && now - last.time >= MIN_CHANGE_INTERVAL_MS)

        if (!shouldAdd) return

        samples.add(BatterySample(now, info.level, info.temperature, info.voltage))
        save(context, samples)
    }

    fun load(context: Context): List<BatterySample> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SAMPLES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val result = mutableListOf<BatterySample>()
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                result.add(
                    BatterySample(
                        time = item.optLong("t"),
                        level = item.optInt("l"),
                        temperature = item.optDouble("temp").toFloat(),
                        voltage = item.optInt("v")
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun save(context: Context, samples: List<BatterySample>) {
        val array = JSONArray()
        samples.forEach { sample ->
            array.put(JSONObject().apply {
                put("t", sample.time)
                put("l", sample.level)
                put("temp", sample.temperature.toDouble())
                put("v", sample.voltage)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SAMPLES, array.toString())
            .apply()
    }
}
