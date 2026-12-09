package com.example.batteryinfo.ui.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import com.example.batteryinfo.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LineChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private data class Point(val time: Long, val value: Float)

    private var points: List<Point> = emptyList()
    private var lineColor: Int = Color.BLUE
    private var gridColor: Int = Color.LTGRAY
    private var labelColor: Int = Color.DKGRAY
    private var unit: String = ""

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val fillPath = Path()
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    init {
        linePaint.style = Paint.Style.STROKE
        linePaint.strokeWidth = toPx(2.5f)
        linePaint.strokeCap = Paint.Cap.ROUND
        linePaint.strokeJoin = Paint.Join.ROUND

        fillPaint.style = Paint.Style.FILL

        gridPaint.style = Paint.Style.STROKE
        gridPaint.strokeWidth = toPx(1f)

        textPaint.textSize = sp(10f)
    }

    fun setData(
        data: List<Pair<Long, Float>>,
        unit: String,
        lineColor: Int,
        gridColor: Int,
        labelColor: Int
    ) {
        points = data.map { Point(it.first, it.second) }
        this.unit = unit
        this.lineColor = lineColor
        this.gridColor = gridColor
        this.labelColor = labelColor
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val left = toPx(8f)
        val top = toPx(12f)
        val right = width - toPx(44f)
        val bottom = height - toPx(22f)

        if (right <= left || bottom <= top) return

        textPaint.color = labelColor

        if (points.size < 2) {
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(context.getString(R.string.chart_no_data), width / 2f, height / 2f, textPaint)
            return
        }

        var minValue = points.minOf { it.value }
        var maxValue = points.maxOf { it.value }
        if (minValue == maxValue) {
            minValue -= 1f
            maxValue += 1f
        }
        val valueRange = maxValue - minValue
        val minTime = points.first().time
        val maxTime = points.last().time
        val timeRange = (maxTime - minTime).coerceAtLeast(1L)

        gridPaint.color = gridColor
        textPaint.textAlign = Paint.Align.RIGHT

        for (i in 0..3) {
            val y = top + (bottom - top) * i / 3f
            canvas.drawLine(left, y, right, y, gridPaint)
            val value = maxValue - valueRange * i / 3f
            canvas.drawText(formatValue(value), right + toPx(6f), y + toPx(3f), textPaint)
        }

        path.reset()
        fillPath.reset()

        points.forEachIndexed { index, point ->
            val x = left + (right - left) * (point.time - minTime) / timeRange.toFloat()
            val y = bottom - (bottom - top) * (point.value - minValue) / valueRange
            if (index == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, bottom)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(right, bottom)
        fillPath.close()

        fillPaint.shader = LinearGradient(
            0f,
            top,
            0f,
            bottom,
            withAlpha(lineColor, 90),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(fillPath, fillPaint)

        linePaint.color = lineColor
        canvas.drawPath(path, linePaint)

        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(timeFormat.format(Date(minTime)), left, height - toPx(6f), textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(timeFormat.format(Date(maxTime)), right, height - toPx(6f), textPaint)
    }

    private fun formatValue(value: Float): String {
        val rounded = Math.round(value * 10f) / 10f
        val text = if (rounded == rounded.toInt().toFloat()) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.getDefault(), "%.1f", rounded)
        }
        return "$text$unit"
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

    private fun toPx(value: Float): Float = value * resources.displayMetrics.density

    private fun sp(value: Float): Float = value * resources.displayMetrics.scaledDensity
}
