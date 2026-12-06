package com.losindomables.liora.data.repository

import com.losindomables.liora.courses.data.CourseRepository
import com.losindomables.liora.courses.domain.Course
import com.losindomables.liora.data.remote.api.CourseApiService
import com.losindomables.liora.data.remote.error.ErrorMapper
import com.losindomables.liora.data.remote.mapper.CourseMapper
import com.losindomables.liora.domain.error.AppError
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class CourseRepositoryImpl(
    private val courseApiService: CourseApiService,
    private val errorMapper: ErrorMapper,
    private val courseMapper: CourseMapper,
    private val ioDispatcher: CoroutineDispatcher
) : CourseRepository {

    override suspend fun getCourses(): Result<List<Course>> = withContext(ioDispatcher) {
        try {
            val response = courseApiService.getMyCourses() // You could use getAllCourses if it's for everyone, or getMyCourses if authenticated
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    Result.success(body.content.map { courseMapper.toDomain(it) })
                } else {
                    Result.failure(AppError.Unknown("Empty response body"))
                }
            } else {
                Result.failure(errorMapper.mapHttpError(response))
            }
        } catch (e: Exception) {
            Result.failure(errorMapper.mapException(e))
        }
    }

    override suspend fun getCourse(courseId: String): Result<Course> = withContext(ioDispatcher) {
        try {
            val response = courseApiService.getCourseById(courseId)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    Result.success(courseMapper.toDomain(body))
                } else {
                    Result.failure(AppError.Unknown("Empty response body"))
                }
            } else {
                if (response.code() == 404) {
                    Result.failure(AppError.NotFound)
                } else {
                    Result.failure(errorMapper.mapHttpError(response))
                }
            }
        } catch (e: Exception) {
            Result.failure(errorMapper.mapException(e))
        }
    }
}