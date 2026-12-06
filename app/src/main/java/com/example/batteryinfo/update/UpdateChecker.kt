package com.example.batteryinfo.update

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import com.example.batteryinfo.BuildConfig
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.data.Changelog
import com.example.batteryinfo.data.GitHubApi
import com.example.batteryinfo.ui.WhatsNew
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object UpdateChecker {
    private const val TAG = "UpdateChecker"
    private const val API_PATH = "/releases/latest"
    private const val PREFS_NAME = "update_prefs"
    private const val KEY_LAST_CHECK = "last_check"
    private const val APK_FILE_NAME = "update.apk"
    private const val CHECK_INTERVAL_MS = 24 * 60 * 60 * 1000L

    private val executor = Executors.newSingleThreadExecutor()

    fun check(activity: Activity, silentIfUpToDate: Boolean, force: Boolean = false) {
        val prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!force && now - prefs.getLong(KEY_LAST_CHECK, 0L) < CHECK_INTERVAL_MS) return

        if (!silentIfUpToDate) {
            Toast.makeText(activity, "Проверяю обновления…", Toast.LENGTH_SHORT).show()
        }

        executor.execute {
            val result = fetchLatestRelease(activity)
            activity.runOnUiThread {
                handleResult(activity, prefs, result, silentIfUpToDate)
            }
        }
    }

    /**
     * Проверка при каждом запуске приложения.
     * Если обновление есть — показываем диалог, если нет или ошибка — ничего не делаем.
     */
    fun checkOnStartup(activity: Activity) {
        check(activity, silentIfUpToDate = true, force = true)
    }

    private sealed class CheckResult {
        data class Available(val release: Release) : CheckResult()
        data class Failure(val title: String, val message: String) : CheckResult()
    }

    private data class Release(
        val version: String,
        val apkUrl: String,
        val assetApiUrl: String,
        val notes: String
    )

    private fun handleResult(
        activity: Activity,
        prefs: android.content.SharedPreferences,
        result: CheckResult,
        silent: Boolean
    ) {
        when (result) {
            is CheckResult.Available -> {
                // Отмечаем проверку только после успешного ответа GitHub.
                prefs.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
                if (!isNewerVersion(result.release.version, BuildConfig.VERSION_NAME)) {
                    if (!silent) {
                        showMessage(
                            activity,
                            "Обновления",
                            "У вас последняя версия (${BuildConfig.VERSION_NAME})."
                        )
                    }
                } else {
                    showUpdateDialog(activity, result.release)
                }
            }
            is CheckResult.Failure -> {
                Log.w(TAG, "Проверка обновлений не удалась: ${result.title} — ${result.message}")
                if (!silent) {
                    AlertDialog.Builder(activity)
                        .setTitle(result.title)
                        .setMessage(result.message)
                        .setPositiveButton("Повторить") { _, _ ->
                            check(activity, silentIfUpToDate = false, force = true)
                        }
                        .setNegativeButton("Закрыть", null)
                        .show()
                }
            }
        }
    }

    private fun showUpdateDialog(activity: Activity, release: Release) {
        val notes = release.notes.take(1000).ifBlank {
            Changelog.forVersion(release.version)
                ?.let { Changelog.format(listOf(it)) }
                ?: ""
        }
        val message = buildString {
            append("Установлена версия ${BuildConfig.VERSION_NAME}. ")
            append("Скачать и установить ${release.version}?")
            if (notes.isNotBlank()) {
                append("\n\nЧто нового:\n").append(notes)
            }
            append("\n\nPlay Защита может предупредить об установке APK не из Play Маркета — это нормально.")
        }

        AlertDialog.Builder(activity)
            .setTitle("Доступно обновление ${release.version}")
            .setMessage(message)
            .setPositiveButton("Обновить") { _, _ ->
                downloadAndInstall(activity, release)
            }
            .setNeutralButton("Все обновления") { _, _ ->
                WhatsNew.show(activity)
            }
            .setNegativeButton("Позже", null)
            .show()
    }

    private fun showMessage(activity: Activity, title: String, message: String) {
        AlertDialog.Builder(activity)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun fetchLatestRelease(context: Context): CheckResult =
        when (val response = GitHubApi.get(context, API_PATH)) {
            is GitHubApi.Result.NetworkError ->
                CheckResult.Failure("Нет связи", GitHubApi.networkErrorMessage(response.exception))
            is GitHubApi.Result.HttpError ->
                CheckResult.Failure(
                    "Ошибка GitHub",
                    GitHubApi.httpErrorMessage(context, response.code, response.rateLimited)
                )
            is GitHubApi.Result.Ok -> parseRelease(response.body)
        }

    private fun parseRelease(body: String): CheckResult {
        return try {
            val json = JSONObject(body)
            val version = json.optString("tag_name").removePrefix("v").trim()
            val notes = json.optString("body").trim()
            if (version.isBlank()) {
                return CheckResult.Failure(
                    "Некорректный релиз",
                    "В последнем релизе не указана версия (tag)."
                )
            }

            var apkUrl = ""
            var assetApiUrl = ""
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url")
                        assetApiUrl = asset.optString("url")
                        break
                    }
                }
            }

            if (apkUrl.isBlank()) {
                CheckResult.Failure(
                    "Нет APK-файла",
                    "В последнем релизе ($version) нет APK. Добавьте APK к релизу и попробуйте снова."
                )
            } else {
                CheckResult.Available(Release(version, apkUrl, assetApiUrl, notes))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Не удалось разобрать ответ GitHub", e)
            CheckResult.Failure(
                "Некорректный ответ",
                "GitHub вернул неожиданный ответ. Попробуйте позже."
            )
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

    private sealed class DownloadResult {
        data class Ok(val file: File) : DownloadResult()
        data class Failure(val message: String) : DownloadResult()
    }

    private fun downloadAndInstall(activity: Activity, release: Release) {
        Toast.makeText(activity, "Скачиваю обновление…", Toast.LENGTH_SHORT).show()
        executor.execute {
            val result = downloadApk(activity, release)
            activity.runOnUiThread {
                when (result) {
                    is DownloadResult.Ok -> installApk(activity, result.file)
                    is DownloadResult.Failure ->
                        showMessage(activity, "Обновления", result.message)
                }
            }
        }
    }

    private fun downloadApk(activity: Activity, release: Release): DownloadResult {
        var connection: HttpURLConnection? = null
        return try {
            // Для приватного репозитория скачиваем APK через API с токеном,
            // иначе достаточно прямой ссылки из релиза.
            val token = AppSettings.githubToken(activity).trim()
            val useApi = token.isNotEmpty() && release.assetApiUrl.isNotBlank()
            val url = if (useApi) release.assetApiUrl else release.apkUrl

            var http = openDownloadConnection(url, if (useApi) token else null, useApi)
            connection = http
            var code = http.responseCode

            // GitHub перенаправляет на подписанный URL хранилища. Токен туда
            // передавать нельзя, поэтому переход обрабатываем вручную.
            if (code in 300..399) {
                val location = http.getHeaderField("Location")
                http.disconnect()
                if (location.isNullOrBlank()) {
                    return DownloadResult.Failure("Сервер не вернул адрес для скачивания.")
                }
                http = openDownloadConnection(location, token = null, apiAsset = false)
                connection = http
                code = http.responseCode
            }

            if (code != 200) {
                Log.w(TAG, "Скачивание APK завершилось кодом $code")
                return DownloadResult.Failure("Не удалось скачать обновление: сервер ответил кодом $code.")
            }

            val apkFile = File(activity.cacheDir, APK_FILE_NAME)
            http.inputStream.use { input ->
                FileOutputStream(apkFile).use { output ->
                    input.copyTo(output)
                }
            }
            DownloadResult.Ok(apkFile)
        } catch (e: Exception) {
            Log.w(TAG, "Ошибка при скачивании APK: ${e.message}", e)
            DownloadResult.Failure(GitHubApi.networkErrorMessage(e))
        } finally {
            connection?.disconnect()
        }
    }

    private fun openDownloadConnection(
        url: String,
        token: String?,
        apiAsset: Boolean
    ): HttpURLConnection {
        val http = URL(url).openConnection() as HttpURLConnection
        http.connectTimeout = 20000
        http.readTimeout = 60000
        http.instanceFollowRedirects = false
        http.setRequestProperty("User-Agent", "BatteryInfo")
        if (token != null) {
            http.setRequestProperty("Authorization", "Bearer $token")
        }
        if (apiAsset) {
            http.setRequestProperty("Accept", "application/octet-stream")
        }
        return http
    }

    private fun installApk(activity: Activity, apkFile: File) {
        val uri = Uri.parse("content://${ApkFileProvider.AUTHORITY}/${apkFile.name}")
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            activity.startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "Не удалось открыть установщик APK", e)
            showMessage(
                activity,
                "Обновления",
                "Не удалось открыть установщик. Разрешите установку из неизвестных " +
                        "источников для BatteryInfo в настройках Android."
            )
        }
    }
}
