package com.example.batteryinfo.data

import android.content.Context
import com.example.batteryinfo.R

/** Текстовый отчёт о батарее для анализа через AI. */
object BatteryReport {
    fun build(context: Context): String {
        val info = BatteryStatus.read(context)
        val eta = BatteryEstimator.minutesToFull(context, info)
        val samples = BatteryHistory.getLast24h(context)
        val levels = samples.map { it.level }

        return buildString {
            append(context.getString(R.string.report_title)).append("\n")
            append(context.getString(R.string.report_level, info.level)).append("\n")
            append(context.getString(R.string.report_temperature, info.temperature)).append("\n")
            append(context.getString(R.string.report_voltage, info.voltage)).append("\n")
            append(context.getString(R.string.report_current, info.currentNowUa / 1000)).append("\n")
            append(context.getString(R.string.report_health, info.health)).append("\n")
            append(context.getString(R.string.report_source, info.chargingSource)).append("\n")
            append(
                context.getString(
                    R.string.report_cycles,
                    info.cycleCount?.toString() ?: context.getString(R.string.cycles_unavailable)
                )
            ).append("\n")
            append(
                context.getString(
                    R.string.report_eta,
                    eta?.let { BatteryEstimator.format(context, it) } ?: "—"
                )
            )
            if (samples.isNotEmpty()) {
                append("\n").append(
                    context.getString(
                        R.string.report_history,
                        levels.minOrNull() ?: 0,
                        levels.maxOrNull() ?: 0,
                        levels.average().toInt(),
                        samples.size
                    )
                )
            }
        }
    }
}
