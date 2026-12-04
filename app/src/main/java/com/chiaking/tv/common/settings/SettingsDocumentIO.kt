package com.chiaking.tv.common.settings

import android.content.ContentResolver
import android.content.ContentValues
import android.os.Build
import android.os.Environment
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

    suspend fun read(open: () -> InputStream?): SerializedSettings = withContext(Dispatchers.IO) {
        val stream = open() ?: throw IOException("Unable to open backup for reading")
        stream.source().buffer().use { parseSettingsImport(it) }
    }

    suspend fun write(json: String, open: () -> OutputStream?) = withContext(Dispatchers.IO) {
        writeJson(json, open)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    suspend fun writeToDownloads(json: String, resolver: ContentResolver): String = withContext(Dispatchers.IO) {
        val directory = "${Environment.DIRECTORY_DOWNLOADS}/Chiaki"
        val uri = resolver.insert(
            MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, BACKUP_NAME)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                put(MediaStore.MediaColumns.RELATIVE_PATH, directory)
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
            "$directory/$name"
        } finally {
            if(!published) runCatching { resolver.delete(uri, null, null) }
        }
    }

    private fun writeJson(json: String, open: () -> OutputStream?) {
        val stream = open() ?: throw IOException("Unable to open backup for writing")
        stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
    }
}
