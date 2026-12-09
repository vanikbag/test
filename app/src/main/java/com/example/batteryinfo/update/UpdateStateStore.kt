package com.example.batteryinfo.update

import android.content.Context
import android.content.SharedPreferences
import java.io.File

/**
 * Состояние фонового обновления в SharedPreferences("update_prefs").
 * Состояние переживает смерть процесса: Settings и ресиверы читают его,
 * а UpdateService продолжает загрузку по сохранённым параметрам.
 */
object UpdateStateStore {
    const val PREFS_NAME = "update_prefs"

    const val STATE_IDLE = "idle"
    const val STATE_DOWNLOADING = "downloading"
    const val STATE_READY = "ready"
    const val STATE_INSTALLING = "installing"
    const val STATE_FAILED = "failed"
    const val STATE_CANCELLED = "cancelled"

    const val APK_FILE_NAME = "update.apk"

    private const val KEY_STATE = "state"
    private const val KEY_VERSION = "version"
    private const val KEY_PERCENT = "percent"
    private const val KEY_ERROR = "error"
    private const val KEY_APK_PATH = "apk_path"
    private const val KEY_APK_URL = "apk_url"
    private const val KEY_ASSET_API_URL = "asset_api_url"
    private const val KEY_SIZE = "size"
    private const val KEY_DIGEST = "digest"
    private const val KEY_LAST_CHECK = "last_check"
    private const val KEY_SKIPPED_VERSION = "skipped_version"

    // Ключи ETag-кэша UpdateRepository в тех же prefs.
    private const val KEY_ETAG_STABLE = "etag_stable"
    private const val KEY_BODY_STABLE = "body_stable"
    private const val KEY_ETAG_BETA = "etag_beta"
    private const val KEY_BODY_BETA = "body_beta"

    data class Snapshot(
        val state: String,
        val version: String,
        val percent: Int,
        val error: String,
        val apkPath: String,
        val apkUrl: String,
        val assetApiUrl: String,
        val size: Long,
        val digest: String,
        val lastCheck: Long,
        val skippedVersion: String
    )

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun updatesDir(context: Context): File =
        File(context.filesDir, "updates").apply { mkdirs() }

    fun apkFile(context: Context): File = File(updatesDir(context), APK_FILE_NAME)

    fun partialFile(context: Context): File = File(updatesDir(context), "$APK_FILE_NAME.part")

    fun snapshot(context: Context): Snapshot {
        val p = prefs(context)
        return Snapshot(
            state = p.getString(KEY_STATE, STATE_IDLE) ?: STATE_IDLE,
            version = p.getString(KEY_VERSION, "") ?: "",
            percent = p.getInt(KEY_PERCENT, 0),
            error = p.getString(KEY_ERROR, "") ?: "",
            apkPath = p.getString(KEY_APK_PATH, "") ?: "",
            apkUrl = p.getString(KEY_APK_URL, "") ?: "",
            assetApiUrl = p.getString(KEY_ASSET_API_URL, "") ?: "",
            size = p.getLong(KEY_SIZE, 0L),
            digest = p.getString(KEY_DIGEST, "") ?: "",
            lastCheck = p.getLong(KEY_LAST_CHECK, 0L),
            skippedVersion = p.getString(KEY_SKIPPED_VERSION, "") ?: ""
        )
    }

    fun isDownloading(context: Context): Boolean =
        snapshot(context).state == STATE_DOWNLOADING

    fun isReady(context: Context): Boolean {
        val snap = snapshot(context)
        return snap.state == STATE_READY && apkFile(context).exists()
    }

    /** Параметры последнего релиза для повтора загрузки. */
    fun releaseInfo(context: Context): ReleaseInfo? {
        val snap = snapshot(context)
        if (snap.version.isBlank() || snap.apkUrl.isBlank()) return null
        return ReleaseInfo(
            version = snap.version,
            tag = "v" + snap.version,
            name = snap.version,
            notes = "",
            apkUrl = snap.apkUrl,
            assetApiUrl = snap.assetApiUrl,
            size = snap.size,
            digest = snap.digest.takeIf { it.isNotBlank() },
            publishedAt = ""
        )
    }

