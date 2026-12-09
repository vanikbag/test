package com.example.batteryinfo.ui.tools

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.LinearLayout
import android.widget.TextView
import com.example.batteryinfo.R
import com.example.batteryinfo.ui.theme.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun ToolsActivity.showDeviceInfo() {
    val root = content()
    val card = card()
    val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memory = ActivityManager.MemoryInfo().also { activityManager.getMemoryInfo(it) }
    val stat = StatFs(filesDir.path)
    val storageTotal = stat.blockCountLong * stat.blockSizeLong
    val storageFree = stat.availableBlocksLong * stat.blockSizeLong

    val rows = listOf(
        getString(R.string.device_model) to "${Build.MANUFACTURER} ${Build.MODEL}",
        getString(R.string.device_android) to
                "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
        getString(R.string.device_cpu) to
                "${Build.SUPPORTED_ABIS.firstOrNull() ?: "?"} · " +
                "${Runtime.getRuntime().availableProcessors()} cores",
        getString(R.string.device_ram) to
                "${formatBytes(memory.totalMem - memory.availMem)} / ${formatBytes(memory.totalMem)}",
        getString(R.string.device_storage) to
                "${formatBytes(storageTotal - storageFree)} / ${formatBytes(storageTotal)}"
    )
    rows.forEachIndexed { index, pair ->
        if (index > 0) card.addView(divider())
        card.addView(infoRow(pair.first, pair.second))
    }
    root.addView(card)
    open(getString(R.string.tool_device_info), root)
}

private fun formatBytes(bytes: Long): String {
    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
    return if (gb >= 1) {
        String.format(Locale.US, "%.1f GB", gb)
    } else {
        String.format(Locale.US, "%.0f MB", bytes / (1024.0 * 1024.0))
    }
}

fun ToolsActivity.showSensors() {
    val sensorManager = getSystemService(SensorManager::class.java)
    val root = content()
    if (sensorManager == null) {
        root.addView(body(getString(R.string.sensors_unavailable)))
        open(getString(R.string.tool_sensors), root)
        return
    }

    val sensors = sensorManager.getSensorList(Sensor.TYPE_ALL)
        .distinctBy { it.type }
        .take(20)
    val valueViews = LinkedHashMap<Int, TextView>()
    val card = card()

    sensors.forEachIndexed { index, sensor ->
        if (index > 0) card.addView(divider())
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        row.addView(TextView(this).apply {
            text = sensor.name
            textSize = 14f
            setTextColor(palette.textPrimary)
        })
        val value = TextView(this).apply {
            text = "…"
            textSize = 13f
            setTextColor(palette.textSecondary)
        }
        row.addView(value)
        valueViews[sensor.type] = value
        card.addView(row)
    }
    root.addView(card)

    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            valueViews[event.sensor.type]?.text = event.values.joinToString(" · ") {
                String.format(Locale.US, "%.2f", it)
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }
    sensors.forEach { sensor ->
        try {
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        } catch (_: Exception) {
        }
    }

    open(getString(R.string.tool_sensors), root) {
        sensorManager.unregisterListener(listener)
    }
}

fun ToolsActivity.showHardwareTest() {
    val root = content()
    root.addView(sectionTitle(getString(R.string.tool_hardware)))

    // Карточка в стиле остальных экранов: строки с шевроном вместо широких кнопок.
    val card = card()
    card.addView(row(getString(R.string.test_vibration), onClick = { testVibration() }))
    card.addView(divider())
    card.addView(row(getString(R.string.test_sound), onClick = { testSound() }))
    card.addView(divider())
    card.addView(row(getString(R.string.test_screen), onClick = { testScreen() }))
    root.addView(card)

    open(getString(R.string.tool_hardware), root)
}

@Suppress("DEPRECATION")
private fun ToolsActivity.testVibration() {
    val vibrator = getSystemService(Vibrator::class.java) ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(
            VibrationEffect.createOneShot(600, VibrationEffect.DEFAULT_AMPLITUDE)
        )
    } else {
        vibrator.vibrate(600)
    }
}

