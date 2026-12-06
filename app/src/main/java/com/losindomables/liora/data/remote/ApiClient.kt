package com.losindomables.liora.data.remote

import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Encargado de construir y proveer la instancia central de [Retrofit].
 *
 * Sigue el principio abierto/cerrado al recibir los interceptores de sesión y autorización por constructor.
 * Las instancias de [OkHttpClient] y [Retrofit] se crean perezosamente (lazy) para asegurar que la
 * configuración se aplique correctamente al momento de usarlas.
 */
class ApiClient(
    private val baseUrl: String = "http://10.0.2.2:3000/", // Cambiar a la URL en producción. 10.0.2.2 es para emuladores
    private val gson: Gson,
    private val authInterceptor: Interceptor,
    private val retryInterceptor: Interceptor,
    private val unauthorizedInterceptor: Interceptor,
    private val isDebug: Boolean = true
) {
    val okHttpClient: OkHttpClient by lazy {
        val builder = OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)
            .addInterceptor(retryInterceptor)
            .addInterceptor(unauthorizedInterceptor)

        if (isDebug) {
            val loggingInterceptor = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
                redactHeader("Authorization")
            }
            builder.addInterceptor(loggingInterceptor)
        }

        builder.build()
    }

    val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    /**
     * Crea un servicio a partir de una interfaz dada.
     */
    fun <T> createService(serviceClass: Class<T>): T {
        return retrofit.create(serviceClass)
    }
}
