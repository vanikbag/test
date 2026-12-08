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
    val danger: Int,
    // Liquid glass: значения по умолчанию повторяют светлую тему,
    // чтобы существующие вызовы AppPalette(...) не ломались.
    val glassFillTop: Int = 0xB3FFFFFF.toInt(),
    val glassFillBottom: Int = 0x66FFFFFF,
    val glassFillStrongTop: Int = 0xD9FFFFFF.toInt(),
    val glassFillStrongBottom: Int = 0x99FFFFFF.toInt(),
    val glassBorder: Int = 0x80FFFFFF.toInt(),
    val glassBorderStrong: Int = 0xCCFFFFFF.toInt(),
    val glassHighlight: Int = 0x66FFFFFF,
    val glassShadow: Int = 0x33000000,
    val glassRipple: Int = 0x1F000000,
    val bgGradientStart: Int = 0xFFF7FAFF.toInt(),
    val bgGradientEnd: Int = 0xFFE8EEF8.toInt(),
    val blobAccent: Int = 0x3322C55E,
    val blobAlt: Int = 0x2E22C55E,
    val blobWarm: Int = 0x1F22C55E,
    val noiseAlpha: Int = 6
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
        danger = 0xFFF87171.toInt(),
        glassFillTop = 0x33FFFFFF,
        glassFillBottom = 0x14FFFFFF,
        glassFillStrongTop = 0x4DFFFFFF,
        glassFillStrongBottom = 0x1FFFFFFF,
        glassBorder = 0x26FFFFFF,
        glassBorderStrong = 0x40FFFFFF,
        glassHighlight = 0x1FFFFFFF,
        glassShadow = 0x66000000,
        glassRipple = 0x33FFFFFF,
        bgGradientStart = 0xFF0B0D12.toInt(),
        bgGradientEnd = 0xFF12151C.toInt(),
        blobAccent = 0x2E34D399,
        blobAlt = 0x2634D399,
        blobWarm = 0x1A34D399,
        noiseAlpha = 10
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
        danger = 0xFFEF4444.toInt(),
        glassFillTop = 0xB3FFFFFF.toInt(),
        glassFillBottom = 0x66FFFFFF,
        glassFillStrongTop = 0xD9FFFFFF.toInt(),
        glassFillStrongBottom = 0x99FFFFFF.toInt(),
        glassBorder = 0x80FFFFFF.toInt(),
        glassBorderStrong = 0xCCFFFFFF.toInt(),
        glassHighlight = 0x66FFFFFF,
        glassShadow = 0x33000000,
        glassRipple = 0x1F000000,
        bgGradientStart = 0xFFF7FAFF.toInt(),
        bgGradientEnd = 0xFFE8EEF8.toInt(),
        blobAccent = 0x3322C55E,
        blobAlt = 0x2E22C55E,
        blobWarm = 0x1F22C55E,
        noiseAlpha = 6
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
    // Блобы авроры считаем от итогового accent, а не от базового зелёного.
    return base.copy(accent = chargeAccentColor(context, isDark, level))
        .withBlobsFromAccent(isDark)
}

/** Пересчитывает цвета блобов авроры от текущего accent. */
fun AppPalette.withBlobsFromAccent(isDark: Boolean): AppPalette = copy(
    blobAccent = withAlpha(accent, if (isDark) 0x2E else 0x33),
    blobAlt = withAlpha(accent, if (isDark) 0x26 else 0x2E),
    blobWarm = withAlpha(accent, if (isDark) 0x1A else 0x1F)
)

fun chargeAccentColor(context: Context, isDark: Boolean, level: Int): Int {
    val greenMin = AppSettings.themeGreenMin(context)
    val yellowMin = AppSettings.themeYellowMin(context)
    return when {
        level >= greenMin -> if (isDark) 0xFF34D399.toInt() else 0xFF22C55E.toInt()
        level >= yellowMin -> if (isDark) 0xFFFBBF24.toInt() else 0xFFF59E0B.toInt()
        else -> if (isDark) 0xFFF87171.toInt() else 0xFFEF4444.toInt()
    }
}
