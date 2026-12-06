package com.example.batteryinfo.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Кратковременная память чата: переписка живёт 30 минут после последней активности.
 */
object ChatMemory {
    private const val PREFS_NAME = "chat_memory"
    private const val KEY_MESSAGES = "messages"
    private const val KEY_LAST_ACTIVITY = "last_activity"
    private const val TTL_MS = 30 * 60 * 1000L

    data class Message(val text: String, val isUser: Boolean)

    fun load(context: Context): List<Message> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val last = prefs.getLong(KEY_LAST_ACTIVITY, 0L)
        if (last == 0L || System.currentTimeMillis() - last > TTL_MS) {
            clear(context)
            return emptyList()
        }
        val raw = prefs.getString(KEY_MESSAGES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val item = array.getJSONObject(i)
                Message(item.optString("text"), item.optBoolean("user"))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(context: Context, messages: List<Message>) {
        val array = JSONArray()
        messages.forEach { message ->
            array.put(JSONObject().apply {
                put("text", message.text)
                put("user", message.isUser)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MESSAGES, array.toString())
            .putLong(KEY_LAST_ACTIVITY, System.currentTimeMillis())
            .apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}
