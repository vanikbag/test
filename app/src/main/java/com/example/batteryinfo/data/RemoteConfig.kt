package com.example.batteryinfo.data

import android.content.Context
import android.util.Base64
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Общий конфиг для всех пользователей: администратор публикует JSON
 * в GitHub-репозиторий, приложение скачивает его при запуске.
 */
object RemoteConfig {
    private const val FILE_NAME = "app-config.json"
    private const val CACHE_PREFS = "remote_config"
    private const val KEY_CACHE = "json"
    private const val KEY_TIME = "time"
    private const val CATEGORY_IDS = listOf("device", "utility", "network", "media", "data")

    fun applyCached(context: Context) {
        val raw = context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_CACHE, null) ?: return
        try {
            apply(context, JSONObject(raw))
        } catch (_: Exception) {
        }
    }

    fun syncAsync(context: Context) {
        Thread { sync(context) }.start()
    }

    fun lastSyncTime(context: Context): Long =
        context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_TIME, 0L)

    fun sync(context: Context): Boolean {
        val repo = AppSettings.githubRepo(context).trim().ifBlank { GitHubApi.DEFAULT_REPO }
        val token = AppSettings.githubToken(context).trim()
        var connection: HttpURLConnection? = null
        return try {
            val http = URL("https://api.github.com/repos/$repo/contents/$FILE_NAME")
                .openConnection() as HttpURLConnection
            connection = http
            http.connectTimeout = 15000
            http.readTimeout = 15000
            http.setRequestProperty("Accept", "application/vnd.github+json")
            http.setRequestProperty("User-Agent", "BatteryInfo")
            if (token.isNotEmpty()) {
                http.setRequestProperty("Authorization", "Bearer $token")
            }
            if (http.responseCode !in 200..299) return false

            val body = http.inputStream.bufferedReader().use { it.readText() }
            val encoded = JSONObject(body).optString("content").replace("\n", "")
            val content = String(Base64.decode(encoded, Base64.DEFAULT), Charsets.UTF_8)
            val config = JSONObject(content)

            context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CACHE, content)
                .putLong(KEY_TIME, System.currentTimeMillis())
                .apply()
            apply(context, config)
            true
        } catch (_: Exception) {
            false
        } finally {
            connection?.disconnect()
        }
    }

    fun publish(context: Context): Boolean {
        val repo = AppSettings.githubRepo(context).trim().ifBlank { GitHubApi.DEFAULT_REPO }
        val token = AppSettings.githubToken(context).trim()
        if (token.isEmpty()) return false

        return try {
            val config = build(context)
            val encoded = Base64.encodeToString(
                config.toString(2).toByteArray(Charsets.UTF_8),
                Base64.NO_WRAP
            )
            val sha = existingSha(repo, token)

            val http = URL("https://api.github.com/repos/$repo/contents/$FILE_NAME")
                .openConnection() as HttpURLConnection
            try {
                http.requestMethod = "PUT"
                http.connectTimeout = 15000
                http.readTimeout = 20000
                http.doOutput = true
                http.setRequestProperty("Accept", "application/vnd.github+json")
                http.setRequestProperty("Authorization", "Bearer $token")
                http.setRequestProperty("User-Agent", "BatteryInfo")
                http.setRequestProperty("Content-Type", "application/json")

                val body = JSONObject().apply {
                    put("message", "Update shared app config")
                    put("content", encoded)
                    if (sha != null) put("sha", sha)
                }.toString()
                http.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                http.responseCode in 200..299
            } finally {
                http.disconnect()
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun existingSha(repo: String, token: String): String? {
        val http = URL("https://api.github.com/repos/$repo/contents/$FILE_NAME")
            .openConnection() as HttpURLConnection
        return try {
            http.connectTimeout = 15000
            http.readTimeout = 15000
            http.setRequestProperty("Accept", "application/vnd.github+json")
            http.setRequestProperty("Authorization", "Bearer $token")
            http.setRequestProperty("User-Agent", "BatteryInfo")
            if (http.responseCode in 200..299) {
                val body = http.inputStream.bufferedReader().use { it.readText() }
                JSONObject(body).optString("sha").ifBlank { null }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            http.disconnect()
        }
    }

    private fun build(context: Context): JSONObject = JSONObject().apply {
        put("announcement", AppSettings.announcement(context))
        put("roadmap", AppSettings.roadmap(context))
        put("contact_github", AppSettings.contactGithub(context))
        put("contact_telegram", AppSettings.contactTelegram(context))
        put("contact_email", AppSettings.contactEmail(context))
        put("contact_vk", AppSettings.contactVk(context))
        put("contact_discord", AppSettings.contactDiscord(context))
        put("chat_greeting", AppSettings.chatGreeting(context))
        put("ai_provider", AppSettings.aiProvider(context))
        put("ai_model", AppSettings.aiModel(context))
        put("show_battery", AppSettings.batterySectionVisible(context))
        CATEGORY_IDS.forEach { id ->
            put("show_category_$id", AppSettings.categoryVisible(context, id))
        }
        put("updated_at", System.currentTimeMillis())
    }

    private fun apply(context: Context, config: JSONObject) {
        if (config.has("announcement")) {
            AppSettings.setAnnouncement(context, config.optString("announcement"))
        }
        if (config.has("roadmap")) {
            AppSettings.setRoadmap(context, config.optString("roadmap"))
        }
        if (config.has("contact_github")) {
            AppSettings.setContactGithub(context, config.optString("contact_github"))
        }
        if (config.has("contact_telegram")) {
            AppSettings.setContactTelegram(context, config.optString("contact_telegram"))
        }
        if (config.has("contact_email")) {
            AppSettings.setContactEmail(context, config.optString("contact_email"))
        }
        if (config.has("contact_vk")) {
            AppSettings.setContactVk(context, config.optString("contact_vk"))
        }
        if (config.has("contact_discord")) {
            AppSettings.setContactDiscord(context, config.optString("contact_discord"))
        }
        if (config.has("chat_greeting")) {
            AppSettings.setChatGreeting(context, config.optString("chat_greeting"))
        }
        if (config.has("show_battery")) {
            AppSettings.setBatterySectionVisible(context, config.optBoolean("show_battery"))
        }
        CATEGORY_IDS.forEach { id ->
            val key = "show_category_$id"
            if (config.has(key)) {
                AppSettings.setCategoryVisible(context, id, config.optBoolean(key))
            }
        }
        // Провайдера и модель применяем, только если пользователь ещё не выбрал модель.
        if (config.has("ai_provider") && AppSettings.aiModel(context).isBlank()) {
            AppSettings.setAiProvider(context, config.optString("ai_provider", "openai"))
        }
        if (config.has("ai_model") && AppSettings.aiModel(context).isBlank()) {
            AppSettings.setAiModel(context, config.optString("ai_model"))
        }
    }
}
