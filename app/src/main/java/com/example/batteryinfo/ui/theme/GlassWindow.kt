package com.example.batteryinfo.ui.theme

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager

/**
 * Прозрачные системные бары + фон авроры + ручные отступы под статус-бар и навбар.
 * Все вызовы новее minSdk (24) закрыты проверками Build.VERSION.SDK_INT.
 */
object GlassWindow {

    /**
     * Fallback для API < 30: если на устройстве отступы задваиваются,
     * выставить false — останутся только прозрачные бары без edge-to-edge.
     */
    private const val LEGACY_EDGE_TO_EDGE = true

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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                applyLightAppearance(controller, isDark)
            }
        } else {
            applyLegacySystemUi(window, isDark)
        }

        installInsetsListener(activity)

        activity.actionBar?.let { bar ->
            bar.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            bar.elevation = 0f
        }
    }

    private fun applyLightAppearance(controller: WindowInsetsController, isDark: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        controller.setSystemBarsAppearance(if (isDark) 0 else light, light)
    }

    @Suppress("DEPRECATION")
    private fun applyLegacySystemUi(window: Window, isDark: Boolean) {
        var flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        if (LEGACY_EDGE_TO_EDGE) {
            flags = flags or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }
        if (!isDark) {
            flags = flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                flags = flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            }
        }
        window.decorView.systemUiVisibility = flags
    }

    private fun installInsetsListener(activity: Activity) {
        val decor = activity.window.decorView
        // Ищем views один раз, а не на каждый вызов listener.
        val actionBar = actionBarContainer(activity)
        val content = activity.findViewById<View>(android.R.id.content)
        val actionBarHeight = if (actionBar == null) {
            0
        } else {
            val attrs = activity.obtainStyledAttributes(intArrayOf(android.R.attr.actionBarSize))
            val height = attrs.getDimensionPixelSize(0, 0)
            attrs.recycle()
            height
        }
        var lastTop = -1
        var lastBottom = -1

        actionBar?.fitsSystemWindows = false
        content?.fitsSystemWindows = false

        decor.setOnApplyWindowInsetsListener { _, insets ->
            val top: Int
            val bottom: Int
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                top = bars.top
                bottom = bars.bottom
            } else {
                @Suppress("DEPRECATION")
                top = insets.systemWindowInsetTop
                // stableInsetBottom не учитывает клавиатуру (IME), в отличие от systemWindowInsetBottom.
                @Suppress("DEPRECATION")
                bottom = insets.stableInsetBottom
            }
            val applyInsets = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R || LEGACY_EDGE_TO_EDGE
            if (applyInsets && (top != lastTop || bottom != lastBottom)) {
                lastTop = top
                lastBottom = bottom
                // ActionBarOverlayLayout сам сдвигает ActionBar вниз на top (topMargin),
                // а content остаётся на высоте ActionBar. На API 30+ повторяем top для
                // content; на старых версиях (если insets дошли до decor) content не
                // сдвинут вовсе, поэтому добавляем ещё высоту ActionBar.
                val contentTop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R || top == 0) {
                    top
                } else {
                    top + actionBarHeight
                }
                content?.setPadding(0, contentTop, 0, bottom)
            }
            insets
        }
        // Listener поставлен после возможной первой раздачи insets — просим повторить.
        decor.requestApplyInsets()
    }

    /** action_bar_container — внутренний id платформы, ищем его динамически. */
    private fun actionBarContainer(activity: Activity): View? {
        val id = activity.resources.getIdentifier("action_bar_container", "id", "android")
        return if (id != 0) activity.findViewById(id) else null
    }
}
