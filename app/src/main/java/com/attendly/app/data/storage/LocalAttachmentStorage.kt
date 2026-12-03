package com.attendly.app.data.storage

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class StoredAttachment(
    val absolutePath: String,
    val displayName: String,
    val mimeType: String?
)

@Singleton
class LocalAttachmentStorage @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val attachmentsDir: File
        get() = File(context.filesDir, "attachments").apply { mkdirs() }

    suspend fun copyFromUri(uri: Uri): StoredAttachment? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val displayName = queryDisplayName(uri) ?: "attachment_${System.currentTimeMillis()}"
        val mimeType = resolver.getType(uri)
        val safeName = displayName.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
        val destFile = File(attachmentsDir, "${UUID.randomUUID()}_$safeName")

        resolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return@withContext null

        StoredAttachment(
            absolutePath = destFile.absolutePath,
            displayName = displayName,
            mimeType = mimeType
        )
    }

    suspend fun deleteFile(path: String?): Boolean = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext false
        val file = File(path)
        if (file.exists()) file.delete() else false
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        attachmentsDir.listFiles()?.forEach { it.delete() }
    }

    private fun queryDisplayName(uri: Uri): String? {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return uri.lastPathSegment
    }
}
