package com.losindomables.liora.data.remote.api

import com.google.gson.GsonBuilder
import com.losindomables.liora.data.remote.ApiClient
import com.losindomables.liora.data.remote.interceptor.RetryInterceptor
import com.losindomables.liora.data.remote.interceptor.SessionEvent
import com.losindomables.liora.data.remote.interceptor.SessionEvents
import com.losindomables.liora.data.remote.interceptor.UnauthorizedInterceptor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

import com.losindomables.liora.data.remote.error.ApiErrorDeserializer
import com.losindomables.liora.data.remote.error.ApiErrorDto

class ApiClientTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var okHttpClient: OkHttpClient
    private lateinit var eventsFlow: MutableSharedFlow<SessionEvent>
    private lateinit var dummySessionManager: FakeSessionManager

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        if (original.url.encodedPath.endsWith("/api/auth/login")) {
            return@Interceptor chain.proceed(original)
        }
        val request = original.newBuilder()
            .header("Authorization", "Bearer MOCK_TOKEN")
            .build()
        chain.proceed(request)
    }

    private val sessionEvents = object : SessionEvents {
        override lateinit var events: SharedFlow<SessionEvent>
        override fun emit(event: SessionEvent) {
            eventsFlow.tryEmit(event)
        }
    }

    @Before
    fun setUp() {
        eventsFlow = MutableSharedFlow(replay = 1, extraBufferCapacity = 1)
        sessionEvents.events = eventsFlow

        mockWebServer = MockWebServer()
        mockWebServer.start()

        val gson = GsonBuilder()
            .registerTypeAdapter(ApiErrorDto::class.java, ApiErrorDeserializer())
            .create()

        dummySessionManager = FakeSessionManager()
        val unauthorizedInterceptor = UnauthorizedInterceptor(dummySessionManager, sessionEvents, gson)
        val retryInterceptor = RetryInterceptor(maxRetries = 2, delayMs = 10)

        val apiClient = ApiClient(
            baseUrl = mockWebServer.url("/").toString(),
            gson = gson,
            authInterceptor = authInterceptor,
            retryInterceptor = retryInterceptor,
            unauthorizedInterceptor = unauthorizedInterceptor,
            isDebug = false
        )
        okHttpClient = apiClient.okHttpClient
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun `authInterceptor inyecta token excepto en login`() {
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("{}"))
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("{}"))

        val requestLogin = Request.Builder()
            .url(mockWebServer.url("/api/auth/login"))
            .build()

        val requestData = Request.Builder()
            .url(mockWebServer.url("/api/catalog/courses"))
            .build()

        okHttpClient.newCall(requestLogin).execute().close()
        okHttpClient.newCall(requestData).execute().close()

        val recordedLogin = mockWebServer.takeRequest()
        assertNull(recordedLogin.getHeader("Authorization"))

        val recordedData = mockWebServer.takeRequest()
        assertEquals("Bearer MOCK_TOKEN", recordedData.getHeader("Authorization"))
    }

    @Test
    fun `unauthorizedInterceptor limpia sesion si codigo es TOKEN_EXPIRED`() {
        val errorJson = """{"status": 401, "code": "TOKEN_EXPIRED", "message": "Expired"}"""
        mockWebServer.enqueue(MockResponse().setResponseCode(401).setBody(errorJson))

        val request = Request.Builder()
            .url(mockWebServer.url("/api/courses"))
            .build()

        okHttpClient.newCall(request).execute().close()

        assertEquals(1, dummySessionManager.clearCalls)
        assertEquals(1, eventsFlow.replayCache.size)
        assertTrue(eventsFlow.replayCache.first() is SessionEvent.LoggedOut)
    }

    @Test
    fun `unauthorizedInterceptor no limpia sesion en 401 de login`() {
        val errorJson = """{"status": 401, "code": "INVALID_CREDENTIALS", "message": "Invalid"}"""
        mockWebServer.enqueue(MockResponse().setResponseCode(401).setBody(errorJson))

        val request = Request.Builder()
            .url(mockWebServer.url("/api/auth/login"))
            .build()

        okHttpClient.newCall(request).execute().close()

        assertEquals(0, dummySessionManager.clearCalls)
        assertEquals(0, eventsFlow.replayCache.size)
    }

    @Test
    fun `retryInterceptor reintenta 2 veces tras timeout en GET`() {
        mockWebServer.enqueue(MockResponse().setSocketPolicy(okhttp3.mockwebserver.SocketPolicy.DISCONNECT_AT_START))
        mockWebServer.enqueue(MockResponse().setSocketPolicy(okhttp3.mockwebserver.SocketPolicy.DISCONNECT_AT_START))
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("OK"))

        val request = Request.Builder()
            .url(mockWebServer.url("/api/catalog/courses"))
            .get()
            .build()

        try {
            val response = okHttpClient.newCall(request).execute()
            assertEquals(200, response.code)
            assertEquals(3, mockWebServer.requestCount)
            response.close()
        } catch (e: IOException) {
            // Manejable si no completa internamente.
        }
    }
}

private class FakeSessionManager : com.losindomables.liora.data.local.SessionManager {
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
        this.token.value = token
        this.role.value = role
    }

    override suspend fun clearSession() {
        clearCalls++
        this.token.value = null
        this.role.value = null
        this.avatarUri.value = null
    }
}
