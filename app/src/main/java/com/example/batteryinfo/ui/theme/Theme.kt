package com.example.batteryinfo.ui.theme

import android.app.Activity
import android.content.res.Configuration

object ThemeHelper {

    fun applyTheme(activity: Activity) {
        val themeRes = when (ThemePrefs.getThemeMode(activity)) {
            ThemePrefs.THEME_LIGHT -> android.R.style.Theme_DeviceDefault_Light
            ThemePrefs.THEME_DARK -> android.R.style.Theme_DeviceDefault
            else -> if (isSystemInNightMode(activity)) {
                android.R.style.Theme_DeviceDefault
            } else {
                android.R.style.Theme_DeviceDefault_Light
            }
        }
        activity.setTheme(themeRes)
    }

    private fun isSystemInNightMode(activity: Activity): Boolean {
        val nightMode = activity.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK
        return nightMode == Configuration.UI_MODE_NIGHT_YES
    }
}
