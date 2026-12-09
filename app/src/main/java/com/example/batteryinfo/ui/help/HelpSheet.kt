package com.example.batteryinfo.ui.help

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.batteryinfo.R
import com.example.batteryinfo.ui.AskAi
import com.example.batteryinfo.ui.theme.Glass
import com.example.batteryinfo.ui.theme.GlassRadius
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.appPalette
import com.example.batteryinfo.ui.theme.dp
import com.example.batteryinfo.ui.theme.withAlpha

/**
 * Стеклянный bottom sheet со встроенной справкой по [HelpTopic]:
 * заголовок, короткое описание и кнопки «Спросить ИИ» / «Закрыть».
 */
object HelpSheet {

    fun show(context: Context, title: CharSequence, topic: HelpTopic) {
        val isDark = ThemeHelper.resolveDark(context)
        val palette = appPalette(context, isDark)

        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val sheet = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dp(20), context.dp(18), context.dp(20), context.dp(12))
            // Непрозрачная стеклянная подложка (95% тона фона): текст справки читается
            // поверх любого фона — списка и дашборда — в обеих темах.
            background = GradientDrawable().apply {
                cornerRadius = context.dp(GlassRadius.CARD).toFloat()
                setColor(withAlpha(palette.background, 0xF2))
                // Разделитель-обводка 1dp.
                setStroke(context.dp(1), withAlpha(palette.divider, 0x66))
            }
            // Тень над скримом (FLAG_DIM_BEHIND ниже), чтобы лист не сливался с фоном.
            elevation = context.dp(8).toFloat()
        }

        sheet.addView(TextView(context).apply {
            text = title
            textSize = 18f
            setTextColor(palette.textPrimary)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })

        val description = TextView(context).apply {
            text = context.getString(topic.descriptionRes)
            textSize = 14f
            setTextColor(palette.textSecondary)
            setLineSpacing(context.dp(4).toFloat(), 1f)
            setPadding(0, context.dp(8), 0, context.dp(8))
        }
        sheet.addView(ScrollView(context).apply { addView(description) })

        sheet.addView(
            Glass.accentButton(
                context,
                palette,
                context.getString(R.string.ask_ai)
            ) {
                dialog.dismiss()
                AskAi.openChat(
                    context,
                    context.getString(R.string.help_ask_ai_question, title.toString())
                )
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = context.dp(8) }
        )

        sheet.addView(TextView(context).apply {
            text = context.getString(R.string.help_close)
            textSize = 14f
            setTextColor(palette.textSecondary)
            gravity = Gravity.CENTER
            setPadding(0, context.dp(10), 0, context.dp(4))
            isClickable = true
            setOnClickListener { dialog.dismiss() }
        })

        val container = FrameLayout(context).apply {
            setPadding(context.dp(12), context.dp(12), context.dp(12), context.dp(12))
            addView(sheet)
        }

        dialog.setContentView(container)
        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT
            )
            setGravity(Gravity.BOTTOM)
            // Скрим под окном: полупрозрачный чёрный, лист не сливался с фоном.
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            attributes = attributes.apply { dimAmount = 0.5f }
        }
    }
}
