package com.example.batteryinfo.ui.theme

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import java.util.Random

/**
 * Стеклянная заливка: вертикальный градиент, диагональный блик и тонкая обводка.
 * Шейдеры пересоздаются только при изменении границ, а не в onDraw.
 * Опционально добавляется лёгкий детерминированный шум (BitmapShader).
 */
class GlassDrawable(
    private val palette: AppPalette,
    private val strong: Boolean = false,
    private val cornerRadius: Float = 0f,
    private val strokeWidth: Float = 0f,
    private val borderColor: Int? = null,
    private val noiseEnabled: Boolean = false
) : Drawable() {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val noisePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val rect = RectF()

    private var fillShader: Shader? = null
    private var highlightShader: Shader? = null
    private var noiseShader: Shader? = null
    private var drawableAlpha = 255
    private var drawableColorFilter: ColorFilter? = null

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        rect.set(bounds)
        if (bounds.width() <= 0 || bounds.height() <= 0) {
            fillShader = null
            highlightShader = null
            return
        }
        val top = if (strong) palette.glassFillStrongTop else palette.glassFillTop
        val bottom = if (strong) palette.glassFillStrongBottom else palette.glassFillBottom
        fillShader = LinearGradient(
            0f,
            bounds.top.toFloat(),
            0f,
            bounds.bottom.toFloat(),
            top,
            bottom,
            Shader.TileMode.CLAMP
        )
        highlightShader = LinearGradient(
            bounds.left.toFloat(),
            bounds.top.toFloat(),
            bounds.right.toFloat(),
            bounds.bottom.toFloat(),
            palette.glassHighlight,
            withAlpha(0xFFFFFFFF.toInt(), 0),
            Shader.TileMode.CLAMP
        )
        borderPaint.strokeWidth = strokeWidth
    }

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        val b = bounds
        rect.set(
            b.left.toFloat(),
            b.top.toFloat(),
            b.right.toFloat(),
            b.bottom.toFloat()
        )
        val radius = minOf(cornerRadius, minOf(rect.width(), rect.height()) / 2f)

        fillPaint.shader = fillShader
        fillPaint.colorFilter = drawableColorFilter
        fillPaint.alpha = drawableAlpha
        canvas.drawRoundRect(rect, radius, radius, fillPaint)

        highlightPaint.shader = highlightShader
        highlightPaint.colorFilter = drawableColorFilter
        highlightPaint.alpha = drawableAlpha
        canvas.drawRoundRect(rect, radius, radius, highlightPaint)

        if (noiseEnabled) {
            noisePaint.shader = noiseShader ?: BitmapShader(
                noiseBitmap(),
                Shader.TileMode.REPEAT,
                Shader.TileMode.REPEAT
            ).also { noiseShader = it }
            noisePaint.alpha = palette.noiseAlpha
            noisePaint.colorFilter = drawableColorFilter
            canvas.drawRoundRect(rect, radius, radius, noisePaint)
        }

        if (strokeWidth > 0f) {
            val inset = strokeWidth / 2f
            rect.inset(inset, inset)
            val baseBorder = borderColor ?: palette.glassBorder
            val borderAlpha = (((baseBorder ushr 24) and 0xFF) * drawableAlpha) / 255
            borderPaint.color = withAlpha(baseBorder, borderAlpha)
            borderPaint.colorFilter = drawableColorFilter
            canvas.drawRoundRect(rect, radius, radius, borderPaint)
        }
    }

    override fun getOutline(outline: Outline) {
        val b = bounds
        if (b.isEmpty) {
            outline.setRoundRect(0, 0, 0, 0, 0f)
        } else {
            val radius = minOf(cornerRadius, minOf(b.width(), b.height()) / 2f)
            outline.setRoundRect(b, radius)
        }
    }

    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun setAlpha(alpha: Int) {
        if (drawableAlpha != alpha) {
            drawableAlpha = alpha
            invalidateSelf()
        }
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        if (drawableColorFilter != colorFilter) {
            drawableColorFilter = colorFilter
            invalidateSelf()
        }
    }

    private companion object {
        private var cachedNoise: Bitmap? = null
        private const val NOISE_SIZE = 128

        /** Детерминированный шум 128×128: белые пиксели случайной прозрачности. */
        fun noiseBitmap(): Bitmap {
            cachedNoise?.let { return it }
            val random = Random(42)
            val pixels = IntArray(NOISE_SIZE * NOISE_SIZE)
            for (i in pixels.indices) {
                pixels[i] = (random.nextInt(256) shl 24) or 0x00FFFFFF
            }
            val bitmap = Bitmap.createBitmap(pixels, NOISE_SIZE, NOISE_SIZE, Bitmap.Config.ARGB_8888)
            cachedNoise = bitmap
            return bitmap
        }
    }
}
