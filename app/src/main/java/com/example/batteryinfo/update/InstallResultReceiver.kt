package com.example.batteryinfo.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import com.example.batteryinfo.R

/**
 * Результаты PackageInstaller-сессии: подтверждение пользователя,
 * успех, отмена или ошибка установки.
 */
class InstallResultReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_INSTALL_RESULT) return

        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE
        )
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        val snap = UpdateStateStore.snapshot(context)

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = confirmIntent(intent)
                if (confirmIntent != null) {
                    UpdateNotifier.cancelProgress(context)
                    try {
                        context.startActivity(
                            confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (e: Exception) {
                        Log.w(TAG, "Не удалось открыть подтверждение установки: ${e.message}", e)
                        markReady(context)
                        UpdateNotifier.ready(
                            context,
                            snap.version,
                            UpdateNotifier.installPendingIntent(context),
                            UpdateNotifier.cancelDownloadPendingIntent(context)
                        )
                    }
                } else {
                    markReady(context)
                    UpdateNotifier.ready(
                        context,
                        snap.version,
                        UpdateNotifier.installPendingIntent(context),
                        UpdateNotifier.cancelDownloadPendingIntent(context)
                    )
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                // Фактически новую версию встретит ACTION_MY_PACKAGE_REPLACED.
                UpdateNotifier.cancelProgress(context)
            }
            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                UpdateStateStore.setCancelled(
                    context,
                    context.getString(R.string.update_install_cancelled)
                )
                UpdateNotifier.cancelProgress(context)
                UpdateNotifier.failed(
                    context,
                    context.getString(R.string.update_install_cancelled),
                    UpdateNotifier.retryPendingIntent(context)
                )
            }
            else -> {
                val text = message?.trim()?.takeIf { it.isNotEmpty() }
                    ?: context.getString(R.string.update_installer_error)
                UpdateStateStore.setFailed(context, snap.version, text)
                UpdateNotifier.cancelProgress(context)
                UpdateNotifier.failed(
                    context,
                    text,
                    UpdateNotifier.retryPendingIntent(context)
                )
            }
        }
    }

    private fun markReady(context: Context) {
        val release = UpdateStateStore.releaseInfo(context) ?: return
        UpdateStateStore.setReady(context, release, UpdateStateStore.apkFile(context))
    }

    @Suppress("DEPRECATION")
    private fun confirmIntent(intent: Intent): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        }

    companion object {
        private const val TAG = "InstallResultReceiver"
        const val ACTION_INSTALL_RESULT =
            "com.example.batteryinfo.action.INSTALL_RESULT"
        const val REQUEST_CODE = 1200
    }
}
