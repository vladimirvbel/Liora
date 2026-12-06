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

        val errorBodyString = try {
            response.errorBody()?.string()
        } catch (e: Exception) {
            null
        }

        val apiError = parseErrorBody(errorBodyString)

        return when (code) {
            400, 422 -> {
                if (apiError != null && apiError.errors.isNotEmpty()) {
                    AppError.Validation(apiError.errors)
                } else {
                    AppError.Unknown(message = apiError?.message ?: apiError?.error ?: "Solicitud inválida")
                }
            }
            401 -> AppError.Unauthorized(code = apiError?.code)
            403 -> AppError.Forbidden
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
