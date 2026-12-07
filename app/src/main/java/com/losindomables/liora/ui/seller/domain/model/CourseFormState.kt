package com.losindomables.liora.ui.seller.domain.model

import android.net.Uri
import com.losindomables.liora.seller.domain.MediaFileInfo
import com.losindomables.liora.seller.domain.UploadedMedia

data class CourseFormState(
    val title: String = "",
    val description: String = "",
    val level: String = "BEGINNER",
    /** Valor del enum `CourseCategory` del backend. */
    val category: String = "SEWING_BASICS",
    val price: String = "",
    val currency: String = "MXN",
    val coverImageUri: Uri? = null,
    val coverInfo: MediaFileInfo? = null,
    val uploadedCover: UploadedMedia? = null,
    val errors: Map<CourseField, FieldError> = emptyMap(),
    val serverErrors: Map<CourseField, String> = emptyMap(),
    val isSubmitting: Boolean = false,
    val uploadProgress: Float? = null,
    val submitError: Throwable? = null,
    /** Id del curso creado; la pantalla navega a "nueva lección" con él. */
    val createdCourseId: Long? = null
)
