package com.losindomables.liora.domain.model

sealed interface AppError {
    data class NetworkError(val message: String? = null) : AppError
    data class ServerError(val code: Int, val message: String? = null) : AppError
    data class UnknownError(val message: String? = null) : AppError
    data object Unauthorized : AppError
    data object Forbidden : AppError
    data object NotFound : AppError
}
