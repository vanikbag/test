package com.example.batteryinfo.data

import android.content.Context

object AppSettings {
    private const val PREFS_NAME = "app_settings"

    private const val KEY_ANNOUNCEMENT = "announcement"
    private const val KEY_ROADMAP = "roadmap"
    private const val KEY_AI_PROVIDER = "ai_provider"
    private const val KEY_AI_MODEL = "ai_model"
    private const val KEY_API_KEY = "ai_api_key"
    private const val KEY_ADMIN_PIN = "admin_pin"
    private const val KEY_CONTACT_GITHUB = "contact_github"
    private const val KEY_CONTACT_TELEGRAM = "contact_telegram"
    private const val KEY_CONTACT_EMAIL = "contact_email"
    private const val KEY_CONTACT_VK = "contact_vk"
    private const val KEY_CONTACT_DISCORD = "contact_discord"
    private const val KEY_GITHUB_REPO = "github_repo"
    private const val KEY_GITHUB_TOKEN = "github_token"
    private const val KEY_LAST_SEEN_VERSION = "last_seen_version"
    private const val KEY_SYSTEM_PROMPT = "ai_system_prompt"
    private const val KEY_ADMIN_PASSWORD = "admin_password"
    private const val KEY_CHAT_GREETING = "chat_greeting"
    private const val KEY_BETA_UPDATES = "beta_updates"

    private const val KEY_HISTORY_DAYS = "history_days"
    private const val KEY_THEME_BY_CHARGE = "theme_by_charge"
    private const val KEY_THEME_GREEN_MIN = "theme_green_min"
    private const val KEY_THEME_YELLOW_MIN = "theme_yellow_min"
    private const val KEY_CHARGE_ALARM_ENABLED = "charge_alarm_enabled"
    private const val KEY_CHARGE_ALARM_LEVEL = "charge_alarm_level"
    private const val KEY_CHARGE_ALARM_DEFAULT = "charge_alarm_default"
    private const val KEY_WIFI_MONITOR_DEFAULT = "wifi_monitor_enabled"
    private const val KEY_WIFI_MONITOR_USER = "wifi_monitor_user"
    private const val KEY_WIFI_PING_INTERVAL = "wifi_ping_interval_min"

    private fun read(context: Context, key: String, defaultValue: String = ""): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(key, defaultValue) ?: defaultValue

