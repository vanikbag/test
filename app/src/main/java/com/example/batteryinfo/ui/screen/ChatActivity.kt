package com.example.batteryinfo.ui.screen

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.example.batteryinfo.ai.ChatClient
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.ui.theme.AppPalette
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.appPalette
import com.example.batteryinfo.update.UpdateChecker
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class ChatActivity : Activity() {

    private lateinit var palette: AppPalette
    private lateinit var messagesLayout: LinearLayout
    private lateinit var suggestionsRow: LinearLayout
    private lateinit var scrollView: ScrollView
    private lateinit var inputField: EditText
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = ThemeHelper.applyTheme(this)
        super.onCreate(savedInstanceState)
        palette = appPalette(isDark)

        actionBar?.title = "Помощник"
        actionBar?.setDisplayHomeAsUpEnabled(true)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.background)
        }

        scrollView = ScrollView(this).apply { isFillViewport = true }
        messagesLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        scrollView.addView(messagesLayout)

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(12))
        }

        inputField = EditText(this).apply {
            hint = "Спросите про планы или изменения…"
            textSize = 15f
            maxLines = 4
            setTextColor(palette.textPrimary)
            setHintTextColor(palette.textSecondary)
            background = roundedBackground(palette.surface, 18)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_SEND
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEND) {
                    sendMessage()
                    true
                } else {
                    false
                }
            }
        }

        val sendButton = Button(this).apply {
            text = "→"
            textSize = 18f
            setTextColor(0xFFFFFFFF.toInt())
            backgroundTintList = ColorStateList.valueOf(palette.accentAlt)
            setOnClickListener { sendMessage() }
        }

        inputRow.addView(
            inputField,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(8)
            }
        )
        inputRow.addView(sendButton)

        root.addView(scrollView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))

        suggestionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        root.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(dp(12), dp(4), dp(12), dp(4))
            addView(suggestionsRow)
        })

        root.addView(inputRow)

        setContentView(root)

        addMessage(
            "Привет! Я мини-помощник BatteryInfo. Могу рассказать о планах, последних изменениях и контактах разработчика.",
            false
        )
        showStartSuggestions()
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menu.add(Menu.NONE, MENU_CONTACT, Menu.NONE, "Связаться")
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        if (item.itemId == MENU_CONTACT) {
            showContacts()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun sendMessage() {
        val text = inputField.text.toString().trim()
        if (text.isEmpty()) return
        inputField.setText("")

        if (text.equals(SECRET_ADMIN_WORD, ignoreCase = true) ||
            text.equals("#$SECRET_ADMIN_WORD", ignoreCase = true)
        ) {
            startActivity(Intent(this, AdminActivity::class.java))
            return
        }

        addMessage(text, true)
        val typingRow = addMessage("Печатает…", false)

        executor.execute {
            val reply = ChatClient.reply(this, text)
            runOnUiThread {
                messagesLayout.removeView(typingRow)
                addMessage(reply, false)
                showSuggestionsFor(text, reply)
            }
        }
    }

    private fun sendText(text: String) {
        inputField.setText(text)
        sendMessage()
    }

    private fun showStartSuggestions() {
        showSuggestions(
            listOf(
                "Что нового?" to { sendText("что нового?") },
                "Показать заряд" to { sendText("показать заряд") },
                "Проверить обновления" to {
                    UpdateChecker.check(this, silentIfUpToDate = false, force = true)
                },
                "Открыть настройки" to {
                    startActivity(Intent(this, SettingsActivity::class.java))
                },
                "Связаться с разработчиком" to { showContacts() },
                "API-ключи" to {
                    startActivity(Intent(this, ApiKeysHelpActivity::class.java))
                }
            )
        )
    }

    private fun showSuggestionsFor(question: String, reply: String) {
        val q = question.lowercase()
        val r = reply.lowercase()
        val chips = when {
            q.contains("ключ") || r.contains("api") || r.contains("ключ") -> listOf(
                "Как получить ключ?" to {
                    startActivity(Intent(this, ApiKeysHelpActivity::class.java))
                },
                "Настройки AI" to {
                    startActivity(Intent(this, SettingsActivity::class.java))
                },
                "Что нового?" to { sendText("что нового?") }
            )
            q.contains("план") || r.contains("планируется") -> listOf(
                "Что нового?" to { sendText("что нового?") },
                "Связаться" to { showContacts() },
                "Настройки" to {
                    startActivity(Intent(this, SettingsActivity::class.java))
                }
            )
            q.contains("нов") || r.contains("обновлен") || r.contains("изменен") -> listOf(
                "Что планируется?" to { sendText("что планируется?") },
                "Связаться" to { showContacts() },
                "Настройки" to {
                    startActivity(Intent(this, SettingsActivity::class.java))
                }
            )
            r.contains("связаться") || r.contains("контакт") -> listOf(
                "Что нового?" to { sendText("что нового?") },
                "Что планируется?" to { sendText("что планируется?") },
                "Настройки" to {
                    startActivity(Intent(this, SettingsActivity::class.java))
                }
            )
            else -> listOf(
                "Что нового?" to { sendText("что нового?") },
                "Что планируется?" to { sendText("что планируется?") },
                "Связаться с разработчиком" to { showContacts() }
            )
        }
        showSuggestions(chips)
    }

    private fun showSuggestions(chips: List<Pair<String, () -> Unit>>) {
        suggestionsRow.removeAllViews()
        chips.forEach { (label, action) ->
            val chip = TextView(this).apply {
                text = label
                textSize = 13f
                setTextColor(palette.textPrimary)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(18).toFloat()
                    setColor(palette.surface)
                    setStroke(dp(1), palette.divider)
                }
                setPadding(dp(12), dp(8), dp(12), dp(8))
                isClickable = true
                setOnClickListener { action() }
            }
            suggestionsRow.addView(
                chip,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(8) }
            )
        }
        scrollToBottom()
    }

    private fun addMessage(message: String, isUser: Boolean): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (isUser) Gravity.END else Gravity.START
            setPadding(0, dp(4), 0, dp(4))
        }

        val bubble = TextView(this).apply {
            text = message
            textSize = 15f
            setTextColor(if (isUser) 0xFFFFFFFF.toInt() else palette.textPrimary)
            background = roundedBackground(
                if (isUser) palette.accentAlt else palette.surface,
                16
            )
            setPadding(dp(14), dp(10), dp(14), dp(10))
            maxWidth = (resources.displayMetrics.widthPixels * 0.8f).toInt()
            setOnLongClickListener {
                showMessageActions(message)
                true
            }
        }

        row.addView(bubble, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        messagesLayout.addView(row)
        scrollToBottom()
        return row
    }

    private fun scrollToBottom() {
        scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }
    }

    private fun showMessageActions(message: String) {
        val items = arrayOf("Копировать", "Спросить по фрагменту", "Поделиться")
        AlertDialog.Builder(this)
            .setTitle("Сообщение")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> copyToClipboard(message)
                    1 -> askAboutFragment(message)
                    2 -> shareText(message)
                }
            }
            .show()
    }

    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("BatteryInfo", text))
        Toast.makeText(this, "Скопировано", Toast.LENGTH_SHORT).show()
    }

    private fun askAboutFragment(text: String) {
        val fragment = text.take(300).replace("\n", " ")
        inputField.setText("По фрагменту: «$fragment»\nВопрос: ")
        inputField.requestFocus()
        inputField.setSelection(inputField.text.length)
    }

    private fun shareText(text: String) {
        startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                },
                "Поделиться"
            )
        )
    }

    private fun showContacts() {
        val platforms = mutableListOf<Pair<String, String>>()

        val github = AppSettings.contactGithub(this)
        if (github.isNotBlank()) platforms.add("GitHub" to github)
        val telegram = AppSettings.contactTelegram(this)
        if (telegram.isNotBlank()) platforms.add("Telegram" to telegram)
        val email = AppSettings.contactEmail(this)
        if (email.isNotBlank()) platforms.add("Email" to email)
        val vk = AppSettings.contactVk(this)
        if (vk.isNotBlank()) platforms.add("VK" to vk)
        val discord = AppSettings.contactDiscord(this)
        if (discord.isNotBlank()) platforms.add("Discord" to discord)

        if (platforms.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Связаться")
                .setMessage("Контакты пока не настроены.")
                .setPositiveButton(android.R.string.ok, null)
                .show()
            return
        }

        val names = platforms.map { it.first }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Связаться с разработчиком")
            .setItems(names) { _, which -> openLink(platforms[which].second) }
            .show()
    }

    private fun openLink(value: String) {
        try {
            val uri = when {
                value.startsWith("http") || value.startsWith("mailto:") -> Uri.parse(value)
                value.contains("@") -> Uri.parse("mailto:$value")
                else -> Uri.parse("https://$value")
            }
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            Toast.makeText(this, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show()
        }
    }

    private fun roundedBackground(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radius).toFloat()
            setColor(color)
        }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

    companion object {
        private const val MENU_CONTACT = 1
        private const val SECRET_ADMIN_WORD = "admin"
    }
}
