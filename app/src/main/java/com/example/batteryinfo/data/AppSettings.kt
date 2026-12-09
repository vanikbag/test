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
    private const val KEY_AUTO_OPEN_AFTER_UPDATE = "auto_open_after_update"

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

    private const val KEY_FORECAST_ENABLED = "forecast_enabled"
    private const val KEY_FORECAST_HOURS = "forecast_hours"
    private const val KEY_THERMAL_FORECAST_ENABLED = "thermal_forecast_enabled"
    private const val KEY_THERMAL_WINDOW_MIN = "thermal_window_min"
    private const val KEY_THERMAL_WARN_MINUTES = "thermal_warn_minutes"
    private const val KEY_NIGHT_CHARGE_DEFAULT = "night_charge_enabled"
    private const val KEY_NIGHT_CHARGE_USER = "night_charge_user"
    private const val KEY_NIGHT_CHARGE_LIMIT = "night_charge_limit"
    private const val KEY_NIGHT_START = "night_start"
    private const val KEY_NIGHT_END = "night_end"
    private const val KEY_CHARGE_LIMIT_ENABLED = "charge_limit_enabled"
    private const val KEY_CHARGE_LIMIT_LEVEL = "charge_limit_level"
    private const val KEY_CHARGE_LIMIT_REPEAT = "charge_limit_repeat_min"
    private const val KEY_SOH_ENABLED = "soh_enabled"
    private const val KEY_AI_DIAG_ENABLED = "ai_diag_enabled"
    private const val KEY_AI_DIAG_DAYS = "ai_diag_days"
    private const val KEY_AI_DATA_COMMANDS_ENABLED = "ai_data_commands_enabled"
    private const val KEY_AI_CONTEXT_SAMPLES = "ai_context_samples"
    private const val KEY_WIDGET_ENABLED = "widget_enabled"
    private const val KEY_WEEKLY_REPORT_ENABLED = "weekly_report_enabled"
    private const val KEY_RULES_ENABLED = "rules_enabled"
    private const val KEY_DASHBOARD_ENABLED = "dashboard_enabled"
    private const val KEY_DASHBOARD_SHOW_WEATHER = "dashboard_show_weather"
    private const val KEY_DASHBOARD_SHOW_STEPS = "dashboard_show_steps"
    private const val KEY_DASHBOARD_SHOW_TOOLS = "dashboard_show_tools"
    private const val KEY_RULE_TEMP_THRESHOLD = "rule_temp_threshold"
    private const val KEY_RULE_LOW_THRESHOLD = "rule_low_threshold"
    private const val KEY_RULE_CHARGE_THRESHOLD = "rule_charge_threshold"
    private const val KEY_PROFILE_GAME_TEMP = "profile_game_temp"
    private const val KEY_PROFILE_NIGHT_TEMP = "profile_night_temp"
    private const val KEY_PROFILE_SCREEN_TEMP = "profile_screen_temp"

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
        SecureStore.encryptOrNull(stored)?.let { write(context, KEY_API_KEY, it) }
        return stored
    }

    fun setApiKey(context: Context, value: String) {
        if (value.isBlank()) {
            write(context, KEY_API_KEY, "")
            return
        }
        // Если шифрование недоступно, не сохраняем секрет открытым текстом.
        SecureStore.encryptOrNull(value)?.let { write(context, KEY_API_KEY, it) }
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

    fun githubToken(context: Context): String {
        val stored = read(context, KEY_GITHUB_TOKEN)
        if (stored.isBlank()) return ""
        if (stored.startsWith(SecureStore.PREFIX)) {
            return SecureStore.decrypt(stored).orEmpty()
        }
        // Миграция: раньше токен хранился открытым текстом.
        SecureStore.encryptOrNull(stored)?.let { write(context, KEY_GITHUB_TOKEN, it) }
        return stored
    }

    fun setGithubToken(context: Context, value: String) {
        if (value.isBlank()) {
            write(context, KEY_GITHUB_TOKEN, "")
            return
        }
        // Если шифрование недоступно, не сохраняем токен открытым текстом.
        SecureStore.encryptOrNull(value)?.let { write(context, KEY_GITHUB_TOKEN, it) }
    }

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

    /** Открывать приложение само после обновления; по умолчанию включено. */
    fun autoOpenAfterUpdate(context: Context): Boolean =
        readBool(context, KEY_AUTO_OPEN_AFTER_UPDATE, true)
    fun setAutoOpenAfterUpdate(context: Context, value: Boolean) =
        writeBool(context, KEY_AUTO_OPEN_AFTER_UPDATE, value)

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

    /* ---------- прогноз времени работы (админские параметры) ---------- */

    fun forecastEnabled(context: Context): Boolean =
        readBool(context, KEY_FORECAST_ENABLED, true)
    fun setForecastEnabled(context: Context, value: Boolean) =
        writeBool(context, KEY_FORECAST_ENABLED, value)

    fun forecastHours(context: Context): Int =
        readInt(context, KEY_FORECAST_HOURS, 6).coerceIn(1, 72)
    fun setForecastHours(context: Context, value: Int) =
        writeInt(context, KEY_FORECAST_HOURS, value)

    /* ---------- тепловой прогноз (админские параметры) ---------- */

    fun thermalForecastEnabled(context: Context): Boolean =
        readBool(context, KEY_THERMAL_FORECAST_ENABLED, true)
    fun setThermalForecastEnabled(context: Context, value: Boolean) =
        writeBool(context, KEY_THERMAL_FORECAST_ENABLED, value)

    fun thermalWindowMin(context: Context): Int =
        readInt(context, KEY_THERMAL_WINDOW_MIN, 30).coerceIn(5, 240)
    fun setThermalWindowMin(context: Context, value: Int) =
        writeInt(context, KEY_THERMAL_WINDOW_MIN, value)

    fun thermalWarnMinutes(context: Context): Int =
        readInt(context, KEY_THERMAL_WARN_MINUTES, 20).coerceIn(1, 180)
    fun setThermalWarnMinutes(context: Context, value: Int) =
        writeInt(context, KEY_THERMAL_WARN_MINUTES, value)

    /* ---------- ночная зарядка ---------- */

    /** Админский флаг: функция доступна на устройстве. */
    fun nightChargeDefault(context: Context): Boolean =
        readBool(context, KEY_NIGHT_CHARGE_DEFAULT, false)
    fun setNightChargeDefault(context: Context, value: Boolean) =
        writeBool(context, KEY_NIGHT_CHARGE_DEFAULT, value)

    /** Личный переключатель; по умолчанию повторяет админский флаг. */
    fun nightChargeUser(context: Context): Boolean =
        readBool(context, KEY_NIGHT_CHARGE_USER, nightChargeDefault(context))
    fun setNightChargeUser(context: Context, value: Boolean) =
        writeBool(context, KEY_NIGHT_CHARGE_USER, value)

    /**
     * Ночной контроль включён, если включён личный переключатель.
     * Админский флаг только задаёт значение по умолчанию при инициализации
     * (см. [nightChargeUser]) и не блокирует переключатель.
     */
    fun nightChargeEnabled(context: Context): Boolean = nightChargeUser(context)

    fun nightChargeLimit(context: Context): Int =
        readInt(context, KEY_NIGHT_CHARGE_LIMIT, 80).coerceIn(1, 100)
    fun setNightChargeLimit(context: Context, value: Int) =
        writeInt(context, KEY_NIGHT_CHARGE_LIMIT, value)

    fun nightStart(context: Context): String = read(context, KEY_NIGHT_START, "22:00")
    fun setNightStart(context: Context, value: String) = write(context, KEY_NIGHT_START, value)

    fun nightEnd(context: Context): String = read(context, KEY_NIGHT_END, "07:00")
    fun setNightEnd(context: Context, value: String) = write(context, KEY_NIGHT_END, value)

    /* ---------- ограничитель зарядки ---------- */

    /**
     * Мягкий ограничитель: приложение не может физически остановить зарядку
     * без root, поэтому напоминает важным уведомлением.
     */
    fun chargeLimitEnabled(context: Context): Boolean =
        readBool(context, KEY_CHARGE_LIMIT_ENABLED, false)
    fun setChargeLimitEnabled(context: Context, value: Boolean) =
        writeBool(context, KEY_CHARGE_LIMIT_ENABLED, value)

    fun chargeLimitLevel(context: Context): Int =
        readInt(context, KEY_CHARGE_LIMIT_LEVEL, 80).coerceIn(50, 100)
    fun setChargeLimitLevel(context: Context, value: Int) =
        writeInt(context, KEY_CHARGE_LIMIT_LEVEL, value.coerceIn(50, 100))

    /** Как часто повторять уведомление, пока телефон не отключат от сети. */
    fun chargeLimitRepeatMin(context: Context): Int =
        readInt(context, KEY_CHARGE_LIMIT_REPEAT, 10).coerceIn(1, 120)
    fun setChargeLimitRepeatMin(context: Context, value: Int) =
        writeInt(context, KEY_CHARGE_LIMIT_REPEAT, value.coerceIn(1, 120))

    /* ---------- тест здоровья батареи (SOH) ---------- */

    fun sohEnabled(context: Context): Boolean =
        readBool(context, KEY_SOH_ENABLED, true)
    fun setSohEnabled(context: Context, value: Boolean) =
        writeBool(context, KEY_SOH_ENABLED, value)

    /* ---------- AI диагностика ---------- */

    fun aiDiagEnabled(context: Context): Boolean =
        readBool(context, KEY_AI_DIAG_ENABLED, true)
    fun setAiDiagEnabled(context: Context, value: Boolean) =
        writeBool(context, KEY_AI_DIAG_ENABLED, value)

    fun aiDiagDays(context: Context): Int =
        readInt(context, KEY_AI_DIAG_DAYS, 7)
    fun setAiDiagDays(context: Context, value: Int) =
        writeInt(context, KEY_AI_DIAG_DAYS, value)

    /* ---------- AI команды по данным устройства ---------- */

    fun aiDataCommandsEnabled(context: Context): Boolean =
        readBool(context, KEY_AI_DATA_COMMANDS_ENABLED, true)
    fun setAiDataCommandsEnabled(context: Context, value: Boolean) =
        writeBool(context, KEY_AI_DATA_COMMANDS_ENABLED, value)

    fun aiContextSamples(context: Context): Int =
        readInt(context, KEY_AI_CONTEXT_SAMPLES, 40)
    fun setAiContextSamples(context: Context, value: Int) =
        writeInt(context, KEY_AI_CONTEXT_SAMPLES, value)

    /** Админский флаг: виджет включен/выключен. */
    fun widgetEnabled(context: Context): Boolean =
        readBool(context, KEY_WIDGET_ENABLED, true)
    fun setWidgetEnabled(context: Context, value: Boolean) =
        writeBool(context, KEY_WIDGET_ENABLED, value)

    /** Админский флаг: недельный отчёт-инфографика для шеринга. */
    fun weeklyReportEnabled(context: Context): Boolean =
        readBool(context, KEY_WEEKLY_REPORT_ENABLED, true)
    fun setWeeklyReportEnabled(context: Context, value: Boolean) =
        writeBool(context, KEY_WEEKLY_REPORT_ENABLED, value)

    /* ---------- правила и профили ---------- */

    /** Админский флаг: правила уведомлений включены. */
    fun rulesEnabled(context: Context): Boolean =
        readBool(context, KEY_RULES_ENABLED, true)
    fun setRulesEnabled(context: Context, value: Boolean) =
        writeBool(context, KEY_RULES_ENABLED, value)

    /** Порог температуры для уведомления, °C */
    fun ruleTempThreshold(context: Context): Int =
        readInt(context, KEY_RULE_TEMP_THRESHOLD, 40).coerceIn(0, 100)
    fun setRuleTempThreshold(context: Context, value: Int) =
        writeInt(context, KEY_RULE_TEMP_THRESHOLD, value.coerceIn(0, 100))

    /** Порог низкого заряда для уведомления, % */
    fun ruleLowThreshold(context: Context): Int =
        readInt(context, KEY_RULE_LOW_THRESHOLD, 15).coerceIn(0, 100)
    fun setRuleLowThreshold(context: Context, value: Int) =
        writeInt(context, KEY_RULE_LOW_THRESHOLD, value.coerceIn(0, 100))

    /** Порог зарядки для уведомления, % */
    fun ruleChargeThreshold(context: Context): Int =
        readInt(context, KEY_RULE_CHARGE_THRESHOLD, 90).coerceIn(0, 100)
    fun setRuleChargeThreshold(context: Context, value: Int) =
        writeInt(context, KEY_RULE_CHARGE_THRESHOLD, value.coerceIn(0, 100))

    /** Температура профиля «Игры», °C */
    fun profileGameTemp(context: Context): Int =
        readInt(context, KEY_PROFILE_GAME_TEMP, 42).coerceIn(0, 100)
    fun setProfileGameTemp(context: Context, value: Int) =
        writeInt(context, KEY_PROFILE_GAME_TEMP, value.coerceIn(0, 100))

    /** Температура профиля «Ночь», °C */
    fun profileNightTemp(context: Context): Int =
        readInt(context, KEY_PROFILE_NIGHT_TEMP, 38).coerceIn(0, 100)
    fun setProfileNightTemp(context: Context, value: Int) =
        writeInt(context, KEY_PROFILE_NIGHT_TEMP, value.coerceIn(0, 100))

    /** Температура профиля «Экран», °C */
    fun profileScreenTemp(context: Context): Int =
        readInt(context, KEY_PROFILE_SCREEN_TEMP, 40).coerceIn(0, 100)
    fun setProfileScreenTemp(context: Context, value: Int) =
        writeInt(context, KEY_PROFILE_SCREEN_TEMP, value.coerceIn(0, 100))

    /* ---------- дашборд ---------- */

    /** Админский флаг: дашборд включен. */
    fun dashboardEnabled(context: Context): Boolean =
        readBool(context, KEY_DASHBOARD_ENABLED, true)
    fun setDashboardEnabled(context: Context, value: Boolean) =
        writeBool(context, KEY_DASHBOARD_ENABLED, value)

    /** Админский флаг: показывать погоду. */
    fun dashboardShowWeather(context: Context): Boolean =
        readBool(context, KEY_DASHBOARD_SHOW_WEATHER, true)
    fun setDashboardShowWeather(context: Context, value: Boolean) =
        writeBool(context, KEY_DASHBOARD_SHOW_WEATHER, value)

    /** Админский флаг: показывать шаги. */
    fun dashboardShowSteps(context: Context): Boolean =
        readBool(context, KEY_DASHBOARD_SHOW_STEPS, true)
    fun setDashboardShowSteps(context: Context, value: Boolean) =
        writeBool(context, KEY_DASHBOARD_SHOW_STEPS, value)

    /** Админский флаг: показывать инструменты. */
    fun dashboardShowTools(context: Context): Boolean =
        readBool(context, KEY_DASHBOARD_SHOW_TOOLS, true)
    fun setDashboardShowTools(context: Context, value: Boolean) =
        writeBool(context, KEY_DASHBOARD_SHOW_TOOLS, value)
}
