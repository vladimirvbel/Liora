package com.losindomables.liora.data.repository

import com.losindomables.liora.catalog.domain.PagedResult
import com.losindomables.liora.courses.data.CourseRepository
import com.losindomables.liora.courses.domain.Course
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

    override suspend fun getPublishedCourses(page: Int, size: Int): Result<PagedResult<Course>> =
        withContext(ioDispatcher) {
            call { courseApiService.getPublishedCourses(page = page, size = size) }.map { dto ->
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
            val summaries = call { courseApiService.getCourseLessons(id) }.getOrElse { return@withContext Result.failure(it) }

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
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(errorMapper.mapException(e))
        }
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
