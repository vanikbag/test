package com.example.batteryinfo.ui.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View

class BatteryGaugeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var level: Int = 0
        set(value) {
            field = value.coerceIn(0, 100)
            invalidate()
        }

    var statusText: String = ""
        set(value) {
            field = value
            invalidate()
        }

    var accentColor: Int = Color.GREEN
        set(value) {
            field = value
            invalidate()
        }

    var trackColor: Int = Color.LTGRAY
        set(value) {
            field = value
            invalidate()
        }

    /** Ширина основной дуги в dp; свечение рисуется на 8dp толще. */
    var trackWidthDp: Float = 14f
        set(value) {
            field = value
            invalidate()
        }

    /** Цвет мягкого свечения под дугой уровня; прозрачный отключает свечение. */
    var glowColor: Int = Color.TRANSPARENT
        set(value) {
            field = value
            invalidate()
        }

    var textColor: Int = Color.BLACK
        set(value) {
            field = value
            invalidate()
        }

    var subtitleColor: Int = Color.GRAY
        set(value) {
            field = value
            invalidate()
        }

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val levelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val stroke = toPx(trackWidthDp)
        arcPaint.strokeWidth = stroke

        val inset = stroke / 2f + toPx(4f)
        val rect = RectF(inset, inset, width - inset, height - inset)

        arcPaint.color = trackColor
        canvas.drawArc(rect, START_ANGLE, SWEEP_ANGLE, false, arcPaint)

        val sweep = SWEEP_ANGLE * level / 100f
        if (Color.alpha(glowColor) != 0) {
            arcPaint.strokeWidth = stroke + toPx(8f)
            arcPaint.color = withAlpha(glowColor, 60)
            canvas.drawArc(rect, START_ANGLE, sweep, false, arcPaint)
            arcPaint.strokeWidth = stroke
        }

        arcPaint.color = accentColor
        canvas.drawArc(rect, START_ANGLE, sweep, false, arcPaint)

        val size = minOf(width, height).toFloat()

        levelPaint.color = textColor
        levelPaint.textSize = size * 0.22f
        val levelY = height / 2f - (levelPaint.descent() + levelPaint.ascent()) / 2f
        canvas.drawText("$level%", width / 2f, levelY, levelPaint)

        statusPaint.color = subtitleColor
        statusPaint.textSize = size * 0.062f
        canvas.drawText(statusText, width / 2f, height / 2f + size * 0.16f, statusPaint)
    }

    private fun toPx(value: Float): Float = value * resources.displayMetrics.density

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

    companion object {
        private const val START_ANGLE = 135f
        private const val SWEEP_ANGLE = 270f
    }
}
