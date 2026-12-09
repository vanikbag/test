package com.example.batteryinfo.ui.theme

import android.app.ActivityManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** Единые радиусы «жидкого стекла». */
object GlassRadius {
    const val CARD = 20
    const val TILE = 16
    const val CHIP = 18
    const val FIELD = 12
    const val BUTTON = 14
}

fun Context.dp(value: Int): Int = TypedValue.applyDimension(
    TypedValue.COMPLEX_UNIT_DIP,
    value.toFloat(),
    resources.displayMetrics
).toInt()

/** Максимальная ширина контента на планшетах: 94% от ширины экрана, но не более 640dp. */
fun Context.maxContentWidth(): Int = minOf(
    (resources.displayMetrics.widthPixels * 0.94f).toInt(),
    dp(640)
)

fun Context.matchWrap(bottom: Int = 0): LinearLayout.LayoutParams =
    LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply {
        bottomMargin = dp(bottom)
    }

/** Заменяет альфу цвета, не трогая RGB. */
fun withAlpha(color: Int, alpha: Int): Int =
    (color and 0x00FFFFFF) or ((alpha and 0xFF) shl 24)

/**
 * Фабрика «стеклянных» поверхностей в стиле liquid glass.
 * Все размеры принимаются в dp, фон рисует [GlassDrawable].
 */
object Glass {

    fun card(
        context: Context,
        palette: AppPalette,
        strong: Boolean = false,
        radius: Int = GlassRadius.CARD
    ): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        clipToOutline = true
        outlineProvider = Glass.outlineProvider(context, radius)
        elevation = context.dp(if (palette.isDark) 2 else 6).toFloat()
        background = pressableBackground(context, palette, strong, radius)
    }

    fun pressableCard(
        context: Context,
        palette: AppPalette,
        strong: Boolean = false,
        radius: Int = GlassRadius.CARD
    ): LinearLayout = card(context, palette, strong, radius).apply {
        isClickable = true
        isFocusable = true
    }

    fun background(
        context: Context,
        palette: AppPalette,
        strong: Boolean = false,
        radius: Int = GlassRadius.CARD,
        borderColor: Int? = null
    ): Drawable {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        return GlassDrawable(
            palette = palette,
            strong = strong,
            cornerRadius = context.dp(radius).toFloat(),
            strokeWidth = context.dp(1).toFloat(),
            borderColor = borderColor,
            noiseEnabled = activityManager?.isLowRamDevice != true
        )
    }

    fun ripple(palette: AppPalette, content: Drawable?): RippleDrawable =
        RippleDrawable(ColorStateList.valueOf(palette.glassRipple), content, null)

    fun divider(context: Context, palette: AppPalette): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            context.dp(1)
        )
        setBackgroundColor(withAlpha(palette.divider, 0x99))
    }

    fun chip(
        context: Context,
        palette: AppPalette,
        text: String,
        onClick: () -> Unit
    ): TextView = TextView(context).apply {
        this.text = text
        textSize = 13f
        setTextColor(palette.textPrimary)
        background = ripple(palette, background(context, palette, radius = GlassRadius.CHIP))
        clipToOutline = true
        outlineProvider = Glass.outlineProvider(context, GlassRadius.CHIP)
        setPadding(context.dp(12), context.dp(8), context.dp(12), context.dp(8))
        isClickable = true
        setOnClickListener { onClick() }
    }

    fun accentButton(
        context: Context,
        palette: AppPalette,
        text: String,
        onClick: () -> Unit
    ): Button = Button(context).apply {
        this.text = text
        textSize = 14f
        setTextColor(Color.WHITE)
        background = ripple(palette, accentBackground(context, palette, GlassRadius.BUTTON))
        backgroundTintList = null
        clipToOutline = true
        outlineProvider = Glass.outlineProvider(context, GlassRadius.BUTTON)
        setOnClickListener { onClick() }
    }

    fun fab(
        context: Context,
        palette: AppPalette,
        text: String,
        onClick: () -> Unit
    ): TextView = TextView(context).apply {
        this.text = text
        textSize = 24f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        background = ripple(palette, accentBackground(context, palette, 28, oval = true))
        clipToOutline = true
        outlineProvider = Glass.outlineProvider(context, 28)
        elevation = context.dp(8).toFloat()
        isClickable = true
        setOnClickListener { onClick() }
    }

    /** Акцентная заливка accentAlt→accent с бликом и обводкой. */
    fun accentBackground(
        context: Context,
        palette: AppPalette,
        radius: Int = GlassRadius.BUTTON,
        oval: Boolean = false
    ): Drawable {
        val shape = if (oval) GradientDrawable.OVAL else GradientDrawable.RECTANGLE
        val radiusPx = if (oval) 0f else context.dp(radius).toFloat()
        val base = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(palette.accentAlt, palette.accent)
        ).apply {
            this.shape = shape
            cornerRadius = radiusPx
            setStroke(context.dp(1), palette.glassBorderStrong)
        }
        val highlight = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(palette.glassHighlight, withAlpha(0xFFFFFFFF.toInt(), 0))
        ).apply {
            this.shape = shape
            cornerRadius = radiusPx
        }
        return LayerDrawable(arrayOf<Drawable>(base, highlight))
    }

    fun outlineProvider(context: Context, radius: Int): ViewOutlineProvider =
        object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(
                    0,
                    0,
                    view.width,
                    view.height,
                    context.dp(radius).toFloat()
                )
            }
        }

    private fun pressableBackground(
        context: Context,
        palette: AppPalette,
        strong: Boolean,
        radius: Int
    ): Drawable = ripple(palette, background(context, palette, strong, radius))

    private val AppPalette.isDark: Boolean
        get() = Color.luminance(background) < 0.5f
}
