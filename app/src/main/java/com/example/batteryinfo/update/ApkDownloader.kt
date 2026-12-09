package com.example.batteryinfo.update

import android.content.Context
import android.os.StatFs
import android.util.Log
import com.example.batteryinfo.R
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.data.GitHubApi
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Загрузка APK релиза: ручные редиректы, токен только для api.github.com,
 * проверка свободного места, до трёх повторов и контроль размера/digest.
 */
object ApkDownloader {
    private const val TAG = "ApkDownloader"
    private val RETRY_DELAYS_MS = listOf(2_000L, 5_000L, 10_000L)
    private const val MAX_REDIRECTS = 5

    sealed class Result {
        data class Ok(val file: File) : Result()
        object Cancelled : Result()
        data class Failure(
            val message: String,
            val noSpace: Boolean = false,
            val retryable: Boolean = true
        ) : Result()
    }

    private class CancelledException : Exception("Download cancelled")

    fun download(
        context: Context,
        release: ReleaseInfo,
        targetFile: File,
        onProgress: (Int) -> Unit = {},
        isCancelled: () -> Boolean = { false }
    ): Result {
        val appContext = context.applicationContext
        val token = AppSettings.githubToken(appContext).trim()
        var attempt = 0

        while (true) {
            attempt++
            try {
                val result = downloadOnce(
                    appContext, release, targetFile, token, onProgress, isCancelled
                )
                if (result is Result.Failure && result.retryable && attempt <= RETRY_DELAYS_MS.size) {
                    if (!sleepBeforeRetry(RETRY_DELAYS_MS[attempt - 1], isCancelled)) {
                        return Result.Cancelled
                    }
                    continue
                }
                return result
            } catch (e: CancelledException) {
                return Result.Cancelled
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                return Result.Cancelled
            } catch (e: Exception) {
                if (isCancelled()) return Result.Cancelled
                if (attempt <= RETRY_DELAYS_MS.size) {
                    Log.w(TAG, "Попытка $attempt не удалась, повторяем: ${e.message}")
                    if (!sleepBeforeRetry(RETRY_DELAYS_MS[attempt - 1], isCancelled)) {
                        return Result.Cancelled
                    }
                    continue
                }
                Log.w(TAG, "Скачивание APK не удалось после всех попыток: ${e.message}", e)
                return Result.Failure(GitHubApi.networkErrorMessage(appContext, e))
            }
        }
    }

