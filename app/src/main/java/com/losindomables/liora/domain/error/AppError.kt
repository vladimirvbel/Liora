package com.losindomables.liora.domain.error

import com.losindomables.liora.data.remote.error.FieldErrorDto

/**
 * Representación uniforme de todos los errores posibles de la aplicación.
 */
sealed class AppError : Exception() {
    data class Unauthorized(val code: String? = null) : AppError()
    data object Forbidden : AppError()
    data object NotFound : AppError()
    data class Validation(val fieldErrors: List<FieldErrorDto>) : AppError()
    data class Network(val exception: Throwable? = null) : AppError()
    data class Server(val code: Int) : AppError()
    /** 413 o `FILE_TOO_LARGE`: el archivo excede el límite permitido. */
    data class PayloadTooLarge(override val message: String? = null) : AppError()
    /** 409: conflicto con el estado actual (p. ej. `LESSON_ORDER_CONFLICT`). */
    data class Conflict(val code: String? = null, override val message: String? = null) : AppError()
    data class Unknown(override val message: String? = null, val exception: Throwable? = null, val code: String? = null) : AppError()
}

/**
 * Excepción wrapper para poder retornar un [AppError] dentro de un [Result.failure].
 */
class AppException(val appError: AppError) : Exception(appError.toString())
