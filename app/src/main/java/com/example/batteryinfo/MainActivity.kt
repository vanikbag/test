package com.example.batteryinfo

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.widget.FrameLayout
import android.widget.TextView
import com.example.batteryinfo.alerts.NotificationHelper
import com.example.batteryinfo.alerts.WifiMonitor
import com.example.batteryinfo.data.BatteryHistory
import com.example.batteryinfo.data.BatteryInfo
import com.example.batteryinfo.data.BatteryStateMonitor
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.data.RemoteConfig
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

        RemoteConfig.applyCached(this)
        RemoteConfig.syncAsync(this)

        batteryScreen = BatteryScreen(
            context = this,
            isDark = isDark,
            onMetricClick = { metric, title, value ->
                openDetail(metric, title, value)
            },
            onOpenCategory = { group ->
                startActivity(
                    Intent(this, ToolsActivity::class.java)
                        .putExtra(ToolsActivity.EXTRA_GROUP, group)
                )
            }
        )

        val root = FrameLayout(this).apply {
            addView(batteryScreen.rootView)
            addView(
                createChatFab(),
                FrameLayout.LayoutParams(dp(56), dp(56), Gravity.BOTTOM or Gravity.END).apply {
                    setMargins(0, 0, dp(16), dp(16))
                }
            )
        }
        setContentView(root)

        batteryMonitor = BatteryStateMonitor(this)

        NotificationHelper.createChannel(this)
        NotificationHelper.scheduleChecks(this)
        if (AppSettings.wifiMonitorEnabled(this)) WifiMonitor.start(this)
        requestNotificationPermission()

        showWhatsNewIfNeeded {
            showBetaConsentIfNeeded {
                UpdateChecker.checkOnStartup(this)
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
        }
    }

    private fun showWhatsNewIfNeeded(onDone: () -> Unit) {
        val lastSeen = AppSettings.lastSeenVersion(this)
        val current = BuildConfig.VERSION_NAME
        if (lastSeen == current) {
            onDone()
            return
        }
        AppSettings.setLastSeenVersion(this, current)
        // При первой установке не показываем окно, только после обновления.
        if (lastSeen.isBlank()) {
            onDone()
            return
        }
        WhatsNew.show(this, onDismiss = onDone)
    }

    /**
     * Первый запуск: спрашиваем согласие на бета-обновления.
     * Без выбора "on" бета-версии не приходят; выбор можно поменять в настройках.
     */
    private fun showBetaConsentIfNeeded(onDone: () -> Unit) {
        if (AppSettings.betaUpdatesChoice(this).isNotBlank()) {
            onDone()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.beta_updates_title))
            .setMessage(getString(R.string.beta_updates_message))
            .setPositiveButton(getString(R.string.beta_updates_yes)) { _, _ ->
                AppSettings.setBetaUpdatesChoice(this, "on")
                onDone()
            }
            .setNegativeButton(getString(R.string.beta_updates_no)) { _, _ ->
                AppSettings.setBetaUpdatesChoice(this, "off")
                onDone()
            }
            .setOnCancelListener { onDone() }
            .show()
    }

    private fun createChatFab(): TextView = TextView(this).apply {
        text = "💬"
        textSize = 24f
        gravity = Gravity.CENTER
        setTextColor(0xFFFFFFFF.toInt())
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(0xFF3B82F6.toInt())
        }
        elevation = dp(6).toFloat()
        isClickable = true
        setOnClickListener {
            startActivity(Intent(this@MainActivity, ChatActivity::class.java))
        }
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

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
        menu.add(Menu.NONE, MENU_SETTINGS, Menu.NONE, R.string.menu_settings)
            .setIcon(R.drawable.ic_settings)
            .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == MENU_SETTINGS) {
            startActivity(Intent(this, SettingsActivity::class.java))
            return true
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
        private const val MENU_SETTINGS = 2
        private const val REQUEST_NOTIFICATIONS = 10
    }
}
