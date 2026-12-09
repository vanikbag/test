package com.example.batteryinfo.ui.tools

import android.graphics.Typeface
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.example.batteryinfo.R
import com.example.batteryinfo.ui.BaseActivity
import com.example.batteryinfo.ui.help.HelpTopic
import com.example.batteryinfo.ui.help.attachHelp
import com.example.batteryinfo.ui.theme.AppPalette
import com.example.batteryinfo.ui.theme.Glass
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.appPalette
import com.example.batteryinfo.ui.theme.dp
import com.example.batteryinfo.ui.theme.matchWrap
import com.example.batteryinfo.ui.theme.maxContentWidth

/**
 * Хаб дополнительных инструментов. Каждый инструмент открывается
 * внутри этого же экрана, поэтому навигация и ресурсы общие.
 */
class ToolsActivity : BaseActivity() {

    lateinit var palette: AppPalette
        private set

    private var cleanup: (() -> Unit)? = null
    private var mode = MODE_HUB
    private var activeGroup: String? = null
    private var openedWithGroup = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = ThemeHelper.applyTheme(this)
        super.onCreate(savedInstanceState)
        palette = appPalette(isDark)
        actionBar?.setDisplayHomeAsUpEnabled(true)

        val group = intent.getStringExtra(EXTRA_GROUP)
        if (group != null) {
            openedWithGroup = true
            showGroup(group)
            intent.getStringExtra(EXTRA_TOOL)?.let { openTool(it) }
        } else {
            showHub()
        }
    }

    /** Открывает конкретный инструмент по id (быстрые кнопки на главном экране). */
    private fun openTool(id: String) {
        when (id) {
            TOOL_COMPASS -> showCompass()
            TOOL_FLASHLIGHT -> showFlashlight()
            TOOL_CHARGE_ALARM -> showChargeAlarm()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            handleBack()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        handleBack()
    }

    private fun handleBack() {
        when (mode) {
            MODE_TOOL -> {
                val group = activeGroup
                if (group != null) showGroup(group) else showHub()
            }
            MODE_GROUP -> if (openedWithGroup) finish() else showHub()
            else -> finish()
        }
    }

    override fun onDestroy() {
        cleanup?.invoke()
        cleanup = null
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val granted = grantResults.isNotEmpty() &&
                grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED
        when (requestCode) {
            REQUEST_STEPS -> if (granted) showSteps()
            REQUEST_MIC -> if (granted) showVoiceRecorder()
            REQUEST_LOCATION -> if (granted) showWeather()
            REQUEST_CAMERA -> {
                if (granted) {
                    showFlashlight()
                } else {
                    Toast.makeText(
                        this,
                        getString(R.string.flashlight_permission),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_RESTORE && resultCode == RESULT_OK) {
            restoreBackup(data?.data)
        }
    }

    fun showHub() {
        cleanup?.invoke()
        cleanup = null
        mode = MODE_HUB
        activeGroup = null
        actionBar?.title = getString(R.string.tools_title)

        val content = content()
        groups().forEach { group ->
            content.addView(sectionTitle(group.title))
            content.addView(groupCard(group), matchWrap(bottom = 8))
        }
        setContentView(scroll(content))
    }

    fun showGroup(id: String) {
        cleanup?.invoke()
        cleanup = null
        mode = MODE_GROUP
        activeGroup = id

        val group = groups().firstOrNull { it.id == id } ?: groups().first()
        actionBar?.title = group.title
        val content = content()
        content.addView(sectionTitle(group.title))
        content.addView(groupCard(group), matchWrap(bottom = 8))
        setContentView(scroll(content))
    }

    private fun groupCard(group: ToolGroup): LinearLayout {
        val card = card()
        group.items.forEachIndexed { index, tool ->
            if (index > 0) card.addView(divider())
            card.addView(row(tool.title, tool.open, tool.help))
        }
        return card
    }

    data class ToolItem(
        val title: String,
        val help: HelpTopic?,
        val open: () -> Unit
    )

    data class ToolGroup(
        val id: String,
        val title: String,
        val items: List<ToolItem>
    )

    private fun groups(): List<ToolGroup> = listOf(
        ToolGroup(
            "device",
            getString(R.string.tools_group_device),
            listOf(
                ToolItem(
                    getString(R.string.tool_device_info),
                    HelpTopic.DEVICE_INFO
                ) { showDeviceInfo() },
                ToolItem(getString(R.string.tool_sensors), HelpTopic.SENSORS) { showSensors() },
                ToolItem(
                    getString(R.string.tool_hardware),
                    HelpTopic.HARDWARE
                ) { showHardwareTest() },
                ToolItem(getString(R.string.tool_compass), HelpTopic.COMPASS) { showCompass() },
                ToolItem(getString(R.string.tool_level), HelpTopic.LEVEL_TOOL) { showLevel() },
                ToolItem(getString(R.string.tool_steps), HelpTopic.STEPS) { showSteps() }
            )
        ),
        ToolGroup(
            "utility",
            getString(R.string.tools_group_utility),
            listOf(
                ToolItem(
                    getString(R.string.tool_password),
                    HelpTopic.PASSWORD
                ) { showPasswordGenerator() },
                ToolItem(getString(R.string.tool_notes), HelpTopic.NOTES) { showNotes() },
                ToolItem(
                    getString(R.string.tool_calculator),
                    HelpTopic.CALCULATOR
                ) { showCalculator() },
                ToolItem(
                    getString(R.string.tool_shopping),
                    HelpTopic.SHOPPING
                ) { showShoppingList() },
                ToolItem(
                    getString(R.string.tool_flashlight),
                    HelpTopic.FLASHLIGHT
                ) { showFlashlight() },
                ToolItem(
                    getString(R.string.tool_charge_alarm),
                    HelpTopic.CHARGE_ALARM
                ) { showChargeAlarm() }
            )
        ),
        ToolGroup(
            "network",
            getString(R.string.tools_group_network),
            listOf(
                ToolItem(getString(R.string.tool_network), HelpTopic.NETWORK) { showNetwork() },
                ToolItem(getString(R.string.tool_weather), HelpTopic.WEATHER) { showWeather() }
            )
        ),
        ToolGroup(
            "media",
            getString(R.string.tools_group_media),
            listOf(
                ToolItem(
                    getString(R.string.tool_recorder),
                    HelpTopic.RECORDER
                ) { showVoiceRecorder() },
                ToolItem(
                    getString(R.string.tool_stopwatch),
                    HelpTopic.STOPWATCH
                ) { showStopwatch() },
                ToolItem(
                    getString(R.string.tool_breathing),
                    HelpTopic.BREATHING
                ) { showBreathing() }
            )
        ),
        ToolGroup(
            "data",
            getString(R.string.tools_group_data),
            listOf(
                ToolItem(
                    getString(R.string.tool_export_csv),
                    HelpTopic.EXPORT_CSV
                ) { exportBatteryCsv() },
                ToolItem(getString(R.string.tool_backup), HelpTopic.BACKUP) { createBackup() },
                ToolItem(getString(R.string.tool_restore), HelpTopic.RESTORE) { pickBackup() }
            )
        )
    )

    fun open(title: String, view: View, onCleanup: (() -> Unit)? = null) {
        cleanup?.invoke()
        cleanup = onCleanup
        mode = MODE_TOOL
        actionBar?.title = title
        setContentView(scroll(view))
    }

    fun openRaw(title: String, view: View, onCleanup: (() -> Unit)? = null) {
        cleanup?.invoke()
        cleanup = onCleanup
        mode = MODE_TOOL
        actionBar?.title = title
        setContentView(view)
    }

    private fun scroll(view: View): ScrollView {
        val container = FrameLayout(this).apply {
            addView(
                view,
                FrameLayout.LayoutParams(
                    maxContentWidth(),
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER_HORIZONTAL
                )
            )
        }
        return ScrollView(this).apply {
            addView(container)
        }
    }

    fun content(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(24))
    }

    fun card(): LinearLayout = Glass.card(this, palette)

    fun sectionTitle(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 13f
        setTextColor(palette.textSecondary)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setPadding(dp(4), dp(16), dp(4), dp(8))
    }

    fun row(label: String, onClick: () -> Unit, help: HelpTopic? = null): LinearLayout {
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
        row.addView(TextView(this).apply {
            text = label
            textSize = 15f
            setTextColor(palette.textPrimary)
            ellipsize = TextUtils.TruncateAt.END
            maxLines = 2
            maxWidth = (resources.displayMetrics.widthPixels * 0.45f).toInt()
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        row.addView(TextView(this).apply {
            text = "›"
            textSize = 20f
            setTextColor(palette.textSecondary)
            setPadding(dp(8), 0, 0, dp(2))
        })
        return row
    }

    fun divider(): View = Glass.divider(this, palette)

    fun body(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 14f
        setTextColor(palette.textPrimary)
        setPadding(0, dp(4), 0, dp(4))
    }

    fun infoRow(label: String, value: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(12))
        minimumHeight = dp(48)
        addView(TextView(context).apply {
            text = label
            textSize = 14f
            setTextColor(palette.textSecondary)
            ellipsize = TextUtils.TruncateAt.END
            maxLines = 2
            maxWidth = (resources.displayMetrics.widthPixels * 0.45f).toInt()
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        addView(TextView(context).apply {
            text = value
            textSize = 14f
            setTextColor(palette.textPrimary)
            gravity = Gravity.END
            ellipsize = TextUtils.TruncateAt.END
            maxLines = 2
            maxWidth = (resources.displayMetrics.widthPixels * 0.45f).toInt()
            includeFontPadding = false
        })
    }

    fun actionButton(text: String, onClick: () -> Unit): Button =
        Glass.accentButton(this, palette, text, onClick)

    companion object {
        const val EXTRA_GROUP = "group"
        const val EXTRA_TOOL = "tool"
        const val TOOL_COMPASS = "compass"
        const val TOOL_FLASHLIGHT = "flashlight"
        const val TOOL_CHARGE_ALARM = "charge_alarm"
        const val REQUEST_STEPS = 20
        const val REQUEST_MIC = 21
        const val REQUEST_RESTORE = 22
        const val REQUEST_LOCATION = 23
        const val REQUEST_CAMERA = 24

        private const val MODE_HUB = 0
        private const val MODE_GROUP = 1
        private const val MODE_TOOL = 2
    }
}
