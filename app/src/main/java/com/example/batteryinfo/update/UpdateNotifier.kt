package com.example.batteryinfo.update

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import com.example.batteryinfo.MainActivity
import com.example.batteryinfo.R
import com.example.batteryinfo.alerts.NotificationHelper

/**
 * Уведомления фонового обновления: прогресс загрузки, готовность APK,
 * ошибки и сообщение после установки новой версии.
 */
object UpdateNotifier {
    const val ACTION_CANCEL_DOWNLOAD = "com.example.batteryinfo.action.CANCEL_UPDATE_DOWNLOAD"
    const val ACTION_RETRY_UPDATE = "com.example.batteryinfo.action.RETRY_UPDATE_DOWNLOAD"
    const val ACTION_INSTALL_UPDATE = "com.example.batteryinfo.action.INSTALL_DOWNLOADED_UPDATE"

    private const val SERVICE_CLASS = "com.example.batteryinfo.update.UpdateService"

    const val ID_PROGRESS = 1100
    const val ID_READY = 1101
    const val ID_FAILED = 1102
    const val ID_UPDATED = 1103
    const val ID_PERMISSION = 1104

    private const val REQUEST_OPEN_APP = 1100
    private const val REQUEST_CANCEL = 1101
    private const val REQUEST_INSTALL = 1102
    private const val REQUEST_RETRY = 1103

