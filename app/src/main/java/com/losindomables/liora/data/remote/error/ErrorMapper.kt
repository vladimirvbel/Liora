package com.losindomables.liora.data.remote.error

import com.losindomables.liora.domain.error.AppError
import retrofit2.Response

/**
 * Define un contrato para mapear errores de red, excepciones HTTP y otros errores genéricos
 * en nuestro modelo de dominio [AppError].
 */
interface ErrorMapper {
    /**
     * Mapea un Response de Retrofit que no fue exitoso (código != 2xx) a un [AppError].
     */
    fun mapHttpError(response: Response<*>): AppError

    /**
     * Mapea cualquier excepción lanzada (ej. IOException por timeout/falta de red) a un [AppError].
     */
    fun mapException(exception: Throwable): AppError
}
