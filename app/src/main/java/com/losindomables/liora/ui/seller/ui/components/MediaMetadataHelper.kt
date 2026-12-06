package com.losindomables.liora.ui.seller.ui.components

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.util.Locale

data class MediaMetadata(
    val displayName: String?,
    val sizeBytes: Long?
)

/**
 * Extrae nombre y tamaño de un [Uri] mediante [OpenableColumns].
 * Puede unificarse con `UriPartFactory` en el issue #33.
 */
fun resolveMediaMetadata(context: Context, uri: Uri): MediaMetadata {
    var displayName: String? = null
    var sizeBytes: Long? = null

    if (uri.scheme == "content") {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && !cursor.isNull(nameIndex)) {
                        displayName = cursor.getString(nameIndex)
                    }
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                        sizeBytes = cursor.getLong(sizeIndex)
                    }
                }
            }
        }
    }

    if (displayName == null) {
        displayName = uri.path?.let { path ->
            val cut = path.lastIndexOf('/')
            if (cut != -1) path.substring(cut + 1) else path
        }
    }

    return MediaMetadata(displayName = displayName, sizeBytes = sizeBytes)
}

fun formatFileSize(sizeBytes: Long): String {
    if (sizeBytes < 1024L) return "$sizeBytes B"
    val kb = sizeBytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.getDefault(), "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.getDefault(), "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.getDefault(), "%.1f GB", gb)
}
