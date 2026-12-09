package com.example.batteryinfo.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import java.io.File

/**
 * Установка APK через PackageInstaller-сессию; запасной путь — ACTION_VIEW
 * через ApkFileProvider, если сессию создать не удалось.
 */
object Installer {
    private const val TAG = "Installer"

    sealed class Result {
        object Started : Result()
        data class Failed(val message: String?) : Result()
    }

    fun canRequestPackageInstalls(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    fun manageUnknownSourcesIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
            .setData(Uri.parse("package:" + context.packageName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun startInstall(context: Context, file: File): Result {
        if (!file.exists()) return Result.Failed("APK file is missing")
        if (!canRequestPackageInstalls(context)) {
            return Result.Failed("Install from unknown sources is not allowed")
        }

        var sessionId = -1
        return try {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL
            )
            sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                session.openWrite(file.name, 0L, file.length()).use { out ->
                    file.inputStream().use { input -> input.copyTo(out) }
                    session.fsync(out)
                }
                val intent = Intent(context, InstallResultReceiver::class.java)
                    .setAction(InstallResultReceiver.ACTION_INSTALL_RESULT)
                val pendingIntent = android.app.PendingIntent.getBroadcast(
                    context,
                    InstallResultReceiver.REQUEST_CODE,
                    intent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                        android.app.PendingIntent.FLAG_IMMUTABLE
                )
                session.commit(pendingIntent.intentSender)
            }
            Result.Started
        } catch (e: Exception) {
            Log.w(TAG, "PackageInstaller не смог установить APK: ${e.message}", e)
            if (sessionId >= 0) {
                try {
                    context.packageManager.packageInstaller.abandonSession(sessionId)
                } catch (_: Exception) {
                    // Сессия уже могла быть закрыта системой.
                }
            }
            Result.Failed(e.message)
        }
    }

    fun startInstallWithView(context: Context, file: File): Boolean {
        if (!file.exists()) return false
        val uri = Uri.parse("content://${ApkFileProvider.AUTHORITY}/${file.name}")
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Не удалось открыть установщик APK: ${e.message}", e)
            false
        }
    }
}
