package com.losindomables.liora.seller.domain

/**
 * Carpetas de subida permitidas por el backend (api-contract §6.3).
 * El backend compone la ruta final `liora/{sellerId}/{segment}`; el cliente solo elige el tipo.
 *
 * Los límites deben coincidir con `MediaResourceType` del backend. Si allá cambian,
 * hay que actualizarlos aquí (y los textos `seller_error_*` en strings.xml).
 */
enum class MediaFolder(
    val segment: String,
    val resourceType: String,
    val maxBytes: Long,
    val allowedMimeTypes: Set<String>,
    val maxDurationSeconds: Int? = null
) {
    PRODUCTS(
        segment = "products",
        resourceType = "image",
        maxBytes = 5L * 1024 * 1024,
        allowedMimeTypes = setOf("image/jpeg", "image/png", "image/webp")
    ),
    COURSES(
        segment = "courses",
        resourceType = "image",
        maxBytes = 5L * 1024 * 1024,
        allowedMimeTypes = setOf("image/jpeg", "image/png", "image/webp")
    ),
    LESSONS(
        segment = "lessons",
        resourceType = "video",
        maxBytes = 100L * 1024 * 1024,
        allowedMimeTypes = setOf("video/mp4"),
        maxDurationSeconds = 14_400
    );

    val isVideo: Boolean get() = resourceType == "video"
}

/** Metadatos de un archivo local elegido por el vendedor. */
data class MediaFileInfo(
    val displayName: String?,
    val mimeType: String,
    val sizeBytes: Long,
    /** Solo para video; `null` si no se pudo leer. */
    val durationSeconds: Int? = null
)

enum class MediaIssue { EMPTY, UNSUPPORTED_FORMAT, TOO_LARGE, TOO_LONG, UNREADABLE }

/** Resultado de subir un archivo a Cloudinary: lo que el backend necesita para enlazarlo. */
data class UploadedMedia(
    val publicId: String
)

/**
 * Validación en el cliente (puro Kotlin). Replica las reglas del backend en el mismo orden
 * para dar el error antes de gastar datos subiendo un archivo que será rechazado.
 */
object MediaPolicy {

    fun normalizeMime(mimeType: String?): String =
        mimeType?.substringBefore(';')?.trim()?.lowercase().orEmpty()

    fun validate(info: MediaFileInfo, folder: MediaFolder): MediaIssue? {
        if (normalizeMime(info.mimeType) !in folder.allowedMimeTypes) return MediaIssue.UNSUPPORTED_FORMAT
        if (info.sizeBytes <= 0) return MediaIssue.EMPTY
        if (info.sizeBytes > folder.maxBytes) return MediaIssue.TOO_LARGE

        val maxDuration = folder.maxDurationSeconds
        if (maxDuration != null) {
            val duration = info.durationSeconds
            if (duration == null || duration < 1) return MediaIssue.UNREADABLE
            if (duration > maxDuration) return MediaIssue.TOO_LONG
        }
        return null
    }
}
