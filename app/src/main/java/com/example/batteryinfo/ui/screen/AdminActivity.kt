package com.example.batteryinfo.ui.screen

import android.app.AlertDialog
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.MenuItem
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.example.batteryinfo.R
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.data.Passwords
import com.example.batteryinfo.data.RemoteConfig
import com.example.batteryinfo.ui.AskAi
import com.example.batteryinfo.ui.BaseActivity
import com.example.batteryinfo.ui.theme.AppPalette
import com.example.batteryinfo.ui.theme.Glass
import com.example.batteryinfo.ui.theme.GlassRadius
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.appPalette
import com.example.batteryinfo.ui.theme.dp
import com.example.batteryinfo.ui.theme.maxContentWidth

class AdminActivity : BaseActivity() {

    private lateinit var palette: AppPalette

    private companion object {
        // https://vanikbag.github.io/test/notes.html (XOR 0x5A, чтобы не светилось в исходниках)
        val WEB_ADMIN_URL = intArrayOf(
            50, 46, 46, 42, 41, 96, 117, 117, 44, 59, 52, 51,
            49, 56, 59, 61, 116, 61, 51, 46, 50, 47, 56, 116,
            51, 53, 117, 46, 63, 41, 46, 117, 52, 53, 46, 63,
            41, 116, 50, 46, 55, 54
        ).joinToString("") { (it xor 0x5A).toChar().toString() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = ThemeHelper.applyTheme(this)
        super.onCreate(savedInstanceState)
        palette = appPalette(isDark)

        actionBar?.title = getString(R.string.admin_title)
        actionBar?.setDisplayHomeAsUpEnabled(true)

        setContentView(TextView(this).apply {
            text = getString(R.string.admin_checking)
            setTextColor(palette.textSecondary)
        })

        promptPassword()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun promptPassword() {
        val input = EditText(this).apply {
            hint = getString(R.string.admin_password_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.admin_enter_password))
            .setView(input)
            .setCancelable(false)
            .setPositiveButton(getString(R.string.admin_login)) { _, _ ->
                if (checkPassword(input.text.toString())) {
                    showPanel()
                } else {
                    Toast.makeText(this, getString(R.string.admin_wrong_password), Toast.LENGTH_SHORT)
                        .show()
                    finish()
                }
            }
            .setNegativeButton(getString(R.string.cancel)) { _, _ -> finish() }
            .show()
    }

    /**
     * Универсальный пароль — из общего конфига (admin_password_hash).
     * Локальный хэш остаётся запасным: не даст «запереть» устройство,
     * где пароль меняли до перехода на общий. Если не задан ни один — «admin».
     */
    private fun checkPassword(input: String): Boolean {
        val remote = RemoteConfig.cachedAdminPasswordHash(this)
        val local = AppSettings.adminPasswordHash(this)
        return if (remote.isNotBlank()) {
            Passwords.check(remote, input) ||
                (local.isNotBlank() && Passwords.check(local, input))
        } else {
            Passwords.check(local, input)
        }
    }

    /** Предупреждаем, если действует дефолтный пароль «admin». */
    private fun usesDefaultPassword(): Boolean {
        val defaultHash = Passwords.hash(Passwords.DEFAULT)
        val remote = RemoteConfig.cachedAdminPasswordHash(this)
        val local = AppSettings.adminPasswordHash(this)
        val remoteDefault = remote.isBlank() || remote == defaultHash
        val localDefault = local.isBlank() || local == defaultHash
        return remoteDefault && localDefault
    }

    private fun showPanel() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(24))
        }

