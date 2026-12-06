package com.losindomables.liora.data.remote.interceptor

import com.google.gson.Gson
import com.losindomables.liora.data.local.SessionManager
import com.losindomables.liora.data.remote.error.ApiErrorDto
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Interceptor que reacciona a los errores 401 que indican un token expirado o inválido.
 * Si se detecta este error, limpia la sesión y emite un evento de LoggedOut,
 * ignorando la ruta de /login.
 */
class UnauthorizedInterceptor(
    private val sessionManager: SessionManager,
    private val sessionEvents: SessionEvents,
    private val gson: Gson
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)

        if (response.code == 401) {
            val path = request.url.encodedPath
            // Los 401 en login son "InvalidCredentials", no de sesión expirada.
            if (path.endsWith("/api/auth/login")) {
                return response
            }

            val responseBodyString = try {
                val source = response.body.source()
                source.request(Long.MAX_VALUE)
                source.buffer.clone().readUtf8()
            } catch (e: Exception) {
                null
            }
            val apiError = parseError(responseBodyString)

            // Según contrato, las posibles respuestas para un token inválido son TOKEN_EXPIRED y TOKEN_INVALID
            val errorCode = apiError?.code
            if (errorCode == "TOKEN_EXPIRED" || errorCode == "TOKEN_INVALID") {
                // Interceptor es síncrono: se usa runBlocking únicamente para la limpieza de la sesión persistida.
                runBlocking {
                    sessionManager.clearSession()
                }
                sessionEvents.emit(SessionEvent.LoggedOut)
            }
        }
        return response
    }

    private fun parseError(body: String?): ApiErrorDto? {
        if (body.isNullOrBlank()) return null
        return try {
            gson.fromJson(body, ApiErrorDto::class.java)
        } catch (e: Exception) {
            null
        }
    }
}
