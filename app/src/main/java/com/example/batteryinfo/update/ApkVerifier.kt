package com.example.batteryinfo.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import java.io.File

/**
 * Проверка скачанного APK перед установкой: свой packageName,
 * подпись как у установленной версии и versionCode выше текущего.
 */
object ApkVerifier {

    enum class Result {
        Ok,
        WrongPackage,
        WrongSignature,
        Corrupt,
        Downgrade
    }

    private const val TAG = "ApkVerifier"

    @Suppress("DEPRECATION")
    fun verify(context: Context, file: File): Result {
        if (!file.exists() || file.length() <= 0L) return Result.Corrupt

        return try {
            val packageManager = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }

            val archiveInfo = packageArchiveInfo(packageManager, file, flags)
                ?: return Result.Corrupt
            if (archiveInfo.packageName != context.packageName) {
                return Result.WrongPackage
            }

            val installedInfo = packageInfo(packageManager, context.packageName, flags)
                ?: return Result.Corrupt
            if (versionCode(archiveInfo) <= versionCode(installedInfo)) {
                return Result.Downgrade
            }

            val archiveSignatures = signatures(archiveInfo) ?: return Result.Corrupt
            val installedSignatures = signatures(installedInfo) ?: return Result.Corrupt
            if (archiveSignatures.isEmpty() || installedSignatures.isEmpty() ||
                archiveSignatures != installedSignatures
            ) {
                return Result.WrongSignature
            }

            Result.Ok
        } catch (e: Exception) {
            Log.w(TAG, "Не удалось проверить APK: ${e.message}", e)
            Result.Corrupt
        }
    }

    @Suppress("DEPRECATION")
    private fun packageArchiveInfo(
        packageManager: PackageManager,
        file: File,
        flags: Int
    ): PackageInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageArchiveInfo(
                file.absolutePath,
                PackageManager.PackageInfoFlags.of(flags.toLong())
            )
        } else {
            packageManager.getPackageArchiveInfo(file.absolutePath, flags)
        }
    }

    @Suppress("DEPRECATION")
    private fun packageInfo(
        packageManager: PackageManager,
        packageName: String,
        flags: Int
    ): PackageInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(
                packageName,
                PackageManager.PackageInfoFlags.of(flags.toLong())
            )
        } else {
            packageManager.getPackageInfo(packageName, flags)
        }
    }

    @Suppress("DEPRECATION")
    private fun versionCode(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            info.versionCode.toLong()
        }

    @Suppress("DEPRECATION")
    private fun signatures(info: PackageInfo): Set<List<Byte>>? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signing = info.signingInfo ?: return null
            val signatures = signing.apkContentsSigners ?: return null
            return signatures.map { it.toByteArray().toList() }.toSet()
        }
        val signatures = info.signatures ?: return null
        return signatures.map { it.toByteArray().toList() }.toSet()
    }
}
