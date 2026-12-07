package com.losindomables.liora.ui.seller.domain.model

import android.net.Uri
import com.losindomables.liora.seller.domain.MediaFileInfo
import com.losindomables.liora.seller.domain.UploadedMedia

data class LessonFormState(
    val title: String = "",
    val videoUri: Uri? = null,
    val videoInfo: MediaFileInfo? = null,
    val uploadedVideo: UploadedMedia? = null,
    val order: String = "",
    val errors: Map<LessonField, FieldError> = emptyMap(),
    val serverErrors: Map<LessonField, String> = emptyMap(),
    val isSubmitting: Boolean = false,
    val uploadProgress: Float? = null,
    val submitError: Throwable? = null,
    val isSaved: Boolean = false
)
