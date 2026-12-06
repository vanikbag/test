package com.example.batteryinfo.data

import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

object GitHubReleases {
    private const val API_URL = "https://api.github.com/repos/vanikbag/test/releases?per_page=3"

    data class ReleaseNote(val tag: String, val name: String, val body: String)

    fun fetchRecent(): List<ReleaseNote> {
        var connection: HttpURLConnection? = null
        return try {
            val http = URL(API_URL).openConnection() as HttpURLConnection
            connection = http
            http.connectTimeout = 10000
            http.readTimeout = 10000
            http.setRequestProperty("Accept", "application/vnd.github+json")
            http.setRequestProperty("User-Agent", "BatteryInfo")
            if (http.responseCode != 200) return emptyList()

            val response = http.inputStream.bufferedReader().use { it.readText() }
            val array = JSONArray(response)
            val result = mutableListOf<ReleaseNote>()
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                result.add(
                    ReleaseNote(
                        tag = item.optString("tag_name"),
                        name = item.optString("name"),
                        body = item.optString("body")
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        } finally {
            connection?.disconnect()
        }
    }
}
