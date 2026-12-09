package com.example.batteryinfo.data

import android.content.Context
import android.util.Log
import com.example.batteryinfo.R
import org.json.JSONArray

object GitHubReleases {
    private const val TAG = "GitHubReleases"
    private const val API_PATH = "/releases?per_page=3"

    data class ReleaseNote(val tag: String, val name: String, val body: String)

    sealed class Result {
        data class Ok(val releases: List<ReleaseNote>) : Result()
        data class Error(val message: String) : Result()
    }

    fun fetchRecent(context: Context): Result =
        when (val response = GitHubApi.get(context, API_PATH)) {
            is GitHubApi.Result.NetworkError ->
                Result.Error(GitHubApi.networkErrorMessage(context, response.exception))
            is GitHubApi.Result.HttpError ->
                Result.Error(
                    GitHubApi.httpErrorMessage(context, response.code, response.rateLimited)
                )
            // GitHubReleases не передаёт ETag, поэтому NotModified здесь не ожидается.
            is GitHubApi.Result.NotModified ->
                Result.Error(context.getString(R.string.github_bad_response))
            is GitHubApi.Result.Ok -> parse(context, response.body)
        }

    private fun parse(context: Context, body: String): Result {
        return try {
            val array = JSONArray(body)
            val result = mutableListOf<ReleaseNote>()
            val betaAllowed = AppSettings.betaUpdatesEnabled(context)
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                // Pre-release показываем только при согласии на бета-обновления.
                if (item.optBoolean("prerelease") && !betaAllowed) continue
                result.add(
                    ReleaseNote(
                        tag = item.optString("tag_name"),
                        name = item.optString("name"),
                        body = item.optString("body")
                    )
                )
            }
            Result.Ok(result)
        } catch (e: Exception) {
            Log.w(TAG, "Не удалось разобрать список релизов", e)
            Result.Error(context.getString(R.string.github_bad_response))
        }
    }
}
