package com.example.batteryinfo

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import com.example.batteryinfo.alerts.NotificationHelper
import com.example.batteryinfo.data.BatteryHistory
import com.example.batteryinfo.data.BatteryInfo
import com.example.batteryinfo.data.BatteryStateMonitor
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.ui.BaseActivity
import com.example.batteryinfo.ui.WhatsNew
import com.example.batteryinfo.ui.screen.BatteryDetailActivity
import com.example.batteryinfo.ui.screen.BatteryScreen
import com.example.batteryinfo.ui.screen.ChatActivity
import com.example.batteryinfo.ui.screen.SettingsActivity
import com.example.batteryinfo.ui.theme.LanguagePrefs
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.ThemePrefs
import com.example.batteryinfo.ui.tools.ToolsActivity
import com.example.batteryinfo.update.UpdateChecker
import com.example.batteryinfo.widget.BatteryWidgetProvider

class MainActivity : BaseActivity(), BatteryStateMonitor.BatteryStateListener {

    private lateinit var batteryScreen: BatteryScreen
    private lateinit var batteryMonitor: BatteryStateMonitor
    private var appliedThemeMode: String? = null
    private var appliedLanguage: String? = null
    private var appliedIsDark = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = ThemeHelper.applyTheme(this)
        appliedIsDark = isDark
        appliedThemeMode = ThemePrefs.getThemeMode(this)
        appliedLanguage = LanguagePrefs.get(this)
        super.onCreate(savedInstanceState)

        batteryScreen = BatteryScreen(
            context = this,
            isDark = isDark,
            onMetricClick = { metric, title, value ->
                openDetail(metric, title, value)
            }
        )
        setContentView(batteryScreen.rootView)

        batteryMonitor = BatteryStateMonitor(this)

        NotificationHelper.createChannel(this)
        NotificationHelper.scheduleChecks(this)
        requestNotificationPermission()

        showWhatsNewIfNeeded()
        UpdateChecker.checkOnStartup(this)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
        }
    }

    private fun showWhatsNewIfNeeded() {
        val lastSeen = AppSettings.lastSeenVersion(this)
        val current = BuildConfig.VERSION_NAME
        if (lastSeen == current) return
        AppSettings.setLastSeenVersion(this, current)
        // При первой установке не показываем окно, только после обновления.
        if (lastSeen.isBlank()) return
        WhatsNew.show(this)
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
        menu.add(Menu.NONE, MENU_ASSISTANT, Menu.NONE, R.string.menu_assistant)
        menu.add(Menu.NONE, MENU_TOOLS, Menu.NONE, R.string.menu_tools)
        menu.add(Menu.NONE, MENU_SETTINGS, Menu.NONE, R.string.menu_settings)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            MENU_ASSISTANT -> {
                startActivity(Intent(this, ChatActivity::class.java))
                return true
            }
            MENU_TOOLS -> {
                startActivity(Intent(this, ToolsActivity::class.java))
                return true
            }
            MENU_SETTINGS -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onResume() {
        super.onResume()
        if (appliedThemeMode != null && appliedThemeMode != ThemePrefs.getThemeMode(this)) {
            recreate()
            return
        }
        if (ThemePrefs.getThemeMode(this) == ThemePrefs.THEME_SCHEDULE &&
            appliedIsDark != ThemePrefs.isDarkNow(this)
        ) {
            recreate()
            return
        }
        if (appliedLanguage != null && appliedLanguage != LanguagePrefs.get(this)) {
            recreate()
            return
        }
        batteryMonitor.start(this)
    }

    override fun onPause() {
        super.onPause()
        batteryMonitor.stop()
    }

    override fun onBatteryInfoChanged(info: BatteryInfo) {
        batteryScreen.updateBatteryInfo(info)
        BatteryHistory.addSample(this, info)
        NotificationHelper.checkAndNotify(this, info)
        BatteryWidgetProvider.refresh(this)
    }

    companion object {
        private const val MENU_ASSISTANT = 1
        private const val MENU_TOOLS = 3
        private const val MENU_SETTINGS = 2
        private const val REQUEST_NOTIFICATIONS = 10
    }
}
