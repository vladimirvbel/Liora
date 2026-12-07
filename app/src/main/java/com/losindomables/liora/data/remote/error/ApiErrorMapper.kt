package com.losindomables.liora.data.remote.error

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.losindomables.liora.domain.error.AppError
import retrofit2.Response
import java.io.IOException

class ApiErrorMapper(
    private val gson: Gson
) : ErrorMapper {

    override fun mapHttpError(response: Response<*>): AppError {
        val code = response.code()

        if (code in 500..599) {
            return AppError.Server(code)
        }

        // Un proxy puede responder 413 con HTML, así que se resuelve antes de parsear el cuerpo.
        if (code == 413) {
            return AppError.PayloadTooLarge()
        }

        val errorBodyString = try {
            response.errorBody()?.string()
        } catch (e: Exception) {
            null
        }

        val apiError = parseErrorBody(errorBodyString)

        return when (code) {
            400, 422 -> {
                if (apiError?.code == "FILE_TOO_LARGE") {
                    AppError.PayloadTooLarge(apiError.message)
                } else if (apiError != null && apiError.errors.isNotEmpty()) {
                    AppError.Validation(apiError.errors)
                } else {
                    AppError.Unknown(
                        message = apiError?.message ?: apiError?.error ?: "Solicitud inválida",
                        code = apiError?.code
                    )
                }
            }
            401 -> AppError.Unauthorized(code = apiError?.code)
            403 -> AppError.Forbidden
            409 -> AppError.Conflict(apiError?.code, apiError?.message ?: apiError?.error)
            404 -> AppError.NotFound
            else -> AppError.Unknown(message = apiError?.message ?: apiError?.error ?: "Error inesperado ($code)")
        }
    }

    override fun mapException(exception: Throwable): AppError {
        return when (exception) {
            is IOException -> AppError.Network(exception)
            else -> AppError.Unknown(exception = exception)
        }
    }

    private fun parseErrorBody(body: String?): ApiErrorDto? {
        if (body.isNullOrBlank()) return null
        return try {
            gson.fromJson(body, ApiErrorDto::class.java)
        } catch (e: JsonSyntaxException) {
            null
        }
    }
}
