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
    private val tvLevel: TextView
    private val tvStatus: TextView
    private val tvSource: TextView
    private val tvTemperature: TextView
    private val tvVoltage: TextView
    private val tvHealth: TextView

    init {
        val scrollView = ScrollView(context).apply {
            isFillViewport = true
        }

        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
            gravity = Gravity.CENTER_HORIZONTAL
        }

        tvLevel = TextView(context).apply {
            textSize = 32f
            setPadding(0, 0, 0, 24)
        }

        tvStatus = TextView(context).apply { textSize = 18f; setPadding(0, 8, 0, 8) }
        tvSource = TextView(context).apply { textSize = 18f; setPadding(0, 8, 0, 8) }
        tvTemperature = TextView(context).apply { textSize = 18f; setPadding(0, 8, 0, 8) }
        tvVoltage = TextView(context).apply { textSize = 18f; setPadding(0, 8, 0, 8) }
        tvHealth = TextView(context).apply { textSize = 18f; setPadding(0, 8, 0, 8) }

        layout.addView(tvLevel)
        layout.addView(tvStatus)
        layout.addView(tvSource)
        layout.addView(tvTemperature)
        layout.addView(tvVoltage)
        layout.addView(tvHealth)

        scrollView.addView(layout)
        rootView = scrollView
    }

    fun updateBatteryInfo(info: BatteryInfo) {
        tvLevel.text = "Заряд: ${info.level}%"
        tvStatus.text = "Статус: ${if (info.isCharging) "Заряжается" else "Разряжается"}"
        tvSource.text = "Источник: ${info.chargingSource}"
        tvTemperature.text = "Температура: ${info.temperature} °C"
        tvVoltage.text = "Напряжение: ${info.voltage} мВ"
        tvHealth.text = "Состояние: ${info.health}"
    }
}