    fun setDownloading(context: Context, release: ReleaseInfo) {
        prefs(context).edit()
            .putString(KEY_STATE, STATE_DOWNLOADING)
            .putString(KEY_VERSION, release.version)
            .putInt(KEY_PERCENT, 0)
            .putString(KEY_ERROR, "")
            .putString(KEY_APK_PATH, apkFile(context).absolutePath)
            .putString(KEY_APK_URL, release.apkUrl)
            .putString(KEY_ASSET_API_URL, release.assetApiUrl)
            .putLong(KEY_SIZE, release.size)
            .putString(KEY_DIGEST, release.digest.orEmpty())
            .apply()
    }

    fun setProgress(context: Context, percent: Int) {
        val p = prefs(context)
        if ((p.getString(KEY_STATE, STATE_IDLE) ?: STATE_IDLE) != STATE_DOWNLOADING) return
        p.edit().putInt(KEY_PERCENT, percent.coerceIn(0, 100)).apply()
    }

    fun setReady(context: Context, release: ReleaseInfo, file: File) {
        prefs(context).edit()
            .putString(KEY_STATE, STATE_READY)
            .putString(KEY_VERSION, release.version)
            .putInt(KEY_PERCENT, 100)
            .putString(KEY_ERROR, "")
            .putString(KEY_APK_PATH, file.absolutePath)
            .putString(KEY_APK_URL, release.apkUrl)
            .putString(KEY_ASSET_API_URL, release.assetApiUrl)
            .putLong(KEY_SIZE, if (release.size > 0L) release.size else file.length())
            .putString(KEY_DIGEST, release.digest.orEmpty())
            .apply()
    }

    fun setInstalling(context: Context) {
        val p = prefs(context)
        p.edit()
            .putString(KEY_STATE, STATE_INSTALLING)
            .putString(KEY_ERROR, "")
            .apply()
    }

    fun setFailed(context: Context, version: String, error: String) {
        prefs(context).edit()
            .putString(KEY_STATE, STATE_FAILED)
            .putString(KEY_VERSION, version)
            .putString(KEY_ERROR, error)
            .apply()
    }

    fun setCancelled(context: Context, message: String) {
        prefs(context).edit()
            .putString(KEY_STATE, STATE_CANCELLED)
            .putInt(KEY_PERCENT, 0)
            .putString(KEY_ERROR, message)
            .remove(KEY_APK_PATH)
            .remove(KEY_APK_URL)
            .remove(KEY_ASSET_API_URL)
            .remove(KEY_SIZE)
            .remove(KEY_DIGEST)
            .apply()
    }

    fun deleteDownloadedApk(context: Context): Boolean {
        val apkDeleted = apkFile(context).delete() || !apkFile(context).exists()
        val partDeleted = partialFile(context).delete() || !partialFile(context).exists()
        return apkDeleted && partDeleted
    }

    fun markSkipped(context: Context, version: String) {
        prefs(context).edit().putString(KEY_SKIPPED_VERSION, version).apply()
    }

    fun skippedVersion(context: Context): String =
        prefs(context).getString(KEY_SKIPPED_VERSION, "") ?: ""

    fun setLastCheck(context: Context, timestamp: Long = System.currentTimeMillis()) {
        prefs(context).edit().putLong(KEY_LAST_CHECK, timestamp).apply()
    }

    fun lastCheck(context: Context): Long = prefs(context).getLong(KEY_LAST_CHECK, 0L)

    /**
     * Сброс после установки новой версии (MY_PACKAGE_REPLACED):
     * удаляем APK и параметры загрузки, сохраняем skipped_version и last_check.
     */
    fun resetAfterUpdate(context: Context) {
        deleteDownloadedApk(context)
        prefs(context).edit()
            .putString(KEY_STATE, STATE_IDLE)
            .remove(KEY_VERSION)
            .remove(KEY_PERCENT)
            .remove(KEY_ERROR)
            .remove(KEY_APK_PATH)
            .remove(KEY_APK_URL)
            .remove(KEY_ASSET_API_URL)
            .remove(KEY_SIZE)
            .remove(KEY_DIGEST)
            .remove(KEY_ETAG_STABLE)
            .remove(KEY_BODY_STABLE)
            .remove(KEY_ETAG_BETA)
            .remove(KEY_BODY_BETA)
            .apply()
    }
}