    /** PendingIntent отмены загрузки: отправляет ACTION_CANCEL_DOWNLOAD в UpdateService. */
    fun cancelDownloadPendingIntent(context: Context): PendingIntent {
        val intent = Intent()
            .setComponent(ComponentName(context, SERVICE_CLASS))
            .setAction(ACTION_CANCEL_DOWNLOAD)
        return PendingIntent.getService(
            context,
            REQUEST_CANCEL,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** PendingIntent запуска установки уже скачанного APK через UpdateService. */
    fun installPendingIntent(context: Context): PendingIntent {
        val intent = Intent()
            .setComponent(ComponentName(context, SERVICE_CLASS))
            .setAction(ACTION_INSTALL_UPDATE)
        return PendingIntent.getService(
            context,
            REQUEST_INSTALL,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** PendingIntent повтора загрузки через UpdateService. */
    fun retryPendingIntent(context: Context): PendingIntent {
        val intent = Intent()
            .setComponent(ComponentName(context, SERVICE_CLASS))
            .setAction(ACTION_RETRY_UPDATE)
        return PendingIntent.getService(
            context,
            REQUEST_RETRY,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildProgress(context: Context, version: String, percent: Int): Notification {
        val safePercent = percent.coerceIn(0, 100)
        val builder = baseBuilder(context)
            .setSmallIcon(R.drawable.ic_stat_battery)
            .setContentTitle(context.getString(R.string.update_notif_downloading_title, version))
            .setContentText(context.getString(R.string.update_notif_progress, safePercent))
            .setProgress(100, safePercent, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setContentIntent(openAppPendingIntent(context))
            .addAction(
                action(
                    context,
                    context.getString(R.string.update_notif_cancel_action),
                    cancelDownloadPendingIntent(context)
                )
            )
        return builder.build()
    }

    fun progress(context: Context, version: String, percent: Int) {
        if (!canPost(context)) return
        manager(context)?.notify(ID_PROGRESS, buildProgress(context, version, percent))
    }

    fun installing(context: Context, version: String) {
        if (!canPost(context)) return
        val notification = baseBuilder(context)
            .setSmallIcon(R.drawable.ic_stat_battery)
            .setContentTitle(context.getString(R.string.update_notif_downloading_title, version))
            .setContentText(context.getString(R.string.update_notif_installing))
            .setProgress(0, 0, true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setContentIntent(openAppPendingIntent(context))
            .build()
        manager(context)?.notify(ID_PROGRESS, notification)
    }

    fun ready(
        context: Context,
        version: String,
        installAction: PendingIntent? = null,
        cancelAction: PendingIntent? = null
    ) {
        if (!canPost(context)) return
        val builder = baseBuilder(context)
            .setSmallIcon(R.drawable.ic_stat_battery)
            .setContentTitle(context.getString(R.string.update_notif_ready_title))
            .setContentText(context.getString(R.string.update_notif_ready_text, version))
            .setStyle(
                Notification.BigTextStyle()
                    .bigText(context.getString(R.string.update_notif_ready_text, version))
            )
            .setAutoCancel(true)
            .setContentIntent(installAction ?: openAppPendingIntent(context))
        if (installAction != null) {
            builder.addAction(
                action(
                    context,
                    context.getString(R.string.update_notif_install_action),
                    installAction
                )
            )
        }
        if (cancelAction != null) {
            builder.addAction(
                action(
                    context,
                    context.getString(R.string.update_notif_cancel_action),
                    cancelAction
                )
            )
        }
        manager(context)?.notify(ID_READY, builder.build())
    }

    fun failed(context: Context, message: String, retryAction: PendingIntent? = null) {
        if (!canPost(context)) return
        val builder = baseBuilder(context)
            .setSmallIcon(R.drawable.ic_stat_battery)
            .setContentTitle(context.getString(R.string.update_notif_failed_title))
            .setContentText(context.getString(R.string.update_notif_failed_text, message))
            .setStyle(
                Notification.BigTextStyle()
                    .bigText(context.getString(R.string.update_notif_failed_text, message))
            )
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context))
        if (retryAction != null) {
            builder.addAction(
                action(
                    context,
                    context.getString(R.string.update_notif_retry_action),
                    retryAction
                )
            )
        }
        manager(context)?.notify(ID_FAILED, builder.build())
    }

    fun updated(context: Context, version: String) {
        if (!canPost(context)) return
        val open = openAppPendingIntent(context)
        val notification = baseBuilder(context)
            .setSmallIcon(R.drawable.ic_stat_battery)
            .setContentTitle(context.getString(R.string.update_notif_updated_title))
            .setContentText(context.getString(R.string.update_notif_updated_text, version))
            .setStyle(
                Notification.BigTextStyle()
                    .bigText(context.getString(R.string.update_notif_updated_text, version))
            )
            .setAutoCancel(true)
            .setContentIntent(open)
            .addAction(
                action(
                    context,
                    context.getString(R.string.update_notif_open_action),
                    open
                )
            )
            .build()
        manager(context)?.notify(ID_UPDATED, notification)
    }

    fun needInstallPermission(context: Context, settingsAction: PendingIntent? = null) {
        if (!canPost(context)) return
        val builder = baseBuilder(context)
            .setSmallIcon(R.drawable.ic_stat_battery)
            .setContentTitle(context.getString(R.string.update_title))
            .setContentText(context.getString(R.string.update_need_install_permission))
            .setStyle(
                Notification.BigTextStyle()
                    .bigText(context.getString(R.string.update_need_install_permission))
            )
            .setAutoCancel(true)
            .setContentIntent(settingsAction ?: openAppPendingIntent(context))
        if (settingsAction != null) {
            builder.addAction(
                action(
                    context,
                    context.getString(R.string.update_open_install_settings),
                    settingsAction
                )
            )
        }
        manager(context)?.notify(ID_PERMISSION, builder.build())
    }

    fun needNotifications(context: Context, settingsAction: PendingIntent? = null) {
        if (!canPost(context)) return
        val builder = baseBuilder(context)
            .setSmallIcon(R.drawable.ic_stat_battery)
            .setContentTitle(context.getString(R.string.update_title))
            .setContentText(context.getString(R.string.update_need_notifications))
            .setStyle(
                Notification.BigTextStyle()
                    .bigText(context.getString(R.string.update_need_notifications))
            )
            .setAutoCancel(true)
            .setContentIntent(settingsAction ?: openAppPendingIntent(context))
        if (settingsAction != null) {
            builder.addAction(
                action(
                    context,
                    context.getString(R.string.update_open_notification_settings),
                    settingsAction
                )
            )
        }
        manager(context)?.notify(ID_PERMISSION, builder.build())
    }

    fun cancelProgress(context: Context) {
        manager(context)?.cancel(ID_PROGRESS)
    }

    fun cancelAll(context: Context) {
        val manager = manager(context) ?: return
        manager.cancel(ID_PROGRESS)
        manager.cancel(ID_READY)
        manager.cancel(ID_FAILED)
        manager.cancel(ID_UPDATED)
        manager.cancel(ID_PERMISSION)
    }

    private fun manager(context: Context): NotificationManager? =
        context.getSystemService(NotificationManager::class.java)

    private fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun baseBuilder(context: Context): Notification.Builder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, NotificationHelper.CHANNEL_UPDATE_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context).setPriority(Notification.PRIORITY_DEFAULT)
        }

    private fun openAppPendingIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            REQUEST_OPEN_APP,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun action(
        context: Context,
        title: String,
        pendingIntent: PendingIntent
    ): Notification.Action =
        Notification.Action.Builder(
            Icon.createWithResource(context, R.drawable.ic_stat_battery),
            title,
            pendingIntent
        ).build()
}
