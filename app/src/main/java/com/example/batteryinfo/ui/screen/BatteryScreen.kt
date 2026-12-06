package com.example.batteryinfo.ui.screen

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.batteryinfo.BuildConfig
import com.example.batteryinfo.data.BatteryEstimator
import com.example.batteryinfo.data.BatteryInfo
import com.example.batteryinfo.ui.theme.AppPalette
import com.example.batteryinfo.ui.theme.appPalette
import com.example.batteryinfo.ui.views.BatteryGaugeView

class BatteryScreen(
    private val context: Context,
    isDark: Boolean,
    private val onMetricClick: (String, String, String) -> Unit
) {
    private val palette: AppPalette = appPalette(isDark)
    private val valueViews = mutableMapOf<String, TextView>()
    private val gaugeView = BatteryGaugeView(context)
    private val statusView = TextView(context)
    private val etaView = TextView(context)

    val rootView: View

    init {
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }

        content.addView(createSubtitle(), matchWrap(bottom = 16))
        content.addView(createGaugeCard(), matchWrap(bottom = 16))
        content.addView(createDetailsCard(), matchWrap(bottom = 16))
        content.addView(createVersionText())

        rootView = ScrollView(context).apply {
            isFillViewport = true
            setBackgroundColor(palette.background)
            addView(content)
        }
    }

    fun updateBatteryInfo(info: BatteryInfo) {
        gaugeView.level = info.level
        gaugeView.statusText = if (info.isCharging) "Заряжается" else "Разряжается"
        gaugeView.accentColor = when {
            info.isCharging -> palette.accentAlt
            info.level <= 20 -> palette.danger
            info.level <= 50 -> palette.warning
            else -> palette.accent
        }

        statusView.text = if (info.isCharging) {
            "Подключено к источнику питания"
        } else {
            "Работает от аккумулятора"
        }

        val etaMinutes = BatteryEstimator.minutesToFull(context, info)
        if (info.isCharging && etaMinutes != null) {
            etaView.text = "До полного заряда: ≈ ${BatteryEstimator.format(etaMinutes)}"
            etaView.visibility = View.VISIBLE
        } else {
            etaView.text = ""
            etaView.visibility = View.GONE
        }

        valueViews["level"]?.text = "${info.level}%"
        valueViews["temperature"]?.text = "${info.temperature} °C"
        valueViews["voltage"]?.text = "${info.voltage} мВ"
        valueViews["health"]?.text = info.health
        valueViews["source"]?.text = info.chargingSource
    }

    private fun createSubtitle(): TextView = TextView(context).apply {
        text = "Состояние аккумулятора в реальном времени"
        textSize = 13f
        setTextColor(palette.textSecondary)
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
            text = "Загрузка данных…"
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

        return card
    }

    private fun createDetailsCard(): LinearLayout {
        val card = createCard()
        card.setPadding(0, dp(8), 0, dp(8))

        card.addView(TextView(context).apply {
            text = "Подробности"
            textSize = 13f
            setTextColor(palette.textSecondary)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(16), dp(8), dp(16), dp(8))
        })

        card.addView(createRow("level", "Заряд"))
        card.addView(createDivider())
        card.addView(createRow("temperature", "Температура"))
        card.addView(createDivider())
        card.addView(createRow("voltage", "Напряжение"))
        card.addView(createDivider())
        card.addView(createRow("health", "Состояние"))
        card.addView(createDivider())
        card.addView(createRow("source", "Источник питания"))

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

    private fun createVersionText(): TextView = TextView(context).apply {
        text = "Версия ${BuildConfig.VERSION_NAME}"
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
