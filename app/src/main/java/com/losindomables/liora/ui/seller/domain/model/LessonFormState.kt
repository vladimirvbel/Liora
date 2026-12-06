package com.losindomables.liora.ui.seller.domain.model

import android.net.Uri

data class LessonFormState(
    val title: String = "",
    val videoUri: Uri? = null,
    val order: String = "",
    val errors: Map<LessonField, FieldError> = emptyMap(),
    val isReady: Boolean = false
)
