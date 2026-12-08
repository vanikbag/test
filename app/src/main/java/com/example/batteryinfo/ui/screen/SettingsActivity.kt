package com.example.batteryinfo.ui.screen

import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.MenuItem
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.example.batteryinfo.BuildConfig
import com.example.batteryinfo.R
import com.example.batteryinfo.ai.AiProviders
import com.example.batteryinfo.ai.ApiKeyGuides
import com.example.batteryinfo.ai.ChatClient
import com.example.batteryinfo.alerts.WifiMonitor
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.ui.BaseActivity
import com.example.batteryinfo.ui.WhatsNew
import com.example.batteryinfo.ui.theme.AppPalette
import com.example.batteryinfo.ui.theme.LanguagePrefs
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.ThemePrefs
import com.example.batteryinfo.ui.theme.appPalette
import com.example.batteryinfo.update.UpdateChecker

class SettingsActivity : BaseActivity() {

    private lateinit var palette: AppPalette
    private lateinit var themeValue: TextView
    private lateinit var providerValue: TextView
    private lateinit var modelValue: TextView
    private lateinit var apiGuideValue: TextView
    private lateinit var apiKeyField: EditText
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
        if (::apiKeyField.isInitialized) {
            AppSettings.setApiKey(this, apiKeyField.text.toString().trim())
        }
        super.onPause()
    }

    private fun buildUi() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(24))
        }

        addSection(content, getString(R.string.section_appearance))
        val themeCard = createCard()
        themeValue = addRow(
            themeCard,
            getString(R.string.settings_theme),
            themeLabel(ThemePrefs.getThemeMode(this))
        ) {
            showThemeDialog()
        }
        if (ThemePrefs.getThemeMode(this) == ThemePrefs.THEME_SCHEDULE) {
            addDivider(themeCard)
            addRow(themeCard, getString(R.string.settings_schedule), scheduleLabel()) {
                showScheduleDialog()
            }
        }
        addDivider(themeCard)
        addRow(
            themeCard,
            getString(R.string.settings_theme_by_charge),
            onOff(AppSettings.themeByCharge(this))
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
            LanguagePrefs.label(LanguagePrefs.get(this))
        ) {
            showLanguageDialog()
        }
        content.addView(languageCard, matchWrap(bottom = 8))

        addSection(content, getString(R.string.section_updates))
        val updateCard = createCard()
        addRow(
            updateCard,
            getString(R.string.settings_check_updates),
            getString(R.string.version_label, BuildConfig.VERSION_NAME)
        ) {
            UpdateChecker.check(this, silentIfUpToDate = false, force = true)
        }
        addDivider(updateCard)
        addRow(
            updateCard,
            getString(R.string.settings_beta_updates),
            onOff(AppSettings.betaUpdatesEnabled(this))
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
            getString(R.string.settings_whats_new),
            getString(R.string.settings_latest_updates)
        ) {
            WhatsNew.show(this)
        }
        content.addView(updateCard, matchWrap(bottom = 8))

        addSection(content, getString(R.string.section_notifications))
        val notificationsCard = createCard()
        addRow(
            notificationsCard,
            getString(R.string.settings_notifications),
            onOff(AppSettings.notificationsEnabled(this))
        ) {
            AppSettings.setNotificationsEnabled(this, !AppSettings.notificationsEnabled(this))
            recreate()
        }
        addDivider(notificationsCard)
        addRow(
            notificationsCard,
            getString(R.string.settings_low_level),
            getString(R.string.value_percent, AppSettings.lowBatteryLevel(this))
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
            getString(R.string.value_celsius, AppSettings.highTemperature(this))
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
            onOff(AppSettings.chargeRemindersEnabled(this))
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
            onOff(AppSettings.wifiMonitorEnabled(this))
        ) {
            val enabled = !AppSettings.wifiMonitorEnabled(this)
            AppSettings.setWifiMonitorEnabled(this, enabled)
            if (enabled) WifiMonitor.start(this) else WifiMonitor.stop()
            recreate()
        }
        addRow(
            notificationsCard,
            getString(R.string.night_charge_enabled),
            onOff(AppSettings.nightChargeEnabled(this))
        ) {
            AppSettings.setNightChargeUser(this, !AppSettings.nightChargeUser(this))
            recreate()
        }
        addRow(
            notificationsCard,
            getString(R.string.night_charge_limit),
            getString(R.string.value_percent, AppSettings.nightChargeLimit(this))
        ) {
            showNumberDialog(
                getString(R.string.night_charge_limit),
                AppSettings.nightChargeLimit(this).toString()
            ) { value ->
                AppSettings.setNightChargeLimit(this, value.toInt())
                recreate()
            }
        }
        addRow(
            notificationsCard,
            getString(R.string.night_start),
            AppSettings.nightStart(this)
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
        addRow(
            notificationsCard,
            getString(R.string.night_end),
            AppSettings.nightEnd(this)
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
        content.addView(notificationsCard, matchWrap(bottom = 8))

        addSection(content, getString(R.string.section_ai))
        val aiCard = createCard()
        providerValue = addRow(aiCard, getString(R.string.settings_provider), currentProvider().title) {
            showProviderDialog()
        }
        addDivider(aiCard)
        modelValue = addRow(aiCard, getString(R.string.settings_model), currentModel()) {
            showModelDialog()
        }
        addDivider(aiCard)

        apiKeyField = EditText(this).apply {
            hint = getString(R.string.settings_api_key_hint)
            textSize = 15f
            setText(AppSettings.apiKey(this@SettingsActivity))
            setTextColor(palette.textPrimary)
            setHintTextColor(palette.textSecondary)
            background = rounded(palette.background, 12)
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
        val checkButton = Button(this).apply {
            text = getString(R.string.settings_check_key)
            textSize = 14f
            setTextColor(0xFFFFFFFF.toInt())
            backgroundTintList = ColorStateList.valueOf(palette.accent)
            setOnClickListener { checkApiKey() }
        }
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
            currentProvider().title
        ) {
            showApiKeyGuideDialog()
        }
        addDivider(aiCard)
        addRow(
            aiCard,
            getString(R.string.settings_api_help),
            getString(R.string.settings_all_providers)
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

        setContentView(ScrollView(this).apply {
            setBackgroundColor(palette.background)
            addView(content)
        })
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
        })
    }

    private fun createCard(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(16).toFloat()
            setColor(palette.surface)
        }
        elevation = dp(2).toFloat()
        clipToOutline = true
    }

    private fun addRow(
        card: LinearLayout,
        label: String,
        value: String,
        onClick: () -> Unit
    ): TextView {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = RippleDrawable(ColorStateList.valueOf(palette.divider), null, null)
            isClickable = true
            setOnClickListener { onClick() }
        }

        val labelView = TextView(this).apply {
            text = label
            textSize = 15f
            setTextColor(palette.textPrimary)
        }

        val valueView = TextView(this).apply {
            text = value
            textSize = 15f
            setTextColor(palette.textSecondary)
            gravity = Gravity.END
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
        card.addView(android.view.View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
            )
            setBackgroundColor(palette.divider)
        })
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radius).toFloat()
            setColor(color)
        }

    private fun matchWrap(bottom: Int = 0): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(bottom)
        }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()
}
