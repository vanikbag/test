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
}
