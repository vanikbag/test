package com.example.batteryinfo.ui.tools

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import com.example.batteryinfo.ui.theme.AppPalette

class LevelView(context: Context) : View(context) {

    private var tiltX = 0f
    private var tiltY = 0f
    private var dimColor = 0xFF9CA3AF.toInt()
    private var accentColor = 0xFF34D399.toInt()
    private var outlineColor = 0xFF065F46.toInt()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun setTilt(x: Float, y: Float) {
        tiltX = x
        tiltY = y
        invalidate()
    }

    /** Цвета из палитры: шкала — textSecondary, пузырёк — accent, обводка — тёмный accent. */
    fun setPalette(palette: AppPalette) {
        dimColor = palette.textSecondary
        accentColor = palette.accent
        outlineColor = darken(palette.accent, 0.45f)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = minOf(cx, cy) - 24f
        if (radius <= 0f) return

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = dimColor
        canvas.drawCircle(cx, cy, radius, paint)
        canvas.drawCircle(cx, cy, radius * 0.5f, paint)
        canvas.drawLine(cx - radius, cy, cx + radius, cy, paint)
        canvas.drawLine(cx, cy - radius, cx, cy + radius, paint)

        val offsetX = (tiltX / 9.8f).coerceIn(-1f, 1f) * (radius - 30f)
        val offsetY = (tiltY / 9.8f).coerceIn(-1f, 1f) * (radius - 30f)
        val bx = cx + offsetX
        val by = cy + offsetY

        paint.style = Paint.Style.FILL
        paint.color = accentColor
        canvas.drawCircle(bx, by, 26f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = outlineColor
        canvas.drawCircle(bx, by, 26f, paint)
    }

    private fun darken(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255)
    )
}
