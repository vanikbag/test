package com.example.batteryinfo.ui.tools

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

class LevelView(context: Context) : View(context) {

    private var tiltX = 0f
    private var tiltY = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun setTilt(x: Float, y: Float) {
        tiltX = x
        tiltY = y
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
        paint.color = 0xFF9CA3AF.toInt()
        canvas.drawCircle(cx, cy, radius, paint)
        canvas.drawCircle(cx, cy, radius * 0.5f, paint)
        canvas.drawLine(cx - radius, cy, cx + radius, cy, paint)
        canvas.drawLine(cx, cy - radius, cx, cy + radius, paint)

        val offsetX = (tiltX / 9.8f).coerceIn(-1f, 1f) * (radius - 30f)
        val offsetY = (tiltY / 9.8f).coerceIn(-1f, 1f) * (radius - 30f)
        val bx = cx + offsetX
        val by = cy + offsetY

        paint.style = Paint.Style.FILL
        paint.color = 0xFF34D399.toInt()
        canvas.drawCircle(bx, by, 26f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = 0xFF065F46.toInt()
        canvas.drawCircle(bx, by, 26f, paint)
    }
}
