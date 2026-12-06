package com.losindomables.liora.data.remote.error

import com.google.gson.annotations.SerializedName

/**
 * Representa la estructura estándar de error dictada en el api-contract.md (§11).
 */
data class ApiErrorDto(
    @SerializedName("timestamp") val timestamp: String? = null,
    @SerializedName("status") val status: Int? = null,
    @SerializedName("code") val code: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("error") val error: String? = null, // Formato viejo (alias de message)
    @SerializedName("errors") val errors: List<FieldErrorDto> = emptyList()
)

data class FieldErrorDto(
    @SerializedName("field") val field: String,
    @SerializedName("message") val message: String
)