    private fun write(context: Context, key: String, value: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(key, value)
            .apply()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun readBool(context: Context, key: String, defaultValue: Boolean): Boolean =
        prefs(context).getBoolean(key, defaultValue)

    private fun writeBool(context: Context, key: String, value: Boolean) {
        prefs(context).edit().putBoolean(key, value).apply()
    }

    private fun readInt(context: Context, key: String, defaultValue: Int): Int =
        prefs(context).getInt(key, defaultValue)

    private fun writeInt(context: Context, key: String, value: Int) {
        prefs(context).edit().putInt(key, value).apply()
    }

    private fun readFloat(context: Context, key: String, defaultValue: Float): Float =
        prefs(context).getFloat(key, defaultValue)

    private fun writeFloat(context: Context, key: String, value: Float) {
        prefs(context).edit().putFloat(key, value).apply()
    }

    fun announcement(context: Context): String = read(context, KEY_ANNOUNCEMENT)
    fun setAnnouncement(context: Context, value: String) = write(context, KEY_ANNOUNCEMENT, value)

    fun roadmap(context: Context): String = read(context, KEY_ROADMAP)
    fun setRoadmap(context: Context, value: String) = write(context, KEY_ROADMAP, value)

    fun aiProvider(context: Context): String = read(context, KEY_AI_PROVIDER, "openai")
    fun setAiProvider(context: Context, value: String) = write(context, KEY_AI_PROVIDER, value)

    fun aiModel(context: Context): String = read(context, KEY_AI_MODEL)
    fun setAiModel(context: Context, value: String) = write(context, KEY_AI_MODEL, value)

    fun apiKey(context: Context): String {
        val stored = read(context, KEY_API_KEY)
        if (stored.isBlank()) return ""
        if (stored.startsWith(SecureStore.PREFIX)) {
            return SecureStore.decrypt(stored).orEmpty()
        }
        // Миграция: старый ключ хранился в открытом виде.
        write(context, KEY_API_KEY, SecureStore.encrypt(stored))
        return stored
    }

    fun setApiKey(context: Context, value: String) {
        write(context, KEY_API_KEY, if (value.isBlank()) "" else SecureStore.encrypt(value))
    }

    fun adminPin(context: Context): String = read(context, KEY_ADMIN_PIN)
    fun setAdminPin(context: Context, value: String) = write(context, KEY_ADMIN_PIN, value)

    fun contactGithub(context: Context): String = read(context, KEY_CONTACT_GITHUB)
    fun setContactGithub(context: Context, value: String) = write(context, KEY_CONTACT_GITHUB, value)

    fun contactTelegram(context: Context): String = read(context, KEY_CONTACT_TELEGRAM)
    fun setContactTelegram(context: Context, value: String) = write(context, KEY_CONTACT_TELEGRAM, value)

    fun contactEmail(context: Context): String = read(context, KEY_CONTACT_EMAIL)
    fun setContactEmail(context: Context, value: String) = write(context, KEY_CONTACT_EMAIL, value)

    fun contactVk(context: Context): String = read(context, KEY_CONTACT_VK)
    fun setContactVk(context: Context, value: String) = write(context, KEY_CONTACT_VK, value)

    fun contactDiscord(context: Context): String = read(context, KEY_CONTACT_DISCORD)
    fun setContactDiscord(context: Context, value: String) = write(context, KEY_CONTACT_DISCORD, value)

    fun githubRepo(context: Context): String = read(context, KEY_GITHUB_REPO)
    fun setGithubRepo(context: Context, value: String) = write(context, KEY_GITHUB_REPO, value)

    fun githubToken(context: Context): String = read(context, KEY_GITHUB_TOKEN)
    fun setGithubToken(context: Context, value: String) = write(context, KEY_GITHUB_TOKEN, value)

    fun lastSeenVersion(context: Context): String = read(context, KEY_LAST_SEEN_VERSION)
    fun setLastSeenVersion(context: Context, value: String) =
        write(context, KEY_LAST_SEEN_VERSION, value)

    fun systemPrompt(context: Context): String = read(context, KEY_SYSTEM_PROMPT)
    fun setSystemPrompt(context: Context, value: String) =
        write(context, KEY_SYSTEM_PROMPT, value)

    fun adminPasswordHash(context: Context): String = read(context, KEY_ADMIN_PASSWORD)
    fun setAdminPasswordHash(context: Context, value: String) =
        write(context, KEY_ADMIN_PASSWORD, value)

    fun chatGreeting(context: Context): String = read(context, KEY_CHAT_GREETING)
    fun setChatGreeting(context: Context, value: String) =
        write(context, KEY_CHAT_GREETING, value)

    /**
     * Выбор по бета-обновлениям: "" — ещё не спрашивали,
     * "on" — пользователь согласен, "off" — отказался.
     * Бета-версии приходят только при явном согласии "on".
     */
    fun betaUpdatesChoice(context: Context): String = read(context, KEY_BETA_UPDATES)
    fun setBetaUpdatesChoice(context: Context, value: String) =
        write(context, KEY_BETA_UPDATES, value)
    fun betaUpdatesEnabled(context: Context): Boolean =
        read(context, KEY_BETA_UPDATES) == "on"

    fun batterySectionVisible(context: Context): Boolean =
        readBool(context, "show_battery_section", true)
    fun setBatterySectionVisible(context: Context, value: Boolean) =
        writeBool(context, "show_battery_section", value)

    fun categoryVisible(context: Context, id: String): Boolean =
        readBool(context, "show_category_$id", true)
    fun setCategoryVisible(context: Context, id: String, value: Boolean) =
        writeBool(context, "show_category_$id", value)

    fun notificationsEnabled(context: Context): Boolean =
        readBool(context, "notif_enabled", true)
    fun setNotificationsEnabled(context: Context, value: Boolean) =
        writeBool(context, "notif_enabled", value)

    fun lowBatteryLevel(context: Context): Int = readInt(context, "notif_low_level", 15)
    fun setLowBatteryLevel(context: Context, value: Int) =
        writeInt(context, "notif_low_level", value)

    fun highTemperature(context: Context): Float = readFloat(context, "notif_high_temp", 45f)
    fun setHighTemperature(context: Context, value: Float) =
        writeFloat(context, "notif_high_temp", value)

    fun chargeRemindersEnabled(context: Context): Boolean =
        readBool(context, "notif_charge_reminders", true)
    fun setChargeRemindersEnabled(context: Context, value: Boolean) =
        writeBool(context, "notif_charge_reminders", value)

    /* ---------- история батареи (админский параметр) ---------- */

    fun historyDays(context: Context): Int = readInt(context, KEY_HISTORY_DAYS, 30)
    fun setHistoryDays(context: Context, value: Int) =
        writeInt(context, KEY_HISTORY_DAYS, value)

    /* ---------- тема по уровню заряда ---------- */

    fun themeByCharge(context: Context): Boolean =
        readBool(context, KEY_THEME_BY_CHARGE, false)
    fun setThemeByCharge(context: Context, value: Boolean) =
        writeBool(context, KEY_THEME_BY_CHARGE, value)

    fun themeGreenMin(context: Context): Int = readInt(context, KEY_THEME_GREEN_MIN, 60)
    fun setThemeGreenMin(context: Context, value: Int) =
        writeInt(context, KEY_THEME_GREEN_MIN, value)

    fun themeYellowMin(context: Context): Int = readInt(context, KEY_THEME_YELLOW_MIN, 30)
    fun setThemeYellowMin(context: Context, value: Int) =
        writeInt(context, KEY_THEME_YELLOW_MIN, value)

    /* ---------- будильник заряда ---------- */

    fun chargeAlarmEnabled(context: Context): Boolean =
        readBool(context, KEY_CHARGE_ALARM_ENABLED, false)
    fun setChargeAlarmEnabled(context: Context, value: Boolean) =
        writeBool(context, KEY_CHARGE_ALARM_ENABLED, value)

    fun chargeAlarmDefault(context: Context): Int = readInt(context, KEY_CHARGE_ALARM_DEFAULT, 80)
    fun setChargeAlarmDefault(context: Context, value: Int) =
        writeInt(context, KEY_CHARGE_ALARM_DEFAULT, value)

    fun chargeAlarmLevel(context: Context): Int =
        readInt(context, KEY_CHARGE_ALARM_LEVEL, chargeAlarmDefault(context))
    fun setChargeAlarmLevel(context: Context, value: Int) =
        writeInt(context, KEY_CHARGE_ALARM_LEVEL, value)

    /* ---------- монитор Wi-Fi ---------- */

    fun wifiMonitorDefault(context: Context): Boolean =
        readBool(context, KEY_WIFI_MONITOR_DEFAULT, false)
    fun setWifiMonitorDefault(context: Context, value: Boolean) =
        writeBool(context, KEY_WIFI_MONITOR_DEFAULT, value)

    fun wifiMonitorEnabled(context: Context): Boolean =
        readBool(context, KEY_WIFI_MONITOR_USER, wifiMonitorDefault(context))
    fun setWifiMonitorEnabled(context: Context, value: Boolean) =
        writeBool(context, KEY_WIFI_MONITOR_USER, value)

    fun wifiPingIntervalMin(context: Context): Int =
        readInt(context, KEY_WIFI_PING_INTERVAL, 5).coerceIn(1, 1440)
    fun setWifiPingIntervalMin(context: Context, value: Int) =
        writeInt(context, KEY_WIFI_PING_INTERVAL, value)
}
