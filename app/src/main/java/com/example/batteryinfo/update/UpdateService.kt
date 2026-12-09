package com.example.batteryinfo.update

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import com.example.batteryinfo.R
import com.example.batteryinfo.alerts.NotificationHelper
import com.example.batteryinfo.data.GitHubApi
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Foreground-сервис скачивания APK обновления.
 * Прогресс пишется в уведомление не чаще одного раза в секунду и в
 * UpdateStateStore, чтобы состояние переживало смерть процесса.
 */
class UpdateService : Service() {

    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private val downloading = AtomicBoolean(false)

    @Volatile
    private var cancelled = false

    private var lastNotifiedPercent = -1
    private var lastNotifyAtMs = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return when (intent?.action) {
            ACTION_START -> {
                val release = releaseFromIntent(intent)
                if (release == null) {
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                startDownload(release, startId)
                START_STICKY
            }
            ACTION_CANCEL -> {
                handleCancel(startId)
                START_NOT_STICKY
            }
            ACTION_RETRY -> {
                if (downloading.get()) return START_STICKY
                if (UpdateStateStore.isReady(this)) {
                    handleInstall(startId)
                    return START_NOT_STICKY
                }
                val release = UpdateStateStore.releaseInfo(this)
                if (release == null) {
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                startDownload(release, startId)
                START_STICKY
            }
            ACTION_INSTALL -> {
                handleInstall(startId)
                START_NOT_STICKY
            }
            else -> {
                // Перезапуск после смерти процесса (START_STICKY): продолжаем
                // загрузку по параметрам из UpdateStateStore, если она шла.
                val snap = UpdateStateStore.snapshot(this)
                if (!downloading.get() && snap.state == UpdateStateStore.STATE_DOWNLOADING) {
                    val release = UpdateStateStore.releaseInfo(this)
                    if (release != null) {
                        startDownload(release, startId)
                        return START_STICKY
                    }
                }
                stopSelf(startId)
                START_NOT_STICKY
            }
        }
    }

    override fun onDestroy() {
        cancelled = true
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun releaseFromIntent(intent: Intent): ReleaseInfo? {
        val version = intent.getStringExtra(EXTRA_VERSION)?.trim().orEmpty()
        val apkUrl = intent.getStringExtra(EXTRA_APK_URL)?.trim().orEmpty()
        if (version.isBlank() || apkUrl.isBlank()) return null
        return ReleaseInfo(
            version = version,
            tag = "v" + version,
            name = version,
            notes = "",
            apkUrl = apkUrl,
            assetApiUrl = intent.getStringExtra(EXTRA_ASSET_API_URL)?.trim().orEmpty(),
            size = intent.getLongExtra(EXTRA_SIZE, 0L),
            digest = intent.getStringExtra(EXTRA_DIGEST)?.trim()?.takeIf { it.isNotEmpty() },
            publishedAt = ""
        )
    }

    private fun startDownload(release: ReleaseInfo, startId: Int) {
        if (!downloading.compareAndSet(false, true)) {
            Log.d(TAG, "Скачивание уже идёт, повторный запуск игнорируем")
            return
        }
        cancelled = false
        lastNotifiedPercent = -1
        lastNotifyAtMs = 0L

        NotificationHelper.createChannel(this)
        UpdateStateStore.setDownloading(this, release)
        val target = UpdateStateStore.apkFile(this)
        target.delete()
        UpdateStateStore.partialFile(this).delete()

        try {
            startForegroundCompat(
                UpdateNotifier.buildProgress(this, release.version, 0)
            )
        } catch (e: Exception) {
            Log.w(TAG, "Не удалось перейти в foreground: ${e.message}", e)
            downloading.set(false)
            UpdateStateStore.setFailed(
                this,
                release.version,
                GitHubApi.networkErrorMessage(this, e)
            )
            stopSelf(startId)
            return
        }

        executor.execute { runDownload(release, target, startId) }
    }

    private fun runDownload(release: ReleaseInfo, target: java.io.File, startId: Int) {
        val result = try {
            ApkDownloader.download(
                context = this,
                release = release,
                targetFile = target,
                onProgress = { percent -> onProgress(release.version, percent) },
                isCancelled = { cancelled }
            )
        } catch (e: Exception) {
            Log.w(TAG, "Ошибка фонового скачивания APK: ${e.message}", e)
            ApkDownloader.Result.Failure(GitHubApi.networkErrorMessage(this, e))
        }

        try {
            when (result) {
                is ApkDownloader.Result.Ok -> {
                    UpdateStateStore.setReady(this, release, result.file)
                    stopForegroundCompat()
                    UpdateNotifier.ready(
                        this,
                        release.version,
                        UpdateNotifier.installPendingIntent(this),
                        UpdateNotifier.cancelDownloadPendingIntent(this)
                    )
                }
                is ApkDownloader.Result.Cancelled -> {
                    UpdateStateStore.setCancelled(
                        this,
                        getString(R.string.update_download_cancelled)
                    )
                    stopForegroundCompat()
                    UpdateNotifier.cancelProgress(this)
                }
                is ApkDownloader.Result.Failure -> {
                    UpdateStateStore.setFailed(this, release.version, result.message)
                    stopForegroundCompat()
                    UpdateNotifier.failed(
                        this,
                        result.message,
                        UpdateNotifier.retryPendingIntent(this)
                    )
                }
            }
        } finally {
            downloading.set(false)
            stopSelf(startId)
        }
    }

    private fun onProgress(version: String, percent: Int) {
        if (cancelled) return
        val safePercent = percent.coerceIn(0, 100)
        val now = SystemClock.elapsedRealtime()
        if (safePercent == lastNotifiedPercent) return
        if (safePercent != 0 && safePercent != 100 && now - lastNotifyAtMs < 1_000L) return
        lastNotifiedPercent = safePercent
        lastNotifyAtMs = now
        UpdateStateStore.setProgress(this, safePercent)
        UpdateNotifier.progress(this, version, safePercent)
    }

    private fun handleCancel(startId: Int) {
        cancelled = true
        if (downloading.get()) {
            // Активная загрузка заметит флаг, удалит частичный файл и остановит сервис.
            UpdateStateStore.setCancelled(
                this,
                getString(R.string.update_download_cancelled)
            )
            return
        }
        UpdateStateStore.deleteDownloadedApk(this)
        UpdateStateStore.setCancelled(
            this,
            getString(R.string.update_download_cancelled)
        )
        UpdateNotifier.cancelAll(this)
        stopSelf(startId)
    }

    private fun handleInstall(startId: Int) {
        val snap = UpdateStateStore.snapshot(this)
        val file = UpdateStateStore.apkFile(this)

        if (snap.state == UpdateStateStore.STATE_DOWNLOADING) {
            stopSelf(startId)
            return
        }
        if (snap.state == UpdateStateStore.STATE_INSTALLING) {
            // Сессия PackageInstaller уже запущена, результат придёт в ресивер.
            UpdateNotifier.installing(this, snap.version)
            stopSelf(startId)
            return
        }
        if (!file.exists() || file.length() <= 0L) {
            failVerification(snap.version)
            stopSelf(startId)
            return
        }

        when (ApkVerifier.verify(this, file)) {
            ApkVerifier.Result.Ok -> Unit
            else -> {
                failVerification(snap.version)
                stopSelf(startId)
                return
            }
        }

        if (!Installer.canRequestPackageInstalls(this)) {
            UpdateStateStore.releaseInfo(this)?.let {
                UpdateStateStore.setReady(this, it, file)
            }
            val settingsPendingIntent = PendingIntent.getActivity(
                this,
                1201,
                Installer.manageUnknownSourcesIntent(this),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            UpdateNotifier.cancelProgress(this)
            UpdateNotifier.needInstallPermission(this, settingsPendingIntent)
            stopSelf(startId)
            return
        }

        UpdateStateStore.setInstalling(this)
        UpdateNotifier.installing(this, snap.version)
        executor.execute {
            try {
                when (val result = Installer.startInstall(this, file)) {
                    is Installer.Result.Started -> {
                        // Подтверждение и результат установки обрабатывает
                        // InstallResultReceiver.
                    }
                    is Installer.Result.Failed -> {
                        Log.w(TAG, "PackageInstaller: ${result.message}")
                        if (Installer.startInstallWithView(this, file)) {
                            // Системный установщик открыт; оставляем состояние
                            // ready, чтобы установку можно было повторить.
                            UpdateStateStore.releaseInfo(this)?.let {
                                UpdateStateStore.setReady(this, it, file)
                            }
                            UpdateNotifier.cancelProgress(this)
                        } else {
                            val message = getString(R.string.update_installer_error)
                            UpdateStateStore.setFailed(this, snap.version, message)
                            UpdateNotifier.cancelProgress(this)
                            UpdateNotifier.failed(
                                this,
                                message,
                                UpdateNotifier.installPendingIntent(this)
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Ошибка запуска установки: ${e.message}", e)
                val message = getString(R.string.update_installer_error)
                UpdateStateStore.setFailed(this, snap.version, message)
                UpdateNotifier.cancelProgress(this)
                UpdateNotifier.failed(
                    this,
                    message,
                    UpdateNotifier.installPendingIntent(this)
                )
            } finally {
                stopSelf(startId)
            }
        }
    }

    private fun failVerification(version: String) {
        val message = getString(R.string.update_verify_failed)
        UpdateStateStore.setFailed(this, version, message)
        UpdateStateStore.deleteDownloadedApk(this)
        UpdateNotifier.cancelProgress(this)
        UpdateNotifier.failed(
            this,
            message,
            UpdateNotifier.retryPendingIntent(this)
        )
    }

    private fun startForegroundCompat(notification: Notification) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    UpdateNotifier.ID_PROGRESS,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                @Suppress("DEPRECATION")
                startForeground(UpdateNotifier.ID_PROGRESS, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "startForeground с типом не удался, пробую без типа: ${e.message}")
            @Suppress("DEPRECATION")
            startForeground(UpdateNotifier.ID_PROGRESS, notification)
        }
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    companion object {
        private const val TAG = "UpdateService"

        const val ACTION_START = "com.example.batteryinfo.action.START_UPDATE_DOWNLOAD"
        const val ACTION_CANCEL = "com.example.batteryinfo.action.CANCEL_UPDATE_DOWNLOAD"
        const val ACTION_RETRY = "com.example.batteryinfo.action.RETRY_UPDATE_DOWNLOAD"
        const val ACTION_INSTALL = "com.example.batteryinfo.action.INSTALL_DOWNLOADED_UPDATE"

        const val EXTRA_VERSION = "version"
        const val EXTRA_APK_URL = "apkUrl"
        const val EXTRA_ASSET_API_URL = "assetApiUrl"
        const val EXTRA_SIZE = "size"
        const val EXTRA_DIGEST = "digest"

        /** Запуск фоновой загрузки. false — старт не удался или загрузка уже идёт. */
        fun start(context: Context, release: ReleaseInfo): Boolean {
            return try {
                NotificationHelper.createChannel(context)
                UpdateStateStore.setDownloading(context, release)
                val intent = Intent(context, UpdateService::class.java)
                    .setAction(ACTION_START)
                    .putExtra(EXTRA_VERSION, release.version)
                    .putExtra(EXTRA_APK_URL, release.apkUrl)
                    .putExtra(EXTRA_ASSET_API_URL, release.assetApiUrl)
                    .putExtra(EXTRA_SIZE, release.size)
                    .putExtra(EXTRA_DIGEST, release.digest.orEmpty())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (e: Exception) {
                Log.w(TAG, "Не удалось запустить сервис обновления: ${e.message}", e)
                UpdateStateStore.setFailed(
                    context,
                    release.version,
                    context.getString(R.string.update_notif_failed_title)
                )
                false
            }
        }

        fun cancel(context: Context) {
            try {
                context.startService(
                    Intent(context, UpdateService::class.java).setAction(ACTION_CANCEL)
                )
            } catch (e: Exception) {
                Log.w(TAG, "Не удалось запросить отмену загрузки: ${e.message}", e)
            }
        }

        fun install(context: Context) {
            try {
                context.startService(
                    Intent(context, UpdateService::class.java).setAction(ACTION_INSTALL)
                )
            } catch (e: Exception) {
                Log.w(TAG, "Не удалось запустить установку обновления: ${e.message}", e)
            }
        }

        fun retry(context: Context): Boolean {
            val release = UpdateStateStore.releaseInfo(context) ?: return false
            val intent = Intent(context, UpdateService::class.java)
                .setAction(ACTION_RETRY)
                .putExtra(EXTRA_VERSION, release.version)
                .putExtra(EXTRA_APK_URL, release.apkUrl)
                .putExtra(EXTRA_ASSET_API_URL, release.assetApiUrl)
                .putExtra(EXTRA_SIZE, release.size)
                .putExtra(EXTRA_DIGEST, release.digest.orEmpty())
            return try {
                NotificationHelper.createChannel(context)
                UpdateStateStore.setDownloading(context, release)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (e: Exception) {
                Log.w(TAG, "Не удалось повторить загрузку: ${e.message}", e)
                false
            }
        }
    }
}
