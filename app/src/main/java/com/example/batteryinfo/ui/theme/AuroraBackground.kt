package com.example.batteryinfo.ui.theme

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * Фон окна: мягкий градиент + три радиальных «блоба» + виньетка.
 * Шейдеры кэшируются в onBoundsChange, анимации нет.
 */
class AuroraBackgroundDrawable(
    private val palette: AppPalette
) : Drawable() {

    private val basePaint = Paint()
    private val blobPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    private var baseShader: Shader? = null
    private var accentShader: RadialGradient? = null
    private var altShader: RadialGradient? = null
    private var warmShader: RadialGradient? = null
    private var vignetteShader: Shader? = null

    private var accentCenterX = 0f
    private var accentCenterY = 0f
    private var accentRadius = 0f
    private var altCenterX = 0f
    private var altCenterY = 0f
    private var altRadius = 0f
    private var warmCenterX = 0f
    private var warmCenterY = 0f
    private var warmRadius = 0f

    private var drawableAlpha = 255
    private var drawableColorFilter: ColorFilter? = null

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        val width = bounds.width().toFloat()
        val height = bounds.height().toFloat()
        if (width <= 0f || height <= 0f) {
            baseShader = null
            accentShader = null
            altShader = null
            warmShader = null
            vignetteShader = null
            return
        }
        val maxDim = maxOf(width, height)

        baseShader = LinearGradient(
            0f, 0f, 0f, height,
            palette.bgGradientStart,
            palette.bgGradientEnd,
            Shader.TileMode.CLAMP
        )

        accentCenterX = width * 0.50f
        accentCenterY = height * 0.06f
        accentRadius = maxDim * 0.60f
        accentShader = RadialGradient(
            accentCenterX, accentCenterY, accentRadius,
            intArrayOf(palette.blobAccent, withAlpha(palette.blobAccent, 0)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )

        altCenterX = width * 0.94f
        altCenterY = height * 0.72f
        altRadius = maxDim * 0.55f
        altShader = RadialGradient(
            altCenterX, altCenterY, altRadius,
            intArrayOf(palette.blobAlt, withAlpha(palette.blobAlt, 0)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )

        warmCenterX = width * 0.06f
        warmCenterY = height * 0.90f
        warmRadius = maxDim * 0.50f
        warmShader = RadialGradient(
            warmCenterX, warmCenterY, warmRadius,
            intArrayOf(palette.blobWarm, withAlpha(palette.blobWarm, 0)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )

        vignetteShader = RadialGradient(
            width / 2f,
            height / 2f,
            maxDim * 0.75f,
            intArrayOf(Color.TRANSPARENT, palette.glassShadow),
            floatArrayOf(0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun draw(canvas: Canvas) {
        val bounds = bounds
        if (bounds.isEmpty) return
        rect.set(
            bounds.left.toFloat(),
            bounds.top.toFloat(),
            bounds.right.toFloat(),
            bounds.bottom.toFloat()
        )

        basePaint.shader = baseShader
        basePaint.alpha = drawableAlpha
        basePaint.colorFilter = drawableColorFilter
        canvas.drawRect(rect, basePaint)

        blobPaint.alpha = drawableAlpha
        blobPaint.colorFilter = drawableColorFilter
        accentShader?.let {
            blobPaint.shader = it
            canvas.drawCircle(accentCenterX, accentCenterY, accentRadius, blobPaint)
        }
        altShader?.let {
            blobPaint.shader = it
            canvas.drawCircle(altCenterX, altCenterY, altRadius, blobPaint)
        }
        warmShader?.let {
            blobPaint.shader = it
            canvas.drawCircle(warmCenterX, warmCenterY, warmRadius, blobPaint)
        }

        vignettePaint.shader = vignetteShader
        vignettePaint.alpha = drawableAlpha
        vignettePaint.colorFilter = drawableColorFilter
        canvas.drawRect(rect, vignettePaint)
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
}
