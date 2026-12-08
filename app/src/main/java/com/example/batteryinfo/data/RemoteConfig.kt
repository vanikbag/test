package com.example.batteryinfo.data

import android.content.Context
import android.util.Base64
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Общий конфиг для всех пользователей: администратор публикует JSON
 * в GitHub-репозиторий, приложение скачивает его при запуске.
 *
 * Файл хранится зашифрованным (AES-256-GCM, base64). Старый открытый
 * формат тоже читается — распознаётся по символу «{».
 */
object RemoteConfig {
    private const val FILE_NAME = "app-config.json"
    private const val CACHE_PREFS = "remote_config"
    private const val KEY_CACHE = "json"
    private const val KEY_TIME = "time"
    private val CATEGORY_IDS = listOf("device", "utility", "network", "media", "data")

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

    /**
     * Универсальный пароль админки из общего конфига (хэш SHA-256).
     * Пусто, если конфиг ещё не скачивался или пароль не задан.
     */
    fun cachedAdminPasswordHash(context: Context): String {
        val raw = context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_CACHE, null) ?: return ""
        return try {
            JSONObject(raw).optString("admin_password_hash", "").trim()
        } catch (_: Exception) {
            ""
        }
    }

    /* ---------- шифрование конфига (ключ обфусцирован, как и URL админки) ---------- */

    private fun configSecret(): String {
        val arr = intArrayOf(
            110, 60, 59, 111, 105, 110, 107, 62, 60, 104, 59, 108,
            98, 107, 108, 59, 104, 62, 110, 108, 111, 98, 98, 110,
            59, 63, 106, 62, 104, 104, 62, 108
        )
        return arr.joinToString("") { (it xor 0x5A).toChar().toString() }
    }

    private fun configKey(): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(configSecret().toByteArray(Charsets.UTF_8))
        return SecretKeySpec(digest, "AES")
    }

    /** Открытый JSON → base64-блоб. Ошибка → возврат исходника. */
    private fun encryptConfig(json: String): String = try {
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, configKey(), GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(json.toByteArray(Charsets.UTF_8))
        Base64.encodeToString(iv + encrypted, Base64.NO_WRAP)
    } catch (_: Exception) {
        json
    }

    /** base64-блоб → открытый JSON. Старый открытый формат возвращается как есть. */
    private fun decryptConfig(content: String): String {
        val text = content.trim()
        if (text.startsWith("{")) return text
        return try {
            val all = Base64.decode(text, Base64.DEFAULT)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, configKey(), GCMParameterSpec(128, all, 0, 12))
            String(cipher.doFinal(all, 12, all.size - 12), Charsets.UTF_8)
        } catch (_: Exception) {
            content
        }
    }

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
            val raw = String(Base64.decode(encoded, Base64.DEFAULT), Charsets.UTF_8)
            val content = decryptConfig(raw)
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
            val encrypted = encryptConfig(config.toString(2))
            val encoded = Base64.encodeToString(
                encrypted.toByteArray(Charsets.UTF_8),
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
        // Универсальный пароль: локально заданный (его и публикуем),
        // иначе сохранённый в конфиге — чтобы публикация его не затирала.
        put(
            "admin_password_hash",
            AppSettings.adminPasswordHash(context).ifBlank { cachedAdminPasswordHash(context) }
        )
        put("show_battery", AppSettings.batterySectionVisible(context))
        CATEGORY_IDS.forEach { id ->
            put("show_category_$id", AppSettings.categoryVisible(context, id))
        }
        put("history_days", AppSettings.historyDays(context))
        put("theme_green_min", AppSettings.themeGreenMin(context))
        put("theme_yellow_min", AppSettings.themeYellowMin(context))
        put("charge_alarm_default", AppSettings.chargeAlarmDefault(context))
        put("wifi_monitor_enabled", AppSettings.wifiMonitorDefault(context))
        put("wifi_ping_interval_min", AppSettings.wifiPingIntervalMin(context))
        put("forecast_enabled", AppSettings.forecastEnabled(context))
        put("forecast_hours", AppSettings.forecastHours(context))
        put("thermal_forecast_enabled", AppSettings.thermalForecastEnabled(context))
        put("thermal_window_min", AppSettings.thermalWindowMin(context))
        put("thermal_warn_minutes", AppSettings.thermalWarnMinutes(context))
        put("night_charge_enabled", AppSettings.nightChargeDefault(context))
        put("night_charge_limit", AppSettings.nightChargeLimit(context))
        put("night_start", AppSettings.nightStart(context))
        put("night_end", AppSettings.nightEnd(context))
        put("soh_enabled", AppSettings.sohEnabled(context))
        put("ai_diag_enabled", AppSettings.aiDiagEnabled(context))
        put("ai_diag_days", AppSettings.aiDiagDays(context))
        put("ai_data_commands_enabled", AppSettings.aiDataCommandsEnabled(context))
        put("ai_context_samples", AppSettings.aiContextSamples(context))
        put("widget_enabled", AppSettings.widgetEnabled(context))
        put("weekly_report_enabled", AppSettings.weeklyReportEnabled(context))
        put("rules_enabled", AppSettings.rulesEnabled(context))
        put("rule_temp_threshold", AppSettings.ruleTempThreshold(context))
        put("rule_low_threshold", AppSettings.ruleLowThreshold(context))
        put("rule_charge_threshold", AppSettings.ruleChargeThreshold(context))
        put("profile_game_temp", AppSettings.profileGameTemp(context))
        put("profile_night_temp", AppSettings.profileNightTemp(context))
        put("profile_screen_temp", AppSettings.profileScreenTemp(context))
        put("dashboard_enabled", AppSettings.dashboardEnabled(context))
        put("dashboard_show_weather", AppSettings.dashboardShowWeather(context))
        put("dashboard_show_steps", AppSettings.dashboardShowSteps(context))
        put("dashboard_show_tools", AppSettings.dashboardShowTools(context))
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
        // Глобальные параметры — применяем при каждой синхронизации.
        if (config.has("history_days")) {
            AppSettings.setHistoryDays(context, config.intValue("history_days", 30))
        }
        if (config.has("theme_green_min")) {
            AppSettings.setThemeGreenMin(context, config.intValue("theme_green_min", 60))
        }
        if (config.has("theme_yellow_min")) {
            AppSettings.setThemeYellowMin(context, config.intValue("theme_yellow_min", 30))
        }
        if (config.has("charge_alarm_default")) {
            AppSettings.setChargeAlarmDefault(
                context,
                config.intValue("charge_alarm_default", 80)
            )
        }
        if (config.has("wifi_monitor_enabled")) {
            AppSettings.setWifiMonitorDefault(
                context,
                config.boolValue("wifi_monitor_enabled", false)
            )
        }
        if (config.has("wifi_ping_interval_min")) {
            AppSettings.setWifiPingIntervalMin(
                context,
                config.intValue("wifi_ping_interval_min", 5)
            )
        }
        if (config.has("forecast_enabled")) {
            AppSettings.setForecastEnabled(
                context,
                config.boolValue("forecast_enabled", true)
            )
        }
        if (config.has("forecast_hours")) {
            AppSettings.setForecastHours(context, config.intValue("forecast_hours", 6))
        }
        if (config.has("thermal_forecast_enabled")) {
            AppSettings.setThermalForecastEnabled(
                context,
                config.boolValue("thermal_forecast_enabled", true)
            )
        }
        if (config.has("thermal_window_min")) {
            AppSettings.setThermalWindowMin(
                context,
                config.intValue("thermal_window_min", 30)
            )
        }
        if (config.has("thermal_warn_minutes")) {
            AppSettings.setThermalWarnMinutes(
                context,
                config.intValue("thermal_warn_minutes", 20)
            )
        }
        if (config.has("night_charge_enabled")) {
            AppSettings.setNightChargeDefault(
                context,
                config.boolValue("night_charge_enabled", false)
            )
        }
        if (config.has("night_charge_limit")) {
            AppSettings.setNightChargeLimit(
                context,
                config.intValue("night_charge_limit", 80)
            )
        }
        if (config.has("night_start")) {
            AppSettings.setNightStart(
                context,
                config.optString("night_start", "22:00").trim()
            )
        }
        if (config.has("night_end")) {
            AppSettings.setNightEnd(
                context,
                config.optString("night_end", "07:00").trim()
            )
        }
        if (config.has("soh_enabled")) {
            AppSettings.setSohEnabled(context, config.boolValue("soh_enabled", true))
        }
        if (config.has("ai_diag_enabled")) {
            AppSettings.setAiDiagEnabled(context, config.boolValue("ai_diag_enabled", true))
        }
        if (config.has("ai_diag_days")) {
            AppSettings.setAiDiagDays(context, config.intValue("ai_diag_days", 7))
        }
        if (config.has("ai_data_commands_enabled")) {
            AppSettings.setAiDataCommandsEnabled(context, config.boolValue("ai_data_commands_enabled", true))
        }
        if (config.has("ai_context_samples")) {
            AppSettings.setAiContextSamples(context, config.intValue("ai_context_samples", 40))
        }
        if (config.has("widget_enabled")) {
            AppSettings.setWidgetEnabled(context, config.boolValue("widget_enabled", true))
        }
        if (config.has("weekly_report_enabled")) {
            AppSettings.setWeeklyReportEnabled(context, config.boolValue("weekly_report_enabled", true))
        }
        if (config.has("rules_enabled")) {
            AppSettings.setRulesEnabled(context, config.boolValue("rules_enabled", true))
        }
        if (config.has("rule_temp_threshold")) {
            AppSettings.setRuleTempThreshold(context, config.intValue("rule_temp_threshold", 40))
        }
        if (config.has("rule_low_threshold")) {
            AppSettings.setRuleLowThreshold(context, config.intValue("rule_low_threshold", 15))
        }
        if (config.has("rule_charge_threshold")) {
            AppSettings.setRuleChargeThreshold(context, config.intValue("rule_charge_threshold", 90))
        }
        if (config.has("profile_game_temp")) {
            AppSettings.setProfileGameTemp(context, config.intValue("profile_game_temp", 42))
        }
        if (config.has("profile_night_temp")) {
            AppSettings.setProfileNightTemp(context, config.intValue("profile_night_temp", 38))
        }
        if (config.has("profile_screen_temp")) {
            AppSettings.setProfileScreenTemp(context, config.intValue("profile_screen_temp", 40))
        }
        if (config.has("dashboard_enabled")) {
            AppSettings.setDashboardEnabled(context, config.boolValue("dashboard_enabled", true))
        }
        if (config.has("dashboard_show_weather")) {
            AppSettings.setDashboardShowWeather(context, config.boolValue("dashboard_show_weather", true))
        }
        if (config.has("dashboard_show_steps")) {
            AppSettings.setDashboardShowSteps(context, config.boolValue("dashboard_show_steps", true))
        }
        if (config.has("dashboard_show_tools")) {
            AppSettings.setDashboardShowTools(context, config.boolValue("dashboard_show_tools", true))
        }
    }

    /** Число из JSON: поддерживает и число, и строку (веб-админка шлёт строки). */
    private fun JSONObject.intValue(key: String, defaultValue: Int): Int =
        when (val raw = opt(key)) {
            is Number -> raw.toInt()
            is String -> raw.trim().toIntOrNull() ?: defaultValue
            else -> defaultValue
        }

    private fun JSONObject.boolValue(key: String, defaultValue: Boolean): Boolean =
        when (val raw = opt(key)) {
            is Boolean -> raw
            is String -> raw.equals("true", true) || raw.trim() == "1"
            is Number -> raw.toInt() != 0
            else -> defaultValue
        }
}
