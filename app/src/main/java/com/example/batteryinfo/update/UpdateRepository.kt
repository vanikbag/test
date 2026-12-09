package com.example.batteryinfo.update

import android.content.Context
import android.util.Log
import com.example.batteryinfo.R
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.data.GitHubApi
import org.json.JSONArray
import org.json.JSONObject

/**
 * Загрузка и разбор GitHub-релизов (стабильный и бета-канал).
 * ETag-кэш хранится в update_prefs, чтобы не тратить лимит GitHub 60/ч.
 */
object UpdateRepository {
    private const val TAG = "UpdateRepository"
    private const val PREFS_NAME = "update_prefs"

    const val API_PATH = "/releases/latest"
    const val API_BETA_PATH = "/releases?per_page=30"

    sealed class FetchResult {
        data class Available(val release: ReleaseInfo) : FetchResult()
        data class Failure(val title: String, val message: String) : FetchResult()

        /** Контент не изменился (304) и закэшированного тела нет. */
        object NotModified : FetchResult()
    }

    private fun etagKey(beta: Boolean) = "etag_" + if (beta) "beta" else "stable"
    private fun bodyKey(beta: Boolean) = "body_" + if (beta) "beta" else "stable"

    /**
     * Проверяет релизы. [useCache] = true разрешает условный запрос If-None-Match.
     * Ручная проверка передаёт false, чтобы всегда получить свежие данные.
     */
    fun fetch(context: Context, useCache: Boolean = true): FetchResult {
        // Бета-канал включается только с явного согласия пользователя в настройках.
        val beta = AppSettings.betaUpdatesEnabled(context)
        val path = if (beta) API_BETA_PATH else API_PATH
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val etag = if (useCache) prefs.getString(etagKey(beta), null) else null

        return when (val response = GitHubApi.get(context, path, etag)) {
            is GitHubApi.Result.NetworkError ->
                FetchResult.Failure(
                    context.getString(R.string.update_no_connection),
                    GitHubApi.networkErrorMessage(context, response.exception)
                )
            is GitHubApi.Result.HttpError ->
                FetchResult.Failure(
                    context.getString(R.string.update_github_error),
                    GitHubApi.httpErrorMessage(context, response.code, response.rateLimited)
                )
            is GitHubApi.Result.NotModified -> {
                val cached = prefs.getString(bodyKey(beta), null)
                if (cached.isNullOrBlank()) {
                    FetchResult.NotModified
                } else {
                    parse(context, cached, beta)
                }
            }
            is GitHubApi.Result.Ok -> {
                prefs.edit()
                    .putString(etagKey(beta), response.etag ?: "")
                    .putString(bodyKey(beta), response.body)
                    .apply()
                parse(context, response.body, beta)
            }
        }
    }

    private fun parse(context: Context, body: String, beta: Boolean): FetchResult = try {
        if (beta) parseReleaseList(context, body) else parseRelease(context, body)
    } catch (e: Exception) {
        Log.w(TAG, "Не удалось разобрать ответ GitHub", e)
        FetchResult.Failure(
            context.getString(R.string.update_bad_response),
            context.getString(R.string.github_bad_response)
        )
    }

    /**
     * Бета-канал: список релизов (включая prerelease).
     * Берём самый новый по версии релиз, у которого есть APK.
     */
    private fun parseReleaseList(context: Context, body: String): FetchResult {
        val array = JSONArray(body)
        var best: ReleaseInfo? = null
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            if (item.optBoolean("draft")) continue
            val info = parseObject(item) ?: continue
            if (best == null || Version.isNewer(info.version, best.version)) {
                best = info
            }
        }
        return best?.let { FetchResult.Available(it) }
            ?: FetchResult.Failure(
                context.getString(R.string.update_bad_release),
                context.getString(R.string.update_no_tag)
            )
    }

    private fun parseRelease(context: Context, body: String): FetchResult {
        val json = JSONObject(body)
        parseObject(json)?.let { return FetchResult.Available(it) }
        val version = json.optString("tag_name").removePrefix("v").trim()
        return if (version.isBlank()) {
            FetchResult.Failure(
                context.getString(R.string.update_bad_release),
                context.getString(R.string.update_no_tag)
            )
        } else {
            FetchResult.Failure(
                context.getString(R.string.update_no_apk),
                context.getString(R.string.update_no_apk_message, version)
            )
        }
    }

    private fun parseObject(json: JSONObject): ReleaseInfo? {
        val tag = json.optString("tag_name")
        val version = tag.removePrefix("v").trim()
        if (version.isBlank()) return null

        var apkUrl = ""
        var assetApiUrl = ""
        var size = 0L
        var digest: String? = null
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url")
                    assetApiUrl = asset.optString("url")
                    size = asset.optLong("size", 0L)
                    digest = asset.optString("digest").takeIf { it.isNotBlank() }
                    break
                }
            }
        }
        if (apkUrl.isBlank()) return null

        return ReleaseInfo(
            version = version,
            tag = tag,
            name = json.optString("name").ifBlank { version },
            notes = json.optString("body").trim(),
            apkUrl = apkUrl,
            assetApiUrl = assetApiUrl,
            size = size,
            digest = digest,
            publishedAt = json.optString("published_at")
        )
    }
}
