package com.example.batteryinfo.ui.theme

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowInsetsController
import android.view.WindowManager

/**
 * Прозрачные системные бары + фон авроры.
 * Позиционирование контента и ActionBar отдано системе (см. [applyInsetsAppearance]).
 * Все вызовы новее minSdk (24) закрыты проверками Build.VERSION.SDK_INT.
 */
object GlassWindow {

    /**
     * Фаза 1: безопасно вызывать до super.onCreate().
     * Только то, что не требует созданного DecorView.
     */
    fun apply(activity: Activity, isDark: Boolean) {
        val window = activity.window

        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.clearFlags(
            WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
                    WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION
        )
        window.setBackgroundDrawable(AuroraBackgroundDrawable(appPalette(isDark)))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
    }

    /**
     * Фаза 2: требует уже созданный DecorView.
     * Вызывать после super.onCreate() и setContentView(), например из
     * BaseActivity.onPostCreate(). До этого момента window.insetsController
     * бросает NPE внутри PhoneWindow.getInsetsController().
     */
    fun applyInsetsAppearance(activity: Activity, isDark: Boolean) {
        val window = activity.window

        // setDecorFitsSystemWindows(false) (edge-to-edge) убран: контент позиционирует
        // система, бары остаются прозрачными, аврора продолжает рисоваться под ними.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let { controller ->
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                applyLightAppearance(controller, isDark)
            }
        } else {
            applyLegacySystemUi(window, isDark)
        }

        // Ручной padding android.R.id.content (content.setPadding) удалён вместе с
        // listener'ом инсетов: он задавал контенту отступ меньше высоты ActionBar,
        // из-за чего шапка налезала на первый пункт списка. ActionBarOverlayLayout
        // сам ставит margin по реальной высоте ActionBar.
        actionBarContainer(activity)?.fitsSystemWindows = false

        activity.actionBar?.let { bar ->
            // Непрозрачная стеклянная подложка (95% тона фона): текст шапки читается
            // поверх любого контента, при этом стиль «жидкого стекла» сохраняется.
            val palette = appPalette(isDark)
            val base = GradientDrawable().apply {
                setColor(withAlpha(palette.background, 0xF2))
            }
            val separator = GradientDrawable().apply {
                setColor(withAlpha(palette.divider, 0x66))
            }
            bar.setBackgroundDrawable(LayerDrawable(arrayOf<Drawable>(base, separator)).apply {
                setLayerGravity(1, Gravity.BOTTOM)
                setLayerHeight(1, activity.dp(1))
            })
            bar.elevation = 0f
        }
    }

    private fun applyLightAppearance(controller: WindowInsetsController, isDark: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        controller.setSystemBarsAppearance(if (isDark) 0 else light, light)
    }

    /**
     * Legacy (API < 30): только светлые иконки баров.
     * SYSTEM_UI_FLAG_LAYOUT_STABLE / LAYOUT_FULLSCREEN / LAYOUT_HIDE_NAVIGATION
     * убраны — без edge-to-edge контент сам позиционируется под барами.
     */
    @Suppress("DEPRECATION")
    private fun applyLegacySystemUi(window: Window, isDark: Boolean) {
        var flags = 0
        if (!isDark) {
            flags = flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                flags = flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            }
        }
        window.decorView.systemUiVisibility = flags
    }

    /** action_bar_container — внутренний id платформы, ищем его динамически. */
    private fun actionBarContainer(activity: Activity): View? {
        val id = activity.resources.getIdentifier("action_bar_container", "id", "android")
        return if (id != 0) activity.findViewById(id) else null
    }
}
