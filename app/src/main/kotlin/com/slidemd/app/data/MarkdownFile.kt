package com.slidemd.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

internal data class OpenedMarkdownFile(
    val uri: Uri,
    val displayName: String,
    val content: String,
)

private const val MAX_FILE_BYTES = 5 * 1024 * 1024

private class FileTooLargeException :
    Exception("This file is too large to open (limit 5 MB).")

/**
 * Reads a user-selected Markdown document through SAF without modifying the
 * original file. Kept standalone so a future folder-based deck library can
 * reuse the same reader and URI handle.
 */
internal fun readMarkdownFile(context: Context, uri: Uri): Result<OpenedMarkdownFile> = runCatching {
    val providerName = queryDisplayName(context, uri)
    val fallbackName = uriDisplayName(uri)
    val displayName = providerName ?: fallbackName ?: "Untitled.md"
    val selectedName = providerName ?: fallbackName
    if (selectedName == null || !selectedName.endsWith(".md", ignoreCase = true)) {
        throw IllegalArgumentException("Please choose a Markdown (.md) file.")
    }

    val resolver = context.contentResolver
    val bytes = try {
        resolver.openInputStream(uri)?.use { stream ->
            readBounded(stream, MAX_FILE_BYTES)
        }
    } catch (e: SecurityException) {
        throw IOException("Permission to read this file was denied.", e)
    } catch (e: IOException) {
        throw IOException("Could not read the file.", e)
    } ?: throw IOException("Unable to open this file.")

    val content = bytes.toString(Charsets.UTF_8)
    try {
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (_: Exception) {
        // Some document providers do not grant persistable permissions; the
        // temporary read grant is still enough to open the file now.
    }
    OpenedMarkdownFile(uri = uri, displayName = displayName, content = content)
}

/** Reads at most [limit] bytes and rejects larger documents without buffering them all. */
private fun readBounded(stream: InputStream, limit: Int): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    var total = 0
    while (true) {
        val read = stream.read(buffer)
        if (read < 0) break
        total += read
        if (total > limit) {
            throw FileTooLargeException()
        }
        output.write(buffer, 0, read)
    }
    return output.toByteArray()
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

private fun uriDisplayName(uri: Uri): String? {
    val segment = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
    return segment?.takeIf { it.isNotBlank() }
}
