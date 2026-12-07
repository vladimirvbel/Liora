package com.losindomables.liora.data.remote.api

import com.losindomables.liora.data.remote.dto.CourseAccessDto
import com.losindomables.liora.data.remote.dto.CourseDetailDto
import com.losindomables.liora.data.remote.dto.CourseDto
import com.losindomables.liora.data.remote.dto.LessonDto
import com.losindomables.liora.data.remote.dto.LessonSummaryDto
import com.losindomables.liora.data.remote.dto.PagedResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Lectura de cursos y lecciones del usuario autenticado. La creación vive en [SellerApiService]
 * (el backend recibe JSON; el archivo va directo a Cloudinary).
 */
interface CourseApiService {

    /** C-01: catálogo público de cursos publicados (paginado, sin token). */
    @GET("api/v1/cursos")
    suspend fun getPublishedCourses(
        @Query("page") page: Int? = null,
        @Query("size") size: Int? = null,
        @Query("sort") sort: String? = null,
        @Query("search") search: String? = null,
        @Query("category") category: String? = null,
        @Query("level") level: String? = null
    ): Response<PagedResponseDto<CourseDto>>

    /** C-06: VENDEDOR/ADMIN = cursos que creó; CLIENTE = cursos en los que está inscrito. */
    @GET("api/v1/me/cursos")
    suspend fun getMyCourses(): Response<PagedResponseDto<CourseDto>>

    /** C-02: detalle público con temario. */
    @GET("api/v1/cursos/{id}")
    suspend fun getCourseById(@Path("id") id: Long): Response<CourseDetailDto>

    /** L-01: lecciones del curso sin URL de video (requiere token). */
    @GET("api/v1/cursos/{courseId}/lecciones")
    suspend fun getCourseLessons(@Path("courseId") courseId: Long): Response<List<LessonSummaryDto>>

    /** L-03: una lección con la URL firmada (temporal) de su video. */
    @GET("api/v1/lecciones/{id}")
    suspend fun getLesson(@Path("id") lessonId: Long): Response<LessonDto>

    /** Acceso al curso: `enrolled`, `purchasable` y `free`. Público. */
    @GET("api/v1/cursos/{id}/acceso")
    suspend fun getCourseAccess(@Path("id") id: Long): Response<CourseAccessDto>

    /** Inscripción directa; solo cursos gratis (400 COURSE_NOT_FREE si tiene precio). */
    @POST("api/v1/cursos/{id}/inscripcion")
    suspend fun enrollFreeCourse(@Path("id") id: Long): Response<Unit>
}
