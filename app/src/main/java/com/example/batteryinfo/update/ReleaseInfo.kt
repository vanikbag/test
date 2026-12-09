package com.example.batteryinfo.update

/**
 * Разобранный GitHub-релиз BatteryInfo с данными APK-ассета.
 * [version] — имя тега без префикса «v» (например, 0.0.2-beta.11).
 */
data class ReleaseInfo(
    val version: String,
    val tag: String,
    val name: String,
    val notes: String,
    val apkUrl: String,
    val assetApiUrl: String,
    val size: Long,
    val digest: String?,
    val publishedAt: String
)
