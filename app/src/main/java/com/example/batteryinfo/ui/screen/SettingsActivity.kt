package com.example.batteryinfo.ui.screen

import android.app.Activity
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
import com.example.batteryinfo.ai.AiProviders
import com.example.batteryinfo.ai.ApiKeyGuides
import com.example.batteryinfo.ai.ChatClient
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.ui.WhatsNew
import com.example.batteryinfo.ui.theme.AppPalette
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.ThemePrefs
import com.example.batteryinfo.ui.theme.appPalette
import com.example.batteryinfo.update.UpdateChecker

class SettingsActivity : Activity() {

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

        actionBar?.title = "Настройки"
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

        addSection(content, "Оформление")
        val themeCard = createCard()
        themeValue = addRow(themeCard, "Тема", themeLabel(ThemePrefs.getThemeMode(this))) {
            showThemeDialog()
        }
        content.addView(themeCard, matchWrap(bottom = 8))

        addSection(content, "Обновления")
        val updateCard = createCard()
        addRow(updateCard, "Проверить обновления", "Версия ${BuildConfig.VERSION_NAME}") {
            UpdateChecker.check(this, silentIfUpToDate = false, force = true)
        }
        addDivider(updateCard)
        addRow(updateCard, "Что нового", "Последние обновления") {
            WhatsNew.show(this)
        }
        content.addView(updateCard, matchWrap(bottom = 8))

        addSection(content, "AI-помощник")
        val aiCard = createCard()
        providerValue = addRow(aiCard, "Провайдер", currentProvider().title) {
            showProviderDialog()
        }
        addDivider(aiCard)
        modelValue = addRow(aiCard, "Модель", currentModel()) {
            showModelDialog()
        }
        addDivider(aiCard)

        apiKeyField = EditText(this).apply {
            hint = "API ключ"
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
            text = "Проверить ключ и загрузить модели"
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
        apiGuideValue = addRow(aiCard, "Как получить ключ?", currentProvider().title) {
            showApiKeyGuideDialog()
        }
        addDivider(aiCard)
        addRow(aiCard, "Справка по API-ключам", "Все провайдеры") {
            startActivity(Intent(this, ApiKeysHelpActivity::class.java))
        }

        content.addView(aiCard, matchWrap(bottom = 8))

        content.addView(TextView(this).apply {
            text = "Ключ хранится только на этом устройстве."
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
        ThemePrefs.THEME_LIGHT -> "Светлая"
        ThemePrefs.THEME_DARK -> "Тёмная"
        else -> "Системная"
    }

    private fun showThemeDialog() {
        val values = arrayOf(ThemePrefs.THEME_SYSTEM, ThemePrefs.THEME_LIGHT, ThemePrefs.THEME_DARK)
        val labels = arrayOf("Системная", "Светлая", "Тёмная")
        val current = values.indexOf(ThemePrefs.getThemeMode(this)).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("Тема")
            .setSingleChoiceItems(labels, current) { dialog, which ->
                ThemePrefs.setThemeMode(this, values[which])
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
            .setTitle("AI-провайдер")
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
            .setTitle("Модель")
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
            Toast.makeText(this, "Сначала введите API-ключ", Toast.LENGTH_SHORT).show()
            return
        }
        val provider = currentProvider()
        Toast.makeText(this, "Проверяю ключ ${provider.title}…", Toast.LENGTH_SHORT).show()
        Thread {
            val result = ChatClient.checkApiKey(this, key)
            runOnUiThread {
                if (result.success) fetchedModels = result.models
                AlertDialog.Builder(this)
                    .setTitle("Проверка API-ключа")
                    .setMessage(result.message)
                    .setPositiveButton(android.R.string.ok, null)
                    .show()
            }
        }.start()
    }

    private fun showApiKeyGuideDialog() {
        val provider = currentProvider()
        val guide = ApiKeyGuides.byProvider(provider.id)
        val message = buildString {
            guide.steps.forEachIndexed { index, step ->
                append("${index + 1}. ").append(step).append("\n")
            }
            if (guide.tip.isNotBlank()) {
                append("\n").append(guide.tip)
            }
        }.trim()

        AlertDialog.Builder(this)
            .setTitle("Ключ ${provider.title}")
            .setMessage(message)
            .setPositiveButton("Открыть сайт") { _, _ -> openUrl(guide.url) }
            .setNeutralButton("Все провайдеры") { _, _ ->
                startActivity(Intent(this, ApiKeysHelpActivity::class.java))
            }
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(this, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show()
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
