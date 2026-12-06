package com.example.batteryinfo.update

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.batteryinfo.BuildConfig
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object UpdateChecker {
    private const val API_URL = "https://api.github.com/repos/vanikbag/test/releases/latest"
    private const val PREFS_NAME = "update_prefs"
    private const val KEY_LAST_CHECK = "last_check"
    private const val APK_FILE_NAME = "update.apk"
    private const val CHECK_INTERVAL_MS = 24 * 60 * 60 * 1000L

    fun check(activity: Activity, silentIfUpToDate: Boolean, force: Boolean = false) {
        val prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!force && now - prefs.getLong(KEY_LAST_CHECK, 0L) < CHECK_INTERVAL_MS) return
        prefs.edit().putLong(KEY_LAST_CHECK, now).apply()

        Toast.makeText(activity, "Проверяю обновления…", Toast.LENGTH_SHORT).show()

        Executors.newSingleThreadExecutor().execute {
            val release = fetchLatestRelease()
            activity.runOnUiThread {
                if (release == null) {
                    showMessage(
                        activity,
                        "Обновления",
                        "Не удалось проверить обновления. Проверьте подключение к интернету и попробуйте позже."
                    )
                } else if (!isNewerVersion(release.version, BuildConfig.VERSION_NAME)) {
                    if (!silentIfUpToDate) {
                        showMessage(
                            activity,
                            "Обновления",
                            "У вас последняя версия (${BuildConfig.VERSION_NAME})."
                        )
                    }
                } else {
                    AlertDialog.Builder(activity)
                        .setTitle("Доступно обновление ${release.version}")
                        .setMessage(
                            "Установлена версия ${BuildConfig.VERSION_NAME}. " +
                                    "Скачать и установить новую?"
                        )
                        .setPositiveButton("Обновить") { _, _ ->
                            downloadAndInstall(activity, release.apkUrl)
                        }
                        .setNegativeButton("Позже", null)
                        .show()
                }
            }
        }
    }

    private fun showMessage(activity: Activity, title: String, message: String) {
        AlertDialog.Builder(activity)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private data class Release(val version: String, val apkUrl: String)

    private fun fetchLatestRelease(): Release? {
        var connection: HttpURLConnection? = null
        return try {
            val http = URL(API_URL).openConnection() as HttpURLConnection
            connection = http
            http.requestMethod = "GET"
            http.connectTimeout = 15000
            http.readTimeout = 15000
            http.setRequestProperty("Accept", "application/vnd.github+json")
            http.setRequestProperty("User-Agent", "BatteryInfo")
            if (http.responseCode != 200) return null

            val body = http.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val version = json.optString("tag_name").removePrefix("v")
            val assets = json.optJSONArray("assets") ?: return null

            var apkUrl = ""
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                if (asset.optString("name").endsWith(".apk")) {
                    apkUrl = asset.optString("browser_download_url")
                    break
                }
            }

            if (version.isBlank() || apkUrl.isBlank()) null else Release(version, apkUrl)
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun isNewerVersion(remote: String, current: String): Boolean {
        val remoteParts = remote.split(".").map { it.toIntOrNull() ?: 0 }
        val currentParts = current.split(".").map { it.toIntOrNull() ?: 0 }
        val size = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until size) {
            val remotePart = remoteParts.getOrElse(i) { 0 }
            val currentPart = currentParts.getOrElse(i) { 0 }
            if (remotePart != currentPart) return remotePart > currentPart
        }
        return false
    }

    private fun downloadAndInstall(activity: Activity, apkUrl: String) {
        Toast.makeText(activity, "Скачиваю обновление…", Toast.LENGTH_SHORT).show()
        Executors.newSingleThreadExecutor().execute {
            val apkFile = downloadApk(activity, apkUrl)
            activity.runOnUiThread {
                if (apkFile != null) {
                    installApk(activity, apkFile)
                } else {
                    showMessage(activity, "Обновления", "Не удалось скачать обновление.")
                }
            }
        }
    }

    private fun downloadApk(activity: Activity, apkUrl: String): File? {
        var connection: HttpURLConnection? = null
        return try {
            val http = URL(apkUrl).openConnection() as HttpURLConnection
            connection = http
            http.connectTimeout = 20000
            http.readTimeout = 60000
            if (http.responseCode != 200) return null

            val apkFile = File(activity.cacheDir, APK_FILE_NAME)
            http.inputStream.use { input ->
                FileOutputStream(apkFile).use { output ->
                    input.copyTo(output)
                }
            }
            apkFile
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun installApk(activity: Activity, apkFile: File) {
        val uri = Uri.parse("content://${ApkFileProvider.AUTHORITY}/${apkFile.name}")
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        activity.startActivity(intent)
    }
}
