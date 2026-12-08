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
        Entry("0.0.1", "08.12.2026", R.array.changelog_0_0_1),
        Entry("1.10.0", "06.12.2026", R.array.changelog_1_10_0),
        Entry("1.9.2", "06.12.2026", R.array.changelog_1_9_2),
        Entry("1.9.1", "06.12.2026", R.array.changelog_1_9_1),
        Entry("1.9.0", "06.12.2026", R.array.changelog_1_9_0),
        Entry("1.8.7", "06.12.2026", R.array.changelog_1_8_7),
        Entry("1.8.6", "06.12.2026", R.array.changelog_1_8_6),
        Entry("1.8.5", "06.12.2026", R.array.changelog_1_8_5),
        Entry("1.8.4", "06.12.2026", R.array.changelog_1_8_4),
        Entry("1.8.3", "06.12.2026", R.array.changelog_1_8_3),
        Entry("1.8.2", "06.12.2026", R.array.changelog_1_8_2),
        Entry("1.8.1", "06.12.2026", R.array.changelog_1_8_1),
        Entry("1.8.0", "06.12.2026", R.array.changelog_1_8_0),
        Entry("1.7.0", "06.12.2026", R.array.changelog_1_7_0),
        Entry("1.6.0", "06.12.2026", R.array.changelog_1_6_0),
        Entry("1.5.2", "06.12.2026", R.array.changelog_1_5_2),
        Entry("1.5.1", "06.12.2026", R.array.changelog_1_5_1),
        Entry("1.5.0", "06.12.2026", R.array.changelog_1_5_0),
        Entry("1.4.2", "06.12.2026", R.array.changelog_1_4_2),
        Entry("1.4.1", "06.12.2026", R.array.changelog_1_4_1),
        Entry("1.4.0", "06.12.2026", R.array.changelog_1_4_0),
        Entry("1.3.0", "05.12.2026", R.array.changelog_1_3_0),
        Entry("1.2.0", "04.12.2026", R.array.changelog_1_2_0)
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
