package com.example.batteryinfo.ui.screen

import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.text.InputType
import android.util.TypedValue
import android.view.ActionMode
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
import com.example.batteryinfo.R
import com.example.batteryinfo.ai.ChatClient
import com.example.batteryinfo.data.AppSettings
import com.example.batteryinfo.data.BatteryHistory
import com.example.batteryinfo.data.BatteryReport
import com.example.batteryinfo.data.BatterySample
import com.example.batteryinfo.data.BatteryStats
import com.example.batteryinfo.data.ChatMemory
import com.example.batteryinfo.ui.BaseActivity
import com.example.batteryinfo.ui.theme.AppPalette
import com.example.batteryinfo.ui.theme.LanguagePrefs
import com.example.batteryinfo.ui.theme.ThemeHelper
import com.example.batteryinfo.ui.theme.appPalette
import com.example.batteryinfo.update.UpdateChecker
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class ChatActivity : BaseActivity() {

    private lateinit var palette: AppPalette
    private lateinit var messagesLayout: LinearLayout
    private lateinit var suggestionsRow: LinearLayout
    private lateinit var scrollView: ScrollView
    private lateinit var inputField: EditText
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private val conversation = mutableListOf<ChatMemory.Message>()
    private var suggestionGeneration = 0
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = ThemeHelper.applyTheme(this)
        super.onCreate(savedInstanceState)
        palette = appPalette(isDark)

        actionBar?.title = getString(R.string.chat_title)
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
            hint = getString(R.string.chat_input_hint)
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

        val micButton = Button(this).apply {
            text = "🎤"
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            backgroundTintList = ColorStateList.valueOf(palette.accent)
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(10), 0, dp(10), 0)
            setOnClickListener { startVoiceInput() }
        }

        inputRow.addView(
            inputField,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(8)
            }
        )
        inputRow.addView(micButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = dp(8) })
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

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                applyTtsLanguage()
            }
        }

        val saved = ChatMemory.load(this)
        if (saved.isEmpty()) {
            addMessage(
                AppSettings.chatGreeting(this).ifBlank { getString(R.string.chat_greeting) },
                false
            )
        } else {
            conversation.addAll(saved)
            saved.forEach { message -> addMessage(message.text, message.isUser) }
        }
        showStartSuggestions()

        val autoQuestion = intent.getStringExtra(EXTRA_AUTO_QUESTION)
        if (autoQuestion != null && savedInstanceState == null) {
            intent.removeExtra(EXTRA_AUTO_QUESTION)
            suggestionsRow.post { sendInternal(autoQuestion, autoQuestion) }
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        executor.shutdown()
        super.onDestroy()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_VOICE && resultCode == RESULT_OK) {
            val text = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!text.isNullOrBlank()) {
                val scores = data?.getFloatArrayExtra(RecognizerIntent.EXTRA_CONFIDENCE_SCORES)
                val confidence = scores?.firstOrNull() ?: 1f
                inputField.setText(text)
                if (confidence >= LOW_CONFIDENCE) {
                    sendMessage()
                } else {
                    // Распознавание неуверенное: даём проверить текст перед отправкой.
                    inputField.requestFocus()
                    inputField.setSelection(text.length)
                    Toast.makeText(
                        this,
                        getString(R.string.voice_check_text),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menu.add(Menu.NONE, MENU_CONTACT, Menu.NONE, getString(R.string.chat_menu_contact))
            .setIcon(R.drawable.ic_contact)
            .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        menu.add(Menu.NONE, MENU_SPEAK_LAST, Menu.NONE, getString(R.string.speak_last))
            .setIcon(R.drawable.ic_speaker)
            .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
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
        if (item.itemId == MENU_SPEAK_LAST) {
            speakLastReply()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun sendMessage() {
        val text = inputField.text.toString().trim()
        if (text.isEmpty()) return
        inputField.setText("")
        sendInternal(text, text)
    }

    /** Отправляет каноническую команду, но показывает пользователю локализованный текст. */
    private fun sendCommand(command: String, display: String) {
        sendInternal(command, display)
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, LanguagePrefs.get(this@ChatActivity))
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.voice_prompt))
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            startActivityForResult(intent, REQUEST_VOICE)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, getString(R.string.voice_unavailable), Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.voice_unavailable), Toast.LENGTH_SHORT).show()
        }
    }

    /** Настраивает голос синтеза под текущий язык приложения. */
    private fun applyTtsLanguage() {
        val engine = tts ?: return
        val candidates = when (LanguagePrefs.get(this)) {
            LanguagePrefs.LANG_HY -> listOf(Locale("hy", "AM"), Locale("hy"))
            LanguagePrefs.LANG_RU -> listOf(Locale("ru", "RU"), Locale("ru"))
            else -> listOf(Locale("en", "US"), Locale("en"))
        }
        var applied = false
        for (locale in candidates) {
            val result = engine.setLanguage(locale)
            if (result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED &&
                result != TextToSpeech.ERROR
            ) {
                applied = true
                break
            }
        }
        if (!applied) {
            engine.setLanguage(Locale.getDefault())
        }
    }

    /** Озвучивает последний ответ ассистента; повторное нажатие останавливает. */
    private fun speakLastReply() {
        val lastReply = conversation.lastOrNull { !it.isUser }?.text
        if (lastReply.isNullOrBlank()) return
        if (tts?.isSpeaking == true) {
            tts?.stop()
        } else {
            tts?.speak(lastReply, TextToSpeech.QUEUE_FLUSH, null, "chat_last")
        }
    }

    private fun sendInternal(command: String, display: String) {
        if (command.equals(SECRET_ADMIN_WORD, ignoreCase = true) ||
            command.equals("#$SECRET_ADMIN_WORD", ignoreCase = true)
        ) {
            startActivity(Intent(this, AdminActivity::class.java))
            return
        }

        if (handleLanguageCommand(command, display)) return

        addMessage(display, true)
        remember(display, true)
        val history = conversation.dropLast(1)
        val typingRow = addMessage(getString(R.string.chat_typing), false)
        suggestionGeneration += 1
        val generation = suggestionGeneration

        // Collect and prepend data for data commands
        val processedCommand = processDataCommand(command)

        executor.execute {
            val reply = ChatClient.reply(this, processedCommand, history)
            // AI может попросить сменить язык маркером вида «LANGUAGE: en».
            val languageCode = if (reply.fromAi) matchLanguageReply(reply.text) else null

            runOnUiThread {
                messagesLayout.removeView(typingRow)
                if (languageCode != null) {
                    finishLanguageSwitch(languageCode)
                } else {
                    addMessage(reply.text, false)
                    remember(reply.text, false)
                    showSuggestionsFor(command, reply.text)
                }
            }

            if (reply.fromAi && languageCode == null) {
                // Предугадываем, какие вопросы пользователь может задать дальше.
                val followUps = ChatClient.suggestFollowUps(this, command, reply.text)
                if (followUps.size >= 3) {
                    runOnUiThread {
                        if (generation == suggestionGeneration) {
                            showSuggestions(followUps.take(3).map { question ->
                                question to {
                                    inputField.setText(question)
                                    sendMessage()
                                }
                            })
                        }
                    }
                }
            }
        }
    }

    private fun remember(text: String, isUser: Boolean) {
        conversation.add(ChatMemory.Message(text, isUser))
        while (conversation.size > 50) {
            conversation.removeAt(0)
        }
        ChatMemory.save(this, conversation)
    }

    /**
     * Понимает просьбы сменить язык — текстом и голосом, на любом из трёх языков.
     * Примеры: «смени язык на английский», «switch language», «փոխիր լեզուն».
     */
    private fun handleLanguageCommand(command: String, display: String): Boolean {
        val normalized = normalizeForCommand(command)
        val request = LANGUAGE_REQUESTS.any { normalized.contains(it) } ||
                normalized in LANGUAGE_SINGLE_WORDS
        val target = detectLanguageTarget(normalized)

        if (!request) {
            // Простое упоминание языка («английский», «на русском», «en») — меняем,
            // но вопросы вроде «что по-английски?» отдаём AI.
            val plainChoice = target != null &&
                    !looksLikeQuestion(command, normalized) &&
                    normalized.length <= 30 &&
                    normalized.split(' ').count { it.isNotBlank() } <= 4
            if (!plainChoice) return false
        }

        addMessage(display, true)
        remember(display, true)

        if (target != null) {
            finishLanguageSwitch(target)
        } else {
            showLanguagePicker()
        }
        return true
    }

    private fun looksLikeQuestion(command: String, normalized: String): Boolean =
        command.trim().endsWith("?") ||
                QUESTION_STARTS.any { normalized.startsWith(it) }

    /** Ловит ответ AI вида «LANGUAGE: en» — просьбу сменить язык приложения. */
    private fun matchLanguageReply(text: String): String? =
        LANGUAGE_REPLY_MARKER.find(text)?.groupValues?.get(1)?.lowercase()

    private fun detectLanguageTarget(normalized: String): String? {
        val words = normalized.split(' ').filter { it.isNotBlank() }.toSet()
        fun matches(markers: List<String>, codes: Set<String>): Boolean =
            markers.any { normalized.contains(it) } || words.any { it in codes }

        val found = listOfNotNull(
            LanguagePrefs.LANG_RU.takeIf { matches(LANGUAGE_MARKERS_RU, LANGUAGE_CODES_RU) },
            LanguagePrefs.LANG_EN.takeIf { matches(LANGUAGE_MARKERS_EN, LANGUAGE_CODES_EN) },
            LanguagePrefs.LANG_HY.takeIf { matches(LANGUAGE_MARKERS_HY, LANGUAGE_CODES_HY) }
        )
        // При неоднозначности («русский и английский») не угадываем.
        return found.singleOrNull()
    }

    private fun finishLanguageSwitch(language: String) {
        if (LanguagePrefs.get(this) == language) {
            val reply = getString(R.string.chat_language_current, LanguagePrefs.label(language))
            addMessage(reply, false)
            remember(reply, false)
            showStartSuggestions()
            return
        }

        LanguagePrefs.set(this, language)
        // Ответ сразу на новом языке — видно, что переключение сработало.
        val reply = LanguagePrefs.wrap(this)
            .getString(R.string.chat_language_switched, LanguagePrefs.label(language))
        addMessage(reply, false)
        remember(reply, false)
        applyTtsLanguage()
        // Пересоздаём экран: интерфейс чата заговорит на новом языке,
        // главный экран подхватит его в onResume.
        recreate()
    }

    private fun showLanguagePicker() {
        val languages = listOf(
            LanguagePrefs.LANG_RU,
            LanguagePrefs.LANG_EN,
            LanguagePrefs.LANG_HY
        )
        val labels = languages.map { LanguagePrefs.label(it) }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.chat_language_choose))
            .setItems(labels) { _, which -> finishLanguageSwitch(languages[which]) }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    /** Приводит текст к виду для сравнения: регистр, пунктуация и пробелы не важны. */
    private fun normalizeForCommand(text: String): String =
        text.lowercase()
            .replace("ё", "е")
            .replace("'", "")
            .replace("’", "")
            .replace(Regex("[\\p{Punct}«»„“”…։]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun showStartSuggestions() {
        showSuggestions(
            listOf(
                getString(R.string.chip_whats_new) to {
                    sendCommand("что нового?", getString(R.string.chip_whats_new))
                },
                getString(R.string.chip_show_battery) to {
                    sendCommand("показать заряд", getString(R.string.chip_show_battery))
                },
                getString(R.string.chip_tips) to {
                    sendCommand("советы", getString(R.string.chip_tips))
                },
                getString(R.string.chip_analyze_battery) to {
                    sendCommand(BatteryReport.build(this), getString(R.string.chip_analyze_battery))
                },
                getString(R.string.chip_data_spent) to {
                    sendCommand("сколько потратил", getString(R.string.chip_data_spent))
                },
                getString(R.string.chip_data_anomalies) to {
                    sendCommand("покажи аномалии", getString(R.string.chip_data_anomalies))
                },
                getString(R.string.chip_data_temp) to {
                    sendCommand("температура за сутки", getString(R.string.chip_data_temp))
                },
                getString(R.string.chip_check_updates) to {
                    UpdateChecker.check(this, silentIfUpToDate = false, force = true)
                },
                getString(R.string.chip_open_settings) to {
                    startActivity(Intent(this, SettingsActivity::class.java))
                },
                getString(R.string.chip_language) to { showLanguagePicker() },
                getString(R.string.chip_contact_dev) to { showContacts() },
                getString(R.string.chip_api_keys) to {
                    startActivity(Intent(this, ApiKeysHelpActivity::class.java))
                }
            )
        )
    }

    private fun showSuggestionsFor(question: String, reply: String) {
        val q = question.lowercase()
        val r = reply.lowercase()
        val chips = when {
            q.contains("ключ") || q.contains("key") || q.contains("բանալի") ||
                    r.contains("api") || r.contains("ключ") || r.contains("key") -> listOf(
                getString(R.string.chip_get_key) to {
                    startActivity(Intent(this, ApiKeysHelpActivity::class.java))
                },
                getString(R.string.chip_ai_settings) to {
                    startActivity(Intent(this, SettingsActivity::class.java))
                },
                getString(R.string.chip_whats_new) to {
                    sendCommand("что нового?", getString(R.string.chip_whats_new))
                }
            )
            q.contains("план") || q.contains("plan") || q.contains("պլան") ||
                    r.contains("планируется") || r.contains("plan") -> listOf(
                getString(R.string.chip_whats_new) to {
                    sendCommand("что нового?", getString(R.string.chip_whats_new))
                },
                getString(R.string.chip_contact) to { showContacts() },
                getString(R.string.chip_settings) to {
                    startActivity(Intent(this, SettingsActivity::class.java))
                }
            )
            q.contains("нов") || q.contains("new") || q.contains("նոր") ||
                    r.contains("обновлен") || r.contains("изменен") ||
                    r.contains("update") || r.contains("change") -> listOf(
                getString(R.string.chip_roadmap) to {
                    sendCommand("что планируется?", getString(R.string.chip_roadmap))
                },
                getString(R.string.chip_contact) to { showContacts() },
                getString(R.string.chip_settings) to {
                    startActivity(Intent(this, SettingsActivity::class.java))
                }
            )
            q.contains("связ") || q.contains("contact") || q.contains("կապ") ||
                    r.contains("связаться") || r.contains("контакт") ||
                    r.contains("contact") -> listOf(
                getString(R.string.chip_whats_new) to {
                    sendCommand("что нового?", getString(R.string.chip_whats_new))
                },
                getString(R.string.chip_roadmap) to {
                    sendCommand("что планируется?", getString(R.string.chip_roadmap))
                },
                getString(R.string.chip_settings) to {
                    startActivity(Intent(this, SettingsActivity::class.java))
                }
            )
            else -> listOf(
                getString(R.string.chip_whats_new) to {
                    sendCommand("что нового?", getString(R.string.chip_whats_new))
                },
                getString(R.string.chip_roadmap) to {
                    sendCommand("что планируется?", getString(R.string.chip_roadmap))
                },
                getString(R.string.chip_contact_dev) to { showContacts() }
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

        val bubble = TextView(this)
        bubble.text = message
        bubble.textSize = 15f
        bubble.setTextColor(if (isUser) 0xFFFFFFFF.toInt() else palette.textPrimary)
        bubble.background = roundedBackground(
            if (isUser) palette.accentAlt else palette.surface,
            16
        )
        bubble.setPadding(dp(14), dp(10), dp(14), dp(10))
        bubble.maxWidth = (resources.displayMetrics.widthPixels * 0.8f).toInt()
        bubble.setTextIsSelectable(true)
        bubble.setCustomSelectionActionModeCallback(object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean = true

            override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean {
                if (menu.findItem(MENU_ASK_FRAGMENT) == null) {
                    menu.add(
                        Menu.NONE,
                        MENU_ASK_FRAGMENT,
                        0,
                        this@ChatActivity.getString(R.string.msg_action_ask_fragment)
                    )
                }
                if (menu.findItem(MENU_SPEAK) == null) {
                    menu.add(
                        Menu.NONE,
                        MENU_SPEAK,
                        1,
                        this@ChatActivity.getString(R.string.speak)
                    )
                }
                return true
            }

            override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                if (item.itemId == MENU_ASK_FRAGMENT) {
                    val start = bubble.selectionStart
                    val end = bubble.selectionEnd
                    if (start >= 0 && end > start) {
                        askAboutFragment(bubble.text.substring(start, end))
                    }
                    mode.finish()
                    return true
                }
                if (item.itemId == MENU_SPEAK) {
                    val start = bubble.selectionStart
                    val end = bubble.selectionEnd
                    if (start >= 0 && end > start) {
                        tts?.speak(
                            bubble.text.substring(start, end),
                            TextToSpeech.QUEUE_FLUSH,
                            null,
                            "chat"
                        )
                    }
                    mode.finish()
                    return true
                }
                return false
            }

            override fun onDestroyActionMode(mode: ActionMode) {}
        })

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

    private fun askAboutFragment(text: String) {
        val fragment = text.take(300).replace("\n", " ")
        inputField.setText(getString(R.string.msg_quote_prefix, fragment))
        inputField.requestFocus()
        inputField.setSelection(inputField.text.length)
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
                .setTitle(getString(R.string.contacts_title))
                .setMessage(getString(R.string.contacts_empty))
                .setPositiveButton(android.R.string.ok, null)
                .show()
            return
        }

        val names = platforms.map { it.first }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.contacts_dev_title))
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
            Toast.makeText(this, getString(R.string.link_open_failed), Toast.LENGTH_SHORT).show()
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

    /** Process data commands by collecting local battery data and prepending it. */
    private fun processDataCommand(command: String): String {
        val lower = command.lowercase()
        val weeks = 1 // default 1 week
        return when (lower) {
            "сколько потратил", "потратил батарею", "spent battery" -> {
                val stats = BatteryHistory.getStats(this, weeks)
                buildDataSpentPrompt(stats, lower)
            }
            "покажи аномалии", "anomalies" -> {
                val anomaliesText = collectAnomaliesText(this, weeks)
                buildAnomaliesPrompt(anomaliesText, lower)
            }
            "температура за сутки", "temperature day" -> {
                val lastDays = BatteryHistory.getLastDays(this, 1)
                buildTempPrompt(lastDays, lower)
            }
            else -> command
        }
    }

    /** Collect anomalies text: fastest discharge day and max temperature */
    private fun collectAnomaliesText(context: Context, days: Int): String {
        val samples = BatteryHistory.getLastDays(context, days)
        if (samples.isEmpty()) return ""

        // Find day with fastest discharge
        var fastestDischarge = 0f
        for (i in 1 until samples.size) {
            val previous = samples[i - 1]
            val current = samples[i]
            val hours = (current.time - previous.time).toDouble() / 3_600_000.0
            if (hours <= 0) continue
            val discharge = previous.level - current.level
            if (discharge > fastestDischarge) {
                fastestDischarge = discharge.toFloat()
            }
        }

        // Find max temperature
        val maxTemp = samples.maxOfOrNull { it.temperature }
        val tempPart = if (maxTemp != null && maxTemp > 0f) {
            "максимальная температура ${maxTemp.toInt()}°C"
        } else {
            ""
        }

        val dischargePart = if (fastestDischarge > 0) {
            "быстрый разряд: ${fastestDischarge}%"
        } else {
            ""
        }

        return listOf(dischargePart, tempPart).filter { it.isNotEmpty() }.joinToString(" | ")
    }

    /** Prompt for data spent: format is "time level% temp°C status" */
    private fun buildDataSpentPrompt(stats: BatteryStats?, original: String): String {
        val question = if (original.contains("week")) "за последнюю неделю" else "за сегодня"
        val prefix = if (stats != null) {
            "Данные за $question: мин ${stats.minLevel}%, макс ${stats.maxLevel}%, средний расход ${stats.avgPercentPerHour}%/ч. "
        } else {
            "Данные недоступны. "
        }
        return prefix
    }

    /** Prompt for anomalies */
    private fun buildAnomaliesPrompt(anomalies: String, original: String): String {
        val question = if (original.contains("week")) "за неделю" else "за день"
        return "Аномалии за $question: $anomalies. "
    }

    /** Prompt for temperature */
    private fun buildTempPrompt(lastDays: List<BatterySample>, original: String): String {
        val question = if (original.contains("day")) "за день" else "за неделю"
        if (lastDays.isEmpty()) return "Данные температуры недоступны. "
        val maxTemp = lastDays.maxOfOrNull { it.temperature }?.takeIf { it > 0f }
        val tempStr = if (maxTemp != null) "${maxTemp.toInt()}°C" else "нет данных"
        return "Температура за $question: $tempStr. "
    }

    companion object {
        const val EXTRA_AUTO_QUESTION = "auto_question"
        private const val MENU_CONTACT = 1
        private const val MENU_SPEAK_LAST = 2
        private const val MENU_ASK_FRAGMENT = 100
        private const val MENU_SPEAK = 101
        private const val REQUEST_VOICE = 31
        private const val SECRET_ADMIN_WORD = "aaa"

        /** Ниже этой уверенности распознавания текст не отправляем сразу, а даём проверить. */
        private const val LOW_CONFIDENCE = 0.6f

        private val LANGUAGE_REQUESTS = listOf(
            "смени язык", "сменить язык", "смена языка", "переключи язык",
            "поменяй язык", "измени язык", "язык приложения",
            "change language", "switch language", "set language",
            "change the language", "language to",
            "փոխիր լեզու", "փոխել լեզու", "լեզուն փոխիր", "լեզուի փոփոխում"
        )

        private val LANGUAGE_SINGLE_WORDS = setOf("язык", "language", "լեզու")

        private val QUESTION_STARTS = listOf(
            "что ", "как ", "почему ", "зачем ", "когда ", "где ", "кто ",
            "what ", "how ", "why ", "when ", "where ", "is ", "are ",
            "do ", "does ", "can ",
            "ինչ ", "ինչպես ", "որտեղ ", "երբ ", "ինչու "
        )

        private val LANGUAGE_MARKERS_RU = listOf("русск", "россий", "по русски")
        private val LANGUAGE_CODES_RU = setOf("ru", "rus")
        private val LANGUAGE_MARKERS_EN = listOf("english", "английск", "по английск")
        private val LANGUAGE_CODES_EN = setOf("en", "eng")
        private val LANGUAGE_MARKERS_HY = listOf("armenian", "армянск", "հայերեն")
        private val LANGUAGE_CODES_HY = setOf("hy", "arm")

        private val LANGUAGE_REPLY_MARKER = Regex("(?i)LANGUAGE:\\s*(ru|en|hy)\\b")
    }
}
