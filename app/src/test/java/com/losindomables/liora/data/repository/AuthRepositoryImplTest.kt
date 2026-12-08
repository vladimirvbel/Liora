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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AuthRepositoryImplTest {

    private lateinit var mockAuthApi: MockAuthApi
    private lateinit var mockSessionManager: MockSessionManager
    private lateinit var mockErrorMapper: MockErrorMapper
    private lateinit var repository: AuthRepositoryImpl
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        mockAuthApi = MockAuthApi()
        mockSessionManager = MockSessionManager()
        mockErrorMapper = MockErrorMapper()
        repository = AuthRepositoryImpl(
            authApi = mockAuthApi,
            sessionManager = mockSessionManager,
            errorMapper = mockErrorMapper,
            ioDispatcher = testDispatcher
        )
    }

    @Test
    fun `login con exito devuelve Success y guarda sesion`() = runTest(testDispatcher) {
        val response = Response.success(AuthResponse("token_123", "ADMIN"))
        mockAuthApi.loginResponse = response

        val result = repository.login("admin@test.com", "password")

        assertTrue(result is AuthResult.Success)
        assertEquals("token_123", mockSessionManager.savedToken)
        assertEquals("ADMIN", mockSessionManager.savedRole)
    }

    @Test
    fun `login con 401 devuelve InvalidCredentials`() = runTest(testDispatcher) {
        val errorResponse = Response.error<AuthResponse>(
            401,
            "{}".toResponseBody("application/json".toMediaTypeOrNull())
        )
        mockAuthApi.loginResponse = errorResponse
        mockErrorMapper.httpErrorToReturn = AppError.Unauthorized()

        val result = repository.login("user@test.com", "wrong_pass")

        assertTrue(result is AuthResult.Failure)
        assertEquals(AuthError.InvalidCredentials, (result as AuthResult.Failure).error)
    }

    @Test
    fun `login con IOException devuelve NetworkError`() = runTest(testDispatcher) {
        mockAuthApi.exceptionToThrow = IOException("Timeout")
        mockErrorMapper.exceptionErrorToReturn = AppError.Network(mockAuthApi.exceptionToThrow)

        val result = repository.login("user@test.com", "pass")

        assertTrue(result is AuthResult.Failure)
        assertEquals(AuthError.NetworkError, (result as AuthResult.Failure).error)
    }

    @Test
    fun `register con 409 devuelve EmailAlreadyRegistered`() = runTest(testDispatcher) {
        val errorResponse = Response.error<AuthResponse>(
            409,
            "{}".toResponseBody("application/json".toMediaTypeOrNull())
        )
        mockAuthApi.registerResponse = errorResponse

        val result = repository.register("User", "exist@test.com", "pass")

        assertTrue(result is AuthResult.Failure)
        assertEquals(AuthError.EmailAlreadyRegistered, (result as AuthResult.Failure).error)
    }
}

// Mocks manuales para mantener el test ligero sin librerias extra de mocking si no se desea.
class MockAuthApi : AuthApi {
    var loginResponse: Response<AuthResponse>? = null
    var registerResponse: Response<AuthResponse>? = null
    var exceptionToThrow: Exception? = null

    override suspend fun register(request: RegisterRequest): Response<AuthResponse> {
        exceptionToThrow?.let { throw it }
        return registerResponse ?: Response.success(AuthResponse("mock", "USER"))
    }

    override suspend fun login(request: LoginRequest): Response<AuthResponse> {
        exceptionToThrow?.let { throw it }
        return loginResponse ?: Response.success(AuthResponse("mock", "USER"))
    }

    override suspend fun googleLogin(request: GoogleAuthRequest): Response<AuthResponse> {
        exceptionToThrow?.let { throw it }
        return loginResponse ?: Response.success(AuthResponse("mock", "USER"))
    }
}

class MockSessionManager : SessionManager {
    var savedToken: String? = null
    var savedRole: String? = null
    @Volatile var clearCalls = 0
    override val token = MutableStateFlow<String?>(null)
    override val role = MutableStateFlow<String?>(null)
    override val isDarkMode = MutableStateFlow<Boolean?>(null)
    override val avatarUri = MutableStateFlow<String?>(null)

    override suspend fun setDarkMode(isDark: Boolean) {
        isDarkMode.value = isDark
    }

    override suspend fun setAvatarUri(uri: String) {
        avatarUri.value = uri
    }

    override suspend fun saveSession(token: String, role: String) {
        savedToken = token
        savedRole = role
        this.token.value = token
        this.role.value = role
    }

    override suspend fun clearSession() {
        clearCalls++
        savedToken = null
        savedRole = null
        this.token.value = null
        this.role.value = null
        this.avatarUri.value = null
    }
}

class MockErrorMapper : ErrorMapper {
    var httpErrorToReturn: AppError = AppError.Unknown()
    var exceptionErrorToReturn: AppError = AppError.Unknown()

    override fun mapHttpError(response: Response<*>): AppError {
        return httpErrorToReturn
    }

    override fun mapException(exception: Throwable): AppError {
        return exceptionErrorToReturn
    }
}
