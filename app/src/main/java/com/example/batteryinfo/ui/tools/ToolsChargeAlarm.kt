package com.example.batteryinfo.ui.tools

import android.text.InputType
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.example.batteryinfo.R
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.ui.theme.dp

// ---------------------------------------------------------------- будильник заряда

fun ToolsActivity.showChargeAlarm() {
    val root = content()
    val status = TextView(this).apply {
        textSize = 15f
        setTextColor(palette.textSecondary)
        setPadding(0, dp(4), 0, dp(8))
    }

    fun refresh() {
        status.text = if (AppSettings.chargeAlarmEnabled(this)) {
            getString(R.string.charge_alarm_on, AppSettings.chargeAlarmLevel(this))
        } else {
            getString(R.string.charge_alarm_off)
        }
    }

    val initialLevel = AppSettings.chargeAlarmLevel(this)
    val input = EditText(this).apply {
        inputType = InputType.TYPE_CLASS_NUMBER
        setText(initialLevel.toString())
        setTextColor(palette.textPrimary)
        setHintTextColor(palette.textSecondary)
        hint = getString(R.string.charge_alarm_target)
    }

    root.addView(body(getString(R.string.charge_alarm_target)))
    root.addView(input)
    root.addView(actionButton(getString(R.string.charge_alarm_enable)) {
        val value = input.text.toString().trim().toIntOrNull()
        if (value == null || value !in 1..100) {
            Toast.makeText(
                this,
                getString(R.string.settings_invalid_number),
                Toast.LENGTH_SHORT
            ).show()
        } else {
            AppSettings.setChargeAlarmLevel(this, value)
            AppSettings.setChargeAlarmEnabled(this, true)
            refresh()
        }
    })
    root.addView(actionButton(getString(R.string.charge_alarm_disable)) {
        AppSettings.setChargeAlarmEnabled(this, false)
        refresh()
    })
    root.addView(status)

    refresh()
    open(getString(R.string.tool_charge_alarm), root)
}
