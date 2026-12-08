package com.example.batteryinfo.data

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException

/**
 * Отдаёт наружу (по временному разрешению) только файлы отчётов
 * из cacheDir/reports: недельная инфографика для шеринга.
 * Без androidx: минимальная реализация read-only ContentProvider.
 */
class ReportFileProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?
    ): Cursor? = null

    override fun getType(uri: Uri): String = "image/png"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<String>?
    ): Int = 0

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("read-only provider")
        val name = uri.lastPathSegment ?: throw FileNotFoundException("no file name")
        // Только простое имя файла: никакого выхода из каталога.
        if (!name.matches(Regex("[A-Za-z0-9._-]+"))) throw FileNotFoundException("bad name")
        val context = context ?: throw FileNotFoundException("no context")
        val file = File(File(context.cacheDir, "reports"), name)
        if (!file.isFile) throw FileNotFoundException(name)
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }
}
