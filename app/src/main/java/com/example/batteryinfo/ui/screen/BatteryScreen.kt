package com.example.batteryinfo.ui.screen

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.BatteryManager
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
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
import com.example.batteryinfo.ui.help.HelpTopic
import com.example.batteryinfo.ui.help.attachHelp
import com.example.batteryinfo.ui.theme.AppPalette
import com.example.batteryinfo.ui.theme.Glass
import com.example.batteryinfo.ui.theme.GlassRadius
import com.example.batteryinfo.ui.theme.appPalette
import com.example.batteryinfo.ui.theme.chargeAccentColor
import com.example.batteryinfo.ui.theme.dp
import com.example.batteryinfo.ui.theme.matchWrap
import com.example.batteryinfo.ui.theme.maxContentWidth
import com.example.batteryinfo.ui.theme.withAlpha
import com.example.batteryinfo.ui.tools.ToolsActivity
import com.example.batteryinfo.ui.views.BatteryGaugeView

class BatteryScreen(
    private val context: Context,
    private val isDark: Boolean,
    private val onMetricClick: (String, String, String) -> Unit,
    private val onOpenCategory: (String) -> Unit,
    private val onOpenTool: (String, String) -> Unit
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
            setPadding(context.dp(16), context.dp(16), context.dp(16), context.dp(24))
        }

        // Dashboard card - "всё в одном"
        if (AppSettings.dashboardEnabled(context)) {
            content.addView(createDashboardCard(), context.matchWrap(bottom = 16))
        }

        content.addView(
            createSectionHeader(context.getString(R.string.main_categories)),
            context.matchWrap(bottom = 4)
        )
        content.addView(createTilesGrid(), context.matchWrap(bottom = 8))

        if (AppSettings.batterySectionVisible(context)) {
            content.addView(
                createSectionHeader(context.getString(R.string.section_battery)),
                context.matchWrap(bottom = 4)
            )
            content.addView(createSubtitle(), context.matchWrap(bottom = 12))
            content.addView(createWarningCard(), context.matchWrap(bottom = 16))
            content.addView(createGaugeCard(), context.matchWrap(bottom = 16))
            content.addView(createDetailsCard(), context.matchWrap(bottom = 16))
        }
        content.addView(createVersionText())

        val contentFrame = FrameLayout(context).apply {
            addView(
                content,
                FrameLayout.LayoutParams(
                    context.maxContentWidth(),
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER_HORIZONTAL
                )
            )
        }

        rootView = ScrollView(context).apply {
            isFillViewport = true
            addView(contentFrame)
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
            background = Glass.background(
                context,
                palette,
                radius = GlassRadius.CARD,
                borderColor = palette.warning
            )
            setPadding(context.dp(16), context.dp(14), context.dp(16), context.dp(14))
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
        ).apply { topMargin = context.dp(8) })
        return warningCard
    }

    private fun createGaugeCard(): LinearLayout {
        val card = Glass.card(context, palette, strong = true)
        card.gravity = Gravity.CENTER_HORIZONTAL
        card.setPadding(context.dp(24), context.dp(24), context.dp(24), context.dp(24))

        gaugeView.apply {
            layoutParams = LinearLayout.LayoutParams(context.dp(190), context.dp(190))
            trackColor = withAlpha(palette.divider, 0x66)
            glowColor = palette.accent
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
            setPadding(0, context.dp(8), 0, 0)
        }
        card.addView(statusView)

        etaView.apply {
            textSize = 13f
            setTextColor(palette.textSecondary)
            gravity = Gravity.CENTER
            setPadding(0, context.dp(4), 0, 0)
            visibility = View.GONE
        }
        card.addView(etaView)

        forecastView.apply {
            textSize = 12f
            setTextColor(palette.textSecondary)
            gravity = Gravity.CENTER
            setPadding(0, context.dp(4), 0, 0)
        }
        card.addView(forecastView)

        return card
    }

    private fun createDetailsCard(): LinearLayout {
        val card = createCard()
        card.setPadding(0, context.dp(8), 0, context.dp(8))

        card.addView(TextView(context).apply {
            text = context.getString(R.string.details_title)
            textSize = 13f
            setTextColor(palette.textSecondary)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(context.dp(16), context.dp(8), context.dp(16), context.dp(8))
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
            setPadding(context.dp(16), context.dp(14), context.dp(16), context.dp(14))
            background = Glass.ripple(palette, null)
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
            setPadding(context.dp(8), 0, 0, context.dp(2))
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
        // Long-press на строке (кроме selectable valueView) открывает справку.
        HelpTopic.forMetric(metric)?.let { row.attachHelp(label, it) }

        return row
    }

    private fun createDivider(): View = Glass.divider(context, palette)

    private fun createSectionHeader(title: String): TextView = TextView(context).apply {
        text = title
        textSize = 13f
        setTextColor(palette.textSecondary)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setPadding(context.dp(4), context.dp(12), context.dp(4), context.dp(8))
    }

    private fun createDashboardCard(): LinearLayout {
        val card = Glass.card(context, palette, strong = true)
        card.setPadding(context.dp(16), context.dp(24), context.dp(16), context.dp(24))

        val info = BatteryStatus.read(context)
        val forecast = BatteryForecast.get(context, info)

        // Charge + forecast + temperature row: три равные колонки с зазором.
        val statsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val stats = mutableListOf<LinearLayout>()

        // Charge
        stats.add(createDashboardStat(
            context.getString(R.string.metric_level),
            "${info.level}%",
            HelpTopic.LEVEL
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
            stats.add(createDashboardStat(
                context.getString(R.string.metric_forecast),
                forecastText,
                HelpTopic.FORECAST
            ))
        } else {
            stats.add(createDashboardStat(
                context.getString(R.string.metric_forecast),
                context.getString(R.string.chart_no_data),
                HelpTopic.FORECAST
            ))
        }

        // Temperature
        stats.add(createDashboardStat(
            context.getString(R.string.metric_temperature),
            "${info.temperature} °C",
            HelpTopic.TEMPERATURE
        ))

        stats.forEachIndexed { index, stat ->
            statsRow.addView(stat, LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                if (index < stats.lastIndex) marginEnd = context.dp(12)
            })
        }

        card.addView(statsRow)

        // Weather row — берём последние реальные данные из инструмента «Погода».
        if (AppSettings.dashboardShowWeather(context)) {
            val weatherView = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(context.dp(8), context.dp(8), context.dp(8), context.dp(8))
            }
            val weather = getCachedWeather(context)
            if (weather != null) {
                weatherView.addView(
                    createDashboardWeatherRow(
                        weather.emoji,
                        weather.temperature,
                        weather.city,
                        listOf(weather.description, weather.details)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                    )
                )
            } else {
                weatherView.addView(
                    createDashboardWeatherRow(
                        "🌡",
                        context.getString(R.string.no_data),
                        context.getString(R.string.weather_unknown),
                        ""
                    )
                )
            }
            card.addView(weatherView)
        }

        // Steps row
        if (AppSettings.dashboardShowSteps(context)) {
            val steps = getStepCount(context)
            val stepsView = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(context.dp(8), context.dp(8), context.dp(8), context.dp(8))
            }
            stepsView.addView(createDashboardStat(
                context.getString(R.string.metric_steps),
                context.getString(R.string.steps_count, steps),
                HelpTopic.STEPS
            ))
            card.addView(stepsView)
        }

        // Quick buttons row
        if (AppSettings.dashboardShowTools(context)) {
            val buttonsRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(context.dp(8), context.dp(8), context.dp(8), context.dp(8))
            }

            val quickButtons = listOf(
                Triple(R.string.tool_compass, HelpTopic.COMPASS) {
                    onOpenTool("device", ToolsActivity.TOOL_COMPASS)
                },
                Triple(R.string.tool_flashlight, HelpTopic.FLASHLIGHT) {
                    onOpenTool("utility", ToolsActivity.TOOL_FLASHLIGHT)
                },
                Triple(R.string.tool_charge_alarm, HelpTopic.CHARGE_ALARM) {
                    onOpenTool("utility", ToolsActivity.TOOL_CHARGE_ALARM)
                }
            )

            quickButtons.forEachIndexed { index, (label, help, action) ->
                buttonsRow.addView(
                    createQuickButton(context.getString(label), help, action),
                    LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply {
                        if (index > 0) marginStart = context.dp(6)
                    }
                )
            }
            card.addView(buttonsRow)
        }

        return card
    }

    /** Подпись — вторичным цветом, значение — основным. */
    private fun createDashboardStat(
        label: String,
        value: String,
        help: HelpTopic? = null
    ): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, context.dp(4), 0, context.dp(4))
        }
        if (help != null) row.attachHelp(label, help)
        row.addView(TextView(context).apply {
            text = label
            textSize = 12f
            setTextColor(palette.textSecondary)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        })
        row.addView(TextView(context).apply {
            text = value
            textSize = 18f
            setTextColor(palette.textPrimary)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.START
        })
        return row
    }

    private fun createDashboardWeatherRow(
        icon: String,
        temperature: String,
        description: String,
        details: String
    ): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, context.dp(4), 0, context.dp(4))
        }
        row.addView(TextView(context).apply {
            text = icon
            textSize = 20f
            setTextColor(palette.textPrimary)
        })
        row.addView(TextView(context).apply {
            text = temperature
            textSize = 16f
            setTextColor(palette.textPrimary)
        })
        row.addView(TextView(context).apply {
            text = description
            textSize = 12f
            setTextColor(palette.textSecondary)
        })
        if (details.isNotBlank()) {
            row.addView(TextView(context).apply {
                text = details
                textSize = 12f
                setTextColor(palette.textSecondary)
            })
        }
        return row
    }

    /** Последние данные, которые сохранил инструмент «Погода». */
    private data class CachedWeather(
        val city: String,
        val temperature: String,
        val emoji: String,
        val description: String,
        val details: String
    )

    private fun getCachedWeather(context: Context): CachedWeather? {
        val prefs = context.getSharedPreferences("tools_memory", Context.MODE_PRIVATE)
        val city = prefs.getString("weather_city", null) ?: return null
        val temperature = prefs.getString("weather_temp", "") ?: ""
        if (temperature.isBlank()) return null
        val savedAt = prefs.getLong("weather_time", 0L)
        val maxAge = 12 * 60 * 60 * 1000L
        if (savedAt > 0L && System.currentTimeMillis() - savedAt > maxAge) return null
        return CachedWeather(
            city = city,
            temperature = temperature,
            emoji = prefs.getString("weather_emoji", "") ?: "",
            description = prefs.getString("weather_desc", "") ?: "",
            details = prefs.getString("weather_details", "") ?: ""
        )
    }

    private fun createQuickButton(
        label: String,
        help: HelpTopic,
        onClick: () -> Unit
    ): LinearLayout {
        val button = Glass.pressableCard(context, palette, radius = 12).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            minimumWidth = context.dp(80)
            setPadding(context.dp(12), context.dp(8), context.dp(12), context.dp(8))
            setOnClickListener { onClick() }
        }
        button.addView(TextView(context).apply {
            text = label
            textSize = 12f
            setTextColor(palette.textPrimary)
            gravity = Gravity.CENTER
        })
        button.attachHelp(label, help)
        return button
    }

    private fun getStepCount(context: Context): Int {
        // Шаги пишет инструмент «Шагомер»; данные прошлого дня не показываем.
        val prefs = context.getSharedPreferences("steps", Context.MODE_PRIVATE)
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        if (prefs.getString("day", "") != today) return 0
        return prefs.getInt("step_count_today", 0)
    }

    private fun createTilesGrid(): LinearLayout {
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
                    if (index > 0) leftMargin = context.dp(10)
                }
                row.addView(
                    createTile(emoji, title, tileHelp(id)) { onOpenCategory(id) },
                    params
                )
            }
            if (rowTiles.size == 1) {
                row.addView(
                    View(context),
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                )
            }
            grid.addView(row, context.matchWrap(bottom = 10))
        }

        return grid
    }

    private fun tileHelp(id: String): HelpTopic? = when (id) {
        "device" -> HelpTopic.TOOLS_DEVICE
        "utility" -> HelpTopic.TOOLS_UTILITY
        "network" -> HelpTopic.TOOLS_NETWORK
        "media" -> HelpTopic.TOOLS_MEDIA
        "data" -> HelpTopic.TOOLS_DATA
        else -> null
    }

    private fun createTile(
        emoji: String,
        title: String,
        help: HelpTopic?,
        onClick: () -> Unit
    ): LinearLayout =
        Glass.pressableCard(context, palette, radius = GlassRadius.TILE).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            minimumHeight = context.dp(108)
            setPadding(context.dp(12), context.dp(18), context.dp(12), context.dp(18))
            setOnClickListener { onClick() }
            if (help != null) attachHelp(title, help)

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
                setPadding(0, context.dp(10), 0, 0)
            })
        }

    private fun createVersionText(): TextView = TextView(context).apply {
        text = context.getString(R.string.version_label, BuildConfig.VERSION_NAME)
        textSize = 12f
        setTextColor(palette.textSecondary)
        gravity = Gravity.CENTER
    }

    private fun createCard(): LinearLayout = Glass.card(context, palette)
}
