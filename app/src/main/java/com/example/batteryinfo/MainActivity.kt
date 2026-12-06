package com.example.batteryinfo

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import com.example.batteryinfo.data.BatteryHistory
import com.example.batteryinfo.data.BatteryInfo
import com.example.batteryinfo.data.BatteryStateMonitor
import com.example.batteryinfo.ui.screen.AdminActivity
import com.example.batteryinfo.ui.screen.BatteryDetailActivity
import com.example.batteryinfo.ui.screen.BatteryScreen
import com.example.batteryinfo.ui.screen.ChatActivity
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.ThemePrefs
import com.example.batteryinfo.update.UpdateChecker

class MainActivity : Activity(), BatteryStateMonitor.BatteryStateListener {

    private lateinit var batteryScreen: BatteryScreen
    private lateinit var batteryMonitor: BatteryStateMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = ThemeHelper.applyTheme(this)
        super.onCreate(savedInstanceState)

        batteryScreen = BatteryScreen(
            context = this,
            isDark = isDark,
            onMetricClick = { metric, title, value ->
                openDetail(metric, title, value)
            },
            onCheckUpdates = {
                UpdateChecker.check(this, silentIfUpToDate = false, force = true)
            }
        )
        setContentView(batteryScreen.rootView)

        batteryMonitor = BatteryStateMonitor(this)

        UpdateChecker.check(this, silentIfUpToDate = true)
    }

    private fun openDetail(metric: String, title: String, value: String) {
        startActivity(
            Intent(this, BatteryDetailActivity::class.java).apply {
                putExtra(BatteryDetailActivity.EXTRA_METRIC, metric)
                putExtra(BatteryDetailActivity.EXTRA_TITLE, title)
                putExtra(BatteryDetailActivity.EXTRA_VALUE, value)
            }
        )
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

        menu.add(Menu.NONE, MENU_ASSISTANT, Menu.NONE, R.string.menu_assistant)
        menu.add(Menu.NONE, MENU_ADMIN, Menu.NONE, R.string.menu_admin)

        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            MENU_THEME_SYSTEM, MENU_THEME_LIGHT, MENU_THEME_DARK -> {
                val themeMode = when (item.itemId) {
                    MENU_THEME_SYSTEM -> ThemePrefs.THEME_SYSTEM
                    MENU_THEME_LIGHT -> ThemePrefs.THEME_LIGHT
                    else -> ThemePrefs.THEME_DARK
                }
                ThemePrefs.setThemeMode(this, themeMode)
                recreate()
                return true
            }
            MENU_ASSISTANT -> {
                startActivity(Intent(this, ChatActivity::class.java))
                return true
            }
            MENU_ADMIN -> {
                startActivity(Intent(this, AdminActivity::class.java))
                return true
            }
        }
        return super.onOptionsItemSelected(item)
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
        BatteryHistory.addSample(this, info)
    }

    companion object {
        private const val MENU_THEME = 1
        private const val MENU_THEME_SYSTEM = 2
        private const val MENU_THEME_LIGHT = 3
        private const val MENU_THEME_DARK = 4
        private const val MENU_ASSISTANT = 5
        private const val MENU_ADMIN = 6
    }
}
