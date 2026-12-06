package com.losindomables.liora.data.remote.interceptor

import com.losindomables.liora.data.local.SessionManager
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Agrega el token de autorización a las peticiones salientes si existe.
 *
 * Interceptor es síncrono. Usamos runBlocking porque las lecturas de DataStore/SharedPreferences
 * usualmente se resuelven rápidamente en memoria.
 * Además, omitimos agregar el token en rutas de login/registro.
 */
class AuthInterceptor(
    private val sessionManager: SessionManager
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // Evitar agregar token en las rutas públicas explícitas
        val path = originalRequest.url.encodedPath
        if (path.endsWith("/api/auth/login") || path.endsWith("/api/auth/register")) {
            return chain.proceed(originalRequest)
        }

        // Obtener token
        val token = runBlocking {
            sessionManager.token.firstOrNull()
        }

        if (token.isNullOrBlank()) {
            return chain.proceed(originalRequest)
        }

        // Construir petición con header Bearer
        val newRequest = originalRequest.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()

        return chain.proceed(newRequest)
    }
}