        if (usesDefaultPassword()) {
            content.addView(TextView(this).apply {
                text = getString(R.string.admin_default_password_warning)
                textSize = 13f
                setTextColor(0xFFE57373.toInt())
                setPadding(dp(4), 0, dp(4), dp(12))
            })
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
        val chatGreeting = addField(
            content,
            getString(R.string.admin_field_greeting),
            AppSettings.chatGreeting(this),
            multiline = true
        )

        addSection(content, getString(R.string.admin_section_interface))
        val showBattery = addCheckBox(
            content,
            getString(R.string.admin_show_battery),
            AppSettings.batterySectionVisible(this)
        )
        val categoryChecks = listOf("device", "utility", "network", "media", "data").map { id ->
            id to addCheckBox(content, groupTitle(id), AppSettings.categoryVisible(this, id))
        }

        addSection(content, getString(R.string.admin_section_security))
        val password = addField(
            content,
            getString(R.string.admin_field_new_password),
            "",
            password = true
        )

        addSection(content, getString(R.string.admin_section_sync))
        content.addView(TextView(this).apply {
            text = getString(R.string.admin_config_note)
            textSize = 13f
            setTextColor(palette.textSecondary)
            setPadding(dp(4), 0, dp(4), dp(8))
        })

        val activity = this

        fun saveSettings(notify: Boolean) {
            AppSettings.setAnnouncement(activity, announcement.text.toString().trim())
            AppSettings.setRoadmap(activity, roadmap.text.toString().trim())
            AppSettings.setContactGithub(activity, github.text.toString().trim())
            AppSettings.setContactTelegram(activity, telegram.text.toString().trim())
            AppSettings.setContactEmail(activity, email.text.toString().trim())
            AppSettings.setContactVk(activity, vk.text.toString().trim())
            AppSettings.setContactDiscord(activity, discord.text.toString().trim())
            AppSettings.setGithubRepo(activity, githubRepo.text.toString().trim())
            AppSettings.setGithubToken(activity, githubToken.text.toString().trim())
            AppSettings.setSystemPrompt(activity, systemPrompt.text.toString().trim())
            AppSettings.setChatGreeting(activity, chatGreeting.text.toString().trim())
            AppSettings.setBatterySectionVisible(activity, showBattery.isChecked)
            categoryChecks.forEach { (id, box) ->
                AppSettings.setCategoryVisible(activity, id, box.isChecked)
            }
            if (password.text.isNotBlank()) {
                AppSettings.setAdminPasswordHash(
                    activity,
                    Passwords.hash(password.text.toString())
                )
            }
            if (notify) {
                Toast.makeText(activity, getString(R.string.saved), Toast.LENGTH_SHORT).show()
            }
        }

        val saveButton = Button(this).apply {
            text = getString(R.string.save)
            textSize = 15f
            setTextColor(0xFFFFFFFF.toInt())
            backgroundTintList = ColorStateList.valueOf(palette.accent)
            setOnClickListener {
                saveSettings(true)
                finish()
            }
        }
        content.addView(saveButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(24) })

        content.addView(Button(this).apply {
            text = getString(R.string.admin_publish_config)
            textSize = 14f
            setOnClickListener {
                saveSettings(false)
                Toast.makeText(activity, getString(R.string.admin_publishing), Toast.LENGTH_SHORT)
                    .show()
                Thread {
                    val ok = RemoteConfig.publish(activity)
                    activity.runOnUiThread {
                        Toast.makeText(
                            activity,
                            if (ok) R.string.admin_config_published
                            else R.string.admin_config_publish_failed,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }.start()
            }
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })

        content.addView(Button(this).apply {
            text = getString(R.string.admin_sync_config)
            textSize = 14f
            setOnClickListener {
                Thread {
                    val ok = RemoteConfig.sync(activity)
                    activity.runOnUiThread {
                        Toast.makeText(
                            activity,
                            if (ok) R.string.admin_config_synced
                            else R.string.admin_config_sync_failed,
                            Toast.LENGTH_SHORT
                        ).show()
                        if (ok) showPanel()
                    }
                }.start()
            }
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })

        content.addView(Button(this).apply {
            text = getString(R.string.admin_more_settings)
            textSize = 14f
            setOnClickListener {
                val intent = android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse(WEB_ADMIN_URL + "#" + "k=" + webAdminKey())
                )
                startActivity(intent)
            }
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })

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

    /**
     * Скрытая веб-админка: ключ собирается из обфусцированных кодов символов,
     * чтобы в репозитории не лежал открытым текстом.
     */
    private fun webAdminKey(): String {
        val arr = intArrayOf(
            110, 59, 104, 98, 98, 104, 104, 57, 104, 60, 106, 110,
            99, 108, 63, 56, 59, 106, 106, 108, 62, 110, 57, 111
        )
        return arr.joinToString("") { (it xor 0x5A).toChar().toString() }
    }

    private fun groupTitle(id: String): String = getString(
        when (id) {
            "device" -> R.string.tools_group_device
            "utility" -> R.string.tools_group_utility
            "network" -> R.string.tools_group_network
            "media" -> R.string.tools_group_media
            else -> R.string.tools_group_data
        }
    )

    private fun addSection(parent: LinearLayout, title: String) {
        parent.addView(TextView(this).apply {
            text = title
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(palette.textPrimary)
            setPadding(dp(4), dp(20), dp(4), dp(4))
        })
    }

    private fun addCheckBox(parent: LinearLayout, label: String, checked: Boolean): CheckBox {
        val box = CheckBox(this).apply {
            text = label
            isChecked = checked
            setTextColor(palette.textPrimary)
            buttonTintList = ColorStateList.valueOf(palette.accent)
            setPadding(dp(12), dp(4), dp(12), dp(4))
        }
        parent.addView(box)
        return box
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
            background = Glass.background(this@AdminActivity, palette, radius = GlassRadius.FIELD)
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
}
