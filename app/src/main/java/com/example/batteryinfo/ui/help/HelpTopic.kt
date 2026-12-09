package com.example.batteryinfo.ui.help

import com.example.batteryinfo.R

/**
 * Темы встроенной справки: долгое нажатие на строку/плитку/показатель
 * открывает bottom sheet с коротким объяснением и кнопкой «Спросить ИИ».
 */
enum class HelpTopic(val descriptionRes: Int) {
    // Метрики батареи (переиспользуют detail_desc_*).
    LEVEL(R.string.detail_desc_level),
    TEMPERATURE(R.string.detail_desc_temperature),
    VOLTAGE(R.string.detail_desc_voltage),
    CURRENT(R.string.detail_desc_current),
    CYCLES(R.string.detail_desc_cycles),
    HEALTH(R.string.detail_desc_health),
    SOURCE(R.string.detail_desc_source),
    FORECAST(R.string.help_forecast),

    // Настройки.
    THEME(R.string.help_theme),
    THEME_SCHEDULE(R.string.help_theme_schedule),
    THEME_BY_CHARGE(R.string.help_theme_by_charge),
    LANGUAGE(R.string.help_language),
    UPDATES(R.string.help_updates),
    AUTO_OPEN_AFTER_UPDATE(R.string.help_update_auto_open),
    BETA_UPDATES(R.string.help_beta_updates),
    WHATS_NEW(R.string.help_whats_new),
    NOTIFICATIONS(R.string.help_notifications),
    LOW_LEVEL(R.string.help_low_level),
    HIGH_TEMP(R.string.help_high_temp),
    CHARGE_REMINDERS(R.string.help_charge_reminders),
    WIFI_MONITOR(R.string.help_wifi_monitor),
    NIGHT_CHARGE(R.string.help_night_charge),
    NIGHT_LIMIT(R.string.help_night_limit),
    NIGHT_WINDOW(R.string.help_night_window),
    CHARGE_LIMITER(R.string.help_charge_limiter),
    CHARGE_LIMIT_LEVEL(R.string.help_charge_limit_level),
    CHARGE_LIMIT_REPEAT(R.string.help_charge_limit_repeat),
    CHARGE_LIMIT_INFO(R.string.help_charge_limit_info),
    NOTIFICATION_PERMISSION(R.string.help_notification_permission),
    BATTERY_OPTIMIZATION(R.string.help_battery_optimization),
    XOS_POWER(R.string.help_xos),
    AI_PROVIDER(R.string.help_ai_provider),
    AI_MODEL(R.string.help_ai_model),
    API_GUIDE(R.string.help_api_guide),
    API_HELP(R.string.help_api_help),

    // Инструменты.
    DEVICE_INFO(R.string.help_device_info),
    SENSORS(R.string.help_sensors),
    HARDWARE(R.string.help_hardware),
    COMPASS(R.string.help_compass),
    LEVEL_TOOL(R.string.help_level_tool),
    STEPS(R.string.help_steps),
    PASSWORD(R.string.help_password),
    NOTES(R.string.help_notes),
    CALCULATOR(R.string.help_calculator),
    SHOPPING(R.string.help_shopping),
    FLASHLIGHT(R.string.help_flashlight),
    CHARGE_ALARM(R.string.help_charge_alarm),
    NETWORK(R.string.help_network),
    WEATHER(R.string.help_weather),
    RECORDER(R.string.help_recorder),
    STOPWATCH(R.string.help_stopwatch),
    BREATHING(R.string.help_breathing),
    EXPORT_CSV(R.string.help_export_csv),
    BACKUP(R.string.help_backup),
    RESTORE(R.string.help_restore),

    // Категории на главном экране.
    TOOLS_DEVICE(R.string.help_tools_device),
    TOOLS_UTILITY(R.string.help_tools_utility),
    TOOLS_NETWORK(R.string.help_tools_network),
    TOOLS_MEDIA(R.string.help_tools_media),
    TOOLS_DATA(R.string.help_tools_data);

    companion object {
        /** Тема справки для строки метрики на BatteryScreen. */
        fun forMetric(metric: String): HelpTopic? = when (metric) {
            "level" -> LEVEL
            "temperature" -> TEMPERATURE
            "voltage" -> VOLTAGE
            "current" -> CURRENT
            "cycles" -> CYCLES
            "health" -> HEALTH
            "source" -> SOURCE
            else -> null
        }
    }
}