private fun ToolsActivity.testSound() {
    val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 90)
    tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 700)
    Handler(Looper.getMainLooper()).postDelayed({ tone.release() }, 900)
}

private fun ToolsActivity.testScreen() {
    val colors = intArrayOf(Color.RED, Color.GREEN, Color.BLUE, Color.WHITE, Color.BLACK)
    var index = 0
    val hint = TextView(this).apply {
        text = getString(R.string.test_screen_hint)
        textSize = 14f
        setTextColor(Color.WHITE)
    }
    val view = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = android.view.Gravity.CENTER
        setBackgroundColor(colors[0])
        addView(hint)
        isClickable = true
        setOnClickListener {
            index = (index + 1) % colors.size
            setBackgroundColor(colors[index])
            hint.setTextColor(if (colors[index] == Color.WHITE) Color.BLACK else Color.WHITE)
        }
    }
    openRaw(getString(R.string.tool_hardware), view)
}

fun ToolsActivity.showCompass() {
    val root = content()
    val compass = CompassView(this)
    compass.setPalette(palette)
    root.addView(compass, LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        dp(360)
    ))

    val sensorManager = getSystemService(SensorManager::class.java)
    val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    if (sensorManager == null || sensor == null) {
        root.addView(body(getString(R.string.sensor_unavailable)))
        open(getString(R.string.tool_compass), root)
        return
    }

    val listener = object : SensorEventListener {
        private val rotation = FloatArray(9)
        private val orientation = FloatArray(3)

        override fun onSensorChanged(event: SensorEvent) {
            SensorManager.getRotationMatrixFromVector(rotation, event.values)
            SensorManager.getOrientation(rotation, orientation)
            val degrees = (Math.toDegrees(orientation[0].toDouble()).toFloat() + 360f) % 360f
            compass.setAzimuth(degrees)
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }
    sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)

    open(getString(R.string.tool_compass), root) {
        sensorManager.unregisterListener(listener)
    }
}

fun ToolsActivity.showLevel() {
    val root = content()
    val levelView = LevelView(this)
    levelView.setPalette(palette)
    root.addView(levelView, LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        dp(360)
    ))

    val sensorManager = getSystemService(SensorManager::class.java)
    val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    if (sensorManager == null || sensor == null) {
        root.addView(body(getString(R.string.sensor_unavailable)))
        open(getString(R.string.tool_level), root)
        return
    }

    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            levelView.setTilt(event.values[0], event.values[1])
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }
    sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)

    open(getString(R.string.tool_level), root) {
        sensorManager.unregisterListener(listener)
    }
}

fun ToolsActivity.showSteps() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
        checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        requestPermissions(
            arrayOf(Manifest.permission.ACTIVITY_RECOGNITION),
            ToolsActivity.REQUEST_STEPS
        )
        return
    }

    val sensorManager = getSystemService(SensorManager::class.java)
    val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    val root = content()
    if (sensorManager == null || sensor == null) {
        root.addView(body(getString(R.string.steps_unavailable)))
        open(getString(R.string.tool_steps), root)
        return
    }

    val valueView = TextView(this).apply {
        text = "0"
        textSize = 48f
        setTextColor(palette.textPrimary)
    }
    root.addView(valueView)
    root.addView(body(getString(R.string.steps_note)))

    val prefs = getSharedPreferences("steps", Context.MODE_PRIVATE)
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    if (prefs.getString("day", "") != today) {
        prefs.edit()
            .putString("day", today)
            .putFloat("base", -1f)
            .putInt("step_count_today", 0)
            .apply()
    }

    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val total = event.values[0]
            var base = prefs.getFloat("base", -1f)
            if (base < 0f || total < base) {
                base = total
                prefs.edit().putFloat("base", base).apply()
            }
            val steps = (total - base).toInt()
            // Тем же ключом пользуется дашборд (BatteryScreen.getStepCount).
            prefs.edit().putInt("step_count_today", steps).apply()
            valueView.text = steps.toString()
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }
    sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)

    open(getString(R.string.tool_steps), root) {
        sensorManager.unregisterListener(listener)
    }
}
