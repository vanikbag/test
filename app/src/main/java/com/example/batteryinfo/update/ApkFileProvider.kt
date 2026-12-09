package com.example.batteryinfo.update

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException

class ApkFileProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        val ctx = context ?: throw FileNotFoundException("No context")
        val fileName = uri.lastPathSegment?.let { File(it).name }
            ?: throw FileNotFoundException("No file name")
        if (fileName.isBlank()) throw FileNotFoundException("No file name")

        // APK обновлений живёт в filesDir/updates, а CSV/JSON-шаринг из
        // ToolsData — в cacheDir. Разрешаем apk только из updates (и legacy
        // cache как запасной вариант), остальные типы — только из cacheDir.
        val allowedDirs = if (fileName.endsWith(".apk", ignoreCase = true)) {
            listOf(File(ctx.filesDir, "updates"), ctx.cacheDir)
        } else {
            listOf(ctx.cacheDir)
        }
        for (dir in allowedDirs) {
            val candidate = File(dir, fileName)
            val canonicalDir = dir.canonicalFile
            val canonicalFile = candidate.canonicalFile
            if (!canonicalFile.path.startsWith(canonicalDir.path + File.separator)) {
                continue
            }
            if (canonicalFile.exists()) {
                return ParcelFileDescriptor.open(
                    canonicalFile,
                    ParcelFileDescriptor.MODE_READ_ONLY
                )
            }
        }
        throw FileNotFoundException(fileName)
    }

    override fun getType(uri: Uri): String = when {
        uri.lastPathSegment?.endsWith(".csv") == true -> "text/csv"
        uri.lastPathSegment?.endsWith(".json") == true -> "application/json"
        uri.lastPathSegment?.endsWith(".m4a") == true -> "audio/mp4"
        else -> "application/vnd.android.package-archive"
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = 0

    companion object {
        const val AUTHORITY = "com.example.batteryinfo.apkprovider"
    }
}
