package com.losindomables.liora.di

import android.content.Context
import com.google.gson.GsonBuilder
import com.losindomables.liora.BuildConfig
import com.losindomables.liora.catalog.data.ProductRepository
import com.losindomables.liora.catalog.data.ProductRepositoryImpl
import com.losindomables.liora.courses.data.CourseRepository
import com.losindomables.liora.courses.data.FakeCourseRepository
import com.losindomables.liora.data.local.SessionManager
import com.losindomables.liora.data.local.SessionManagerImpl
import com.losindomables.liora.data.remote.ApiClient
import com.losindomables.liora.data.remote.AuthApi
import com.losindomables.liora.data.remote.api.CatalogApiService
import com.losindomables.liora.data.remote.error.ApiErrorDeserializer
import com.losindomables.liora.data.remote.error.ApiErrorDto
import com.losindomables.liora.data.remote.error.ApiErrorMapper
import com.losindomables.liora.data.remote.error.ErrorMapper
import com.losindomables.liora.data.remote.interceptor.AuthInterceptor
import com.losindomables.liora.data.remote.interceptor.DefaultSessionEvents
import com.losindomables.liora.data.remote.interceptor.RetryInterceptor
import com.losindomables.liora.data.remote.interceptor.SessionEvents
import com.losindomables.liora.data.remote.interceptor.UnauthorizedInterceptor
import com.losindomables.liora.data.repository.AuthRepositoryImpl
import com.losindomables.liora.domain.repository.AuthRepository

/**
 * Contenedor manual de inyección de dependencias (DIP - SOLID).
 */
interface AppContainer {
    val sessionManager: SessionManager
    val sessionEvents: SessionEvents
    val errorMapper: ErrorMapper
    val apiClient: ApiClient
    val authRepository: AuthRepository
    val productRepository: ProductRepository
    val courseRepository: CourseRepository
}

/**
 * Implementación por defecto que instancia dependencias reales de la app.
 */
class DefaultAppContainer(private val context: Context) : AppContainer {

    override val sessionManager: SessionManager by lazy {
        SessionManagerImpl(context.applicationContext)
    }

    override val sessionEvents: SessionEvents by lazy {
        DefaultSessionEvents()
    }

    private val gson by lazy {
        GsonBuilder()
            .registerTypeAdapter(ApiErrorDto::class.java, ApiErrorDeserializer())
            .create()
    }

    override val errorMapper: ErrorMapper by lazy {
        ApiErrorMapper(gson)
    }

    override val apiClient: ApiClient by lazy {
        ApiClient(
            baseUrl = "https://api.liora-app.me/",
            gson = gson,
            authInterceptor = AuthInterceptor(sessionManager),
            retryInterceptor = RetryInterceptor(),
            unauthorizedInterceptor = UnauthorizedInterceptor(sessionManager, sessionEvents, gson),
            isDebug = BuildConfig.DEBUG
        )
    }

    override val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(
            authApi = apiClient.createService(AuthApi::class.java),
            sessionManager = sessionManager,
            errorMapper = errorMapper
        )
    }

    override val productRepository: ProductRepository by lazy {
        ProductRepositoryImpl(
            apiService = apiClient.createService(CatalogApiService::class.java),
            errorMapper = errorMapper
        )
    }

    override val courseRepository: CourseRepository by lazy {
        FakeCourseRepository() // En el issue #33 se cambiará por RemoteCourseRepository
    }
}
