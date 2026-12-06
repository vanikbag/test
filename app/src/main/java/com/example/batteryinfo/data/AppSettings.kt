package com.example.batteryinfo.data

import android.content.Context

object AppSettings {
    private const val PREFS_NAME = "app_settings"

    private const val KEY_ANNOUNCEMENT = "announcement"
    private const val KEY_ROADMAP = "roadmap"
    private const val KEY_API_URL = "ai_api_url"
    private const val KEY_API_KEY = "ai_api_key"
    private const val KEY_MODEL = "ai_model"
    private const val KEY_ADMIN_PIN = "admin_pin"
    private const val KEY_CONTACT_GITHUB = "contact_github"
    private const val KEY_CONTACT_TELEGRAM = "contact_telegram"
    private const val KEY_CONTACT_EMAIL = "contact_email"
    private const val KEY_CONTACT_VK = "contact_vk"
    private const val KEY_CONTACT_DISCORD = "contact_discord"

    const val DEFAULT_API_URL = "https://api.openai.com/v1"
    const val DEFAULT_MODEL = "gpt-4o-mini"

    private fun read(context: Context, key: String, defaultValue: String = ""): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(key, defaultValue) ?: defaultValue

    private fun write(context: Context, key: String, value: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(key, value)
            .apply()
    }

    fun announcement(context: Context): String = read(context, KEY_ANNOUNCEMENT)
    fun setAnnouncement(context: Context, value: String) = write(context, KEY_ANNOUNCEMENT, value)

    fun roadmap(context: Context): String = read(context, KEY_ROADMAP)
    fun setRoadmap(context: Context, value: String) = write(context, KEY_ROADMAP, value)

    fun apiUrl(context: Context): String = read(context, KEY_API_URL, DEFAULT_API_URL)
    fun setApiUrl(context: Context, value: String) = write(context, KEY_API_URL, value)

    fun apiKey(context: Context): String = read(context, KEY_API_KEY)
    fun setApiKey(context: Context, value: String) = write(context, KEY_API_KEY, value)

    fun model(context: Context): String = read(context, KEY_MODEL, DEFAULT_MODEL)
    fun setModel(context: Context, value: String) = write(context, KEY_MODEL, value)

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
}
