package com.chiaking.tv.common.settings

import android.content.ContentResolver
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import java.io.InputStream
import java.io.IOException
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.buffer
import okio.source

/** Opening, parsing and closing document-provider streams all happen off the UI thread. */
internal object SettingsDocumentIO {
    const val BACKUP_NAME = "chiaki-settings.json"
    private val backupDirectory = "${Environment.DIRECTORY_DOWNLOADS}/Chiaki"
    data class LocalBackup(val uri: Uri, val name: String)

    @RequiresApi(Build.VERSION_CODES.Q)
    suspend fun listDownloads(resolver: ContentResolver): List<LocalBackup> = withContext(Dispatchers.IO) {
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        resolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME),
            "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.IS_PENDING} = 0",
            arrayOf("$backupDirectory/"),
            "${MediaStore.MediaColumns.DATE_ADDED} DESC, ${MediaStore.MediaColumns._ID} DESC"
        )?.use { cursor ->
            buildList {
                while(cursor.moveToNext()) {
                    val name = cursor.getString(1) ?: continue
                    if(name.endsWith(".json", ignoreCase = true))
                        add(LocalBackup(ContentUris.withAppendedId(collection, cursor.getLong(0)), name))
                }
            }
        } ?: emptyList()
    }

    suspend fun read(open: () -> InputStream?): SerializedSettings = withContext(Dispatchers.IO) {
        val stream = open() ?: throw IOException("Unable to open backup for reading")
        stream.source().buffer().use { parseSettingsImport(it) }
    }

    suspend fun write(json: String, open: () -> OutputStream?) = withContext(Dispatchers.IO) {
        writeJson(json, open)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    suspend fun writeToDownloads(json: String, resolver: ContentResolver): String = withContext(Dispatchers.IO) {
        val uri = resolver.insert(
            MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, BACKUP_NAME)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                put(MediaStore.MediaColumns.RELATIVE_PATH, backupDirectory)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        ) ?: throw IOException("Unable to create backup in Downloads")
        var published = false
        try {
            writeJson(json) { resolver.openOutputStream(uri) }
            val name = resolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)
                ?.use { if(it.moveToFirst()) it.getString(0) else null }
                ?: throw IOException("Unable to determine the backup file name")
            val changes = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            if(resolver.update(uri, changes, null, null) != 1)
                throw IOException("Unable to publish backup in Downloads")
            published = true
            "$backupDirectory/$name"
        } finally {
            if(!published) runCatching { resolver.delete(uri, null, null) }
        }
    }

    private fun writeJson(json: String, open: () -> OutputStream?) {
        val stream = open() ?: throw IOException("Unable to open backup for writing")
        stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
    }
}
