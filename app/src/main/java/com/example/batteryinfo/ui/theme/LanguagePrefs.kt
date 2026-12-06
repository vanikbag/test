package com.example.batteryinfo.ui.theme

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LanguagePrefs {
    private const val PREFS_NAME = "battery_info_settings"
    private const val KEY_LANGUAGE = "language"

    const val LANG_RU = "ru"
    const val LANG_EN = "en"
    const val LANG_HY = "hy"

    fun get(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, LANG_RU) ?: LANG_RU

    fun set(context: Context, language: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language)
            .apply()
    }

    /** Применяет выбранный язык к контексту активности. */
    fun wrap(base: Context): Context {
        val locale = Locale(get(base))
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    /** Название языка на нём самом. */
    fun label(language: String): String = when (language) {
        LANG_EN -> "English"
        LANG_HY -> "Հայերեն"
        else -> "Русский"
    }
}