    private fun downloadOnce(
        context: Context,
        release: ReleaseInfo,
        targetFile: File,
        token: String,
        onProgress: (Int) -> Unit,
        isCancelled: () -> Boolean
    ): Result {
        val parent = targetFile.parentFile ?: context.filesDir
        parent.mkdirs()
        val partFile = File(parent, targetFile.name + ".part")
        partFile.delete()

        if (release.size > 0L && !hasEnoughSpace(parent, release.size)) {
            return Result.Failure(
                context.getString(R.string.update_no_space),
                noSpace = true,
                retryable = false
            )
        }

        // Для приватного репозитория скачиваем APK через API с токеном,
        // иначе достаточно прямой ссылки из релиза.
        val assetApiUrl = release.assetApiUrl.trim()
        val useApi = token.isNotEmpty() && assetApiUrl.isNotBlank() &&
            URL(assetApiUrl).host.equals("api.github.com", ignoreCase = true)
        var currentUrl = if (useApi) assetApiUrl else release.apkUrl.trim()
        var firstRequest = true
        var connection: HttpURLConnection? = null

        try {
            while (true) {
                if (isCancelled()) throw CancelledException()
                val http = openConnection(currentUrl, token, firstRequest && useApi)
                connection = http
                val code = http.responseCode
                if (isCancelled()) throw CancelledException()

                // GitHub перенаправляет на подписанный URL хранилища. Токен туда
                // передавать нельзя, поэтому переход обрабатываем вручную.
                if (code in 300..399) {
                    val location = http.getHeaderField("Location")
                    http.disconnect()
                    connection = null
                    if (location.isNullOrBlank()) {
                        return Result.Failure(
                            context.getString(R.string.update_no_download_url),
                            retryable = false
                        )
                    }
                    currentUrl = URL(URL(currentUrl), location).toString()
                    firstRequest = false
                    continue
                }

                if (code != HttpURLConnection.HTTP_OK) {
                    Log.w(TAG, "Скачивание APK завершилось кодом $code")
                    return Result.Failure(
                        context.getString(R.string.update_download_code, code),
                        retryable = code == 408 || code == 429 || code >= 500
                    )
                }

                val total = http.contentLengthLong
                val baseSize = maxOf(total, release.size)
                if (baseSize > 0L && !hasEnoughSpace(parent, baseSize)) {
                    return Result.Failure(
                        context.getString(R.string.update_no_space),
                        noSpace = true,
                        retryable = false
                    )
                }

                if (total <= 0L) onProgress(0)
                var downloaded = 0L
                http.inputStream.use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(8 * 1024)
                        while (true) {
                            if (isCancelled()) throw CancelledException()
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (total > 0L) {
                                val percent = ((downloaded * 100L) / total)
                                    .toInt().coerceIn(0, 100)
                                onProgress(percent)
                            }
                        }
                        output.flush()
                    }
                }
                if (isCancelled()) throw CancelledException()

                val actualSize = partFile.length()
                if (total > 0L && actualSize != total) {
                    partFile.delete()
                    return Result.Failure(
                        context.getString(R.string.update_verify_failed),
                        retryable = true
                    )
                }
                if (release.size > 0L && actualSize != release.size) {
                    partFile.delete()
                    return Result.Failure(
                        context.getString(R.string.update_verify_failed),
                        retryable = false
                    )
                }

                val expectedDigest = release.digest?.trim().orEmpty()
                if (expectedDigest.startsWith("sha256:", ignoreCase = true)) {
                    val expectedHex = expectedDigest.substringAfter(':').trim()
                    if (expectedHex.isNotEmpty() &&
                        !expectedHex.equals(sha256Hex(partFile), ignoreCase = true)
                    ) {
                        partFile.delete()
                        return Result.Failure(
                            context.getString(R.string.update_verify_failed),
                            retryable = false
                        )
                    }
                }

                if (targetFile.exists()) targetFile.delete()
                val moved = partFile.renameTo(targetFile)
                if (!moved) {
                    partFile.inputStream().use { input ->
                        FileOutputStream(targetFile).use { output ->
                            val buffer = ByteArray(8 * 1024)
                            while (true) {
                                if (isCancelled()) throw CancelledException()
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                            }
                            output.flush()
                        }
                    }
                    partFile.delete()
                }
                if (isCancelled()) {
                    targetFile.delete()
                    throw CancelledException()
                }

                onProgress(100)
                return Result.Ok(targetFile)
            }
        } catch (e: CancelledException) {
            partFile.delete()
            throw e
        } catch (e: Exception) {
            partFile.delete()
            throw e
        } finally {
            connection?.disconnect()
        }
    }

    private fun openConnection(
        urlString: String,
        token: String,
        apiAsset: Boolean
    ): HttpURLConnection {
        val url = URL(urlString)
        val http = url.openConnection() as HttpURLConnection
        http.connectTimeout = 20_000
        http.readTimeout = 60_000
        http.instanceFollowRedirects = false
        http.setRequestProperty("User-Agent", "BatteryInfo")

        // Токен отправляем только на api.github.com, никогда — на подписанный
        // URL хранилища после редиректа.
        val sendToken = token.isNotEmpty() &&
            url.host.equals("api.github.com", ignoreCase = true)
        if (sendToken) {
            http.setRequestProperty("Authorization", "Bearer $token")
        }
        if (apiAsset || sendToken) {
            http.setRequestProperty("Accept", "application/octet-stream")
        }
        return http
    }

    private fun hasEnoughSpace(directory: File, requiredBaseBytes: Long): Boolean {
        if (requiredBaseBytes <= 0L) return true
        val required = requiredBaseBytes + requiredBaseBytes / 10L
        val statAvailable = try {
            StatFs(directory.absolutePath).availableBytes
        } catch (_: Exception) {
            0L
        }
        val available = maxOf(statAvailable, directory.usableSpace)
        return available >= required
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { byte ->
            (byte.toInt() and 0xff).toString(16).padStart(2, '0')
        }
    }

    private fun sleepBeforeRetry(delayMs: Long, isCancelled: () -> Boolean): Boolean {
        var remaining = delayMs
        while (remaining > 0L) {
            if (isCancelled()) return false
            val chunk = minOf(100L, remaining)
            Thread.sleep(chunk)
            remaining -= chunk
        }
        return !isCancelled()
    }
}
