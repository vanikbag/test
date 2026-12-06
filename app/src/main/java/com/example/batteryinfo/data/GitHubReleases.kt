package com.example.batteryinfo.data

import android.content.Context
import android.util.Log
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
                Result.Error(GitHubApi.networkErrorMessage(response.exception))
            is GitHubApi.Result.HttpError ->
                Result.Error(
                    GitHubApi.httpErrorMessage(context, response.code, response.rateLimited)
                )
            is GitHubApi.Result.Ok -> parse(response.body)
        }

    private fun parse(body: String): Result {
        return try {
            val array = JSONArray(body)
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
            Result.Ok(result)
        } catch (e: Exception) {
            Log.w(TAG, "Не удалось разобрать список релизов", e)
            Result.Error("GitHub вернул неожиданный ответ. Попробуйте позже.")
        }
    }
}
