package com.example.batteryinfo

import android.app.Activity
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import com.example.batteryinfo.data.BatteryInfo
import com.example.batteryinfo.data.BatteryStateMonitor
import com.example.batteryinfo.ui.screen.BatteryScreen
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.ThemePrefs

class MainActivity : Activity(), BatteryStateMonitor.BatteryStateListener {

    private lateinit var batteryScreen: BatteryScreen
    private lateinit var batteryMonitor: BatteryStateMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.applyTheme(this)
        super.onCreate(savedInstanceState)

        batteryScreen = BatteryScreen(this)
        setContentView(batteryScreen.rootView)

        batteryMonitor = BatteryStateMonitor(this)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        val themeMenu = menu.addSubMenu(Menu.NONE, MENU_THEME, Menu.NONE, R.string.menu_theme)
        themeMenu.setGroupCheckable(Menu.NONE, true, true)
        themeMenu.add(Menu.NONE, MENU_THEME_SYSTEM, Menu.NONE, R.string.theme_system)
        themeMenu.add(Menu.NONE, MENU_THEME_LIGHT, Menu.NONE, R.string.theme_light)
        themeMenu.add(Menu.NONE, MENU_THEME_DARK, Menu.NONE, R.string.theme_dark)

        val currentItemId = when (ThemePrefs.getThemeMode(this)) {
            ThemePrefs.THEME_LIGHT -> MENU_THEME_LIGHT
            ThemePrefs.THEME_DARK -> MENU_THEME_DARK
            else -> MENU_THEME_SYSTEM
        }
        themeMenu.findItem(currentItemId)?.isChecked = true

        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val themeMode = when (item.itemId) {
            MENU_THEME_SYSTEM -> ThemePrefs.THEME_SYSTEM
            MENU_THEME_LIGHT -> ThemePrefs.THEME_LIGHT
            MENU_THEME_DARK -> ThemePrefs.THEME_DARK
            else -> return super.onOptionsItemSelected(item)
        }
        ThemePrefs.setThemeMode(this, themeMode)
        recreate()
        return true
    }

    override fun onResume() {
        super.onResume()
        batteryMonitor.start(this)
    }

    override fun onPause() {
        super.onPause()
        batteryMonitor.stop()
    }

    override fun onBatteryInfoChanged(info: BatteryInfo) {
        batteryScreen.updateBatteryInfo(info)
    }

    companion object {
        private const val MENU_THEME = 1
        private const val MENU_THEME_SYSTEM = 2
        private const val MENU_THEME_LIGHT = 3
        private const val MENU_THEME_DARK = 4
    }
}
