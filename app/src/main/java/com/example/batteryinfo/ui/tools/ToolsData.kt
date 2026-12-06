package com.example.batteryinfo.ui.tools

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.batteryinfo.BuildConfig
import com.example.batteryinfo.R
import com.example.batteryinfo.data.BatteryHistory
import com.example.batteryinfo.update.ApkFileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

// ---------------------------------------------------------------- CSV

fun ToolsActivity.exportBatteryCsv() {
    val samples = BatteryHistory.load(this)
    if (samples.isEmpty()) {
        Toast.makeText(this, getString(R.string.export_empty), Toast.LENGTH_SHORT).show()
        return
    }
    val file = File(cacheDir, "battery_history.csv")
    file.writeText(buildString {
        append("timestamp,level,temperature_c,voltage_mv\n")
        samples.forEach { sample ->
            append("${sample.time},${sample.level},${sample.temperature},${sample.voltage}\n")
        }
    })
    shareFile(file, "text/csv")
}

fun ToolsActivity.shareFile(file: File, mime: String) {
    val uri = Uri.parse("content://${ApkFileProvider.AUTHORITY}/${file.name}")
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    startActivity(Intent.createChooser(intent, getString(R.string.msg_action_share)))
}

// ---------------------------------------------------------------- резервная копия

fun ToolsActivity.createBackup() {
    try {
        val root = JSONObject()
        root.put("app", "MasterIO")
        root.put("version", BuildConfig.VERSION_NAME)
        root.put("created", System.currentTimeMillis())
        root.put("settings", prefsToJson("app_settings", setOf("ai_api_key", "github_token")))
        root.put("theme", prefsToJson("battery_info_settings"))
        root.put("history", historyToJson())

        val file = File(cacheDir, "masterio-backup.json")
        file.writeText(root.toString())
        shareFile(file, "application/json")
    } catch (_: Exception) {
        Toast.makeText(this, getString(R.string.backup_error), Toast.LENGTH_SHORT).show()
    }
}

private fun ToolsActivity.prefsToJson(name: String, exclude: Set<String> = emptySet()): JSONObject {
    val prefs = getSharedPreferences(name, Context.MODE_PRIVATE)
    return JSONObject().apply {
        prefs.all.forEach { (key, value) ->
            if (key !in exclude && value != null) {
                put(key, JSONObject.wrap(value))
            }
        }
    }
}

private fun ToolsActivity.historyToJson(): JSONArray {
    val array = JSONArray()
    BatteryHistory.load(this).forEach { sample ->
        array.put(JSONObject().apply {
            put("t", sample.time)
            put("l", sample.level)
            put("temp", sample.temperature.toDouble())
            put("v", sample.voltage)
        })
    }
    return array
}

fun ToolsActivity.pickBackup() {
    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = "application/json"
    }
    startActivityForResult(intent, ToolsActivity.REQUEST_RESTORE)
}

fun ToolsActivity.restoreBackup(uri: Uri?) {
    if (uri == null) return
    try {
        val text = contentResolver.openInputStream(uri)
            ?.bufferedReader()
            ?.use { it.readText() } ?: return
        val root = JSONObject(text)

        restorePrefs(
            "app_settings",
            root.optJSONObject("settings"),
            protect = setOf("ai_api_key", "github_token")
        )
        restorePrefs("battery_info_settings", root.optJSONObject("theme"))
        root.optJSONArray("history")?.let { array ->
            getSharedPreferences("battery_history", Context.MODE_PRIVATE)
                .edit()
                .putString("samples", array.toString())
                .apply()
        }

        Toast.makeText(this, getString(R.string.restore_done), Toast.LENGTH_SHORT).show()
        showHub()
    } catch (_: Exception) {
        Toast.makeText(this, getString(R.string.restore_error), Toast.LENGTH_SHORT).show()
    }
}

private fun ToolsActivity.restorePrefs(
    name: String,
    data: JSONObject?,
    protect: Set<String> = emptySet()
) {
    if (data == null) return
    val editor = getSharedPreferences(name, Context.MODE_PRIVATE).edit()
    val keys = data.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        if (key in protect) continue
        when (val value = data.opt(key)) {
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
            is Double -> editor.putFloat(key, value.toFloat())
            else -> editor.putString(key, value?.toString() ?: "")
        }
    }
    editor.apply()
}
