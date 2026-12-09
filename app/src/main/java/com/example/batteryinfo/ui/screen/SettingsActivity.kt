package com.example.batteryinfo.ui.screen

import android.Manifest
import android.app.AlertDialog
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.MenuItem
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.example.batteryinfo.BuildConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.batteryinfo.R
import com.example.batteryinfo.ai.AiProviders
import com.example.batteryinfo.ai.ApiKeyGuides
import com.example.batteryinfo.ai.ChatClient
import com.example.batteryinfo.alerts.NotificationHelper
import com.example.batteryinfo.alerts.WifiMonitor
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.ui.BaseActivity
import com.example.batteryinfo.ui.WhatsNew
import com.example.batteryinfo.ui.help.HelpTopic
import com.example.batteryinfo.ui.help.attachHelp
import com.example.batteryinfo.ui.theme.AppPalette
import com.example.batteryinfo.ui.theme.Glass
import com.example.batteryinfo.ui.theme.GlassRadius
import com.example.batteryinfo.ui.theme.LanguagePrefs
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.ThemePrefs
import com.example.batteryinfo.ui.theme.appPalette
import com.example.batteryinfo.ui.theme.dp
import com.example.batteryinfo.ui.theme.maxContentWidth
import com.example.batteryinfo.ui.theme.matchWrap
import com.example.batteryinfo.update.UpdateChecker
import com.example.batteryinfo.update.UpdateService
import com.example.batteryinfo.update.UpdateStateStore

class SettingsActivity : BaseActivity() {

    private lateinit var palette: AppPalette
    private lateinit var themeValue: TextView
    private lateinit var providerValue: TextView
    private lateinit var modelValue: TextView
    private lateinit var apiGuideValue: TextView
    private lateinit var apiKeyField: EditText
    private lateinit var notifPermissionValue: TextView
    private lateinit var batteryOptValue: TextView
    private lateinit var updateStatusValue: TextView
    private lateinit var updateCancelValue: TextView
    private var lastUpdateState: String? = null
    private val updateStatusHandler = Handler(Looper.getMainLooper())
    private val updateStatusRefresher = object : Runnable {
        override fun run() {
            refreshUpdateStatus()
        }
    }
    private var fetchedModels: List<String> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = ThemeHelper.applyTheme(this)
        super.onCreate(savedInstanceState)
        palette = appPalette(isDark)

        actionBar?.title = getString(R.string.settings_title)
        actionBar?.setDisplayHomeAsUpEnabled(true)

