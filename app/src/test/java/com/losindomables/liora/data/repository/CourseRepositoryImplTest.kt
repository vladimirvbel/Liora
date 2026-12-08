package com.losindomables.liora.data.repository

import com.google.gson.GsonBuilder
import com.losindomables.liora.courses.domain.CourseLevel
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

    private val courseJson = """
        {
            "id": 7, "title": "Curso 1", "description": "Desc", "category": "SEWING_BASICS",
            "level": "BEGINNER", "price": "350.00", "currency": "MXN",
            "coverUrl": "http://res.cloudinary.com/x/portada.webp", "sellerId": 4,
            "sellerName": "Ana Costura", "published": true, "lessonsCount": 3,
            "totalDurationSeconds": 1800, "materialsCount": 0, "createdAt": "2026-12-01T10:00:00Z"
        }
    """

    @Test
    fun `getCourses llama a me-cursos y mapea CourseResponse del backend`() = runTest(testDispatcher) {
        mockWebServer.enqueue(
            MockResponse().setResponseCode(200)
                .setBody("""{"content": [$courseJson], "page": 0, "size": 10, "totalElements": 1, "totalPages": 1, "last": true}""")
        )

        val result = repository.getCourses()

        assertEquals("/api/v1/me/cursos", mockWebServer.takeRequest().path)
        val course = result.getOrNull()!!.single()
        assertEquals("7", course.id)
        assertEquals("Curso 1", course.title)
        assertEquals("https://res.cloudinary.com/x/portada.webp", course.thumbnailUrl)
        assertEquals("Ana Costura", course.instructorName)
        assertEquals(3, course.lessonCount)
    }

    @Test
    fun `getPublishedCourses llama al catalogo publico v1-cursos con paginacion`() = runTest(testDispatcher) {
        mockWebServer.enqueue(
            MockResponse().setResponseCode(200)
                .setBody("""{"content": [$courseJson], "page": 1, "size": 5, "totalElements": 6, "totalPages": 2, "last": true}""")
        )

        val result = repository.getPublishedCourses(page = 1, size = 5)

        assertEquals("/api/v1/cursos?page=1&size=5", mockWebServer.takeRequest().path)
        val paged = result.getOrNull()!!
        assertEquals(1, paged.items.size)
        assertEquals("Curso 1", paged.items[0].title)
        assertEquals(2, paged.totalPages)
        assertTrue(paged.last)
    }

    @Test
    fun `getPublishedCourses 500 devuelve AppError_Server`() = runTest(testDispatcher) {
        mockWebServer.enqueue(MockResponse().setResponseCode(500).setBody("{}"))

        val result = repository.getPublishedCourses()

        assertTrue(result.exceptionOrNull() is AppError.Server)
    }

    @Test
    fun `getCourse combina detalle, lecciones ordenadas y video firmado`() = runTest(testDispatcher) {
        mockWebServer.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                val body = when (request.path) {
                    "/api/v1/cursos/7" ->
                        """{"id": 7, "title": "Curso 1", "description": "Desc", "coverUrl": null, "sellerName": "Ana", "lessonsCount": 2, "syllabus": []}"""
                    "/api/v1/cursos/7/lecciones" ->
                        """[{"id": 12, "courseId": 7, "title": "L2", "orderIndex": 2, "durationSeconds": 90},
                            {"id": 11, "courseId": 7, "title": "L1", "orderIndex": 1, "durationSeconds": 3725}]"""
                    "/api/v1/lecciones/11" ->
                        """{"id": 11, "courseId": 7, "title": "L1", "orderIndex": 1, "durationSeconds": 3725,
                            "video": {"publicId": "p1", "url": "http://res.cloudinary.com/v1.mp4", "expiresAt": "2026-12-01T10:10:00Z"}}"""
                    "/api/v1/lecciones/12" ->
                        """{"id": 12, "courseId": 7, "title": "L2", "orderIndex": 2, "durationSeconds": 90,
                            "video": {"publicId": "p2", "url": "https://res.cloudinary.com/v2.mp4"}}"""
                    else -> return MockResponse().setResponseCode(404).setBody("{}")
                }
                return MockResponse().setResponseCode(200).setBody(body)
            }
        }

        val result = repository.getCourse("7")

        val course = result.getOrNull()!!
        assertEquals(listOf("11", "12"), course.lessons.map { it.id })
        assertEquals("https://res.cloudinary.com/v1.mp4", course.lessons[0].videoUrl)
        assertEquals("1:02:05", course.lessons[0].durationLabel)
        assertEquals("1:30", course.lessons[1].durationLabel)
        assertNull(course.thumbnailUrl)
    }

    @Test
    fun `getCourse con 403 en lecciones devuelve Forbidden (no inscrito)`() = runTest(testDispatcher) {
        mockWebServer.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse =
                if (request.path == "/api/v1/cursos/7") {
                    MockResponse().setResponseCode(200).setBody("""{"id": 7, "title": "C"}""")
                } else {
                    MockResponse().setResponseCode(403).setBody("""{"status": 403, "code": "COURSE_NOT_PURCHASED"}""")
                }
        }

        val result = repository.getCourse("7")

        assertEquals(AppError.Forbidden, result.exceptionOrNull())
    }

    @Test
    fun `getCourse con 500 en lecciones (cliente no inscrito) devuelve Forbidden y no Server`() = runTest(testDispatcher) {
        // Reproduce el bug: el detalle publico responde 200, pero L-01 truena con 500 si no hay inscripcion.
        mockWebServer.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse =
                if (request.path == "/api/v1/cursos/1") {
                    MockResponse().setResponseCode(200).setBody("""{"id": 1, "title": "Costura"}""")
                } else {
                    MockResponse().setResponseCode(500).setBody("{}")
                }
        }

        val result = repository.getCourse("1")

        assertEquals(AppError.Forbidden, result.exceptionOrNull())
    }

    @Test
    fun `getCourse con 500 en el detalle publico sigue siendo error de servidor`() = runTest(testDispatcher) {
        mockWebServer.enqueue(MockResponse().setResponseCode(500).setBody("{}"))

        val result = repository.getCourse("1")

        assertTrue(result.exceptionOrNull() is AppError.Server)
    }

    @Test
    fun `getPublishedCourses envia search recortado y level al backend`() = runTest(testDispatcher) {
        mockWebServer.enqueue(
            MockResponse().setResponseCode(200).setBody("""{"content": [], "page": 0, "size": 10, "totalElements": 0, "totalPages": 0, "last": true}""")
        )

        repository.getPublishedCourses(page = 0, size = 10, search = "  patron ", level = CourseLevel.BEGINNER)

        assertEquals(
            "/api/v1/cursos?page=0&size=10&search=patron&level=BEGINNER",
            mockWebServer.takeRequest().path
        )
    }

    @Test
    fun `getPublishedCourses omite search vacio`() = runTest(testDispatcher) {
        mockWebServer.enqueue(
            MockResponse().setResponseCode(200).setBody("""{"content": [], "page": 0, "size": 10, "totalElements": 0, "totalPages": 0, "last": true}""")
        )

        repository.getPublishedCourses(page = 0, size = 10, search = "   ")

        assertEquals("/api/v1/cursos?page=0&size=10", mockWebServer.takeRequest().path)
    }

    @Test
    fun `getCourse con id no numerico devuelve NotFound sin llamar a la red`() = runTest(testDispatcher) {
        val result = repository.getCourse("abc")

        assertTrue(result.exceptionOrNull() is AppError.NotFound)
        assertEquals(0, mockWebServer.requestCount)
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
    fun `getCourses con campos nulos no explota`() = runTest(testDispatcher) {
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"content": [{"id": 1}]}"""))

        val course = repository.getCourses().getOrNull()!!.single()

        assertNull(course.thumbnailUrl)
        assertEquals("", course.title)
        assertEquals(0, course.lessonCount)
    }
}

private class FakeSessionManager : SessionManager {
    var clearCalls = 0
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