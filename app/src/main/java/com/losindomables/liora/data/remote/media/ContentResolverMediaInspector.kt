package com.losindomables.liora.data.remote.media

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.seller.domain.MediaFileInfo
import com.losindomables.liora.seller.domain.MediaInspector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil

/** Lee metadatos con ContentResolver y [MediaMetadataRetriever] (duración del video). */
class ContentResolverMediaInspector(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : MediaInspector {

    private val appContext = context.applicationContext

    override suspend fun inspect(uri: Uri): Result<MediaFileInfo> = withContext(ioDispatcher) {
        try {
            val resolver = appContext.contentResolver
            val mime = resolver.getType(uri).orEmpty()

            var name: String? = null
            var size = -1L
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null, null, null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val n = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (n != -1 && !cursor.isNull(n)) name = cursor.getString(n)
                    val s = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (s != -1 && !cursor.isNull(s)) size = cursor.getLong(s)
                }
            }

            val duration = if (mime.startsWith("video/")) readDurationSeconds(uri) else null
            Result.success(MediaFileInfo(name, mime, size, duration))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(AppError.Unknown("No se pudo leer el archivo seleccionado.", e))
        }
    }

    private fun readDurationSeconds(uri: Uri): Int? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(appContext, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.let { ceil(it / 1000.0).toInt() }
        } catch (e: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}
