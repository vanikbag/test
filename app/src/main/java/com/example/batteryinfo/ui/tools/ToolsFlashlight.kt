package com.example.batteryinfo.ui.tools

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.text.InputType
import android.widget.EditText
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import com.example.batteryinfo.R
import com.example.batteryinfo.ui.theme.dp
import kotlin.math.abs

// ---------------------------------------------------------------- фонарик

fun ToolsActivity.showFlashlight() {
    if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
        requestPermissions(arrayOf(Manifest.permission.CAMERA), ToolsActivity.REQUEST_CAMERA)
        return
    }

    val torch = TorchController(this)
    if (!torch.available) {
        Toast.makeText(this, getString(R.string.flashlight_unavailable), Toast.LENGTH_SHORT).show()
        return
    }

    val root = content()
    val status = TextView(this).apply {
        text = getString(R.string.flashlight_inactive)
        textSize = 15f
        setTextColor(palette.textSecondary)
        setPadding(0, dp(4), 0, dp(8))
    }

    val speedLabel = TextView(this).apply {
        textSize = 14f
        setTextColor(palette.textPrimary)
    }
    val speedBar = SeekBar(this).apply {
        max = 400
        progress = 100
    }
    fun unitMs(): Int = speedBar.progress + 100
    fun updateSpeedLabel() {
        speedLabel.text = getString(R.string.flashlight_speed, unitMs())
    }
    speedBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
            updateSpeedLabel()
        }

        override fun onStartTrackingTouch(seekBar: SeekBar?) {}

        override fun onStopTrackingTouch(seekBar: SeekBar?) {}
    })
    updateSpeedLabel()

    val text = EditText(this).apply {
        hint = getString(R.string.flashlight_morse_hint)
        setHintTextColor(palette.textSecondary)
        setTextColor(palette.textPrimary)
        inputType = InputType.TYPE_CLASS_TEXT
    }

    root.addView(status)
    root.addView(actionButton(getString(R.string.flashlight_on)) {
        torch.stopBlinking()
        torch.set(true)
        status.text = getString(R.string.flashlight_active)
    })
    root.addView(actionButton(getString(R.string.flashlight_off)) {
        torch.stop()
        status.text = getString(R.string.flashlight_inactive)
    })

    root.addView(sectionTitle(getString(R.string.flashlight_sos)))
    root.addView(actionButton(getString(R.string.flashlight_sos)) {
        torch.startSequence(morseSteps("SOS"), unitMs())
        status.text = getString(R.string.flashlight_blinking)
    })

    root.addView(sectionTitle(getString(R.string.flashlight_morse)))
    root.addView(text)
    root.addView(speedLabel)
    root.addView(speedBar)
    root.addView(actionButton(getString(R.string.flashlight_blink)) {
        val message = text.text.toString().ifBlank { "SOS" }
        torch.startSequence(morseSteps(message), unitMs())
        status.text = getString(R.string.flashlight_blinking)
    })
    root.addView(actionButton(getString(R.string.flashlight_stop)) {
        torch.stop()
        status.text = getString(R.string.flashlight_inactive)
    })

    open(getString(R.string.tool_flashlight), root) { torch.stop() }
}

private class TorchController(context: Context) {
    private val manager =
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private val cameraId: String? = run {
        val cameraManager = manager ?: return@run null
        try {
            cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Exception) {
            null
        }
    }

    @Volatile
    private var blinking = false

    @Volatile
    private var generation = 0
    private var blinkThread: Thread? = null

    val available: Boolean get() = manager != null && cameraId != null

    fun set(on: Boolean) {
        val id = cameraId ?: return
        try {
            manager?.setTorchMode(id, on)
        } catch (_: Exception) {
        }
    }

    fun stopBlinking() {
        blinking = false
        generation++
        blinkThread?.interrupt()
        blinkThread = null
    }

    fun stop() {
        stopBlinking()
        set(false)
    }

    /**
     * Последовательность мигания: положительное число — горит N единиц,
     * отрицательное — пауза N единиц.
     */
    fun startSequence(steps: List<Int>, unitMs: Int) {
        stop()
        if (steps.isEmpty()) return
        blinking = true
        val myGeneration = generation
        blinkThread = Thread {
            try {
                while (blinking) {
                    for (step in steps) {
                        if (!blinking) break
                        set(step > 0)
                        Thread.sleep(abs(step).coerceAtLeast(1) * unitMs.toLong())
                    }
                    if (blinking) Thread.sleep(3L * unitMs)
                }
            } catch (_: InterruptedException) {
            } finally {
                if (generation == myGeneration) set(false)
            }
        }.also {
            it.isDaemon = true
            it.start()
        }
    }
}

/** Текст → шаги морзянки (точка 1, тире 3, паузы). */
private fun morseSteps(text: String): List<Int> {
    val steps = mutableListOf<Int>()
    val words = text.uppercase().trim().split(' ').filter { it.isNotEmpty() }
    words.forEachIndexed { wordIndex, word ->
        if (wordIndex > 0) steps.add(-7)
        word.forEachIndexed { letterIndex, letter ->
            val code = MORSE[letter] ?: return@forEachIndexed
            if (letterIndex > 0) steps.add(-3)
            code.forEachIndexed { symbolIndex, symbol ->
                if (symbolIndex > 0) steps.add(-1)
                steps.add(if (symbol == '-') 3 else 1)
            }
        }
    }
    return steps
}

private val MORSE: Map<Char, String> = mapOf(
    'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
    'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
    'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
    'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
    'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
    'Z' to "--..",
    '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--",
    '4' to "....-", '5' to ".....", '6' to "-....", '7' to "--...",
    '8' to "---..", '9' to "----.",
    // Русские буквы (русская морзянка).
    'А' to ".-", 'Б' to "-...", 'В' to ".--", 'Г' to "--.", 'Д' to "-..",
    'Е' to ".", 'Ж' to "...-", 'З' to "--..", 'И' to "..", 'Й' to ".---",
    'К' to "-.-", 'Л' to ".-..", 'М' to "--", 'Н' to "-.", 'О' to "---",
    'П' to ".--.", 'Р' to ".-.", 'С' to "...", 'Т' to "-", 'У' to "..-",
    'Ф' to "..-.", 'Х' to "....", 'Ц' to "-.-.", 'Ч' to "---.", 'Ш' to "----",
    'Щ' to "--.-", 'Ъ' to "--.--", 'Ы' to "-.--", 'Ь' to "-..-", 'Э' to "..-..",
    'Ю' to "..--", 'Я' to ".-.-"
)
