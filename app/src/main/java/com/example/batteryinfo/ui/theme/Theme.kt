package com.example.batteryinfo.ui.theme

import android.app.Activity
import android.content.res.Configuration

object ThemeHelper {

    fun applyTheme(activity: Activity): Boolean {
        val isDark = when (ThemePrefs.getThemeMode(activity)) {
            ThemePrefs.THEME_LIGHT -> false
            ThemePrefs.THEME_DARK -> true
            ThemePrefs.THEME_SCHEDULE -> ThemePrefs.isDarkNow(activity)
            else -> isSystemInNightMode(activity)
        }
        activity.setTheme(
            if (isDark) {
                android.R.style.Theme_DeviceDefault
            } else {
                android.R.style.Theme_DeviceDefault_Light
            }
        )
        return isDark
    }

    private fun isSystemInNightMode(activity: Activity): Boolean {
        val nightMode = activity.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK
        return nightMode == Configuration.UI_MODE_NIGHT_YES
    }
}
