package com.example.batteryinfo.ui.theme

import android.app.Activity

object ThemeHelper {
    fun applyDefaultTheme(activity: Activity) {
        activity.setTheme(android.R.style.Theme_DeviceDefault)
    }
}
