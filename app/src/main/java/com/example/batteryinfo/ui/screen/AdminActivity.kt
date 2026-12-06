package com.example.batteryinfo.ui.screen

import android.app.AlertDialog
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.MenuItem
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.example.batteryinfo.R
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.ui.AskAi
import com.example.batteryinfo.ui.BaseActivity
import com.example.batteryinfo.ui.theme.AppPalette
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.appPalette

class AdminActivity : BaseActivity() {

    private lateinit var palette: AppPalette

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = ThemeHelper.applyTheme(this)
        super.onCreate(savedInstanceState)
        palette = appPalette(isDark)

        actionBar?.title = getString(R.string.admin_title)
        actionBar?.setDisplayHomeAsUpEnabled(true)

        setContentView(TextView(this).apply {
            text = getString(R.string.admin_checking)
            setTextColor(palette.textSecondary)
            setBackgroundColor(palette.background)
        })

        ensurePin()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun ensurePin() {
        val storedPin = AppSettings.adminPin(this)
        if (storedPin.isBlank()) {
            promptNewPin()
        } else {
            promptPin(storedPin)
        }
    }

    private fun promptPin(savedPin: String) {
        val input = EditText(this).apply {
            hint = "PIN"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.admin_enter_pin))
            .setView(input)
            .setCancelable(false)
            .setPositiveButton(getString(R.string.admin_login)) { _, _ ->
                if (input.text.toString() == savedPin) {
                    showPanel()
                } else {
                    Toast.makeText(
                        this,
                        getString(R.string.admin_wrong_pin),
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
            }
            .setNegativeButton(getString(R.string.cancel)) { _, _ -> finish() }
            .show()
    }

    private fun promptNewPin() {
        val input = EditText(this).apply {
            hint = getString(R.string.admin_new_pin_hint)
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.admin_create_pin))
            .setMessage(getString(R.string.admin_pin_note))
            .setView(input)
            .setCancelable(false)
            .setPositiveButton(getString(R.string.save)) { _, _ ->
                val pin = input.text.toString().trim()
                if (pin.length < 4) {
                    Toast.makeText(
                        this,
                        getString(R.string.admin_pin_too_short),
                        Toast.LENGTH_SHORT
                    ).show()
                    promptNewPin()
                } else {
                    AppSettings.setAdminPin(this, pin)
                    showPanel()
                }
            }
            .setNegativeButton(getString(R.string.cancel)) { _, _ -> finish() }
            .show()
    }

    private fun showPanel() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(24))
        }

        addSection(content, getString(R.string.admin_section_announcements))
        val announcement = addField(
            content,
            getString(R.string.admin_field_announcement),
            AppSettings.announcement(this),
            multiline = true
        )
        val roadmap = addField(
            content,
            getString(R.string.admin_field_roadmap),
            AppSettings.roadmap(this),
            multiline = true
        )

        addSection(content, getString(R.string.admin_section_contacts))
        val github = addField(content, "GitHub", AppSettings.contactGithub(this))
        val telegram = addField(content, "Telegram", AppSettings.contactTelegram(this))
        val email = addField(content, "Email", AppSettings.contactEmail(this))
        val vk = addField(content, "VK", AppSettings.contactVk(this))
        val discord = addField(content, "Discord", AppSettings.contactDiscord(this))

        addSection(content, getString(R.string.section_updates))
        val githubRepo = addField(
            content,
            getString(R.string.admin_field_repo),
            AppSettings.githubRepo(this).ifBlank { "vanikbag/test" }
        )
        val githubToken = addField(
            content,
            getString(R.string.admin_field_token),
            AppSettings.githubToken(this),
            password = true
        )

        addSection(content, getString(R.string.section_ai))
        val systemPrompt = addField(
            content,
            getString(R.string.admin_field_system_prompt),
            AppSettings.systemPrompt(this),
            multiline = true
        )

        addSection(content, getString(R.string.admin_section_security))
        val pin = addField(
            content,
            getString(R.string.admin_field_new_pin),
            "",
            password = true
        )

        val saveButton = Button(this).apply {
            text = getString(R.string.save)
            textSize = 15f
            setTextColor(0xFFFFFFFF.toInt())
            backgroundTintList = ColorStateList.valueOf(palette.accent)
            setOnClickListener {
                AppSettings.setAnnouncement(this@AdminActivity, announcement.text.toString().trim())
                AppSettings.setRoadmap(this@AdminActivity, roadmap.text.toString().trim())
                AppSettings.setContactGithub(this@AdminActivity, github.text.toString().trim())
                AppSettings.setContactTelegram(this@AdminActivity, telegram.text.toString().trim())
                AppSettings.setContactEmail(this@AdminActivity, email.text.toString().trim())
                AppSettings.setContactVk(this@AdminActivity, vk.text.toString().trim())
                AppSettings.setContactDiscord(this@AdminActivity, discord.text.toString().trim())
                AppSettings.setGithubRepo(this@AdminActivity, githubRepo.text.toString().trim())
                AppSettings.setGithubToken(this@AdminActivity, githubToken.text.toString().trim())
                AppSettings.setSystemPrompt(this@AdminActivity, systemPrompt.text.toString().trim())
                if (pin.text.isNotBlank()) {
                    AppSettings.setAdminPin(this@AdminActivity, pin.text.toString().trim())
                }
                Toast.makeText(
                    this@AdminActivity,
                    getString(R.string.saved),
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            }
        }
        content.addView(saveButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(24)
        })

        setContentView(ScrollView(this).apply {
            setBackgroundColor(palette.background)
            addView(content)
        })
    }

    private fun addSection(parent: LinearLayout, title: String) {
        parent.addView(TextView(this).apply {
            text = title
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(palette.textPrimary)
            setPadding(dp(4), dp(20), dp(4), dp(4))
        })
    }

    private fun addField(
        parent: LinearLayout,
        label: String,
        initial: String,
        multiline: Boolean = false,
        password: Boolean = false
    ): EditText {
        parent.addView(TextView(this).apply {
            text = label
            textSize = 13f
            setTextColor(palette.textSecondary)
            setPadding(dp(4), dp(12), dp(4), dp(4))
        })

        val field = EditText(this).apply {
            setText(initial)
            textSize = 15f
            maxLines = if (multiline) 8 else 1
            minLines = if (multiline) 3 else 1
            gravity = if (multiline) Gravity.TOP else Gravity.CENTER_VERTICAL
            setTextColor(palette.textPrimary)
            setHintTextColor(palette.textSecondary)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12).toFloat()
                setColor(palette.surface)
            }
            setPadding(dp(12), dp(10), dp(12), dp(10))
            inputType = if (multiline) {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            } else {
                InputType.TYPE_CLASS_TEXT
            }
            if (password) {
                inputType = inputType or InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
        }

        parent.addView(field, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        AskAi.install(field)
        return field
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()
}
