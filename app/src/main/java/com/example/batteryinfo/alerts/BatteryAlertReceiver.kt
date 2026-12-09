package com.example.batteryinfo.alerts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.batteryinfo.data.BatteryHistory
import com.example.batteryinfo.data.BatteryStatus

class BatteryAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d(TAG, "onReceive action=$action")

        when (action) {
            NotificationHelper.ACTION_CHECK_ALERTS -> {
                NotificationHelper.createChannel(context)
                val info = BatteryStatus.read(context)
                BatteryHistory.addSample(context, info)
                NotificationHelper.checkAndNotify(context, info)
                // Цепочка самоперепланирования: следующий аларм после проверки.
                NotificationHelper.scheduleChecks(context)
            }

            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                NotificationHelper.createChannel(context)
                NotificationHelper.scheduleChecks(context)
            }

            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED -> {
                NotificationHelper.createChannel(context)
                NotificationHelper.scheduleChecks(context)
                NotificationHelper.checkAndNotify(context, BatteryStatus.read(context))
            }
        }
    }

    private companion object {
        const val TAG = "BatteryAlertReceiver"
    }
}
