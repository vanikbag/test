package com.example.batteryinfo.ui.theme

import android.content.Context
import java.util.Calendar

object ThemePrefs {
    private const val PREFS_NAME = "battery_info_settings"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_DARK_FROM = "dark_from"
    private const val KEY_DARK_TO = "dark_to"

    const val THEME_SYSTEM = "system"
    const val THEME_LIGHT = "light"
    const val THEME_DARK = "dark"
    const val THEME_SCHEDULE = "schedule"

    fun getThemeMode(context: Context): String =
        prefs(context).getString(KEY_THEME, THEME_SYSTEM) ?: THEME_SYSTEM

    fun setThemeMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_THEME, mode).apply()
    }

    fun darkFrom(context: Context): Int = prefs(context).getInt(KEY_DARK_FROM, 22)

    fun setDarkFrom(context: Context, hour: Int) {
        prefs(context).edit().putInt(KEY_DARK_FROM, hour).apply()
    }

    fun darkTo(context: Context): Int = prefs(context).getInt(KEY_DARK_TO, 7)

    fun setDarkTo(context: Context, hour: Int) {
        prefs(context).edit().putInt(KEY_DARK_TO, hour).apply()
    }

    /** Тёмная тема сейчас, если включено расписание. */
    fun isDarkNow(context: Context): Boolean {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val from = darkFrom(context)
        val to = darkTo(context)
        return if (from <= to) {
            hour in from until to
        } else {
            hour >= from || hour < to
        }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
