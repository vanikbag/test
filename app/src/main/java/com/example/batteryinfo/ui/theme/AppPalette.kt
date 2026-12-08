package com.example.batteryinfo.ui.theme

import android.content.Context
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.data.BatteryStatus

data class AppPalette(
    val background: Int,
    val surface: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val divider: Int,
    val accent: Int,
    val accentAlt: Int,
    val warning: Int,
    val danger: Int
)

fun appPalette(isDark: Boolean): AppPalette = if (isDark) {
    AppPalette(
        background = 0xFF0F1115.toInt(),
        surface = 0xFF1A1D23.toInt(),
        textPrimary = 0xFFF3F4F6.toInt(),
        textSecondary = 0xFF9CA3AF.toInt(),
        divider = 0xFF2A2E37.toInt(),
        accent = 0xFF34D399.toInt(),
        accentAlt = 0xFF60A5FA.toInt(),
        warning = 0xFFFBBF24.toInt(),
        danger = 0xFFF87171.toInt()
    )
} else {
    AppPalette(
        background = 0xFFF5F7FA.toInt(),
        surface = 0xFFFFFFFF.toInt(),
        textPrimary = 0xFF1A1C1E.toInt(),
        textSecondary = 0xFF6B7280.toInt(),
        divider = 0xFFE5E7EB.toInt(),
        accent = 0xFF22C55E.toInt(),
        accentAlt = 0xFF3B82F6.toInt(),
        warning = 0xFFF59E0B.toInt(),
        danger = 0xFFEF4444.toInt()
    )
}

/**
 * Палитра с учётом личной настройки «тема по заряду».
 * Пороги (админские): зелёный от theme_green_min, жёлтый от theme_yellow_min,
 * ниже — красный.
 */
fun appPalette(context: Context, isDark: Boolean): AppPalette {
    val base = appPalette(isDark)
    if (!AppSettings.themeByCharge(context)) return base
    val level = BatteryStatus.read(context).level
    if (level <= 0) return base
    return base.copy(accent = chargeAccentColor(context, isDark, level))
}

fun chargeAccentColor(context: Context, isDark: Boolean, level: Int): Int {
    val greenMin = AppSettings.themeGreenMin(context)
    val yellowMin = AppSettings.themeYellowMin(context)
    return when {
        level >= greenMin -> if (isDark) 0xFF34D399.toInt() else 0xFF22C55E.toInt()
        level >= yellowMin -> if (isDark) 0xFFFBBF24.toInt() else 0xFFF59E0B.toInt()
        else -> if (isDark) 0xFFF87171.toInt() else 0xFFEF4444.toInt()
    }
}
