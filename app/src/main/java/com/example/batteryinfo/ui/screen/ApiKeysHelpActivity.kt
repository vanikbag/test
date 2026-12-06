package com.example.batteryinfo.ui.screen

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.util.TypedValue
import android.view.MenuItem
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.example.batteryinfo.ai.AiProviders
import com.example.batteryinfo.ai.ApiKeyGuides
import com.example.batteryinfo.ui.theme.AppPalette
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.appPalette

class ApiKeysHelpActivity : Activity() {

    private lateinit var palette: AppPalette

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = ThemeHelper.applyTheme(this)
        super.onCreate(savedInstanceState)
        palette = appPalette(isDark)

        actionBar?.title = "API-ключи"
        actionBar?.setDisplayHomeAsUpEnabled(true)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(24))
        }

        content.addView(TextView(this).apply {
            text = "Ключ хранится только на этом устройстве и отправляется только " +
                    "выбранному AI-провайдеру. Выберите провайдера в настройках, " +
                    "получите ключ по инструкции ниже и вставьте его в поле «API ключ»."
            textSize = 13f
            setTextColor(palette.textSecondary)
            setPadding(dp(4), dp(4), dp(4), dp(12))
        })

        AiProviders.all.forEach { provider ->
            content.addView(buildProviderCard(provider), matchWrap(bottom = 12))
        }

        setContentView(ScrollView(this).apply {
            setBackgroundColor(palette.background)
            addView(content)
        })
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun buildProviderCard(provider: AiProviders.Provider): LinearLayout {
        val guide = ApiKeyGuides.byProvider(provider.id)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(16).toFloat()
                setColor(palette.surface)
            }
            elevation = dp(2).toFloat()
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        card.addView(TextView(this).apply {
            text = provider.title
            textSize = 17f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(palette.textPrimary)
        })

        val imageId = resources.getIdentifier(
            "api_key_${provider.id}",
            "drawable",
            packageName
        )
        if (imageId != 0) {
            card.addView(ImageView(this).apply {
                setImageResource(imageId)
                adjustViewBounds = true
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = "Иллюстрация: получение API-ключа ${provider.title}"
            }, matchWrap(top = 12, bottom = 8))
        }

        guide.steps.forEachIndexed { index, step ->
            card.addView(TextView(this).apply {
                text = "${index + 1}. $step"
                textSize = 14f
                setTextColor(palette.textPrimary)
                setPadding(0, dp(4), 0, dp(4))
            })
        }

        if (guide.tip.isNotBlank()) {
            card.addView(TextView(this).apply {
                text = guide.tip
                textSize = 13f
                setTextColor(palette.textSecondary)
                setPadding(0, dp(8), 0, 0)
            })
        }

        card.addView(Button(this).apply {
            text = "Открыть сайт"
            textSize = 14f
            setTextColor(0xFFFFFFFF.toInt())
            backgroundTintList = ColorStateList.valueOf(palette.accent)
            setOnClickListener { openUrl(guide.url) }
        }, matchWrap(top = 12))

        return card
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show()
        }
    }

    private fun matchWrap(top: Int = 0, bottom: Int = 0): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(top)
            bottomMargin = dp(bottom)
        }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()
}
