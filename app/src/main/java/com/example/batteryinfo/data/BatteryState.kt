package com.example.batteryinfo.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.example.batteryinfo.R

data class BatteryInfo(
    val level: Int = 0,
    val isCharging: Boolean = false,
    val chargingSource: String = "",
    val temperature: Float = 0f,
    val voltage: Int = 0,
    val health: String = ""
)

/** Разбор состояния батареи из системного интента. */
object BatteryStatus {

    fun read(context: Context): BatteryInfo {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return intent?.let { parse(context, it) }
            ?: BatteryInfo(
                chargingSource = context.getString(R.string.battery_unknown),
                health = context.getString(R.string.battery_unknown)
            )
    }

    fun parse(context: Context, intent: Intent): BatteryInfo {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val batteryPercent = if (level >= 0 && scale > 0) {
            (level * 100) / scale
        } else {
            0
        }

        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
        val source = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> context.getString(R.string.battery_source_ac)
            BatteryManager.BATTERY_PLUGGED_USB -> context.getString(R.string.battery_source_usb)
            BatteryManager.BATTERY_PLUGGED_WIRELESS ->
                context.getString(R.string.battery_source_wireless)
            else -> context.getString(R.string.battery_source_none)
        }

        val rawTemperature = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val temperature = rawTemperature / 10f

        val voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)

        val healthExtra = intent.getIntExtra(
            BatteryManager.EXTRA_HEALTH,
            BatteryManager.BATTERY_HEALTH_UNKNOWN
        )
        val health = when (healthExtra) {
            BatteryManager.BATTERY_HEALTH_GOOD -> context.getString(R.string.battery_health_good)
            BatteryManager.BATTERY_HEALTH_OVERHEAT ->
                context.getString(R.string.battery_health_overheat)
            BatteryManager.BATTERY_HEALTH_DEAD -> context.getString(R.string.battery_health_dead)
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE ->
                context.getString(R.string.battery_health_overvoltage)
            else -> context.getString(R.string.battery_health_normal)
        }

        return BatteryInfo(
            level = batteryPercent,
            isCharging = isCharging,
            chargingSource = source,
            temperature = temperature,
            voltage = voltage,
            health = health
        )
    }
}

class BatteryStateMonitor(private val context: Context) {

    interface BatteryStateListener {
        fun onBatteryInfoChanged(info: BatteryInfo)
    }

    private var listener: BatteryStateListener? = null
    private var isRegistered: Boolean = false

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(receiverContext: Context?, intent: Intent?) {
            val batteryIntent = intent ?: return
            listener?.onBatteryInfoChanged(BatteryStatus.parse(context, batteryIntent))
        }
    }

    fun start(listener: BatteryStateListener) {
        this.listener = listener
        if (isRegistered) return

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val stickyIntent = context.registerReceiver(batteryReceiver, filter)
        isRegistered = true

        stickyIntent?.let {
            listener.onBatteryInfoChanged(BatteryStatus.parse(context, it))
        }
    }

    fun stop() {
        if (isRegistered) {
            try {
                context.unregisterReceiver(batteryReceiver)
            } catch (_: IllegalArgumentException) {
            }
            isRegistered = false
        }
        listener = null
    }
}
