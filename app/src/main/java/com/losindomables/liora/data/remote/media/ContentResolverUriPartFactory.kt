package com.losindomables.liora.data.remote.media

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source

/**
 * Implementación de [UriPartFactory] utilizando el [ContentResolver] para
 * extraer metadatos (nombre, tipo) e inyectar el stream del archivo directamente
 * a la red usando Okio, evitando cargar todo el archivo en la memoria.
 */
class ContentResolverUriPartFactory(
    private val contentResolver: ContentResolver
) : UriPartFactory {

    override fun createPartFromUri(name: String, uri: Uri): MultipartBody.Part {
        var fileName: String? = null
        var mimeType: String? = null
        var sizeBytes = -1L

        // 1. Intentamos obtener el tipo MIME
        mimeType = contentResolver.getType(uri)

        // 2. Intentamos obtener el nombre del archivo
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                    sizeBytes = cursor.getLong(sizeIndex)
                }
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1) {
                    fileName = cursor.getString(nameIndex)
                }
            }
        }

        // Valores por defecto seguros si falla el ContentResolver
        if (fileName.isNullOrBlank()) {
            fileName = "file_${System.currentTimeMillis()}"
        }
        if (mimeType.isNullOrBlank()) {
            mimeType = "application/octet-stream"
        }

        // 3. Crear RequestBody con streaming asíncrono
        val requestBody = object : RequestBody() {
            override fun contentType() = mimeType.toMediaTypeOrNull()

            // Con el tamaño conocido OkHttp no usa chunked y se puede calcular el progreso.
            override fun contentLength(): Long = sizeBytes

            override fun writeTo(sink: BufferedSink) {
                // Al abrir el InputStream aquí, solo se lee cuando OkHttp va a enviar los bytes.
                val inputStream = contentResolver.openInputStream(uri)
                    ?: throw IllegalArgumentException("No se pudo abrir el stream para el Uri: $uri")

                inputStream.source().use { source ->
                    sink.writeAll(source)
                }
            }
        }

        return MultipartBody.Part.createFormData(name, fileName, requestBody)
    }
}
