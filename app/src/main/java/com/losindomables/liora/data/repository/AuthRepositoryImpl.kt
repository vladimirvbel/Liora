package com.losindomables.liora.data.repository

import com.losindomables.liora.data.local.SessionManager
import com.losindomables.liora.data.remote.AuthApi
import com.losindomables.liora.data.remote.dto.AuthResponse
import com.losindomables.liora.data.remote.dto.GoogleAuthRequest
import com.losindomables.liora.data.remote.dto.LoginRequest
import com.losindomables.liora.data.remote.dto.RegisterRequest
import com.losindomables.liora.data.remote.error.ErrorMapper
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.domain.model.AuthError
import com.losindomables.liora.domain.model.AuthResult
import com.losindomables.liora.domain.model.AuthSession
import com.losindomables.liora.domain.model.Role
import com.losindomables.liora.domain.repository.AuthRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import retrofit2.Response

/**
 * Implementación de [AuthRepository] que coordina llamadas a la red ([AuthApi]) y persistencia local ([SessionManager]).
 *
 * Utiliza [ErrorMapper] para traducir los errores HTTP y de red al dominio antes de mapearlos
 * a los [AuthError] específicos.
 */
class AuthRepositoryImpl(
    private val authApi: AuthApi,
    private val sessionManager: SessionManager,
    private val errorMapper: ErrorMapper,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AuthRepository {

    override val activeSession: Flow<AuthSession?> = combine(
        sessionManager.token,
        sessionManager.role
    ) { token, role ->
        if ((token != null) && (role != null)) {
            AuthSession(token, Role.fromString(role))
        } else {
            null
        }
    }

    override suspend fun register(name: String, email: String, password: String): AuthResult =
        withContext(ioDispatcher) {
            try {
                val response = authApi.register(RegisterRequest(nombre = name, email = email, password = password))
                handleAuthResponse(response)
            } catch (e: Exception) {
                val appError = errorMapper.mapException(e)
                mapAppErrorToAuthResult(appError)
            }
        }

    override suspend fun login(email: String, password: String): AuthResult =
        withContext(ioDispatcher) {
            try {
                val response = authApi.login(LoginRequest(email = email, password = password))
                handleAuthResponse(response)
            } catch (e: Exception) {
                val appError = errorMapper.mapException(e)
                mapAppErrorToAuthResult(appError)
            }
        }

    override suspend fun googleLogin(idToken: String): AuthResult =
        withContext(ioDispatcher) {
            try {
                val response = authApi.googleLogin(GoogleAuthRequest(idToken = idToken))
                handleAuthResponse(response)
            } catch (e: Exception) {
                val appError = errorMapper.mapException(e)
                mapAppErrorToAuthResult(appError)
            }
        }

    override suspend fun logout() {
        withContext(ioDispatcher) {
            sessionManager.clearSession()
        }
    }

    private suspend fun handleAuthResponse(response: Response<AuthResponse>): AuthResult {
        if (response.isSuccessful) {
            val body = response.body()
            if (body != null) {
                sessionManager.saveSession(body.token, body.role)
                val role = Role.fromString(body.role)
                return AuthResult.Success(AuthSession(body.token, role))
            }
        }

        val appError = errorMapper.mapHttpError(response)

        // Mapeo específico de códigos HTTP que ya existía en AuthRepository
        return when (response.code()) {
            409 -> AuthResult.Failure(AuthError.EmailAlreadyRegistered)
            401 -> AuthResult.Failure(AuthError.InvalidCredentials)
            else -> mapAppErrorToAuthResult(appError)
        }
    }

    private fun mapAppErrorToAuthResult(appError: AppError): AuthResult {
        return when (appError) {
            is AppError.Validation -> {
                val firstError = appError.fieldErrors.firstOrNull()
                val message = firstError?.message ?: "Datos de entrada no válidos."
                AuthResult.Failure(AuthError.ValidationError(message))
            }
            is AppError.Network -> AuthResult.Failure(AuthError.NetworkError)
            is AppError.Server -> AuthResult.Failure(AuthError.Unknown("Error del servidor (${appError.code}). Reintente más tarde."))
            is AppError.Unknown -> AuthResult.Failure(AuthError.Unknown(appError.message))
            else -> AuthResult.Failure(AuthError.Unknown("Error inesperado en autenticación."))
        }
    }
}
