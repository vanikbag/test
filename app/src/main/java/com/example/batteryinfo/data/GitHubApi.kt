package com.example.batteryinfo.data

import android.content.Context
import android.util.Log
import com.example.batteryinfo.R
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Общий клиент GitHub API для проверки обновлений и списка изменений.
 * Понимает точную причину сбоя, а не только «ошибка сети».
 */
object GitHubApi {
    private const val TAG = "GitHubApi"
    const val DEFAULT_REPO = "vanikbag/test"

    sealed class Result {
        data class Ok(val body: String, val etag: String? = null) : Result()
        /** 304 Not Modified: контент не изменился с прошлого запроса (If-None-Match). */
        object NotModified : Result()
        data class HttpError(val code: Int, val rateLimited: Boolean) : Result()
        data class NetworkError(val exception: Exception) : Result()
    }

    fun repo(context: Context): String =
        AppSettings.githubRepo(context).trim().ifBlank { DEFAULT_REPO }

    fun get(context: Context, path: String, etag: String? = null): Result {
        var connection: HttpURLConnection? = null
        return try {
            val http = URL("https://api.github.com/repos/${repo(context)}$path")
                .openConnection() as HttpURLConnection
            connection = http
            http.requestMethod = "GET"
            http.connectTimeout = 15000
            http.readTimeout = 15000
            http.setRequestProperty("Accept", "application/vnd.github+json")
            http.setRequestProperty("User-Agent", "BatteryInfo")

            val token = AppSettings.githubToken(context).trim()
            if (token.isNotEmpty()) {
                http.setRequestProperty("Authorization", "Bearer $token")
            }
            if (!etag.isNullOrBlank()) {
                http.setRequestProperty("If-None-Match", etag)
            }

            val code = http.responseCode
            if (code == HttpURLConnection.HTTP_NOT_MODIFIED) {
                Result.NotModified
            } else if (code in 200..299) {
                val body = http.inputStream.bufferedReader().use { it.readText() }
                Result.Ok(body, http.getHeaderField("ETag"))
            } else {
                val rateLimited = (code == 403 || code == 429) &&
                        http.getHeaderField("X-RateLimit-Remaining") == "0"
                Log.w(TAG, "GitHub ответил кодом $code на $path (лимит: $rateLimited)")
                Result.HttpError(code, rateLimited)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Сетевая ошибка при запросе к GitHub: ${e.message}", e)
            Result.NetworkError(e)
        } finally {
            connection?.disconnect()
        }
    }

    fun networkErrorMessage(context: Context, exception: Exception): String = when (exception) {
        is UnknownHostException -> context.getString(R.string.github_no_internet)
        is SocketTimeoutException -> context.getString(R.string.github_timeout)
        is SSLException -> context.getString(R.string.github_ssl_error)
        else -> context.getString(
            R.string.github_network_error,
            exception.message ?: exception.javaClass.simpleName
        )
    }

    fun httpErrorMessage(context: Context, code: Int, rateLimited: Boolean): String = when {
        rateLimited -> context.getString(R.string.github_rate_limited)
        code == 401 -> context.getString(R.string.github_unauthorized)
        code == 403 -> context.getString(R.string.github_forbidden)
        code == 404 -> context.getString(R.string.github_not_found, repo(context))
        code == 429 -> context.getString(R.string.github_rate_limited)
        code >= 500 -> context.getString(R.string.github_server_error, code)
        else -> context.getString(R.string.github_http_error, code)
    }
}
