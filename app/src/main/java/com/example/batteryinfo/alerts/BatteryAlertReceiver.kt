package com.example.batteryinfo.alerts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.batteryinfo.data.BatteryHistory
import com.example.batteryinfo.data.BatteryStatus

class BatteryAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            NotificationHelper.ACTION_CHECK_ALERTS -> {
                NotificationHelper.createChannel(context)
                val info = BatteryStatus.read(context)
                BatteryHistory.addSample(context, info)
                NotificationHelper.checkAndNotify(context, info)
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                NotificationHelper.createChannel(context)
                NotificationHelper.scheduleChecks(context)
            }
        }
    }
}
