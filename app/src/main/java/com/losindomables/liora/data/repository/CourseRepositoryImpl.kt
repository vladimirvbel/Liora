package com.losindomables.liora.data.repository

import com.losindomables.liora.catalog.domain.PagedResult
import com.losindomables.liora.courses.data.CourseRepository
import com.losindomables.liora.courses.domain.Course
import com.losindomables.liora.courses.domain.CourseAccess
import com.losindomables.liora.courses.domain.CourseLevel
import com.losindomables.liora.courses.domain.Lesson
import com.losindomables.liora.data.remote.api.CourseApiService
import com.losindomables.liora.data.remote.error.ErrorMapper
import com.losindomables.liora.data.remote.mapper.CourseMapper
import com.losindomables.liora.domain.error.AppError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import retrofit2.Response

class CourseRepositoryImpl(
    private val courseApiService: CourseApiService,
    private val errorMapper: ErrorMapper,
    private val courseMapper: CourseMapper,
    private val ioDispatcher: CoroutineDispatcher
) : CourseRepository {

    override suspend fun getCourses(): Result<List<Course>> = withContext(ioDispatcher) {
        call { courseApiService.getMyCourses() }
            .map { page -> page.content.map(courseMapper::toDomain) }
    }

    override suspend fun getPublishedCourses(
        page: Int,
        size: Int,
        search: String?,
        level: CourseLevel?
    ): Result<PagedResult<Course>> =
        withContext(ioDispatcher) {
            call {
                courseApiService.getPublishedCourses(
                    page = page,
                    size = size,
                    search = search?.trim()?.takeIf { it.isNotEmpty() },
                    level = level?.name
                )
            }.map { dto ->
                PagedResult(
                    items = dto.content.map(courseMapper::toDomain),
                    page = dto.page,
                    size = dto.size,
                    totalElements = dto.totalElements.toLong(),
                    totalPages = dto.totalPages,
                    last = dto.last
                )
            }
        }

    override suspend fun getCourse(courseId: String): Result<Course> = withContext(ioDispatcher) {
        val id = courseId.toLongOrNull() ?: return@withContext Result.failure(AppError.NotFound)
        try {
            val detail = call { courseApiService.getCourseById(id) }.getOrElse { return@withContext Result.failure(it) }

            // L-01 requiere inscripción. Verificamos si el usuario ya está inscrito según el endpoint de acceso.
            val access = call { courseApiService.getCourseAccess(id) }.getOrNull()
            val isEnrolled = access?.enrolled == true

            val summaries = call { courseApiService.getCourseLessons(id) }.getOrElse { err ->
                if (isEnrolled) {
                    // Si el usuario SÍ está inscrito en la BD, un fallo al traer lecciones es un error real del servidor o vacío.
                    return@withContext Result.failure(err)
                } else {
                    return@withContext Result.failure(err.asNoAccessOrSelf())
                }
            }

            // L-01 no trae el video; L-03 sí, con URL firmada temporal. Se piden en paralelo.
            val lessons: List<Lesson> = coroutineScope {
                summaries.map { summary ->
                    async {
                        val summaryLesson = courseMapper.toDomain(summary, courseId)
                        val lessonId = summary.id ?: return@async summaryLesson
                        call { courseApiService.getLesson(lessonId) }
                            .map { courseMapper.toDomain(it) }
                            .getOrElse { err -> if (err is AppError.NotFound) summaryLesson else throw err }
                    }
                }.awaitAll()
            }

            Result.success(courseMapper.toDomain(detail, summaries).copy(lessons = lessons.sortedBy { it.order }))
        } catch (e: CancellationException) {
            throw e
        } catch (e: AppError) {
            Result.failure(e.asNoAccessOrSelf())
        } catch (e: Exception) {
            Result.failure(errorMapper.mapException(e))
        }
    }

    override suspend fun getCourseAccess(courseId: String): Result<CourseAccess> = withContext(ioDispatcher) {
        val id = courseId.toLongOrNull() ?: return@withContext Result.failure(AppError.NotFound)
        call { courseApiService.getCourseAccess(id) }.map { dto ->
            CourseAccess(
                enrolled = dto.enrolled ?: false,
                purchasable = dto.purchasable ?: false,
                free = dto.free ?: false
            )
        }
    }

    /**
     * El acceso al contenido de un curso (L-01/L-03) exige inscripción. Cuando falta, el backend
     * debería responder 403, pero hoy a veces devuelve 5xx; mapeamos ese caso a [AppError.Forbidden]
     * para mostrar "no tienes acceso" en vez de un error de servidor confuso.
     */
    private fun Throwable.asNoAccessOrSelf(): Throwable = when (this) {
        is AppError.Forbidden, is AppError.Unauthorized -> AppError.Forbidden
        is AppError.Server -> AppError.Forbidden
        else -> this
    }

    private suspend fun <T> call(block: suspend () -> Response<T>): Result<T> = try {
        val response = block()
        val body = response.body()
        when {
            !response.isSuccessful -> Result.failure(errorMapper.mapHttpError(response))
            body == null -> Result.failure(AppError.Unknown("Empty response body"))
            else -> Result.success(body)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(errorMapper.mapException(e))
    }
}
