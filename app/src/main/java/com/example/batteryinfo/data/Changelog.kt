package com.example.batteryinfo.data

import android.content.Context
import com.example.batteryinfo.R

/**
 * Локальный список изменений по версиям.
 * Тексты хранятся в строковых ресурсах и работают без интернета.
 */
object Changelog {
    data class Entry(
        val version: String,
        val date: String,
        val changesRes: Int
    )

    val entries: List<Entry> = listOf(
        Entry("0.0.1", "08.12.2026", R.array.changelog_0_0_1)
    )

    fun latest(count: Int = 3): List<Entry> = entries.take(count)

    fun forVersion(version: String): Entry? =
        entries.firstOrNull { it.version == version }

    fun format(context: Context, entries: List<Entry>): String =
        entries.joinToString("\n\n") { entry ->
            val changes = context.resources.getStringArray(entry.changesRes)
            buildString {
                append(context.getString(R.string.changelog_version, entry.version, entry.date))
                changes.forEach { change ->
                    append("\n• ").append(change)
                }
            }
        }
}
