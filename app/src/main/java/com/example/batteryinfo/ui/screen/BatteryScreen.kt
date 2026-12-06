package com.example.batteryinfo.ui.screen

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.batteryinfo.data.BatteryInfo

class BatteryScreen(context: Context) {

    val rootView: View

    private val levelView: TextView
    private val statusView: TextView
    private val sourceView: TextView
    private val temperatureView: TextView
    private val voltageView: TextView
    private val healthView: TextView

    init {
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 48, 48, 48)
        }

        levelView = createTextView(context, textSizeSp = 32f, bottomPadding = 24)
        statusView = createTextView(context)
        sourceView = createTextView(context)
        temperatureView = createTextView(context)
        voltageView = createTextView(context)
        healthView = createTextView(context)

        content.addView(levelView)
        content.addView(statusView)
        content.addView(sourceView)
        content.addView(temperatureView)
        content.addView(voltageView)
        content.addView(healthView)

        rootView = ScrollView(context).apply {
            isFillViewport = true
            addView(content)
        }
    }

    fun updateBatteryInfo(info: BatteryInfo) {
        levelView.text = "Заряд: ${info.level}%"
        statusView.text = "Статус: ${if (info.isCharging) "Заряжается" else "Разряжается"}"
        sourceView.text = "Источник: ${info.chargingSource}"
        temperatureView.text = "Температура: ${info.temperature} °C"
        voltageView.text = "Напряжение: ${info.voltage} мВ"
        healthView.text = "Состояние: ${info.health}"
    }

    private fun createTextView(
        context: Context,
        textSizeSp: Float = 18f,
        bottomPadding: Int = 8
    ): TextView = TextView(context).apply {
        textSize = textSizeSp
        setPadding(0, 8, 0, bottomPadding)
    }
}
