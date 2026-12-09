package com.example.batteryinfo.ui.screen

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.MenuItem
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.example.batteryinfo.R
import com.example.batteryinfo.ai.AiProviders
import com.example.batteryinfo.ai.ApiKeyGuides
import com.example.batteryinfo.ui.AskAi
import com.example.batteryinfo.ui.BaseActivity
import com.example.batteryinfo.ui.theme.AppPalette
import com.example.batteryinfo.ui.theme.Glass
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.appPalette
import com.example.batteryinfo.ui.theme.dp
import com.example.batteryinfo.ui.theme.matchWrap
import com.example.batteryinfo.ui.theme.maxContentWidth

class ApiKeysHelpActivity : BaseActivity() {

    private lateinit var palette: AppPalette

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = ThemeHelper.applyTheme(this)
        super.onCreate(savedInstanceState)
        palette = appPalette(isDark)

        actionBar?.title = getString(R.string.api_keys_title)
        actionBar?.setDisplayHomeAsUpEnabled(true)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(24))
        }

        content.addView(TextView(this).apply {
            text = getString(R.string.api_help_intro)
            textSize = 13f
            setTextColor(palette.textSecondary)
            setPadding(dp(4), dp(4), dp(4), dp(12))
            AskAi.install(this)
        })

        AiProviders.all.forEach { provider ->
            content.addView(buildProviderCard(provider), matchWrap(bottom = 12))
        }

        val contentFrame = FrameLayout(this).apply {
            addView(
                content,
                FrameLayout.LayoutParams(
                    maxContentWidth(),
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER_HORIZONTAL
                )
            )
        }
        setContentView(ScrollView(this).apply {
            addView(contentFrame)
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
        val card = Glass.card(this, palette).apply {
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
                contentDescription = getString(R.string.api_help_image_desc, provider.title)
            }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
                bottomMargin = dp(8)
            })
        }

        guide.stepsRes.let { stepsRes ->
            resources.getStringArray(stepsRes).forEachIndexed { index, step ->
                card.addView(TextView(this).apply {
                    text = "${index + 1}. $step"
                    textSize = 14f
                    setTextColor(palette.textPrimary)
                    setPadding(0, dp(4), 0, dp(4))
                    AskAi.install(this)
                })
            }
        }

        val tip = getString(guide.tipRes)
        if (tip.isNotBlank()) {
            card.addView(TextView(this).apply {
                text = tip
                textSize = 13f
                setTextColor(palette.textSecondary)
                setPadding(0, dp(8), 0, 0)
            })
        }

        card.addView(Glass.accentButton(
            this,
            palette,
            getString(R.string.open_site)
        ) { openUrl(guide.url) }, matchWrap(bottom = 0).apply { topMargin = dp(12) })

        return card
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, getString(R.string.link_open_failed), Toast.LENGTH_SHORT).show()
        }
    }
}
