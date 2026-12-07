package com.losindomables.liora.seller.domain

import android.net.Uri

/** Lee nombre, MIME, tamaño y (si es video) duración de un archivo elegido con el Photo Picker. */
interface MediaInspector {
    suspend fun inspect(uri: Uri): Result<MediaFileInfo>
}

/**
 * Sube un archivo directo a Cloudinary con parámetros ya firmados por el backend (U-01).
 * Nunca debe enviar el JWT de la sesión: el destino es un tercero.
 */
interface MediaUploader {
    /** [onProgress] recibe una fracción 0f..1f; se invoca desde un hilo de red. */
    suspend fun upload(
        uri: Uri,
        signature: UploadSignature,
        onProgress: (Float) -> Unit
    ): Result<UploadedMedia>
}
