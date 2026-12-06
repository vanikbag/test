package com.example.batteryinfo.ui

import android.app.Activity
import android.content.Context
import com.example.batteryinfo.ui.theme.LanguagePrefs

/** Activity, которая применяет выбранный пользователем язык. */
open class BaseActivity : Activity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguagePrefs.wrap(newBase))
    }
}
