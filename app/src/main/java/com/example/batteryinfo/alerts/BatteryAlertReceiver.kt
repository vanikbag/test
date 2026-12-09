package com.example.batteryinfo.alerts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import com.example.batteryinfo.BuildConfig
import com.example.batteryinfo.MainActivity
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.data.BatteryHistory
import com.example.batteryinfo.data.BatteryStatus
import com.example.batteryinfo.update.UpdateNotifier
import com.example.batteryinfo.update.UpdateStateStore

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

            Intent.ACTION_BOOT_COMPLETED -> {
                NotificationHelper.createChannel(context)
                NotificationHelper.scheduleChecks(context)
            }

            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                NotificationHelper.createChannel(context)
                NotificationHelper.scheduleChecks(context)

                val previous = UpdateStateStore.snapshot(context)
                val wasInAppUpdate = previous.state == UpdateStateStore.STATE_DOWNLOADING ||
                    previous.state == UpdateStateStore.STATE_READY ||
                    previous.state == UpdateStateStore.STATE_INSTALLING
                UpdateStateStore.resetAfterUpdate(context)
                UpdateNotifier.cancelAll(context)

                if (!wasInAppUpdate) return

                val autoOpen = AppSettings.autoOpenAfterUpdate(context)
                val canDrawOverlays = Settings.canDrawOverlays(context)
                var opened = false
                if (autoOpen && canDrawOverlays) {
                    opened = try {
                        context.startActivity(
                            Intent(context, MainActivity::class.java)
                                .addFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK or
                                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                                )
                        )
                        true
                    } catch (e: Exception) {
                        Log.w(TAG, "Не удалось открыть приложение после обновления: ${e.message}", e)
                        false
                    }
                }
                if (!opened) {
                    UpdateNotifier.updated(context, BuildConfig.VERSION_NAME)
                }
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
