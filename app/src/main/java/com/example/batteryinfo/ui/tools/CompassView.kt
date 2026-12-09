package com.example.batteryinfo.ui.tools

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import com.example.batteryinfo.ui.theme.AppPalette

class CompassView(context: Context) : View(context) {

    private var azimuth = 0f
    private var dimColor = 0xFF9CA3AF.toInt()
    private var northColor = 0xFFEF4444.toInt()
    private var southColor = 0xFF3B82F6.toInt()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 34f
    }
    private val needle = Path()

    fun setAzimuth(value: Float) {
        azimuth = value
        invalidate()
    }

    /** Цвета из палитры: север/стрелка — danger, юг — accentAlt, шкала — textSecondary. */
    fun setPalette(palette: AppPalette) {
        dimColor = palette.textSecondary
        northColor = palette.danger
        southColor = palette.accentAlt
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = minOf(cx, cy) - 30f
        if (radius <= 0f) return

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = dimColor
        canvas.drawCircle(cx, cy, radius, paint)

        for (i in 0 until 24) {
            val angle = Math.toRadians(i * 15.0)
            val long = i % 6 == 0
            val inner = radius - if (long) 22f else 10f
            val x1 = cx + (radius * Math.sin(angle)).toFloat()
            val y1 = cy - (radius * Math.cos(angle)).toFloat()
            val x2 = cx + (inner * Math.sin(angle)).toFloat()
            val y2 = cy - (inner * Math.cos(angle)).toFloat()
            paint.strokeWidth = if (long) 4f else 2f
            canvas.drawLine(x1, y1, x2, y2, paint)
        }

        val labels = arrayOf("N", "E", "S", "W")
        labels.forEachIndexed { index, label ->
            val angle = Math.toRadians(index * 90.0)
            val labelRadius = radius - 48f
            val x = cx + (labelRadius * Math.sin(angle)).toFloat()
            val y = cy - (labelRadius * Math.cos(angle)).toFloat() + 12f
            textPaint.textSize = 34f
            textPaint.color = if (index == 0) northColor else dimColor
            canvas.drawText(label, x, y, textPaint)
        }

        canvas.save()
        canvas.rotate(-azimuth, cx, cy)
        needle.reset()
        needle.moveTo(cx, cy - radius + 50f)
        needle.lineTo(cx - 16f, cy)
        needle.lineTo(cx + 16f, cy)
        needle.close()
        paint.style = Paint.Style.FILL
        paint.color = northColor
        canvas.drawPath(needle, paint)

        needle.reset()
        needle.moveTo(cx, cy + radius - 50f)
        needle.lineTo(cx - 16f, cy)
        needle.lineTo(cx + 16f, cy)
        needle.close()
        paint.color = southColor
        canvas.drawPath(needle, paint)
        canvas.restore()

        textPaint.textSize = 40f
        textPaint.color = dimColor
        canvas.drawText("${azimuth.toInt()}°", cx, cy + 80f, textPaint)
    }
}