        buildUi()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onPause() {
        updateStatusHandler.removeCallbacks(updateStatusRefresher)
        if (::apiKeyField.isInitialized) {
            AppSettings.setApiKey(this, apiKeyField.text.toString().trim())
        }
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        // Статусы могли измениться, пока пользователь был в системных настройках.
        if (::notifPermissionValue.isInitialized) {
            notifPermissionValue.text = notificationPermissionStatus()
            batteryOptValue.text = batteryOptimizationStatus()
        }
        if (::updateStatusValue.isInitialized) {
            updateStatusValue.text = updateStatusText()
        }
        updateStatusHandler.removeCallbacks(updateStatusRefresher)
        updateStatusHandler.postDelayed(updateStatusRefresher, UPDATE_STATUS_INTERVAL_MS)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICATIONS && ::notifPermissionValue.isInitialized) {
            notifPermissionValue.text = notificationPermissionStatus()
        }
    }

    private fun buildUi() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(24))
        }

        addSection(content, getString(R.string.section_appearance))
        val themeCard = createCard()
        themeValue = addRow(
            themeCard,
            getString(R.string.settings_theme),
            themeLabel(ThemePrefs.getThemeMode(this)),
            HelpTopic.THEME
        ) {
            showThemeDialog()
        }
        if (ThemePrefs.getThemeMode(this) == ThemePrefs.THEME_SCHEDULE) {
            addDivider(themeCard)
            addRow(
                themeCard,
                getString(R.string.settings_schedule),
                scheduleLabel(),
                HelpTopic.THEME_SCHEDULE
            ) {
                showScheduleDialog()
            }
        }
        addDivider(themeCard)
        addRow(
            themeCard,
            getString(R.string.settings_theme_by_charge),
            onOff(AppSettings.themeByCharge(this)),
            HelpTopic.THEME_BY_CHARGE
        ) {
            AppSettings.setThemeByCharge(this, !AppSettings.themeByCharge(this))
            recreate()
        }
        content.addView(themeCard, matchWrap(bottom = 8))

        addSection(content, getString(R.string.section_language))
        val languageCard = createCard()
        addRow(
            languageCard,
            getString(R.string.settings_language),
            LanguagePrefs.label(LanguagePrefs.get(this)),
            HelpTopic.LANGUAGE
        ) {
            showLanguageDialog()
        }
        content.addView(languageCard, matchWrap(bottom = 8))

        addSection(content, getString(R.string.section_updates))
        val updateCard = createCard()
        addRow(
            updateCard,
            getString(R.string.settings_check_updates),
            getString(R.string.version_label, BuildConfig.VERSION_NAME),
            HelpTopic.UPDATES
        ) {
            UpdateChecker.check(this, silentIfUpToDate = false, force = true)
        }
        addDivider(updateCard)
        val updateSnap = UpdateStateStore.snapshot(this)
        lastUpdateState = updateSnap.state
        updateStatusValue = addRow(
            updateCard,
            getString(R.string.update_title),
            updateStatusText(),
            HelpTopic.UPDATES
        ) {
            onUpdateStatusClick()
        }
        if (updateSnap.state == UpdateStateStore.STATE_DOWNLOADING) {
            addDivider(updateCard)
            updateCancelValue = addRow(
                updateCard,
                getString(R.string.update_notif_cancel_action),
                getString(R.string.update_in_progress, updateSnap.percent),
                null
            ) {
                UpdateService.cancel(this)
                recreate()
            }
        }
        if (updateSnap.state == UpdateStateStore.STATE_FAILED) {
            addDivider(updateCard)
            addRow(
                updateCard,
                getString(R.string.update_notif_retry_action),
                updateSnap.error.ifBlank { getString(R.string.update_notif_failed_title) },
                HelpTopic.UPDATES
            ) {
                UpdateChecker.check(this, silentIfUpToDate = false, force = true)
            }
        }
        if (updateSnap.version.isNotBlank()) {
            addDivider(updateCard)
            addRow(
                updateCard,
                getString(R.string.update_skip_version),
                updateSnap.version,
                HelpTopic.UPDATES
            ) {
                UpdateService.cancel(this)
                UpdateStateStore.markSkipped(this, updateSnap.version)
                Toast.makeText(
                    this,
                    getString(R.string.update_skipped_version, updateSnap.version),
                    Toast.LENGTH_SHORT
                ).show()
                recreate()
            }
        }
        addDivider(updateCard)
        addRow(
            updateCard,
            getString(R.string.settings_beta_updates),
            onOff(AppSettings.betaUpdatesEnabled(this)),
            HelpTopic.BETA_UPDATES
        ) {
            AppSettings.setBetaUpdatesChoice(
                this,
                if (AppSettings.betaUpdatesEnabled(this)) "off" else "on"
            )
            recreate()
        }
        addDivider(updateCard)
        addRow(
            updateCard,
            getString(R.string.update_auto_open),
            onOff(AppSettings.autoOpenAfterUpdate(this)),
            HelpTopic.AUTO_OPEN_AFTER_UPDATE
        ) {
            val enabling = !AppSettings.autoOpenAfterUpdate(this)
            AppSettings.setAutoOpenAfterUpdate(this, enabling)
            if (enabling &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                !Settings.canDrawOverlays(this)
            ) {
                requestOverlayPermission()
            }
            recreate()
        }
        addDivider(updateCard)
        addRow(
            updateCard,
            getString(R.string.settings_whats_new),
            getString(R.string.settings_latest_updates),
            HelpTopic.WHATS_NEW
        ) {
            WhatsNew.show(this)
        }
        content.addView(updateCard, matchWrap(bottom = 8))

        addSection(content, getString(R.string.section_notifications))
        val notificationsCard = createCard()
        addRow(
            notificationsCard,
            getString(R.string.settings_notifications),
            onOff(AppSettings.notificationsEnabled(this)),
            HelpTopic.NOTIFICATIONS
        ) {
            AppSettings.setNotificationsEnabled(this, !AppSettings.notificationsEnabled(this))
            recreate()
        }
        addDivider(notificationsCard)
        addRow(
            notificationsCard,
            getString(R.string.settings_low_level),
            getString(R.string.value_percent, AppSettings.lowBatteryLevel(this)),
            HelpTopic.LOW_LEVEL
        ) {
            showNumberDialog(
                getString(R.string.settings_low_level),
                AppSettings.lowBatteryLevel(this).toString()
            ) { value ->
                AppSettings.setLowBatteryLevel(this, value.toInt())
                recreate()
            }
        }
        addDivider(notificationsCard)
        addRow(
            notificationsCard,
            getString(R.string.settings_high_temp),
            getString(R.string.value_celsius, AppSettings.highTemperature(this)),
            HelpTopic.HIGH_TEMP
        ) {
            showNumberDialog(
                getString(R.string.settings_high_temp),
                AppSettings.highTemperature(this).toString()
            ) { value ->
                AppSettings.setHighTemperature(this, value.toFloat())
                recreate()
            }
        }
        addDivider(notificationsCard)
        addRow(
            notificationsCard,
            getString(R.string.settings_charge_reminders),
            onOff(AppSettings.chargeRemindersEnabled(this)),
            HelpTopic.CHARGE_REMINDERS
        ) {
            AppSettings.setChargeRemindersEnabled(
                this,
                !AppSettings.chargeRemindersEnabled(this)
            )
            recreate()
        }
        addDivider(notificationsCard)
        addRow(
            notificationsCard,
            getString(R.string.settings_wifi_monitor),
            onOff(AppSettings.wifiMonitorEnabled(this)),
            HelpTopic.WIFI_MONITOR
        ) {
            val enabled = !AppSettings.wifiMonitorEnabled(this)
            AppSettings.setWifiMonitorEnabled(this, enabled)
            if (enabled) WifiMonitor.start(this) else WifiMonitor.stop()
            recreate()
        }
        addDivider(notificationsCard)
        addRow(
            notificationsCard,
            getString(R.string.night_charge_enabled),
            onOff(AppSettings.nightChargeEnabled(this)),
            HelpTopic.NIGHT_CHARGE
        ) {
            AppSettings.setNightChargeUser(this, !AppSettings.nightChargeUser(this))
            recreate()
        }
        addDivider(notificationsCard)
        addRow(
            notificationsCard,
            getString(R.string.night_charge_limit),
            getString(R.string.value_percent, AppSettings.nightChargeLimit(this)),
            HelpTopic.NIGHT_LIMIT
        ) {
            showNumberDialog(
                getString(R.string.night_charge_limit),
                AppSettings.nightChargeLimit(this).toString()
            ) { value ->
                AppSettings.setNightChargeLimit(this, value.toInt())
                recreate()
            }
        }
        addDivider(notificationsCard)
        addRow(
            notificationsCard,
            getString(R.string.night_start),
            AppSettings.nightStart(this),
            HelpTopic.NIGHT_WINDOW
        ) {
            showNumberDialog(
                getString(R.string.night_start),
                AppSettings.nightStart(this).replace(":", ""),
            ) { value ->
                val digits = value.filter { it.isDigit() }
                val normalized = digits.take(2).padStart(2, '0') + ":" +
                    digits.drop(2).take(2).padEnd(2, '0')
                AppSettings.setNightStart(this, normalized)
                recreate()
            }
        }
        addDivider(notificationsCard)
        addRow(
            notificationsCard,
            getString(R.string.night_end),
            AppSettings.nightEnd(this),
            HelpTopic.NIGHT_WINDOW
        ) {
            showNumberDialog(
                getString(R.string.night_end),
                AppSettings.nightEnd(this).replace(":", ""),
            ) { value ->
                val digits = value.filter { it.isDigit() }
                val normalized = digits.take(2).padStart(2, '0') + ":" +
                    digits.drop(2).take(2).padEnd(2, '0')
                AppSettings.setNightEnd(this, normalized)
                recreate()
            }
        }
        addDivider(notificationsCard)
        notifPermissionValue = addRow(
            notificationsCard,
            getString(R.string.settings_notif_permission),
            notificationPermissionStatus(),
            HelpTopic.NOTIFICATION_PERMISSION
        ) {
            requestOrOpenNotificationSettings()
        }
        addDivider(notificationsCard)
        batteryOptValue = addRow(
            notificationsCard,
            getString(R.string.settings_battery_optimization),
            batteryOptimizationStatus(),
            HelpTopic.BATTERY_OPTIMIZATION
        ) {
            requestIgnoreBatteryOptimization()
        }
        addDivider(notificationsCard)
        addRow(
            notificationsCard,
            getString(R.string.settings_xos_title),
            getString(R.string.settings_xos_short),
            HelpTopic.XOS_POWER
        ) {
            showXosDialog()
        }
        content.addView(notificationsCard, matchWrap(bottom = 8))

        addSection(content, getString(R.string.section_charge_limiter))
        val limitCard = createCard()
        addRow(
            limitCard,
            getString(R.string.settings_charge_limiter),
            onOff(AppSettings.chargeLimitEnabled(this)),
            HelpTopic.CHARGE_LIMITER
        ) {
            val enabled = !AppSettings.chargeLimitEnabled(this)
            AppSettings.setChargeLimitEnabled(this, enabled)
            if (!enabled) NotificationHelper.cancelChargeLimit(this)
            recreate()
        }
        addDivider(limitCard)
        addRow(
            limitCard,
            getString(R.string.settings_charge_limit_level),
            getString(R.string.value_percent, AppSettings.chargeLimitLevel(this)),
            HelpTopic.CHARGE_LIMIT_LEVEL
        ) {
            showNumberDialog(
                getString(R.string.settings_charge_limit_level),
                AppSettings.chargeLimitLevel(this).toString()
            ) { value ->
                value.toDoubleOrNull()?.let {
                    AppSettings.setChargeLimitLevel(this, it.toInt())
                    recreate()
                }
            }
        }
        addDivider(limitCard)
        addRow(
            limitCard,
            getString(R.string.settings_charge_limit_repeat),
            getString(R.string.value_minutes, AppSettings.chargeLimitRepeatMin(this)),
            HelpTopic.CHARGE_LIMIT_REPEAT
        ) {
            showNumberDialog(
                getString(R.string.settings_charge_limit_repeat),
                AppSettings.chargeLimitRepeatMin(this).toString()
            ) { value ->
                value.toDoubleOrNull()?.let {
                    AppSettings.setChargeLimitRepeatMin(this, it.toInt())
                    recreate()
                }
            }
        }
        addDivider(limitCard)
        addRow(
            limitCard,
            getString(R.string.settings_charge_limit_info),
            getString(R.string.settings_charge_limit_info_short),
            HelpTopic.CHARGE_LIMIT_INFO
        ) {
            showChargeLimitInfoDialog()
        }
        content.addView(limitCard, matchWrap(bottom = 8))
        content.addView(TextView(this).apply {
            text = getString(R.string.settings_charge_limit_note)
            textSize = 12f
            setTextColor(palette.textSecondary)
            setPadding(dp(4), dp(4), dp(4), 0)
        })

        addSection(content, getString(R.string.section_ai))
        val aiCard = createCard()
        providerValue = addRow(
            aiCard,
            getString(R.string.settings_provider),
            currentProvider().title,
            HelpTopic.AI_PROVIDER
        ) {
            showProviderDialog()
        }
        addDivider(aiCard)
        modelValue = addRow(
            aiCard,
            getString(R.string.settings_model),
            currentModel(),
            HelpTopic.AI_MODEL
        ) {
            showModelDialog()
        }
        addDivider(aiCard)

        apiKeyField = EditText(this).apply {
            hint = getString(R.string.settings_api_key_hint)
            textSize = 15f
            setText(AppSettings.apiKey(this@SettingsActivity))
            setTextColor(palette.textPrimary)
            setHintTextColor(palette.textSecondary)
            background = Glass.background(this@SettingsActivity, palette, radius = GlassRadius.FIELD)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        // Сохраняем ключ сразу при вводе, а не только при выходе из настроек.
        apiKeyField.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                AppSettings.setApiKey(this@SettingsActivity, s?.toString()?.trim().orEmpty())
            }
        })
        aiCard.addView(apiKeyField, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            marginStart = dp(16)
            marginEnd = dp(16)
            topMargin = dp(8)
            bottomMargin = dp(8)
        })

        addDivider(aiCard)
        val checkButton = Glass.accentButton(
            this,
            palette,
            getString(R.string.settings_check_key)
        ) { checkApiKey() }
        aiCard.addView(checkButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            marginStart = dp(16)
            marginEnd = dp(16)
            topMargin = dp(4)
            bottomMargin = dp(12)
        })

        addDivider(aiCard)
        apiGuideValue = addRow(
            aiCard,
            getString(R.string.settings_how_to_get_key),
            currentProvider().title,
            HelpTopic.API_GUIDE
        ) {
            showApiKeyGuideDialog()
        }
        addDivider(aiCard)
        addRow(
            aiCard,
            getString(R.string.settings_api_help),
            getString(R.string.settings_all_providers),
            HelpTopic.API_HELP
        ) {
            startActivity(Intent(this, ApiKeysHelpActivity::class.java))
        }

        content.addView(aiCard, matchWrap(bottom = 8))

        content.addView(TextView(this).apply {
            text = getString(R.string.settings_key_note)
            textSize = 12f
            setTextColor(palette.textSecondary)
            setPadding(dp(4), dp(4), dp(4), 0)
        })

        val contentFrame = FrameLayout(this).apply {
            addView(
                content,
                FrameLayout.LayoutParams(
                    maxContentWidth(),
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER_HORIZONTAL
                )
            )
        }
        setContentView(ScrollView(this).apply {
            addView(contentFrame)
        })
    }

    private fun refreshUpdateStatus() {
        if (!::updateStatusValue.isInitialized) return
        val snap = UpdateStateStore.snapshot(this)
        updateStatusValue.text = updateStatusText()
        if (snap.state != lastUpdateState) {
            lastUpdateState = snap.state
            recreate()
            return
        }
        if (::updateCancelValue.isInitialized) {
            updateCancelValue.text = getString(R.string.update_in_progress, snap.percent)
        }
        updateStatusHandler.postDelayed(updateStatusRefresher, UPDATE_STATUS_INTERVAL_MS)
    }

    private fun updateStatusText(): String {
        val snap = UpdateStateStore.snapshot(this)
        return when (snap.state) {
            UpdateStateStore.STATE_DOWNLOADING ->
                getString(R.string.update_in_progress, snap.percent)
            UpdateStateStore.STATE_READY ->
                listOf(snap.version, getString(R.string.update_state_ready))
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
            UpdateStateStore.STATE_INSTALLING ->
                getString(R.string.update_notif_installing)
            UpdateStateStore.STATE_FAILED ->
                snap.error.ifBlank { getString(R.string.update_notif_failed_title) }
            UpdateStateStore.STATE_CANCELLED ->
                getString(R.string.update_download_cancelled)
            else ->
                if (snap.lastCheck > 0L) {
                    val formatted = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                        .format(Date(snap.lastCheck))
                    getString(R.string.update_last_checked, formatted)
                } else {
                    getString(R.string.version_label, BuildConfig.VERSION_NAME)
                }
        }
    }

    private fun onUpdateStatusClick() {
        val snap = UpdateStateStore.snapshot(this)
        when (snap.state) {
            UpdateStateStore.STATE_READY -> UpdateService.install(this)
            UpdateStateStore.STATE_DOWNLOADING -> Toast.makeText(
                this,
                getString(R.string.update_in_progress, snap.percent),
                Toast.LENGTH_SHORT
            ).show()
            UpdateStateStore.STATE_INSTALLING -> Toast.makeText(
                this,
                getString(R.string.update_notif_installing),
                Toast.LENGTH_SHORT
            ).show()
            else -> UpdateChecker.check(this, silentIfUpToDate = false, force = true)
        }
    }

    private fun themeLabel(mode: String): String = when (mode) {
        ThemePrefs.THEME_LIGHT -> getString(R.string.theme_light)
        ThemePrefs.THEME_DARK -> getString(R.string.theme_dark)
        ThemePrefs.THEME_SCHEDULE -> getString(R.string.theme_schedule)
        else -> getString(R.string.theme_system)
    }

    private fun scheduleLabel(): String = getString(
        R.string.schedule_value,
        ThemePrefs.darkFrom(this),
        ThemePrefs.darkTo(this)
    )

    private fun showThemeDialog() {
        val values = arrayOf(
            ThemePrefs.THEME_SYSTEM,
            ThemePrefs.THEME_LIGHT,
            ThemePrefs.THEME_DARK,
            ThemePrefs.THEME_SCHEDULE
        )
        val labels = arrayOf(
            getString(R.string.theme_system),
            getString(R.string.theme_light),
            getString(R.string.theme_dark),
            getString(R.string.theme_schedule)
        )
        val current = values.indexOf(ThemePrefs.getThemeMode(this)).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.settings_theme))
            .setSingleChoiceItems(labels, current) { dialog, which ->
                ThemePrefs.setThemeMode(this, values[which])
                dialog.dismiss()
                recreate()
            }
            .show()
    }

    private fun showScheduleDialog() {
        val from = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = getString(R.string.schedule_from)
            setText(ThemePrefs.darkFrom(this@SettingsActivity).toString())
        }
        val to = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = getString(R.string.schedule_to)
            setText(ThemePrefs.darkTo(this@SettingsActivity).toString())
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), 0)
            addView(from)
            addView(to)
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.settings_schedule))
            .setView(container)
            .setPositiveButton(getString(R.string.save)) { _, _ ->
                val fromHour = from.text.toString().toIntOrNull()
                val toHour = to.text.toString().toIntOrNull()
                if (fromHour == null || toHour == null ||
                    fromHour !in 0..23 || toHour !in 0..23
                ) {
                    Toast.makeText(
                        this,
                        getString(R.string.schedule_invalid),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    ThemePrefs.setDarkFrom(this, fromHour)
                    ThemePrefs.setDarkTo(this, toHour)
                    recreate()
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun showLanguageDialog() {
        val values = arrayOf(
            LanguagePrefs.LANG_RU,
            LanguagePrefs.LANG_EN,
            LanguagePrefs.LANG_HY
        )
        val labels = values.map { LanguagePrefs.label(it) }.toTypedArray()
        val current = values.indexOf(LanguagePrefs.get(this)).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.settings_language))
            .setSingleChoiceItems(labels, current) { dialog, which ->
                LanguagePrefs.set(this, values[which])
                dialog.dismiss()
                recreate()
            }
            .show()
    }

    private fun currentProvider(): AiProviders.Provider =
        AiProviders.byId(AppSettings.aiProvider(this))

    private fun currentModel(): String {
        val provider = currentProvider()
        return AppSettings.aiModel(this).ifBlank { provider.models.first() }
    }

    private fun showProviderDialog() {
        val providers = AiProviders.all
        val titles = providers.map { it.title }.toTypedArray()
        val current = providers.indexOfFirst { it.id == AppSettings.aiProvider(this) }.coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.settings_provider_dialog))
            .setSingleChoiceItems(titles, current) { dialog, which ->
                AppSettings.setAiProvider(this, providers[which].id)
                AppSettings.setAiModel(this, "")
                fetchedModels = emptyList()
                dialog.dismiss()
                refreshAiViews()
            }
            .show()
    }

    private fun showModelDialog() {
        val models = fetchedModels.ifEmpty { currentProvider().models }
        val current = models.indexOf(currentModel()).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.settings_model_dialog))
            .setSingleChoiceItems(models.toTypedArray(), current) { dialog, which ->
                AppSettings.setAiModel(this, models[which])
                dialog.dismiss()
                refreshAiViews()
            }
            .show()
    }

    private fun refreshAiViews() {
        providerValue.text = currentProvider().title
        modelValue.text = currentModel()
        apiGuideValue.text = currentProvider().title
    }

    private fun checkApiKey() {
        val key = apiKeyField.text.toString().trim()
        if (key.isBlank()) {
            Toast.makeText(this, getString(R.string.settings_enter_key_first), Toast.LENGTH_SHORT).show()
            return
        }
        val provider = currentProvider()
        Toast.makeText(
            this,
            getString(R.string.settings_checking_key, provider.title),
            Toast.LENGTH_SHORT
        ).show()
        Thread {
            val result = ChatClient.checkApiKey(this, key)
            runOnUiThread {
                if (result.success) fetchedModels = result.models
                AlertDialog.Builder(this)
                    .setTitle(getString(R.string.settings_key_check_title))
                    .setMessage(result.message)
                    .setPositiveButton(android.R.string.ok, null)
                    .show()
            }
        }.start()
    }

    private fun onOff(value: Boolean): String =
        getString(if (value) R.string.value_on else R.string.value_off)

    private fun showNumberDialog(title: String, initial: String, onSave: (String) -> Unit) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(initial)
        }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(input)
            .setPositiveButton(getString(R.string.save)) { _, _ ->
                val value = input.text.toString().trim().replace(',', '.')
                if (value.toDoubleOrNull() == null) {
                    Toast.makeText(
                        this,
                        getString(R.string.settings_invalid_number),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    onSave(value)
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun notificationsGranted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

    private fun notificationsEnabled(): Boolean =
        getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() ?: true

    private fun notificationPermissionStatus(): String =
        onOff(notificationsGranted() && notificationsEnabled())

    private fun requestOrOpenNotificationSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted()) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                REQUEST_NOTIFICATIONS
            )
        } else {
            openNotificationSettings()
        }
    }

    private fun requestOverlayPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.link_open_failed), Toast.LENGTH_SHORT).show()
        }
    }

    private fun openNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$packageName")
            )
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.link_open_failed), Toast.LENGTH_SHORT).show()
        }
    }

    private fun ignoringBatteryOptimizations(): Boolean =
        getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(packageName) ?: false

    private fun batteryOptimizationStatus(): String = onOff(ignoringBatteryOptimizations())

    private fun requestIgnoreBatteryOptimization() {
        val intent = if (ignoringBatteryOptimizations()) {
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        } else {
            Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:$packageName")
            )
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.link_open_failed), Toast.LENGTH_SHORT).show()
        }
    }

    private fun showXosDialog() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.settings_xos_title))
            .setMessage(getString(R.string.settings_xos_message))
            .setPositiveButton(getString(R.string.close), null)
            .show()
    }

    /** Честное объяснение: без root зарядку не остановить, плюс ссылки на системные страницы. */
    private fun showChargeLimitInfoDialog() {
        val builder = AlertDialog.Builder(this)
            .setTitle(getString(R.string.settings_charge_limit_info))
            .setMessage(getString(R.string.charge_limit_explanation))
            .setPositiveButton(getString(R.string.charge_limit_open_battery_settings)) { _, _ ->
                openBatterySettings()
            }
            .setNegativeButton(getString(R.string.close), null)
        if (xosChargePageAvailable()) {
            builder.setNeutralButton(getString(R.string.charge_limit_open_xos)) { _, _ ->
                openXosChargeSettings()
            }
        }
        builder.show()
    }

    private fun openBatterySettings() {
        try {
            startActivity(Intent(ACTION_POWER_USAGE_SUMMARY))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
            } catch (_: Exception) {
                Toast.makeText(this, getString(R.string.link_open_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    /** В XOS (Infinix) есть системная AI-защита зарядки с паузой на 80 %. */
    private fun xosChargePageAvailable(): Boolean =
        packageManager.resolveActivity(Intent(XOS_CHARGE_ACTION), 0) != null

    private fun openXosChargeSettings() {
        try {
            startActivity(Intent(XOS_CHARGE_ACTION))
        } catch (_: Exception) {
            openBatterySettings()
        }
    }

    private fun showApiKeyGuideDialog() {
        val provider = currentProvider()
        val guide = ApiKeyGuides.byProvider(provider.id)
        val steps = resources.getStringArray(guide.stepsRes)
        val tip = getString(guide.tipRes)
        val message = buildString {
            steps.forEachIndexed { index, step ->
                append("${index + 1}. ").append(step).append("\n")
            }
            if (tip.isNotBlank()) {
                append("\n").append(tip)
            }
        }.trim()

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.settings_key_for_provider, provider.title))
            .setMessage(message)
            .setPositiveButton(getString(R.string.open_site)) { _, _ -> openUrl(guide.url) }
            .setNeutralButton(getString(R.string.settings_all_providers)) { _, _ ->
                startActivity(Intent(this, ApiKeysHelpActivity::class.java))
            }
            .setNegativeButton(getString(R.string.close), null)
            .show()
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.link_open_failed), Toast.LENGTH_SHORT).show()
        }
    }

    private fun addSection(parent: LinearLayout, title: String) {
        parent.addView(TextView(this).apply {
            text = title
            textSize = 13f
            setTextColor(palette.textSecondary)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(4), dp(16), dp(4), dp(8))
            // Защита от наложения на узких экранах: одна строка с многоточием.
            ellipsize = TextUtils.TruncateAt.END
            maxLines = 1
            maxWidth = (resources.displayMetrics.widthPixels * 0.9f).toInt()
            includeFontPadding = false
        })
    }

    private fun createCard(): LinearLayout = Glass.card(this, palette)

    private fun addRow(
        card: LinearLayout,
        label: String,
        value: String,
        help: HelpTopic? = null,
        onClick: () -> Unit
    ): TextView {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            minimumHeight = dp(48)
            background = Glass.ripple(palette, null)
            isClickable = true
            setOnClickListener { onClick() }
        }
        if (help != null) row.attachHelp(label, help)

        val labelView = TextView(this).apply {
            text = label
            textSize = 15f
            setTextColor(palette.textPrimary)
            ellipsize = TextUtils.TruncateAt.END
            maxLines = 2
            maxWidth = (resources.displayMetrics.widthPixels * 0.45f).toInt()
            includeFontPadding = false
        }

        val valueView = TextView(this).apply {
            text = value
            textSize = 15f
            setTextColor(palette.textSecondary)
            gravity = Gravity.END
            ellipsize = TextUtils.TruncateAt.END
            maxLines = 2
            maxWidth = (resources.displayMetrics.widthPixels * 0.45f).toInt()
            includeFontPadding = false
        }

        val chevron = TextView(this).apply {
            text = "›"
            textSize = 20f
            setTextColor(palette.textSecondary)
            setPadding(dp(8), 0, 0, dp(2))
        }

        row.addView(
            labelView,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        row.addView(valueView)
        row.addView(chevron)

        card.addView(row)
        return valueView
    }

    private fun addDivider(card: LinearLayout) {
        card.addView(Glass.divider(this, palette))
    }

    private companion object {
        const val REQUEST_NOTIFICATIONS = 11
        const val UPDATE_STATUS_INTERVAL_MS = 1_000L
        const val XOS_CHARGE_ACTION = "com.transsion.batterylab.AI_CHARGING"
        const val ACTION_POWER_USAGE_SUMMARY = "android.intent.action.POWER_USAGE_SUMMARY"
    }
}
