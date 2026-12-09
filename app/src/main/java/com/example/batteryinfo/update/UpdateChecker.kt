package com.example.batteryinfo.update

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import com.example.batteryinfo.BuildConfig
import com.example.batteryinfo.R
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
    private const val API_BETA_PATH = "/releases?per_page=30"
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
            Toast.makeText(activity, activity.getString(R.string.update_checking), Toast.LENGTH_SHORT).show()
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
                if (!Version.isNewer(result.release.version, BuildConfig.VERSION_NAME)) {
                    if (!silent) {
                        showMessage(
                            activity,
                            activity.getString(R.string.update_title),
                            activity.getString(
                                R.string.update_up_to_date,
                                BuildConfig.VERSION_NAME
                            )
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
                        .setPositiveButton(activity.getString(R.string.retry)) { _, _ ->
                            check(activity, silentIfUpToDate = false, force = true)
                        }
                        .setNegativeButton(activity.getString(R.string.close), null)
                        .show()
                }
            }
        }
    }

    private fun showUpdateDialog(activity: Activity, release: Release) {
        val notes = release.notes.take(1000).ifBlank {
            Changelog.forVersion(release.version)
                ?.let { Changelog.format(activity, listOf(it)) }
                ?: ""
        }
        val message = buildString {
            append(
                activity.getString(
                    R.string.update_installed_version,
                    BuildConfig.VERSION_NAME
                )
            )
            append(" ").append(
                activity.getString(R.string.update_download_question, release.version)
            )
            if (notes.isNotBlank()) {
                append("\n\n").append(
                    activity.getString(R.string.update_whats_new_block, notes)
                )
            }
            append("\n\n").append(activity.getString(R.string.update_play_protect_note))
        }

        AlertDialog.Builder(activity)
            .setTitle(activity.getString(R.string.update_available_title, release.version))
            .setMessage(message)
            .setPositiveButton(activity.getString(R.string.update_button)) { _, _ ->
                downloadAndInstall(activity, release)
            }
            .setNeutralButton(activity.getString(R.string.update_all_button)) { _, _ ->
                WhatsNew.show(activity)
            }
            .setNegativeButton(activity.getString(R.string.later), null)
            .show()
    }

    private fun showMessage(activity: Activity, title: String, message: String) {
        AlertDialog.Builder(activity)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun fetchLatestRelease(context: Context): CheckResult {
        // Бета-канал включается только с явного согласия пользователя в настройках.
        val path = if (AppSettings.betaUpdatesEnabled(context)) API_BETA_PATH else API_PATH
        return when (val response = GitHubApi.get(context, path)) {
            is GitHubApi.Result.NetworkError ->
                CheckResult.Failure(
                    context.getString(R.string.update_no_connection),
                    GitHubApi.networkErrorMessage(context, response.exception)
                )
            is GitHubApi.Result.HttpError ->
                CheckResult.Failure(
                    context.getString(R.string.update_github_error),
                    GitHubApi.httpErrorMessage(context, response.code, response.rateLimited)
                )
            is GitHubApi.Result.Ok ->
                if (path == API_BETA_PATH) parseReleaseList(context, response.body)
                else parseRelease(context, response.body)
        }
    }

    /**
     * Бета-канал: список релизов (включая prerelease).
     * Берём самый новый по версии релиз, у которого есть APK.
     */
    private fun parseReleaseList(context: Context, body: String): CheckResult {
        return try {
            val array = org.json.JSONArray(body)
            var best: Release? = null
            var lastError: CheckResult? = null
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                if (item.optBoolean("draft")) continue
                when (val parsed = parseReleaseObject(context, item)) {
                    is CheckResult.Available -> {
                        val release = parsed.release
                        if (best == null || Version.isNewer(release.version, best.version)) {
                            best = release
                        }
                    }
                    is CheckResult.Failure -> lastError = parsed
                }
            }
            best?.let { CheckResult.Available(it) }
                ?: lastError
                ?: CheckResult.Failure(
                    context.getString(R.string.update_bad_release),
                    context.getString(R.string.update_no_tag)
                )
        } catch (e: Exception) {
            Log.w(TAG, "Не удалось разобрать список релизов", e)
            CheckResult.Failure(
                context.getString(R.string.update_bad_response),
                context.getString(R.string.github_bad_response)
            )
        }
    }

    private fun parseRelease(context: Context, body: String): CheckResult {
        return try {
            parseReleaseObject(context, JSONObject(body))
        } catch (e: Exception) {
            Log.w(TAG, "Не удалось разобрать ответ GitHub", e)
            CheckResult.Failure(
                context.getString(R.string.update_bad_response),
                context.getString(R.string.github_bad_response)
            )
        }
    }

    private fun parseReleaseObject(context: Context, json: JSONObject): CheckResult {
        val version = json.optString("tag_name").removePrefix("v").trim()
        val notes = json.optString("body").trim()
        if (version.isBlank()) {
            return CheckResult.Failure(
                context.getString(R.string.update_bad_release),
                context.getString(R.string.update_no_tag)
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

        return if (apkUrl.isBlank()) {
            CheckResult.Failure(
                context.getString(R.string.update_no_apk),
                context.getString(R.string.update_no_apk_message, version)
            )
        } else {
            CheckResult.Available(Release(version, apkUrl, assetApiUrl, notes))
        }
    }

    private sealed class DownloadResult {
        data class Ok(val file: File) : DownloadResult()
        data class Failure(val message: String) : DownloadResult()
    }

    private fun downloadAndInstall(activity: Activity, release: Release) {
        Toast.makeText(activity, activity.getString(R.string.update_downloading), Toast.LENGTH_SHORT).show()
        executor.execute {
            val result = downloadApk(activity, release)
            activity.runOnUiThread {
                when (result) {
                    is DownloadResult.Ok -> installApk(activity, result.file)
                    is DownloadResult.Failure ->
                        showMessage(activity, activity.getString(R.string.update_title), result.message)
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
                    return DownloadResult.Failure(
                        activity.getString(R.string.update_no_download_url)
                    )
                }
                http = openDownloadConnection(location, token = null, apiAsset = false)
                connection = http
                code = http.responseCode
            }

            if (code != 200) {
                Log.w(TAG, "Скачивание APK завершилось кодом $code")
                return DownloadResult.Failure(
                    activity.getString(R.string.update_download_code, code)
                )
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
            DownloadResult.Failure(GitHubApi.networkErrorMessage(activity, e))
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
                activity.getString(R.string.update_title),
                activity.getString(R.string.update_installer_error)
            )
        }
    }
}
