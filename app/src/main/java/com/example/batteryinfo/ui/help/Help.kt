package com.example.batteryinfo.ui.help

import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Долгое нажатие на элемент открывает справку по теме.
 * Не вешать на EditText и selectable TextView: там long-press
 * занят выделением текста и меню «Спросить AI» (см. AskAi.install).
 */
fun View.attachHelp(title: CharSequence, topic: HelpTopic) {
    setOnLongClickListener {
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        HelpSheet.show(context, title, topic)
        true
    }
}
