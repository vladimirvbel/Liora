package com.losindomables.liora.data.repository

import com.google.gson.GsonBuilder
import com.losindomables.liora.data.remote.ApiClient
import com.losindomables.liora.data.remote.api.CourseApiService
import com.losindomables.liora.data.remote.error.ApiErrorDeserializer
import com.losindomables.liora.data.remote.error.ApiErrorDto
import com.losindomables.liora.data.remote.error.ApiErrorMapper
import com.losindomables.liora.data.remote.interceptor.AuthInterceptor
import com.losindomables.liora.data.remote.interceptor.RetryInterceptor
import com.losindomables.liora.data.remote.interceptor.SessionEvent
import com.losindomables.liora.data.remote.interceptor.SessionEvents
import com.losindomables.liora.data.remote.interceptor.UnauthorizedInterceptor
import com.losindomables.liora.domain.error.AppError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.losindomables.liora.data.local.SessionManager

@OptIn(ExperimentalCoroutinesApi::class)
class CourseRepositoryImplTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var apiService: CourseApiService
    private lateinit var repository: CourseRepositoryImpl
    private lateinit var sessionManager: FakeSessionManager
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val gson = GsonBuilder()
            .registerTypeAdapter(ApiErrorDto::class.java, ApiErrorDeserializer())
            .create()

        sessionManager = FakeSessionManager()
        val sessionEvents = object : SessionEvents {
            override val events = MutableSharedFlow<SessionEvent>()
            override fun emit(event: SessionEvent) {}
        }

        val apiClient = ApiClient(
            baseUrl = mockWebServer.url("/").toString(),
            gson = gson,
            authInterceptor = AuthInterceptor(sessionManager),
            retryInterceptor = RetryInterceptor(maxRetries = 0, delayMs = 0), // No reintentos para no retrasar tests a menos que se pruebe timeout
            unauthorizedInterceptor = UnauthorizedInterceptor(sessionManager, sessionEvents, gson),
            isDebug = false
        )

        apiService = apiClient.createService(CourseApiService::class.java)

        repository = CourseRepositoryImpl(
            courseApiService = apiService,
            errorMapper = ApiErrorMapper(gson),
            courseMapper = com.losindomables.liora.data.remote.mapper.CourseMapper(),
            ioDispatcher = testDispatcher
        )
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun `getCourses 200 devuelve cursos con orden correcto`() = runTest(testDispatcher) {
        val json = """
            {
                "content": [
                    {
                        "id": "c1",
                        "title": "Curso 1",
                        "description": "Desc",
                        "price": 0.0,
                        "instructorId": "i1",
                        "instructorName": "Inst",
                        "thumbnailUrl": "http://img.com",
                        "published": true,
                        "createdAt": "",
                        "updatedAt": "",
                        "lessons": [
                            {"id": "l2", "courseId": "c1", "title": "L2", "videoUrl": "http://vid2", "order": 2},
                            {"id": "l1", "courseId": "c1", "title": "L1", "videoUrl": "http://vid1", "order": 1}
                        ]
                    }
                ],
                "page": 0, "size": 10, "totalElements": 1, "totalPages": 1, "last": true
            }
        """
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(json))

        val result = repository.getCourses()
        assertTrue(result.isSuccess)

        val courses = result.getOrNull()!!
        assertEquals(1, courses.size)
        assertEquals("Curso 1", courses[0].title)
        assertEquals("https://img.com", courses[0].thumbnailUrl)

        // Verifica el orden
        val lessons = courses[0].lessons
        assertEquals(2, lessons.size)
        assertEquals("l1", lessons[0].id)
        assertEquals("l2", lessons[1].id)
        assertEquals("https://vid1", lessons[0].videoUrl)
    }

    @Test
    fun `getCourses 200 con lista vacia devuelve vacio`() = runTest(testDispatcher) {
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("{\"content\": []}"))
        val result = repository.getCourses()
        assertTrue(result.isSuccess)
        assertTrue(result.getOrNull()!!.isEmpty())
    }

    @Test
    fun `getCourses 401 lanza AppError_Unauthorized pero no llama clearSession doble (lo maneja interceptor)`() = runTest(testDispatcher) {
        val errorJson = """{"status": 401, "code": "TOKEN_EXPIRED"}"""
        mockWebServer.enqueue(MockResponse().setResponseCode(401).setBody(errorJson))

        val result = repository.getCourses()
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AppError.Unauthorized)

        // Interceptor was configured with the real UnauthorizedInterceptor in setup, so clearSession should be called exactly once
        assertEquals(1, sessionManager.clearCalls)
    }

    @Test
    fun `getCourse 404 devuelve AppError_NotFound`() = runTest(testDispatcher) {
        mockWebServer.enqueue(MockResponse().setResponseCode(404).setBody("{}"))
        val result = repository.getCourse("invalid")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AppError.NotFound)
    }

    @Test
    fun `getCourses 500 devuelve AppError_Server`() = runTest(testDispatcher) {
        mockWebServer.enqueue(MockResponse().setResponseCode(500).setBody("{}"))
        val result = repository.getCourses()
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AppError.Server)
    }

    @Test
    fun `getCourses con timeout o IOException devuelve AppError_Network`() = runTest(testDispatcher) {
        mockWebServer.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        val result = repository.getCourses()
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AppError.Network)
    }

    @Test
    fun `getCourse JSON con campos nulos no explota`() = runTest(testDispatcher) {
        val json = """
                {
                    "id": "c1",
                    "title": "Curso 1",
                    "description": "Desc",
                    "price": 0.0,
                    "instructorId": "i1",
                    "published": true,
                    "createdAt": "",
                    "updatedAt": "",
                    "lessons": [
                        {"id": "l1", "title": "L1", "order": 1}
                    ]
                }
        """
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(json))
        val result = repository.getCourse("c1")
        assertTrue(result.isSuccess)
        val course = result.getOrNull()!!
        assertNull(course.thumbnailUrl)
        assertNull(course.lessons[0].videoUrl)
    }
}

private class FakeSessionManager : SessionManager {
    var clearCalls = 0
    override val token = MutableStateFlow<String?>(null)
    override val role = MutableStateFlow<String?>(null)

    override suspend fun saveSession(token: String, role: String) {
        this.token.value = token
        this.role.value = role
    }

    override suspend fun clearSession() {
        clearCalls++
        this.token.value = null
        this.role.value = null
    }
}