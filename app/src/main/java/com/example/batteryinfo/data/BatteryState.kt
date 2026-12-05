package com.example.batteryinfo.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class BatteryInfo(
    val level: Int = 0,
    val isCharging: Boolean = false,
    val chargingSource: String = "Неизвестно",
    val temperature: Float = 0f,
    val voltage: Int = 0,
    val health: String = "Хорошее"
)

fun getBatteryFlow(context: Context): Flow<BatteryInfo> = callbackFlow {
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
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

            trySend(BatteryInfo(batteryPct, isCharging, source, temperature, voltage, health))
        }
    }

    val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
    val initialIntent = context.registerReceiver(receiver, filter)
    initialIntent?.let { receiver.onReceive(context, it) }

    awaitClose {
        context.unregisterReceiver(receiver)
    }
}
