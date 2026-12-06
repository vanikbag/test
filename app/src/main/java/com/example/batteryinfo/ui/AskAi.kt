package com.example.batteryinfo.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.widget.TextView
import com.example.batteryinfo.R
import com.example.batteryinfo.ui.screen.ChatActivity

/**
 * Пункт «Спросить AI» в меню выделения текста: открывает чат и сразу
 * отправляет вопрос по выделенному фрагменту.
 */
object AskAi {
    private const val MENU_ASK_AI = 300

    fun question(context: Context, fragment: String): String =
        context.getString(R.string.ai_explain_question, fragment.trim().take(500))

    fun openChat(context: Context, fragment: String) {
        if (fragment.isBlank()) return
        val intent = Intent(context, ChatActivity::class.java)
            .putExtra(ChatActivity.EXTRA_AUTO_QUESTION, question(context, fragment))
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun install(textView: TextView) {
        textView.setTextIsSelectable(true)
        val previous = textView.customSelectionActionModeCallback
        textView.setCustomSelectionActionModeCallback(object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean =
                previous?.onCreateActionMode(mode, menu) ?: true

            override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean {
                previous?.onPrepareActionMode(mode, menu)
                if (menu.findItem(MENU_ASK_AI) == null) {
                    menu.add(
                        Menu.NONE,
                        MENU_ASK_AI,
                        0,
                        textView.context.getString(R.string.ask_ai)
                    )
                }
                return true
            }

            override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                if (item.itemId == MENU_ASK_AI) {
                    val start = textView.selectionStart
                    val end = textView.selectionEnd
                    if (start >= 0 && end > start) {
                        openChat(textView.context, textView.text.substring(start, end))
                    }
                    mode.finish()
                    return true
                }
                return previous?.onActionItemClicked(mode, item) ?: false
            }

            override fun onDestroyActionMode(mode: ActionMode) {
                previous?.onDestroyActionMode(mode)
            }
        })
    }
}
