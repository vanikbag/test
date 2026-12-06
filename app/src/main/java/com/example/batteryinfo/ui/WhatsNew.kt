package com.example.batteryinfo.ui

import android.app.Activity
import android.app.AlertDialog
import android.widget.ScrollView
import android.widget.TextView
import com.example.batteryinfo.data.Changelog

object WhatsNew {

    fun show(
        activity: Activity,
        entries: List<Changelog.Entry> = Changelog.latest(3),
        onDismiss: (() -> Unit)? = null
    ) {
        if (entries.isEmpty()) {
            onDismiss?.invoke()
            return
        }

        val padding = (16 * activity.resources.displayMetrics.density).toInt()
        val text = TextView(activity).apply {
            text = Changelog.format(entries)
            textSize = 14f
            setPadding(padding, padding / 2, padding, 0)
        }
        val scroll = ScrollView(activity).apply {
            addView(text)
            setPadding(0, 0, 0, padding / 2)
        }

        AlertDialog.Builder(activity)
            .setTitle("Что нового")
            .setView(scroll)
            .setPositiveButton("Понятно") { _, _ -> onDismiss?.invoke() }
            .setOnCancelListener { onDismiss?.invoke() }
            .show()
    }
}
