package com.losindomables.liora.data.remote.error

import com.google.gson.GsonBuilder
import com.losindomables.liora.domain.error.AppError
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class ApiErrorMapperTest {

    private val gson = GsonBuilder()
        .registerTypeAdapter(ApiErrorDto::class.java, ApiErrorDeserializer())
        .create()

    private val mapper = ApiErrorMapper(gson)

    @Test
    fun `mapHttpError_conFormatoNuevo_retornaAppErrorCorrecto`() {
        val json = """
            {
                "timestamp": "2023-10-27T10:00:00Z",
                "status": 400,
                "code": "VALIDATION_FAILED",
                "message": "Error de validación",
                "errors": [
                    { "field": "email", "message": "Formato inválido" },
                    { "field": "password", "message": "Muy corta" }
                ]
            }
        """.trimIndent()

        val response = Response.error<Any>(
            400,
            json.toResponseBody("application/json".toMediaTypeOrNull())
        )

        val result = mapper.mapHttpError(response)

        assertTrue(result is AppError.Validation)
        val validationError = result as AppError.Validation
        assertEquals(2, validationError.fieldErrors.size)
        assertEquals("email", validationError.fieldErrors[0].field)
        assertEquals("Formato inválido", validationError.fieldErrors[0].message)
    }

    @Test
    fun `mapHttpError_conFormatoViejoMapa_retornaAppErrorCorrecto`() {
        val json = """
            {
                "status": 400,
                "error": "Bad Request",
                "errors": {
                    "email": "Formato inválido"
                }
            }
        """.trimIndent()

        val response = Response.error<Any>(
            400,
            json.toResponseBody("application/json".toMediaTypeOrNull())
        )

        val result = mapper.mapHttpError(response)

        assertTrue(result is AppError.Validation)
        val validationError = result as AppError.Validation
        assertEquals(1, validationError.fieldErrors.size)
        assertEquals("email", validationError.fieldErrors[0].field)
        assertEquals("Formato inválido", validationError.fieldErrors[0].message)
    }

    @Test
    fun `mapHttpError_con401YCodigoExpirado_retornaUnauthorized`() {
        val json = """
            {
                "status": 401,
                "code": "TOKEN_EXPIRED",
                "message": "Token has expired"
            }
        """.trimIndent()

        val response = Response.error<Any>(
            401,
            json.toResponseBody("application/json".toMediaTypeOrNull())
        )

        val result = mapper.mapHttpError(response)

        assertTrue(result is AppError.Unauthorized)
        val unauthorized = result as AppError.Unauthorized
        assertEquals("TOKEN_EXPIRED", unauthorized.code)
    }

    @Test
    fun `mapHttpError_conErrorDeServidor_retornaServer`() {
        val response = Response.error<Any>(
            503,
            "Service Unavailable".toResponseBody("text/plain".toMediaTypeOrNull())
        )

        val result = mapper.mapHttpError(response)

        assertTrue(result is AppError.Server)
        val serverError = result as AppError.Server
        assertEquals(503, serverError.code)
    }

    @Test
    fun `mapHttpError_con413EnHtml_retornaPayloadTooLarge`() {
        val response = Response.error<Any>(
            413,
            "<html>Request Entity Too Large</html>".toResponseBody("text/html".toMediaTypeOrNull())
        )

        assertTrue(mapper.mapHttpError(response) is AppError.PayloadTooLarge)
    }

    @Test
    fun `mapHttpError_con400FileTooLarge_retornaPayloadTooLargeConMensaje`() {
        val json = """
            {
                "status": 400,
                "code": "FILE_TOO_LARGE",
                "message": "El archivo excede el tamaño máximo permitido de 100 MB para videos",
                "errors": []
            }
        """.trimIndent()
        val response = Response.error<Any>(400, json.toResponseBody("application/json".toMediaTypeOrNull()))

        val result = mapper.mapHttpError(response)

        assertTrue(result is AppError.PayloadTooLarge)
        assertEquals(
            "El archivo excede el tamaño máximo permitido de 100 MB para videos",
            (result as AppError.PayloadTooLarge).message
        )
    }

    @Test
    fun `mapHttpError_con409_retornaConflictConCodigo`() {
        val json = """
            { "status": 409, "code": "LESSON_ORDER_CONFLICT", "message": "Ya existe una lección con ese orden", "errors": [] }
        """.trimIndent()
        val response = Response.error<Any>(409, json.toResponseBody("application/json".toMediaTypeOrNull()))

        val result = mapper.mapHttpError(response)

        assertTrue(result is AppError.Conflict)
        assertEquals("LESSON_ORDER_CONFLICT", (result as AppError.Conflict).code)
        assertEquals("Ya existe una lección con ese orden", result.message)
    }

    @Test
    fun `mapException_conIOException_retornaNetwork`() {
        val exception = IOException("Timeout")
        val result = mapper.mapException(exception)

        assertTrue(result is AppError.Network)
        val networkError = result as AppError.Network
        assertEquals(exception, networkError.exception)
    }
}
