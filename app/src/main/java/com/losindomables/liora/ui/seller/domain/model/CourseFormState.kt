package com.losindomables.liora.ui.seller.domain.model

import android.net.Uri

data class CourseFormState(
    val title: String = "",
    val description: String = "",
    val level: String = "BEGINNER",
    val category: String = "SEWING",
    val price: String = "",
    val coverImageUri: Uri? = null,
    val errors: Map<CourseField, FieldError> = emptyMap(),
    val isReady: Boolean = false
)
