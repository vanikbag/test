package com.example.batteryinfo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvLevel: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvSource: TextView
    private lateinit var tvTemperature: TextView
    private lateinit var tvVoltage: TextView
    private lateinit var tvHealth: TextView

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val batteryPct = if (level >= 0 && scale > 0) {
                (level * 100) / scale
            } else {
                0
            }

            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL

            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
            val source = when (plugged) {
                BatteryManager.BATTERY_PLUGGED_AC -> "З/У (Сеть)"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Беспроводная"
                else -> "Не заряжается"
            }

            val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
            val temperature = rawTemp / 10f

            val voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)

            val healthInt = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            val health = when (healthInt) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Хорошее"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Перегрев"
                BatteryManager.BATTERY_HEALTH_DEAD -> "Мертва"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Перенапряжение"
                else -> "Нормальное"
            }

            tvLevel.text = "Заряд: $batteryPct%"
            tvStatus.text = "Статус: ${if (isCharging) "Заряжается" else "Разряжается"}"
            tvSource.text = "Источник: $source"
            tvTemperature.text = "Температура: $temperature °C"
            tvVoltage.text = "Напряжение: $voltage мВ"
            tvHealth.text = "Состояние: $health"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        tvLevel = TextView(this).apply { textSize = 28f }
        tvStatus = TextView(this).apply { textSize = 18f }
        tvSource = TextView(this).apply { textSize = 18f }
        tvTemperature = TextView(this).apply { textSize = 18f }
        tvVoltage = TextView(this).apply { textSize = 18f }
        tvHealth = TextView(this).apply { textSize = 18f }

        layout.addView(tvLevel)
        layout.addView(tvStatus)
        layout.addView(tvSource)
        layout.addView(tvTemperature)
        layout.addView(tvVoltage)
        layout.addView(tvHealth)

        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        registerReceiver(batteryReceiver, filter)
    }

    override fun onPause() {
        super.onPause()
        try {
            unregisterReceiver(batteryReceiver)
        } catch (_: Exception) {}
    }
}
