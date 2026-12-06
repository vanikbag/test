package com.example.batteryinfo.ai

import android.content.Context
import com.example.batteryinfo.R
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.data.BatteryEstimator
import com.example.batteryinfo.data.BatteryStatus
import com.example.batteryinfo.data.Changelog
import com.example.batteryinfo.data.ChatMemory
import com.example.batteryinfo.data.GitHubReleases
import com.example.batteryinfo.ui.theme.LanguagePrefs
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object ChatClient {

    data class Reply(val text: String, val fromAi: Boolean)

    fun reply(
        context: Context,
        userMessage: String,
        history: List<ChatMemory.Message> = emptyList()
    ): Reply {
        // Сначала отвечаем из локальной базы знаний (только точные команды).
        localReply(context, userMessage)?.let { return Reply(it, false) }

        // Если ответа нет — обращаемся к AI.
        val apiKey = AppSettings.apiKey(context)
        if (apiKey.isBlank()) {
            return Reply(noApiKeyAnswer(context), false)
        }

        return when (val result = askAi(context, userMessage, apiKey, history)) {
            is AiResult.Ok -> Reply(result.text, true)
            is AiResult.Error ->
                Reply(context.getString(R.string.ai_error_with_reason, result.message), false)
        }
    }

    private fun noApiKeyAnswer(context: Context): String {
        val announcement = AppSettings.announcement(context)
        val prefix = if (announcement.isBlank()) {
            ""
        } else {
            context.getString(R.string.announcement_prefix, announcement)
        }
        return prefix + context.getString(R.string.ai_no_key)
    }

    private sealed class AiResult {
        data class Ok(val text: String) : AiResult()
        data class Error(val message: String) : AiResult()
    }

    private fun askAi(
        context: Context,
        userMessage: String,
        apiKey: String,
        history: List<ChatMemory.Message>
    ): AiResult {
        val messages = JSONArray().apply {
            put(message("system", systemPrompt(context)))
            history.takeLast(10).forEach { item ->
                put(message(if (item.isUser) "user" else "assistant", item.text))
            }
            put(message("user", userMessage))
        }
        return requestCompletion(context, apiKey, messages)
    }

    private fun message(role: String, content: String): JSONObject =
        JSONObject().apply {
            put("role", role)
            put("content", content)
        }

    private fun requestCompletion(
        context: Context,
        apiKey: String,
        messages: JSONArray
    ): AiResult {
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
                put("messages", messages)
            }.toString()

            http.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

            val code = http.responseCode
            if (code !in 200..299) {
                val errorBody = http.errorStream
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()
                return AiResult.Error(describeAiError(context, code, errorBody))
            }

            val response = http.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(response)
            val content = json.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .optString("content")
            if (content.isBlank()) {
                AiResult.Error(context.getString(R.string.ai_empty_response))
            } else {
                AiResult.Ok(content)
            }
        } catch (e: Exception) {
            AiResult.Error(
                context.getString(R.string.ai_network_error, e.message ?: e.javaClass.simpleName)
            )
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Просит AI предугадать 3 следующих вопроса по теме ответа.
     * Возвращает пустой список, если AI недоступен или ответ не разобрался.
     */
    fun suggestFollowUps(context: Context, question: String, answer: String): List<String> {
        val apiKey = AppSettings.apiKey(context)
        if (apiKey.isBlank()) return emptyList()

        val messages = JSONArray().apply {
            put(
                message(
                    "system",
                    "Ты предлагаешь короткие следующие вопросы пользователя. " +
                            "Отвечай только списком: ровно 3 вопроса, каждый с новой строки, " +
                            "без нумерации и пояснений, на языке: ${languageName(context)}."
                )
            )
            put(
                message(
                    "user",
                    "Вопрос: $question\n\nОтвет: ${answer.take(1500)}\n\n" +
                            "Предложи 3 коротких вопроса, которые пользователь может задать " +
                            "дальше по этой теме."
                )
            )
        }

        val result = requestCompletion(context, apiKey, messages)
        if (result !is AiResult.Ok) return emptyList()

        return result.text.lines()
            .map { it.trim().removePrefix("-").removePrefix("*").trim() }
            .map { it.replace(Regex("^\\d+[.)]\\s*"), "") }
            .filter { it.isNotBlank() && it.length <= 140 }
            .distinct()
            .take(3)
    }

    /**
     * Проверяет API-ключ тестовым запросом списка моделей.
     * При успехе возвращает и список доступных моделей.
     */
    data class KeyCheck(
        val success: Boolean,
        val message: String,
        val models: List<String>
    )

    fun checkApiKey(context: Context, apiKey: String): KeyCheck {
        var connection: HttpURLConnection? = null
        return try {
            val provider = AiProviders.byId(AppSettings.aiProvider(context))
            val url = "${provider.baseUrl.trimEnd('/')}/models"
            val http = URL(url).openConnection() as HttpURLConnection
            connection = http
            http.requestMethod = "GET"
            http.connectTimeout = 15000
            http.readTimeout = 15000
            http.setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
            http.setRequestProperty("Accept", "application/json")

            val code = http.responseCode
            if (code !in 200..299) {
                val errorBody = http.errorStream
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()
                KeyCheck(
                    false,
                    context.getString(R.string.key_check_failed, describeAiError(context, code, errorBody)),
                    emptyList()
                )
            } else {
                val body = http.inputStream.bufferedReader().use { it.readText() }
                val models = parseModels(body)
                if (models.isNotEmpty()) {
                    KeyCheck(
                        true,
                        context.getString(R.string.key_check_ok_models, provider.title, models.size),
                        models
                    )
                } else {
                    KeyCheck(
                        true,
                        context.getString(R.string.key_check_ok, provider.title),
                        emptyList()
                    )
                }
            }
        } catch (e: Exception) {
            KeyCheck(
                false,
                context.getString(
                    R.string.key_check_error,
                    e.message ?: e.javaClass.simpleName
                ),
                emptyList()
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseModels(body: String): List<String> {
        return try {
            val array = JSONObject(body).optJSONArray("data") ?: return emptyList()
            (0 until array.length()).mapNotNull { i ->
                array.optJSONObject(i)?.optString("id")?.takeIf { it.isNotBlank() }
            }.distinct().sorted()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun describeAiError(context: Context, code: Int, body: String): String {
        val detail = try {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        } catch (_: Exception) {
            ""
        }
        val hint = when (code) {
            401, 403 -> context.getString(R.string.ai_hint_key_rejected)
            404 -> context.getString(R.string.ai_hint_model_not_found)
            429 -> context.getString(R.string.ai_hint_rate_limit)
            in 500..599 -> context.getString(R.string.ai_hint_provider_error)
            else -> ""
        }
        return buildString {
            append("HTTP ").append(code)
            if (detail.isNotBlank()) append(": ").append(detail)
            if (hint.isNotBlank()) append("\n").append(hint)
        }
    }

    private fun systemPrompt(context: Context): String {
        val language = languageName(context)
        val switchInstruction =
            "Если пользователь просит сменить язык приложения, ответь ровно одной строкой " +
                    "вида LANGUAGE: ru (доступны ru, en, hy), без пояснений вокруг."

        val custom = AppSettings.systemPrompt(context).trim()
        if (custom.isNotEmpty()) {
            return "$custom\n\nОтвечай на языке пользователя: $language.\n$switchInstruction"
        }

        val roadmap = AppSettings.roadmap(context).ifBlank { "не опубликованы" }
        val announcement = AppSettings.announcement(context).ifBlank { "нет" }
        return "Ты мини-помощник Android-приложения BatteryInfo (информация о батарее). " +
                "Отвечай кратко, дружелюбно и на языке пользователя: $language. " +
                "$switchInstruction " +
                "Текущее объявление: $announcement. Планы развития: $roadmap."
    }

    private fun languageName(context: Context): String = when (LanguagePrefs.get(context)) {
        LanguagePrefs.LANG_EN -> "English"
        LanguagePrefs.LANG_HY -> "Armenian"
        else -> "Russian"
    }

    private val planCommands = setOf(
        "план", "планы", "что планируется", "roadmap", "plan", "plans",
        "what is planned", "պլան", "պլաններ", "ինչ է պլանավորվում"
    )
    private val updateCommands = setOf(
        "что нового", "обновления", "список изменений", "changelog",
        "whats new", "what is new", "updates", "ինչ նոր է", "թարմացումներ"
    )
    private val contactCommands = setOf(
        "связаться", "контакты", "связаться с разработчиком", "contact", "contacts",
        "support", "կապ", "կապվել"
    )
    private val batteryCommands = setOf(
        "заряд", "показать заряд", "заряд батареи", "показать заряд батареи",
        "батарея", "battery", "battery status", "charge", "լիցք", "մարտկոց",
        "ցույց տալ լիցքը"
    )
    private val tipsCommands = setOf("советы", "tips", "խորհուրդներ")

    private fun localReply(context: Context, message: String): String? =
        when (normalizeCommand(message)) {
            in planCommands -> roadmapAnswer(context)
            in updateCommands -> changesAnswer(context)
            in contactCommands -> contactsAnswer(context)
            in batteryCommands -> batteryAnswer(context)
            in tipsCommands -> tipsAnswer(context)
            else -> null
        }

    /** Точное совпадение: регистр, пунктуация и лишние пробелы не важны. */
    private fun normalizeCommand(message: String): String =
        message.lowercase()
            .replace("ё", "е")
            .replace("'", "")
            .replace("’", "")
            .replace(Regex("[\\p{Punct}«»„“”…։]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun roadmapAnswer(context: Context): String {
        val roadmap = AppSettings.roadmap(context)
        return if (roadmap.isBlank()) {
            context.getString(R.string.roadmap_empty)
        } else {
            context.getString(R.string.roadmap_prefix, roadmap)
        }
    }

    private fun changesAnswer(context: Context): String {
        val local = Changelog.latest(3)
        if (local.isNotEmpty()) {
            return context.getString(
                R.string.changelog_prefix,
                Changelog.format(context, local)
            )
        }

        return when (val result = GitHubReleases.fetchRecent(context)) {
            is GitHubReleases.Result.Error ->
                context.getString(R.string.changelog_error, result.message)
            is GitHubReleases.Result.Ok -> {
                if (result.releases.isEmpty()) {
                    return context.getString(R.string.changelog_empty)
                }
                val builder = StringBuilder(context.getString(R.string.changelog_recent))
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
            context.getString(R.string.contacts_empty)
        } else {
            context.getString(R.string.contacts_prefix, contacts.joinToString("\n"))
        }
    }

    private fun batteryAnswer(context: Context): String {
        val info = BatteryStatus.read(context)
        val eta = BatteryEstimator.minutesToFull(context, info)
        return buildString {
            append(context.getString(R.string.battery_line_level, info.level))
            append("\n").append(
                context.getString(R.string.battery_line_temperature, info.temperature)
            )
            append("\n").append(
                context.getString(R.string.battery_line_voltage, info.voltage)
            )
            append("\n").append(
                context.getString(R.string.battery_line_health, info.health)
            )
            append("\n").append(
                context.getString(R.string.battery_line_source, info.chargingSource)
            )
            if (eta != null) {
                append("\n").append(
                    context.getString(R.string.eta_full, BatteryEstimator.format(context, eta))
                )
            }
        }
    }

    private fun tipsAnswer(context: Context): String {
        val tips = context.resources.getStringArray(R.array.battery_tips)
        val list = tips.joinToString("\n") { "• $it" }
        return context.getString(R.string.tips_prefix, list)
    }
}
