package com.losindomables.liora.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Envoltorio genérico para respuestas paginadas del backend (ej. /api/v1/productos, /api/v1/me/cursos)
 */
data class PagedResponseDto<T>(
    @SerializedName("content") val content: List<T> = emptyList(),
    @SerializedName("page") val page: Int = 0,
    @SerializedName("size") val size: Int = 10,
    @SerializedName("totalElements") val totalElements: Int = 0,
    @SerializedName("totalPages") val totalPages: Int = 0,
    @SerializedName("last") val last: Boolean = true
)