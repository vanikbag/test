package com.example.batteryinfo.data

import android.content.Context
import android.util.Log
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
        data class Ok(val body: String) : Result()
        data class HttpError(val code: Int, val rateLimited: Boolean) : Result()
        data class NetworkError(val exception: Exception) : Result()
    }

    fun repo(context: Context): String =
        AppSettings.githubRepo(context).trim().ifBlank { DEFAULT_REPO }

    fun get(context: Context, path: String): Result {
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

            val code = http.responseCode
            if (code in 200..299) {
                val body = http.inputStream.bufferedReader().use { it.readText() }
                Result.Ok(body)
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

    fun networkErrorMessage(exception: Exception): String = when (exception) {
        is UnknownHostException ->
            "Нет подключения к интернету или не удалось найти сервер GitHub."
        is SocketTimeoutException ->
            "GitHub не ответил вовремя. Попробуйте ещё раз."
        is SSLException ->
            "Ошибка защищённого соединения. Проверьте дату и время на устройстве."
        else ->
            "Ошибка сети: ${exception.message ?: exception.javaClass.simpleName}"
    }

    fun httpErrorMessage(context: Context, code: Int, rateLimited: Boolean): String = when {
        rateLimited ->
            "GitHub временно ограничил количество запросов. Попробуйте позже " +
                    "или добавьте GitHub-токен в админ-панели."
        code == 401 ->
            "GitHub отклонил запрос (401). Проверьте GitHub-токен в админ-панели."
        code == 403 ->
            "GitHub запретил доступ (403). Проверьте права GitHub-токена в админ-панели."
        code == 404 ->
            "Репозиторий «${repo(context)}» не найден или в нём нет релизов. " +
                    "Если репозиторий приватный, добавьте GitHub-токен в админ-панели."
        code == 429 ->
            "GitHub временно ограничил количество запросов. Попробуйте позже."
        code >= 500 ->
            "Ошибка на стороне GitHub (код $code). Попробуйте позже."
        else ->
            "GitHub ответил кодом $code."
    }
}
