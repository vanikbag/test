package com.example.batteryinfo.update

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.util.Log
import android.widget.Toast
import com.example.batteryinfo.BuildConfig
import com.example.batteryinfo.R
import com.example.batteryinfo.data.Changelog
import java.util.concurrent.Executors

object UpdateChecker {
    private const val TAG = "UpdateChecker"
    private const val PREFS_NAME = "update_prefs"
    private const val KEY_LAST_CHECK = "last_check"
    private const val CHECK_INTERVAL_MS = 24 * 60 * 60 * 1000L

    private val executor = Executors.newSingleThreadExecutor()

    fun check(activity: Activity, silentIfUpToDate: Boolean, force: Boolean = false) {
        val prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!force && now - prefs.getLong(KEY_LAST_CHECK, 0L) < CHECK_INTERVAL_MS) return

        if (!silentIfUpToDate) {
            Toast.makeText(activity, activity.getString(R.string.update_checking), Toast.LENGTH_SHORT).show()
        }

        executor.execute {
            val result = fetchLatestRelease(activity, useCache = !force)
            activity.runOnUiThread {
                handleResult(activity, prefs, result, silentIfUpToDate)
            }
        }
    }

    /**
     * Проверка при запуске приложения: не чаще раза в сутки (троттлинг в
     * [check]) и с ETag-кэшем, чтобы не тратить лимит GitHub.
     * Ручная проверка из настроек всегда принудительная.
     */
    fun checkOnStartup(activity: Activity) {
        check(activity, silentIfUpToDate = true, force = false)
    }

    private sealed class CheckResult {
        data class Available(val release: ReleaseInfo) : CheckResult()
        data class Failure(val title: String, val message: String) : CheckResult()
        object UpToDate : CheckResult()
    }

    private fun handleResult(
        activity: Activity,
        prefs: android.content.SharedPreferences,
        result: CheckResult,
        silent: Boolean
    ) {
        when (result) {
            is CheckResult.Available -> {
                // Отмечаем проверку только после успешного ответа GitHub.
                prefs.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
                if (!Version.isNewer(result.release.version, BuildConfig.VERSION_NAME)) {
                    if (!silent) {
                        showMessage(
                            activity,
                            activity.getString(R.string.update_title),
                            activity.getString(
                                R.string.update_up_to_date,
                                BuildConfig.VERSION_NAME
                            )
                        )
                    }
                } else if (
                    silent &&
                    UpdateStateStore.skippedVersion(activity) == result.release.version
                ) {
                    // Пропущенную версию не показываем при фоновой проверке;
                    // ручная проверка (silent=false) диалог покажет всегда.
                    Log.d(TAG, "Версия ${result.release.version} пропущена пользователем")
                } else {
                    showUpdateDialog(activity, result.release)
                }
            }
            is CheckResult.Failure -> {
                Log.w(TAG, "Проверка обновлений не удалась: ${result.title} — ${result.message}")
                if (!silent) {
                    AlertDialog.Builder(activity)
                        .setTitle(result.title)
                        .setMessage(result.message)
                        .setPositiveButton(activity.getString(R.string.retry)) { _, _ ->
                            check(activity, silentIfUpToDate = false, force = true)
                        }
                        .setNegativeButton(activity.getString(R.string.close), null)
                        .show()
                }
            }
            is CheckResult.UpToDate -> {
                prefs.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
                if (!silent) {
                    showMessage(
                        activity,
                        activity.getString(R.string.update_title),
                        activity.getString(R.string.update_up_to_date, BuildConfig.VERSION_NAME)
                    )
                }
            }
        }
    }

    private fun showUpdateDialog(activity: Activity, release: ReleaseInfo) {
        val notes = release.notes.take(1000).ifBlank {
            Changelog.forVersion(release.version)
                ?.let { Changelog.format(activity, listOf(it)) }
                ?: ""
        }
        val message = buildString {
            append(
                activity.getString(
                    R.string.update_installed_version,
                    BuildConfig.VERSION_NAME
                )
            )
            append(" ").append(
                activity.getString(R.string.update_download_question, release.version)
            )
            if (notes.isNotBlank()) {
                append("\n\n").append(
                    activity.getString(R.string.update_whats_new_block, notes)
                )
            }
            append("\n\n").append(activity.getString(R.string.update_play_protect_note))
        }

        AlertDialog.Builder(activity)
            .setTitle(activity.getString(R.string.update_available_title, release.version))
            .setMessage(message)
            .setPositiveButton(activity.getString(R.string.update_button)) { _, _ ->
                downloadAndInstall(activity, release)
            }
            .setNeutralButton(activity.getString(R.string.update_skip_version)) { _, _ ->
                UpdateStateStore.markSkipped(activity, release.version)
                Toast.makeText(
                    activity,
                    activity.getString(R.string.update_skipped_version, release.version),
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton(activity.getString(R.string.later), null)
            .show()
    }

    private fun showMessage(activity: Activity, title: String, message: String) {
        AlertDialog.Builder(activity)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun fetchLatestRelease(context: Context, useCache: Boolean): CheckResult {
        return when (val result = UpdateRepository.fetch(context, useCache)) {
            is UpdateRepository.FetchResult.Available -> CheckResult.Available(result.release)
            is UpdateRepository.FetchResult.Failure ->
                CheckResult.Failure(result.title, result.message)
            is UpdateRepository.FetchResult.NotModified -> CheckResult.UpToDate
        }
    }

    private fun downloadAndInstall(activity: Activity, release: ReleaseInfo) {
        val snap = UpdateStateStore.snapshot(activity)
        if (snap.state == UpdateStateStore.STATE_DOWNLOADING) {
            Toast.makeText(
                activity,
                activity.getString(R.string.update_in_progress, snap.percent),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        if (!UpdateService.start(activity, release)) {
            showMessage(
                activity,
                activity.getString(R.string.update_title),
                activity.getString(R.string.update_notif_failed_title)
            )
            return
        }
        Toast.makeText(
            activity,
            activity.getString(R.string.update_downloading),
            Toast.LENGTH_SHORT
        ).show()
    }
}
