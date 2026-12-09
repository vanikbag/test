package com.example.batteryinfo.ui.theme

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import com.example.batteryinfo.R

object ThemeHelper {

    /** Тёмная тема сейчас с учётом режима light/dark/schedule/system. */
    fun resolveDark(context: Context): Boolean = when (ThemePrefs.getThemeMode(context)) {
        ThemePrefs.THEME_LIGHT -> false
        ThemePrefs.THEME_DARK -> true
        ThemePrefs.THEME_SCHEDULE -> ThemePrefs.isDarkNow(context)
        else -> isSystemInNightMode(context)
    }

    /**
     * Вызывается до super.onCreate(): сначала тема оформления,
     * затем прозрачные системные бары и фон авроры.
     * Настройка insets/внешнего вида применяется позже, в
     * GlassWindow.applyInsetsAppearance() из BaseActivity.onPostCreate().
     */
    fun applyTheme(activity: Activity): Boolean {
        val isDark = resolveDark(activity)
        activity.setTheme(
            if (isDark) R.style.Theme_BatteryInfo_Dark else R.style.Theme_BatteryInfo_Light
        )
        GlassWindow.apply(activity, isDark)
        return isDark
    }

    private fun isSystemInNightMode(context: Context): Boolean {
        val nightMode = context.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK
        return nightMode == Configuration.UI_MODE_NIGHT_YES
    }
}
