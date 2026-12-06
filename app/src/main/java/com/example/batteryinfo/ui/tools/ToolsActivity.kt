package com.example.batteryinfo.ui.tools

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.batteryinfo.R
import com.example.batteryinfo.ui.BaseActivity
import com.example.batteryinfo.ui.theme.AppPalette
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.appPalette

/**
 * Хаб дополнительных инструментов. Каждый инструмент открывается
 * внутри этого же экрана, поэтому навигация и ресурсы общие.
 */
class ToolsActivity : BaseActivity() {

    lateinit var palette: AppPalette
        private set

    private var cleanup: (() -> Unit)? = null
    private var showingHub = true

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = ThemeHelper.applyTheme(this)
        super.onCreate(savedInstanceState)
        palette = appPalette(isDark)
        actionBar?.setDisplayHomeAsUpEnabled(true)
        showHub()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            if (showingHub) finish() else showHub()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (showingHub) {
            super.onBackPressed()
        } else {
            showHub()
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
        showingHub = true
        actionBar?.title = getString(R.string.tools_title)

        val content = content()
        toolGroups().forEach { (title, tools) ->
            content.addView(sectionTitle(title))
            val card = card()
            tools.forEachIndexed { index, tool ->
                if (index > 0) card.addView(divider())
                card.addView(row(tool.first, tool.second))
            }
            content.addView(card, matchWrap(bottom = 8))
        }

        setContentView(scroll(content))
    }

    private fun toolGroups(): List<Pair<String, List<Pair<String, () -> Unit>>>> = listOf(
        getString(R.string.tools_group_device) to listOf(
            getString(R.string.tool_device_info) to { showDeviceInfo() },
            getString(R.string.tool_sensors) to { showSensors() },
            getString(R.string.tool_hardware) to { showHardwareTest() },
            getString(R.string.tool_compass) to { showCompass() },
            getString(R.string.tool_level) to { showLevel() },
            getString(R.string.tool_steps) to { showSteps() }
        ),
        getString(R.string.tools_group_utility) to listOf(
            getString(R.string.tool_password) to { showPasswordGenerator() },
            getString(R.string.tool_notes) to { showNotes() },
            getString(R.string.tool_calculator) to { showCalculator() },
            getString(R.string.tool_shopping) to { showShoppingList() }
        ),
        getString(R.string.tools_group_network) to listOf(
            getString(R.string.tool_network) to { showNetwork() },
            getString(R.string.tool_weather) to { showWeather() }
        ),
        getString(R.string.tools_group_media) to listOf(
            getString(R.string.tool_recorder) to { showVoiceRecorder() },
            getString(R.string.tool_stopwatch) to { showStopwatch() },
            getString(R.string.tool_breathing) to { showBreathing() }
        ),
        getString(R.string.tools_group_data) to listOf(
            getString(R.string.tool_export_csv) to { exportBatteryCsv() },
            getString(R.string.tool_backup) to { createBackup() },
            getString(R.string.tool_restore) to { pickBackup() }
        )
    )

    fun open(title: String, view: View, onCleanup: (() -> Unit)? = null) {
        cleanup?.invoke()
        cleanup = onCleanup
        showingHub = false
        actionBar?.title = title
        setContentView(scroll(view))
    }

    fun openRaw(title: String, view: View, onCleanup: (() -> Unit)? = null) {
        cleanup?.invoke()
        cleanup = onCleanup
        showingHub = false
        actionBar?.title = title
        setContentView(view)
    }

    private fun scroll(view: View): ScrollView = ScrollView(this).apply {
        setBackgroundColor(palette.background)
        addView(view)
    }

    fun content(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(8), dp(16), dp(24))
    }

    fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(16).toFloat()
            setColor(palette.surface)
        }
        elevation = dp(2).toFloat()
        clipToOutline = true
    }

    fun sectionTitle(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 13f
        setTextColor(palette.textSecondary)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setPadding(dp(4), dp(16), dp(4), dp(8))
    }

    fun row(label: String, onClick: () -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = RippleDrawable(ColorStateList.valueOf(palette.divider), null, null)
            isClickable = true
            setOnClickListener { onClick() }
        }
        row.addView(TextView(this).apply {
            text = label
            textSize = 15f
            setTextColor(palette.textPrimary)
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

    fun divider(): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(1)
        )
        setBackgroundColor(palette.divider)
    }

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
        addView(TextView(context).apply {
            text = label
            textSize = 14f
            setTextColor(palette.textSecondary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        addView(TextView(context).apply {
            text = value
            textSize = 14f
            setTextColor(palette.textPrimary)
            gravity = Gravity.END
        })
    }

    fun actionButton(text: String, onClick: () -> Unit): Button = Button(this).apply {
        this.text = text
        textSize = 14f
        setTextColor(0xFFFFFFFF.toInt())
        backgroundTintList = ColorStateList.valueOf(palette.accent)
        setOnClickListener { onClick() }
    }

    fun matchWrap(bottom: Int = 0): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(bottom)
        }

    fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

    companion object {
        const val REQUEST_STEPS = 20
        const val REQUEST_MIC = 21
        const val REQUEST_RESTORE = 22
        const val REQUEST_LOCATION = 23
    }
}
