package com.example.batteryinfo.ui.screen

import android.content.Context
import android.graphics.Typeface
import android.content.res.ColorStateList
import android.os.Bundle
import android.util.TypedValue
import android.view.MenuItem
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.batteryinfo.R
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.data.BatteryForecast
import com.example.batteryinfo.data.BatteryHealth
import com.example.batteryinfo.data.BatteryHealthReport
import com.example.batteryinfo.data.BatteryHistory
import com.example.batteryinfo.data.BatterySample
import com.example.batteryinfo.data.BatteryStats
import com.example.batteryinfo.data.BatteryStatus
import com.example.batteryinfo.data.ForecastResult
import com.example.batteryinfo.ui.AskAi
import com.example.batteryinfo.ui.BaseActivity
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.appPalette
import com.example.batteryinfo.ui.views.LineChartView
import java.util.Locale

class BatteryDetailActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = ThemeHelper.applyTheme(this)
        super.onCreate(savedInstanceState)

        val metric = intent.getStringExtra(EXTRA_METRIC) ?: METRIC_LEVEL
        val title = intent.getStringExtra(EXTRA_TITLE) ?: getString(R.string.details_title)
        val currentValue = intent.getStringExtra(EXTRA_VALUE) ?: "—"

        actionBar?.title = title
        actionBar?.setDisplayHomeAsUpEnabled(true)

        val palette = appPalette(isDark)
        val unit = unitFor(metric)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(24))
        }

        content.addView(TextView(this).apply {
            text = currentValue
            textSize = 42f
            setTextColor(palette.textPrimary)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })

        val samples = BatteryHistory.getLast24h(this)
        val chartData = if (metric in CHART_METRICS) {
            samples.map { it.time to sampleValue(it, metric) }
        } else {
            emptyList()
        }

        if (chartData.size >= 2) {
            content.addView(LineChartView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(220)
                )
                setData(
                    data = chartData,
                    unit = unit,
                    lineColor = palette.accentAlt,
                    gridColor = palette.divider,
                    labelColor = palette.textSecondary
                )
            })

            val values = chartData.map { it.second }
            val min = values.minOrNull() ?: 0f
            val max = values.maxOrNull() ?: 0f
            val average = values.average()

            content.addView(TextView(this).apply {
                text = String.format(
                    Locale.getDefault(),
                    getString(R.string.chart_summary),
                    min, unit, max, unit, average, unit
                )
                textSize = 13f
                setTextColor(palette.textSecondary)
                setPadding(0, dp(8), 0, 0)
            })
        } else {
            content.addView(TextView(this).apply {
                text = getString(R.string.chart_not_enough)
                textSize = 14f
                setTextColor(palette.textSecondary)
                setPadding(0, dp(16), 0, 0)
            })
        }

        // Phase 2: SOH health test
        if (AppSettings.sohEnabled(this)) {
            val health = BatteryHealth.evaluate(this)
            if (health != null) {
                val label = if (health.sohPercent >= 80) R.string.soh_good else R.string.soh_replace
                content.addView(TextView(this).apply {
                    text = getString(R.string.soh_health, health.sohPercent, getString(label))
                    textSize = 14f
                    setTextColor(palette.textSecondary)
                    setPadding(0, dp(16), 0, 0)
                })
                content.addView(TextView(this).apply {
                    text = getString(R.string.soh_tips)
                    textSize = 13f
                    setTextColor(palette.textSecondary)
                    setPadding(0, dp(4), 0, 0)
                })
            }
        }

        // Phase 4: недельный отчёт-инфографика
        if (AppSettings.weeklyReportEnabled(this)) {
            content.addView(Button(this).apply {
                text = getString(R.string.share_weekly_report)
                textSize = 14f
                setTextColor(0xFFFFFFFF.toInt())
                backgroundTintList = ColorStateList.valueOf(palette.accentAlt)
                setOnClickListener { shareWeeklyReport() }
            }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) })
        }

        content.addView(TextView(this).apply {
            text = descriptionFor(metric)
            textSize = 14f
            setTextColor(palette.textSecondary)
            setPadding(0, dp(16), 0, 0)
        })

        content.addView(Button(this).apply {
            text = getString(R.string.ask_ai)
            textSize = 14f
            setTextColor(0xFFFFFFFF.toInt())
            backgroundTintList = ColorStateList.valueOf(palette.accent)
            setOnClickListener {
                AskAi.openChat(this@BatteryDetailActivity, "$title: $currentValue")
            }
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })

        if (AppSettings.aiDiagEnabled(this)) {
            val diagDays = AppSettings.aiDiagDays(this)
            content.addView(Button(this).apply {
                text = getString(R.string.chip_analyze_battery)
                textSize = 14f
                setTextColor(0xFFFFFFFF.toInt())
                backgroundTintList = ColorStateList.valueOf(palette.accent)
                setOnClickListener {
                    val stats = BatteryHistory.getStats(this@BatteryDetailActivity, diagDays)
                    val health = BatteryHealth.evaluate(this@BatteryDetailActivity)
                    val forecast = BatteryForecast.get(
                        this@BatteryDetailActivity,
                        BatteryStatus.read(this@BatteryDetailActivity)
                    )
                    val anomalies = computeAnomalies(this@BatteryDetailActivity, diagDays)
                    val prompt = buildDiagnosticPrompt(stats, health, forecast, anomalies)
                    AskAi.openChat(this@BatteryDetailActivity, prompt)
                }
            }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) })
        }

        setContentView(ScrollView(this).apply {
            setBackgroundColor(palette.background)
            addView(content)
        })
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun sampleValue(sample: BatterySample, metric: String): Float = when (metric) {
        METRIC_LEVEL -> sample.level.toFloat()
        METRIC_TEMPERATURE -> sample.temperature
        METRIC_VOLTAGE -> sample.voltage.toFloat()
        else -> 0f
    }

    private fun unitFor(metric: String): String = when (metric) {
        METRIC_LEVEL -> "%"
        METRIC_TEMPERATURE -> "°C"
        METRIC_VOLTAGE -> getString(R.string.unit_mv)
        METRIC_CURRENT -> getString(R.string.unit_ma)
        else -> ""
    }

    private fun descriptionFor(metric: String): String = when (metric) {
        METRIC_LEVEL -> getString(R.string.detail_desc_level)
        METRIC_TEMPERATURE -> getString(R.string.detail_desc_temperature)
        METRIC_VOLTAGE -> getString(R.string.detail_desc_voltage)
        METRIC_CURRENT -> getString(R.string.detail_desc_current)
        METRIC_CYCLES -> getString(R.string.detail_desc_cycles)
        METRIC_HEALTH -> getString(R.string.detail_desc_health)
        METRIC_SOURCE -> getString(R.string.detail_desc_source)
        else -> ""
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

    // ---------------------------------------------------------------- недельный отчёт

    private fun shareWeeklyReport() {
        try {
            val bitmap = buildWeeklyBitmap()
            val dir = java.io.File(cacheDir, "reports").apply { mkdirs() }
            val file = java.io.File(dir, "battery_weekly.png")
            java.io.FileOutputStream(file).use { out ->
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = androidx.core.content.FileProvider.getUriForFile(
                this, "$packageName.fileprovider", file
            )
            val share = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(
                android.content.Intent.createChooser(share, getString(R.string.share_weekly_report))
            )
        } catch (_: Exception) {
            android.widget.Toast.makeText(
                this, getString(R.string.share_weekly_failed), android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    /** Инфографика за неделю: рисуется вручную на Canvas, без внешних библиотек. */
    private fun buildWeeklyBitmap(): android.graphics.Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = android.graphics.Bitmap.createBitmap(
            width, height, android.graphics.Bitmap.Config.ARGB_8888
        )
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.parseColor("#0F1115"))

        val samples = BatteryHistory.getLastDays(this, 7)
        val stats = BatteryHistory.getStats(this, 7)
        val accent = android.graphics.Color.parseColor("#3FB950")
        val text = android.graphics.Color.parseColor("#E6E9EF")
        val dim = android.graphics.Color.parseColor("#98A2B3")

        val title = android.graphics.Paint().apply {
            color = text; textSize = 64f; isAntiAlias = true; isFakeBoldText = true
        }
        val label = android.graphics.Paint().apply {
            color = dim; textSize = 36f; isAntiAlias = true
        }
        val big = android.graphics.Paint().apply {
            color = accent; textSize = 160f; isAntiAlias = true; isFakeBoldText = true
        }
        val line = android.graphics.Paint().apply {
            color = accent
            strokeWidth = 8f
            isAntiAlias = true
            style = android.graphics.Paint.Style.STROKE
        }
        val grid = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#262B36"); strokeWidth = 3f
        }

        canvas.drawText("BatteryInfo", 80f, 140f, title)
        canvas.drawText(
            java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.getDefault())
                .format(java.util.Date()),
            80f, 200f, label
        )

        val level = samples.lastOrNull()?.level ?: 0
        canvas.drawText("$level%", 80f, 420f, big)
        canvas.drawText(getString(R.string.widget_level), 80f, 480f, label)

        val left = 80f
        val top = 560f
        val right = width - 80f
        val bottom = 980f
        for (i in 0..4) {
            val y = top + (bottom - top) * i / 4f
            canvas.drawLine(left, y, right, y, grid)
        }
        if (samples.size >= 2) {
            val start = samples.first().time
            val span = (samples.last().time - start).coerceAtLeast(1L)
            val path = android.graphics.Path()
            samples.forEachIndexed { index, sample ->
                val x = left + (right - left) * ((sample.time - start).toFloat() / span)
                val y = bottom - (bottom - top) * (sample.level / 100f)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(path, line)
        } else {
            canvas.drawText(getString(R.string.chart_not_enough), left, (top + bottom) / 2, label)
        }

        var y = 1080f
        if (stats != null) {
            canvas.drawText(
                "${getString(R.string.widget_temperature)}: " +
                    "${stats.minTemperature.toInt()}–${stats.maxTemperature.toInt()} °C",
                80f, y, label
            )
            y += 60f
            canvas.drawText(
                String.format(
                    java.util.Locale.getDefault(), "%.1f%%/h", stats.avgPercentPerHour
                ),
                80f, y, label
            )
        }
        canvas.drawText("vanikbag.github.io/test", 80f, 1290f, label)
        return bitmap
    }

    private fun computeAnomalies(context: Context, days: Int): String {
        val samples = BatteryHistory.getLastDays(context, days)
        if (samples.isEmpty()) return ""

        // Find day with fastest discharge
        var fastestDischarge = 0f
        var fastestDayText = ""
        for (i in 1 until samples.size) {
            val previous = samples[i - 1]
            val current = samples[i]
            val hours = (current.time - previous.time).toDouble() / 3_600_000.0
            if (hours <= 0) continue
            val discharge = previous.level - current.level
            if (discharge > fastestDischarge) {
                fastestDischarge = discharge.toFloat()
                val dayName = formatDayName(context, current.time)
                fastestDayText = "$dayName: ${discharge}%"
            }
        }

        // Find max temperature
        val maxTemp = samples.maxOf { it.temperature }
        val maxTempStr = String.format(Locale.getDefault(), "%.1f°C", maxTemp)

        return buildString {
            append("Fastest discharge: $fastestDayText\n")
            append("Max temperature: $maxTempStr\n")
        }
    }

    private fun buildDiagnosticPrompt(
        stats: BatteryStats?,
        health: BatteryHealthReport?,
        forecast: ForecastResult?,
        anomalies: String
    ): String {
        val diagDays = AppSettings.aiDiagDays(this)
        val prompt = buildString {
            append("Battery diagnostics summary:\n")
            if (stats != null) {
                append("  • Period: last $diagDays days\n")
                append("  • Min temp: ${stats.minTemperature}°C\n")
                append("  • Max temp: ${stats.maxTemperature}°C\n")
                append("  • Min level: ${stats.minLevel}%\n")
                append("  • Max level: ${stats.maxLevel}%\n")
                append("  • Avg drain: ${stats.avgPercentPerHour}%/hour\n")
                append("  • Samples: ${stats.samples}\n")
            }
            if (health != null) {
                append("  • SOH: ${health.sohPercent}%\n")
                append("  • Cycles: ${health.cycles}\n")
                append("  • Drain/hour: ${health.drainPerHour}%\n")
            }
            if (forecast != null) {
                append("  • Forecast: ${if (forecast.approximate) "approx" else "estimated"} time to full drain\n")
            }
            if (anomalies.isNotEmpty()) {
                append("  • Anomalies: $anomalies\n")
            }
            append("\nUser question: Proanalyzi state my battery and give recommendations")
        }
        return prompt.toString()
    }

    private fun formatDayName(context: Context, time: Long): String {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = time
        val dayIndex = calendar.get(java.util.Calendar.DAY_OF_WEEK)
        return when (dayIndex) {
            1 -> "Sunday"
            2 -> "Monday"
            3 -> "Tuesday"
            4 -> "Wednesday"
            5 -> "Thursday"
            6 -> "Friday"
            7 -> "Saturday"
            else -> "Unknown"
        }
    }

    companion object {
        const val EXTRA_METRIC = "metric"
        const val EXTRA_TITLE = "title"
        const val EXTRA_VALUE = "value"

        const val METRIC_LEVEL = "level"
        const val METRIC_TEMPERATURE = "temperature"
        const val METRIC_VOLTAGE = "voltage"
        const val METRIC_CURRENT = "current"
        const val METRIC_CYCLES = "cycles"
        const val METRIC_HEALTH = "health"
        const val METRIC_SOURCE = "source"

        private val CHART_METRICS = setOf(METRIC_LEVEL, METRIC_TEMPERATURE, METRIC_VOLTAGE)
    }
}
