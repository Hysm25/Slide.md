package com.slidemd.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import java.io.IOException

internal data class OpenedMarkdownFile(
    val uri: Uri,
    val displayName: String,
    val content: String,
)

private const val MAX_FILE_BYTES = 5 * 1024 * 1024

/**
 * Reads a user-selected Markdown document through SAF without modifying the
 * original file. Kept standalone so a future folder-based deck library can
 * reuse the same reader and URI handle.
 */
internal fun readMarkdownFile(context: Context, uri: Uri): Result<OpenedMarkdownFile> = runCatching {
    val displayName = queryDisplayName(context, uri) ?: fallbackName(uri)
    if (!displayName.endsWith(".md", ignoreCase = true) && !fallbackName(uri).endsWith(".md", ignoreCase = true)) {
        throw IllegalArgumentException("Please choose a Markdown (.md) file.")
    }
    val resolver = context.contentResolver
    val bytes = try {
        resolver.openInputStream(uri)?.use { it.readBytes() }
    } catch (e: SecurityException) {
        throw IOException("Permission to read this file was denied.", e)
    } catch (e: IOException) {
        throw IOException("Could not read the file.", e)
    } ?: throw IOException("Unable to open this file.")

    if (bytes.size > MAX_FILE_BYTES) {
        throw IOException("This file is too large to open (limit 5 MB).")
    }

    val content = bytes.toString(Charsets.UTF_8)
    try {
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (_: Exception) {
        // Some document providers do not grant persistable permissions; the
        // temporary read grant is still enough to open the file now.
    }
    OpenedMarkdownFile(uri = uri, displayName = displayName, content = content)
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index)?.takeIf { it.isNotBlank() } else null
            }
    } catch (_: Exception) {
        null
    }
}

private fun fallbackName(uri: Uri): String {
    val segment = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
    return segment?.takeIf { it.isNotBlank() } ?: "Untitled.md"
}
