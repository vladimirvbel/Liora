package com.losindomables.liora.data.remote.interceptor

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Interceptor para reintentos transparentes a nivel red.
 *
 * Sólo reintenta si se trata de un método GET (idempotente)
 * y si falló por una excepción de E/S (timeout, error DNS, red caída),
 * NO por un HTTP 5xx o 4xx.
 * Límite máximo de [maxRetries] reintentos con una breve espera [delayMs].
 */
class RetryInterceptor(
    private val maxRetries: Int = 2,
    private val delayMs: Long = 1000L
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        var exception: IOException? = null

        // Solo reintenta solicitudes idempotentes como GET
        val shouldRetry = request.method == "GET"

        for (attempt in 0..maxRetries) {
            try {
                if (attempt > 0) {
                    Thread.sleep(delayMs)
                }
                return chain.proceed(request)
            } catch (e: IOException) {
                exception = e
                if (!shouldRetry || attempt == maxRetries) {
                    break
                }
            }
        }

        throw exception ?: IOException("Error inesperado en RetryInterceptor tras $maxRetries intentos.")
    }
}
