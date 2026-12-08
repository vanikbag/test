package com.example.batteryinfo.ui.screen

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
import com.example.batteryinfo.data.BatteryHistory
import com.example.batteryinfo.data.BatterySample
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
            val cycles = info.cycleCount ?: 0
            val typical = typicalDischarge(cycles)
            val sohPercent = calculateSoh(cycles, typical)
            val sohText = when {
                sohPercent >= 80 -> context.getString(R.string.soh_health, sohPercent.toInt(), R.string.soh_good)
                sohPercent >= 60 -> context.getString(R.string.soh_replace, sohPercent.toInt())
                else -> context.getString(R.string.soh_replace, sohPercent.toInt())
            }
            content.addView(TextView(this).apply {
                text = sohText
                textSize = 14f
                setTextColor(palette.textSecondary)
                setPadding(0, dp(16), 0, 0)
            })
            content.addView(TextView(this).apply {
                text = context.getString(R.string.soh_tips)
                textSize = 13f
                setTextColor(palette.textSecondary)
                setPadding(0, dp(4), 0, 0)
            })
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
        ).apply { topMargin = dp(16) })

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

    /** Typical discharge rates per cycle for popular phone models (mAh per cycle). */
    private val typicalDischargeMap = mapOf(
        "iPhone 15" to 0.5,
        "iPhone 14" to 0.5,
        "Samsung Galaxy S24" to 0.6,
        "Samsung Galaxy S23" to 0.6,
        "Google Pixel 8" to 0.55,
        "OnePlus 12" to 0.58,
        "Default" to 0.55
    )

    /** Calculate estimated SOH based on cycles and discharge rate. */
    private fun calculateSoh(cycles: Int, typicalPerCycle: Double): Int {
        if (cycles <= 0) return 100
        // Estimate total capacity loss: assume 1% loss per 10 cycles + additional based on discharge rate
        val cycleLoss = (cycles / 10).coerceAtMost(100)
        val dischargeFactor = typicalPerCycle * 20  // scale factor
        val totalLoss = cycleLoss + dischargeFactor
        return (100 - totalLoss).coerceAtLeast(0).coerceAtMost(100)
    }

    /** Get typical discharge rate - uses default since model detection is complex. */
    private fun typicalDischarge(cycles: Int): Double = typicalDischargeMap["Default"]!!

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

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
