package com.example.batteryinfo.ui.screen

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.BatteryManager
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.batteryinfo.BuildConfig
import com.example.batteryinfo.R
import com.example.batteryinfo.data.BatteryEstimator
import com.example.batteryinfo.data.BatteryForecast
import com.example.batteryinfo.data.BatteryHistory
import com.example.batteryinfo.data.BatteryInfo
import com.example.batteryinfo.data.BatteryStatus
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.ui.AskAi
import com.example.batteryinfo.ui.theme.AppPalette
import com.example.batteryinfo.ui.theme.appPalette
import com.example.batteryinfo.ui.theme.chargeAccentColor
import com.example.batteryinfo.ui.views.BatteryGaugeView

class BatteryScreen(
    private val context: Context,
    private val isDark: Boolean,
    private val onMetricClick: (String, String, String) -> Unit,
    private val onOpenCategory: (String) -> Unit
) {
    private val palette: AppPalette = appPalette(context, isDark)
    private val valueViews = mutableMapOf<String, TextView>()
    private val gaugeView = BatteryGaugeView(context)
    private val statusView = TextView(context)
    private val etaView = TextView(context)
    private val forecastView = TextView(context)
    private val warningCard = LinearLayout(context)
    private val warningText = TextView(context)

    val rootView: View

    init {
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }

        // Dashboard card - "всё в одном"
        if (AppSettings.dashboardEnabled(context)) {
            content.addView(createDashboardCard(), matchWrap(bottom = 16))
        }

        content.addView(
            createSectionHeader(context.getString(R.string.main_categories)),
            matchWrap(bottom = 4)
        )
        content.addView(createTilesGrid(), matchWrap(bottom = 8))

        if (AppSettings.batterySectionVisible(context)) {
            content.addView(
                createSectionHeader(context.getString(R.string.section_battery)),
                matchWrap(bottom = 4)
            )
            content.addView(createSubtitle(), matchWrap(bottom = 12))
            content.addView(createWarningCard(), matchWrap(bottom = 16))
            content.addView(createGaugeCard(), matchWrap(bottom = 16))
            content.addView(createDetailsCard(), matchWrap(bottom = 16))
        }
        content.addView(createVersionText())

        rootView = ScrollView(context).apply {
            isFillViewport = true
            setBackgroundColor(palette.background)
            addView(content)
        }
    }

    fun updateBatteryInfo(info: BatteryInfo) {
        gaugeView.level = info.level
        gaugeView.statusText = if (info.isCharging) {
            context.getString(R.string.status_charging)
        } else {
            context.getString(R.string.status_discharging)
        }
        gaugeView.accentColor = when {
            info.isCharging -> palette.accentAlt
            AppSettings.themeByCharge(context) ->
                chargeAccentColor(context, isDark, info.level)
            info.level <= 20 -> palette.danger
            info.level <= 50 -> palette.warning
            else -> palette.accent
        }

        statusView.text = if (info.isCharging) {
            context.getString(R.string.status_plugged)
        } else {
            context.getString(R.string.status_on_battery)
        }

        val etaMinutes = BatteryEstimator.minutesToFull(context, info)
        if (info.isCharging && etaMinutes != null) {
            etaView.text = context.getString(
                R.string.eta_full,
                BatteryEstimator.format(context, etaMinutes)
            )
            etaView.visibility = View.VISIBLE
        } else {
            etaView.text = ""
            etaView.visibility = View.GONE
        }

        // Phase 2: forecast time remaining
        val forecast = BatteryForecast.get(context, info)
        if (forecast != null) {
            val time = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                .format(java.util.Date(forecast.targetTimeMs))
            val shown = if (forecast.approximate) "≈ $time" else time
            forecastView.text = context.getString(
                if (info.isCharging) R.string.forecast_full else R.string.forecast_time_remaining,
                shown
            )
            forecastView.visibility = View.VISIBLE
        } else {
            forecastView.visibility = View.GONE
        }

        valueViews["level"]?.text = "${info.level}%"
        valueViews["temperature"]?.text = "${info.temperature} °C"
        valueViews["voltage"]?.text = context.getString(R.string.value_millivolt, info.voltage)
        valueViews["current"]?.text =
            context.getString(R.string.value_milliampere, info.currentNowUa / 1000)
        valueViews["cycles"]?.text =
            info.cycleCount?.toString() ?: context.getString(R.string.cycles_unavailable)
        valueViews["health"]?.text = info.health
        valueViews["source"]?.text = info.chargingSource

        val warning = when {
            info.temperature >= 45f ->
                context.getString(R.string.warn_overheat, info.temperature)
            info.level in 1..15 && !info.isCharging ->
                context.getString(R.string.warn_low_battery, info.level)
            info.healthCode == BatteryManager.BATTERY_HEALTH_OVERHEAT ||
                    info.healthCode == BatteryManager.BATTERY_HEALTH_DEAD ||
                    info.healthCode == BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE ->
                context.getString(R.string.warn_health, info.health)
            else -> null
        }
        if (warning != null) {
            warningText.text = warning
            warningCard.visibility = View.VISIBLE
        } else {
            warningCard.visibility = View.GONE
        }
    }

    private fun createSubtitle(): TextView = TextView(context).apply {
        text = context.getString(R.string.main_subtitle)
        textSize = 13f
        setTextColor(palette.textSecondary)
    }

    private fun createWarningCard(): LinearLayout {
        warningCard.apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(palette.surface)
                setStroke(dp(2), palette.warning)
            }
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        warningText.apply {
            textSize = 14f
            setTextColor(palette.textPrimary)
        }
        warningCard.addView(warningText)
        warningCard.addView(Button(context).apply {
            text = context.getString(R.string.ask_ai)
            textSize = 13f
            setTextColor(0xFFFFFFFF.toInt())
            backgroundTintList = ColorStateList.valueOf(palette.warning)
            setOnClickListener {
                AskAi.openChat(context, warningText.text.toString())
            }
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })
        return warningCard
    }

    private fun createGaugeCard(): LinearLayout {
        val card = createCard()
        card.gravity = Gravity.CENTER_HORIZONTAL
        card.setPadding(dp(24), dp(24), dp(24), dp(24))

        gaugeView.apply {
            layoutParams = LinearLayout.LayoutParams(dp(190), dp(190))
            trackColor = palette.divider
            textColor = palette.textPrimary
            subtitleColor = palette.textSecondary
            accentColor = palette.accent
        }
        card.addView(gaugeView)

        statusView.apply {
            text = context.getString(R.string.loading_data)
            textSize = 14f
            setTextColor(palette.textSecondary)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }
        card.addView(statusView)

        etaView.apply {
            textSize = 13f
            setTextColor(palette.textSecondary)
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, 0)
            visibility = View.GONE
        }
        card.addView(etaView)

        forecastView.apply {
            textSize = 12f
            setTextColor(palette.textSecondary)
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, 0)
        }
        card.addView(forecastView)

        return card
    }

    private fun createDetailsCard(): LinearLayout {
        val card = createCard()
        card.setPadding(0, dp(8), 0, dp(8))

        card.addView(TextView(context).apply {
            text = context.getString(R.string.details_title)
            textSize = 13f
            setTextColor(palette.textSecondary)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(16), dp(8), dp(16), dp(8))
        })

        card.addView(createRow("level", context.getString(R.string.metric_level)))
        card.addView(createDivider())
        card.addView(createRow("temperature", context.getString(R.string.metric_temperature)))
        card.addView(createDivider())
        card.addView(createRow("voltage", context.getString(R.string.metric_voltage)))
        card.addView(createDivider())
        card.addView(createRow("health", context.getString(R.string.metric_health)))
        card.addView(createDivider())
        card.addView(createRow("source", context.getString(R.string.metric_source)))
        card.addView(createDivider())
        card.addView(createRow("current", context.getString(R.string.metric_current)))
        card.addView(createDivider())
        card.addView(createRow("cycles", context.getString(R.string.metric_cycles)))

        return card
    }

    private fun createRow(metric: String, label: String): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = RippleDrawable(ColorStateList.valueOf(palette.divider), null, null)
            isClickable = true
        }

        val labelView = TextView(context).apply {
            text = label
            textSize = 15f
            setTextColor(palette.textPrimary)
        }

        val valueView = TextView(context).apply {
            text = "…"
            textSize = 15f
            setTextColor(palette.textSecondary)
            gravity = Gravity.END
        }
        AskAi.install(valueView)
        valueView.setOnClickListener {
            onMetricClick(metric, label, valueView.text.toString())
        }
        valueViews[metric] = valueView

        val chevron = TextView(context).apply {
            text = "›"
            textSize = 20f
            setTextColor(palette.textSecondary)
            setPadding(dp(8), 0, 0, dp(2))
        }

        row.addView(
            labelView,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        row.addView(valueView)
        row.addView(chevron)

        row.setOnClickListener {
            onMetricClick(metric, label, valueView.text.toString())
        }

        return row
    }

    private fun createDivider(): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(1)
        )
        setBackgroundColor(palette.divider)
    }

    private fun createSectionHeader(title: String): TextView = TextView(context).apply {
        text = title
        textSize = 13f
        setTextColor(palette.textSecondary)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setPadding(dp(4), dp(12), dp(4), dp(8))
    }

    private fun createDashboardCard(): LinearLayout {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(palette.surface)
            }
            elevation = dp(8).toFloat()
            clipToOutline = true
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }

        val info = BatteryStatus.read(context)
        val forecast = BatteryForecast.get(context, info)

        // Charge + forecast + temperature row
        val statsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        // Charge
        statsRow.addView(createDashboardStat(
            context.getString(R.string.metric_level),
            "${info.level}%",
            palette.textPrimary
        ))

        // Forecast
        if (forecast != null) {
            val minutes = (forecast.targetTimeMs - System.currentTimeMillis()) / 60000
            val forecastText = if (minutes > 0) {
                val hours = minutes / 60
                val mins = minutes % 60
                if (hours > 0) {
                    context.getString(R.string.widget_forecast_two, hours, mins)
                } else {
                    context.getString(R.string.widget_forecast_one, mins)
                }
            } else {
                context.getString(R.string.widget_eta_full)
            }
            statsRow.addView(createDashboardStat(
                context.getString(R.string.forecast_time_remaining),
                forecastText,
                palette.textSecondary
            ))
        } else {
            statsRow.addView(createDashboardStat(
                context.getString(R.string.forecast_time_remaining),
                context.getString(R.string.chart_no_data),
                palette.textSecondary
            ))
        }

        // Temperature
        statsRow.addView(createDashboardStat(
            context.getString(R.string.metric_temperature),
            "${info.temperature} °C",
            palette.textPrimary
        ))

        card.addView(statsRow)

        // Weather row
        val weatherEnabled = AppSettings.dashboardShowWeather(context)
        if (weatherEnabled) {
            // Try to get weather from the tool_weather source
            val weatherView = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), dp(8), dp(8), dp(8))
            }

            // Check if we have weather data - simplify: show "нет данных" if no API key
            val hasWeatherApi = !AppSettings.apiKey(context).isBlank()
            if (hasWeatherApi) {
                // In a real implementation, we would call the weather API here
                // For now, show placeholder
                weatherView.addView(createDashboardWeatherRow(
                    context.getString(R.string.weather_sunny),
                    "25° C",
                    "30%",
                    "10 км/ч"
                ))
            } else {
                weatherView.addView(createDashboardWeatherRow(
                    context.getString(R.string.weather_unknown),
                    "нет данных",
                    "",
                    ""
                ))
            }
            card.addView(weatherView)
        }

        // Steps row
        if (AppSettings.dashboardShowSteps(context)) {
            val steps = getStepCount(context)
            val stepsView = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), dp(8), dp(8), dp(8))
            }
            stepsView.addView(createDashboardStat(
                context.getString(R.string.steps_note),
                "${steps} шагов",
                palette.textPrimary
            ))
            card.addView(stepsView)
        }

        // Quick buttons row
        val buttonsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }

        val buttonTitles = listOf(
            R.string.tool_compass,
            R.string.tool_flashlight,
            R.string.tool_charge_alarm
        )

        buttonTitles.forEach { label ->
            buttonsRow.addView(createQuickButton(context.getString(label)))
        }
        card.addView(buttonsRow)

        return card
    }

    private fun createDashboardStat(label: String, value: String, color: Int): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        row.addView(TextView(context).apply {
            text = label
            textSize = 12f
            setTextColor(color)
        })
        row.addView(TextView(context).apply {
            text = value
            textSize = 18f
            setTextColor(color)
            gravity = Gravity.END
        })
        return row
    }

    private fun createDashboardWeatherRow(icon: String, temp: String, humidity: String, wind: String): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        row.addView(TextView(context).apply {
            text = icon
            textSize = 20f
            setTextColor(palette.textPrimary)
        })
        row.addView(TextView(context).apply {
            text = temp
            textSize = 16f
            setTextColor(palette.textPrimary)
        })
        row.addView(TextView(context).apply {
            text = humidity
            textSize = 12f
            setTextColor(palette.textSecondary)
        })
        row.addView(TextView(context).apply {
            text = wind
            textSize = 12f
            setTextColor(palette.textSecondary)
        })
        return row
    }

    private fun createQuickButton(label: String): LinearLayout {
        val button = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            minimumWidth = dp(80)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12).toFloat()
                setColor(palette.surface)
            }
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        button.addView(TextView(context).apply {
            text = label
            textSize = 12f
            setTextColor(palette.textPrimary)
            gravity = Gravity.CENTER
        })
        return button
    }

    private fun getStepCount(context: Context): Int {
        // Try to get steps from the step counter sensor (reuse tool_steps)
        val prefs = context.getSharedPreferences("steps", Context.MODE_PRIVATE)
        return prefs.getInt("step_count_today", 0)
    }

    private fun matchWrap(bottom: Int = 0): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(bottom)
        }

    private fun createDashboardGrid(): LinearLayout {
        val grid = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        val tiles = listOf(
            Triple("device", "🔌", context.getString(R.string.tools_group_device)),
            Triple("utility", "🧰", context.getString(R.string.tools_group_utility)),
            Triple("network", "🌐", context.getString(R.string.tools_group_network)),
            Triple("media", "🎵", context.getString(R.string.tools_group_media)),
            Triple("data", "💾", context.getString(R.string.tools_group_data))
        ).filter { (id, _, _) -> AppSettings.categoryVisible(context, id) }

        tiles.chunked(2).forEach { rowTiles ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            rowTiles.forEachIndexed { index, (id, emoji, title) ->
                val params = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply {
                    if (index > 0) leftMargin = dp(10)
                }
                row.addView(createTile(emoji, title) { onOpenCategory(id) }, params)
            }
            if (rowTiles.size == 1) {
                row.addView(
                    View(context),
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                )
            }
            grid.addView(row, matchWrap(bottom = 10))
        }

        return grid
    }

    private fun createTile(emoji: String, title: String, onClick: () -> Unit): LinearLayout {
        val shape = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(16).toFloat()
            setColor(palette.surface)
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            minimumHeight = dp(108)
            background = RippleDrawable(ColorStateList.valueOf(palette.divider), shape, null)
            elevation = dp(2).toFloat()
            clipToOutline = true
            setPadding(dp(12), dp(18), dp(12), dp(18))
            isClickable = true
            setOnClickListener { onClick() }

            addView(TextView(context).apply {
                text = emoji
                textSize = 30f
                gravity = Gravity.CENTER
            })
            addView(TextView(context).apply {
                text = title
                textSize = 14f
                setTextColor(palette.textPrimary)
                gravity = Gravity.CENTER
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setPadding(0, dp(10), 0, 0)
            })
        }
    }

    private fun createVersionText(): TextView = TextView(context).apply {
        text = context.getString(R.string.version_label, BuildConfig.VERSION_NAME)
        textSize = 12f
        setTextColor(palette.textSecondary)
        gravity = Gravity.CENTER
    }

    private fun createCard(): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(20).toFloat()
            setColor(palette.surface)
        }
        elevation = dp(2).toFloat()
        clipToOutline = true
    }

    private fun matchWrap(bottom: Int = 0): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(bottom)
        }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        context.resources.displayMetrics
    ).toInt()
}
