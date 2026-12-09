package com.example.batteryinfo.ui

import android.app.Activity
import android.content.Context
import android.os.Bundle
import com.example.batteryinfo.ui.theme.GlassWindow
import com.example.batteryinfo.ui.theme.LanguagePrefs
import com.example.batteryinfo.ui.theme.ThemeHelper

/** Activity, которая применяет выбранный пользователем язык. */
open class BaseActivity : Activity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguagePrefs.wrap(newBase))
    }

    /**
     * Здесь DecorView уже создан (super.onCreate + setContentView),
     * поэтому можно безопасно настраивать insets и внешний вид системных баров.
     */
    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        GlassWindow.applyInsetsAppearance(this, ThemeHelper.resolveDark(this))
    }
}
