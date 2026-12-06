package com.example.batteryinfo.ai

import android.content.Context
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.data.Changelog
import com.example.batteryinfo.data.GitHubReleases
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object ChatClient {

    fun reply(context: Context, userMessage: String): String {
        // Сначала отвечаем из локальной базы знаний.
        localReply(context, userMessage)?.let { return it }

        // Если ответа нет — обращаемся к AI.
        val apiKey = AppSettings.apiKey(context)
        if (apiKey.isBlank()) {
            return noApiKeyAnswer(context)
        }

        return askAi(context, userMessage, apiKey) ?: aiErrorAnswer()
    }

    private fun noApiKeyAnswer(context: Context): String {
        val announcement = AppSettings.announcement(context)
        val prefix = if (announcement.isBlank()) "" else "Объявление: $announcement\n\n"
        return prefix +
                "Этого нет в моей локальной базе знаний.\n\n" +
                "Добавьте API-ключ AI-провайдера в настройках (Настройки → AI-помощник) " +
                "для полного функционала — тогда я смогу отвечать на любые вопросы.\n\n" +
                "Пока я умею рассказывать про обновления, планы и контакты разработчика."
    }

    private fun aiErrorAnswer(): String =
        "Не удалось получить ответ от AI. Проверьте API-ключ, выбранную модель и интернет.\n\n" +
                "Локально я могу рассказать про обновления, планы и контакты разработчика."

    private fun askAi(context: Context, userMessage: String, apiKey: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            val provider = AiProviders.byId(AppSettings.aiProvider(context))
            val model = AppSettings.aiModel(context).ifBlank { provider.models.first() }
            val baseUrl = provider.baseUrl.trimEnd('/')
            val http = URL("$baseUrl/chat/completions").openConnection() as HttpURLConnection
            connection = http
            http.requestMethod = "POST"
            http.connectTimeout = 15000
            http.readTimeout = 30000
            http.doOutput = true
            http.setRequestProperty("Content-Type", "application/json")
            http.setRequestProperty("Authorization", "Bearer $apiKey")

            val body = JSONObject().apply {
                put("model", model)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", systemPrompt(context))
                    })
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", userMessage)
                    })
                })
            }.toString()

            http.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (http.responseCode != 200) return null

            val response = http.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(response)
            json.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .optString("content")
                .ifBlank { null }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun systemPrompt(context: Context): String {
        val roadmap = AppSettings.roadmap(context).ifBlank { "не опубликованы" }
        val announcement = AppSettings.announcement(context).ifBlank { "нет" }
        return "Ты мини-помощник Android-приложения BatteryInfo (информация о батарее). " +
                "Отвечай кратко, по-русски, дружелюбно. " +
                "Текущее объявление: $announcement. Планы развития: $roadmap."
    }

    private fun localReply(context: Context, message: String): String? {
        val text = message.lowercase()
        return when {
            text.contains("план") || text.contains("roadmap") || text.contains("будет") ->
                roadmapAnswer(context)
            text.contains("измен") || text.contains("обнов") || text.contains("нов") ->
                changesAnswer(context)
            text.contains("связ") || text.contains("контакт") || text.contains("поддерж") ->
                contactsAnswer(context)
            else -> null
        }
    }

    private fun roadmapAnswer(context: Context): String {
        val roadmap = AppSettings.roadmap(context)
        return if (roadmap.isBlank()) {
            "Планы пока не опубликованы. Загляните позже или свяжитесь с разработчиком."
        } else {
            "Что планируется:\n$roadmap"
        }
    }

    private fun changesAnswer(context: Context): String {
        val local = Changelog.latest(3)
        if (local.isNotEmpty()) {
            return "Последние обновления:\n\n" + Changelog.format(local)
        }

        return when (val result = GitHubReleases.fetchRecent(context)) {
            is GitHubReleases.Result.Error ->
                "Не удалось получить список изменений.\n${result.message}"
            is GitHubReleases.Result.Ok -> {
                if (result.releases.isEmpty()) {
                    return "Список изменений пока пуст: релизов ещё нет."
                }
                val builder = StringBuilder("Последние изменения:")
                result.releases.forEach { release ->
                    builder.append("\n\n• ${release.tag}")
                    if (release.name.isNotBlank()) builder.append(" — ${release.name}")
                    if (release.body.isNotBlank()) {
                        builder.append("\n")
                        builder.append(release.body.trim().take(400))
                    }
                }
                builder.toString()
            }
        }
    }

    private fun contactsAnswer(context: Context): String {
        val contacts = buildList {
            if (AppSettings.contactGithub(context).isNotBlank()) {
                add("GitHub: ${AppSettings.contactGithub(context)}")
            }
            if (AppSettings.contactTelegram(context).isNotBlank()) {
                add("Telegram: ${AppSettings.contactTelegram(context)}")
            }
            if (AppSettings.contactEmail(context).isNotBlank()) {
                add("Email: ${AppSettings.contactEmail(context)}")
            }
            if (AppSettings.contactVk(context).isNotBlank()) {
                add("VK: ${AppSettings.contactVk(context)}")
            }
            if (AppSettings.contactDiscord(context).isNotBlank()) {
                add("Discord: ${AppSettings.contactDiscord(context)}")
            }
        }
        return if (contacts.isEmpty()) {
            "Контакты разработчика пока не настроены."
        } else {
            "Связаться с разработчиком:\n" + contacts.joinToString("\n")
        }
    }
}
