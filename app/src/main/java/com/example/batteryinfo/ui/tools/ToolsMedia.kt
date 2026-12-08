package com.example.batteryinfo.ui.tools

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.drawable.GradientDrawable
import android.media.MediaRecorder
import android.os.Build
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.example.batteryinfo.R
import com.example.batteryinfo.ui.theme.dp
import java.io.File
import java.util.Locale

// ---------------------------------------------------------------- диктофон

@Suppress("DEPRECATION")
fun ToolsActivity.showVoiceRecorder() {
    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), ToolsActivity.REQUEST_MIC)
        return
    }

    val root = content()
    val status = TextView(this).apply {
        text = getString(R.string.recorder_ready)
        textSize = 15f
        setTextColor(palette.textPrimary)
    }

    var recorder: MediaRecorder? = null
    var outputFile: File? = null
    var button: android.widget.Button? = null

    button = actionButton(getString(R.string.recorder_start)) {
        if (recorder == null) {
            try {
                val output = File(cacheDir, "recording.m4a")
                val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(this)
                } else {
                    MediaRecorder()
                }
                mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
                mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                mediaRecorder.setOutputFile(output.absolutePath)
                mediaRecorder.prepare()
                mediaRecorder.start()
                recorder = mediaRecorder
                outputFile = output
                status.text = getString(R.string.recorder_recording)
                button?.text = getString(R.string.recorder_stop)
            } catch (e: Exception) {
                status.text = e.message ?: e.javaClass.simpleName
            }
        } else {
            try {
                recorder?.stop()
            } catch (_: Exception) {
            }
            recorder?.release()
            recorder = null
            status.text = getString(R.string.recorder_saved)
            button?.text = getString(R.string.recorder_start)
            outputFile?.let { shareFile(it, "audio/mp4") }
        }
    }

    root.addView(status)
    root.addView(button)
    open(getString(R.string.tool_recorder), root) {
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        recorder?.release()
        recorder = null
    }
}

// ---------------------------------------------------------------- секундомер и таймер

fun ToolsActivity.showStopwatch() {
    val root = content()
    val display = TextView(this).apply {
        text = "00:00.0"
        textSize = 44f
        setTextColor(palette.textPrimary)
        gravity = Gravity.CENTER_HORIZONTAL
    }
    val handler = Handler(Looper.getMainLooper())
    var running = false
    var elapsed = 0L
    var startedAt = 0L

    val tick = object : Runnable {
        override fun run() {
            if (!running) return
            val total = elapsed + (SystemClock.elapsedRealtime() - startedAt)
            display.text = formatElapsed(total)
            handler.postDelayed(this, 100)
        }
    }

    root.addView(display)
    root.addView(actionButton(getString(R.string.stopwatch_start)) {
        if (running) {
            elapsed += SystemClock.elapsedRealtime() - startedAt
            running = false
            handler.removeCallbacks(tick)
        } else {
            running = true
            startedAt = SystemClock.elapsedRealtime()
            handler.post(tick)
        }
    })
    root.addView(actionButton(getString(R.string.stopwatch_reset)) {
        running = false
        elapsed = 0L
        handler.removeCallbacks(tick)
        display.text = "00:00.0"
    })

    root.addView(body(getString(R.string.timer_minutes)))
    val minutes = EditText(this).apply {
        inputType = InputType.TYPE_CLASS_NUMBER
        hint = "5"
    }
    val timerDisplay = TextView(this).apply {
        textSize = 26f
        setTextColor(palette.textPrimary)
    }
    var countDown: CountDownTimer? = null
    root.addView(minutes)
    root.addView(actionButton(getString(R.string.timer_start)) {
        val value = minutes.text.toString().toIntOrNull() ?: return@actionButton
        countDown?.cancel()
        countDown = object : CountDownTimer(value * 60_000L, 1000L) {
            override fun onTick(millis: Long) {
                timerDisplay.text = formatElapsed(millis)
            }

            override fun onFinish() {
                timerDisplay.text = getString(R.string.timer_finished)
            }
        }.start()
    })
    root.addView(timerDisplay)

    open(getString(R.string.tool_stopwatch), root) {
        handler.removeCallbacks(tick)
        countDown?.cancel()
    }
}

private fun formatElapsed(ms: Long): String {
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val tenths = (ms % 1000) / 100
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
    }
}

// ---------------------------------------------------------------- дыхание

fun ToolsActivity.showBreathing() {
    val root = content()
    val phase = TextView(this).apply {
        textSize = 24f
        setTextColor(palette.textPrimary)
        gravity = Gravity.CENTER_HORIZONTAL
    }
    val circle = View(this).apply {
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(0xFF34D399.toInt())
        }
        scaleX = 0.55f
        scaleY = 0.55f
    }
    val size = dp(180)
    root.addView(phase)
    root.addView(circle, LinearLayout.LayoutParams(size, size).apply {
        gravity = Gravity.CENTER_HORIZONTAL
        topMargin = dp(24)
    })
    root.addView(body(getString(R.string.breath_hint)))

    val handler = Handler(Looper.getMainLooper())
    val durations = intArrayOf(4, 4, 6)
    val names = intArrayOf(R.string.breath_inhale, R.string.breath_hold, R.string.breath_exhale)
    var phaseIndex = 0
    var secondsLeft = durations[0]
    var running = true

    circle.animate().scaleX(1f).scaleY(1f).setDuration(4000).start()

    val tick = object : Runnable {
        override fun run() {
            if (!running) return
            phase.text = getString(names[phaseIndex]) + " · " + secondsLeft
            if (secondsLeft <= 0) {
                phaseIndex = (phaseIndex + 1) % durations.size
                secondsLeft = durations[phaseIndex]
                when (phaseIndex) {
                    0 -> circle.animate().scaleX(1f).scaleY(1f).setDuration(4000).start()
                    2 -> circle.animate().scaleX(0.55f).scaleY(0.55f).setDuration(6000).start()
                }
            } else {
                secondsLeft--
            }
            handler.postDelayed(this, 1000)
        }
    }
    handler.post(tick)

    open(getString(R.string.tool_breathing), root) {
        running = false
        handler.removeCallbacks(tick)
        circle.animate().cancel()
    }
}
