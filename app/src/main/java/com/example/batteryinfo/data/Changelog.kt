package com.example.batteryinfo.data

/**
 * Локальный список изменений по версиям.
 * Хранится в приложении, поэтому работает без интернета.
 */
object Changelog {
    data class Entry(
        val version: String,
        val date: String,
        val changes: List<String>
    )

    val entries: List<Entry> = listOf(
        Entry(
            version = "1.5.0",
            date = "06.12.2026",
            changes = listOf(
                "Кнопки быстрых действий в чате: «Что нового?», «Что планируется?», «Связаться с разработчиком», «API-ключи».",
                "После каждого ответа помощник предлагает три вероятных следующих вопроса.",
                "Новая иконка приложения.",
                "Окно «Что нового» после обновления и список последних 3 релизов.",
                "Список изменений доступен в настройках и в чате.",
                "Исправлены ложные ошибки сети при проверке обновлений и скачивание APK из приватного репозитория."
            )
        ),
        Entry(
            version = "1.4.2",
            date = "06.12.2026",
            changes = listOf(
                "Автопроверка обновлений при каждом запуске приложения.",
                "Диалог обновления показывается только если новая версия действительно есть."
            )
        ),
        Entry(
            version = "1.4.1",
            date = "06.12.2026",
            changes = listOf(
                "Скачивание APK из приватного GitHub-репозитория с токеном.",
                "Корректная обработка редиректа GitHub на хранилище файлов."
            )
        ),
        Entry(
            version = "1.4.0",
            date = "06.12.2026",
            changes = listOf(
                "Точные сообщения об ошибках обновлений вместо «проверьте интернет».",
                "Кнопка «Повторить», логирование ошибок, отметка проверки только после успеха.",
                "Настройка GitHub-репозитория и токена в админ-панели.",
                "Инструкции по получению API-ключей для 6 AI-провайдеров: диалог и экран справки.",
                "Иллюстрации провайдеров."
            )
        ),
        Entry(
            version = "1.3.0",
            date = "05.12.2026",
            changes = listOf(
                "Настройки: тема, обновления и AI-помощник в одном месте.",
                "Админ-панель скрыта за секретным словом в чате."
            )
        ),
        Entry(
            version = "1.2.0",
            date = "04.12.2026",
            changes = listOf(
                "AI-помощник в чате.",
                "Контакты разработчика и админ-панель с PIN."
            )
        )
    )

    fun latest(count: Int = 3): List<Entry> = entries.take(count)

    fun forVersion(version: String): Entry? =
        entries.firstOrNull { it.version == version }

    fun format(entries: List<Entry>): String = entries.joinToString("\n\n") { entry ->
        val builder = StringBuilder("Версия ${entry.version} (${entry.date}):")
        entry.changes.forEach { change ->
            builder.append("\n• ").append(change)
        }
        builder.toString()
    }
}
